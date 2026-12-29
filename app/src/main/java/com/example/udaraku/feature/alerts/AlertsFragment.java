package com.example.udaraku.feature.alerts;

import android.Manifest;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.udaraku.R;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.AlertLogItem;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;
import com.example.udaraku.core.ui.FeatureNavigator;
import com.example.udaraku.databinding.FragmentAlertsBinding;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Primary screen for the Smart Alerts, Safe Activity Planner &amp; Zone Trends slice
 * ({@code feature/alerts}).
 *
 * <p>Provides:
 * <ul>
 *     <li>Live campus exposure summary compared against the user's sensitivity-adjusted limit.</li>
 *     <li>Threshold slider, enable/disable toggle, API 33+ notification permission flow, and demo simulation.</li>
 *     <li>Persistent in-app alert log with unread count, acknowledge, mark-all-read, and clear actions.</li>
 *     <li>Launcher card navigating to {@link ActivityPlannerTrendsFragment}.</li>
 * </ul>
 */
public class AlertsFragment extends Fragment {

    private static final String BACK_STACK_PLANNER = "alerts_planner_trends";

    private FragmentAlertsBinding binding;
    private AlertsPreferencesRepository prefsRepository;
    private AlertLogAdapter logAdapter;

    private UserProfile currentProfile;
    private AirQualityReading currentReading;
    private boolean updatingControlsProgrammatically = false;
    private int pendingSliderThreshold = -1;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded() || binding == null) return;
                updatePermissionBanner();
                if (granted) {
                    showSnackbar(getString(R.string.alerts_snackbar_permission_granted));
                } else {
                    showSnackbar(getString(R.string.alerts_snackbar_permission_denied));
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAlertsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefsRepository = new AlertsPreferencesRepository(requireContext());
        AqiNotificationHelper.ensureChannelCreated(requireContext());

        currentProfile = ServiceLocator.getAuthProfileProvider().getCachedProfile();
        currentReading = ServiceLocator.getAirQualityProvider().getLatestCachedReading();

        setupRecyclerView();
        setupListeners();
        renderAll();
        loadRemoteData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            updatePermissionBanner();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupRecyclerView() {
        logAdapter = new AlertLogAdapter(item -> {
            prefsRepository.markAcknowledged(item.getId());
            renderAlertLog();
        });
        binding.alertsLogRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.alertsLogRecycler.setAdapter(logAdapter);
    }

    private void setupListeners() {
        binding.alertsBtnCheckLive.setOnClickListener(v -> checkLiveAqiAndEvaluate());

        View.OnClickListener openPlanner = v -> {
            if (getActivity() instanceof FeatureNavigator) {
                ((FeatureNavigator) getActivity()).pushSubFragment(
                        new ActivityPlannerTrendsFragment(),
                        BACK_STACK_PLANNER,
                        getString(R.string.alerts_planner_title)
                );
            }
        };
        binding.alertsCardPlannerLauncher.setOnClickListener(openPlanner);
        binding.alertsBtnOpenPlanner.setOnClickListener(openPlanner);

        binding.alertsSwitchEnable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingControlsProgrammatically) return;
            prefsRepository.setAlertsEnabled(isChecked);
            renderExposureCard();
        });

        binding.alertsBtnAllowPermission.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        binding.alertsThresholdSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (updatingControlsProgrammatically || !fromUser) return;
            pendingSliderThreshold = Math.round(value);
            renderThresholdLabels(pendingSliderThreshold, true);
            renderExposureCard(pendingSliderThreshold);
        });

        binding.alertsThresholdSlider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                pendingSliderThreshold = Math.round(slider.getValue());
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                int committed = Math.round(slider.getValue());
                pendingSliderThreshold = -1;
                prefsRepository.setCustomThreshold(committed);
                renderThresholdCard();
                renderExposureCard();
            }
        });

        binding.alertsBtnUseRecommended.setOnClickListener(v -> {
            SensitivityLevel level = getCurrentSensitivity();
            pendingSliderThreshold = -1;
            prefsRepository.resetToRecommended(level);
            renderThresholdCard();
            renderExposureCard();
            showSnackbar(getString(
                    R.string.alerts_snackbar_reset_recommended,
                    AlertThresholdEvaluator.resolveRecommendedThreshold(level)));
        });

        binding.alertsBtnSimulate.setOnClickListener(v -> triggerSimulatedAlert());

        binding.alertsBtnMarkAllRead.setOnClickListener(v -> {
            prefsRepository.markAllAcknowledged();
            renderAlertLog();
        });

        binding.alertsBtnClearLog.setOnClickListener(v -> confirmClearAlertLog());
    }

    private void loadRemoteData() {
        ServiceLocator.getAuthProfileProvider().fetchUserProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(@NonNull UserProfile data) {
                if (!isAdded() || binding == null) return;
                currentProfile = data;
                renderExposureCard();
                renderThresholdCard();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                // Keep cached profile gracefully
            }
        });

        ServiceLocator.getAirQualityProvider().fetchLiveAirQuality(new DataCallback<AirQualityReading>() {
            @Override
            public void onSuccess(@NonNull AirQualityReading data) {
                if (!isAdded() || binding == null) return;
                currentReading = data;
                renderExposureCard();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                // Keep cached reading gracefully
            }
        });
    }

    private void checkLiveAqiAndEvaluate() {
        binding.alertsBtnCheckLive.setEnabled(false);
        ServiceLocator.getAirQualityProvider().fetchLiveAirQuality(new DataCallback<AirQualityReading>() {
            @Override
            public void onSuccess(@NonNull AirQualityReading data) {
                if (!isAdded() || binding == null) return;
                binding.alertsBtnCheckLive.setEnabled(true);
                currentReading = data;
                renderExposureCard();

                SensitivityLevel sensitivity = getCurrentSensitivity();
                int threshold = prefsRepository.getEffectiveThreshold(sensitivity);
                boolean enabled = prefsRepository.isAlertsEnabled();
                int aqi = data.getAqi();

                if (!enabled) {
                    showSnackbar(getString(R.string.alerts_status_disabled));
                    return;
                }

                if (!AlertThresholdEvaluator.shouldTriggerAlert(true, aqi, threshold)) {
                    showSnackbar(getString(R.string.alerts_snackbar_live_safe, aqi, threshold));
                    return;
                }

                long now = System.currentTimeMillis();
                if (prefsRepository.shouldSuppressDuplicate(aqi, now)) {
                    showSnackbar(getString(R.string.alerts_snackbar_live_suppressed, aqi));
                    return;
                }

                UmZone primaryZone = getPrimarySavedZone();
                AqiCategory category = AqiCategory.fromAqi(aqi);
                String title = AlertThresholdEvaluator.buildNotificationTitle(aqi, category, false);
                String body = AlertThresholdEvaluator.buildNotificationBody(primaryZone, aqi, threshold, sensitivity);
                boolean posted = AqiNotificationHelper.sendAqiAlertNotification(
                        requireContext(), title, body, (int) (now & 0x7FFFFFFF));

                AlertLogItem logItem = AlertThresholdEvaluator.createAlertLogItem(
                        primaryZone, aqi, threshold, sensitivity, false, now);
                prefsRepository.addAlertLog(logItem);
                if (posted) {
                    prefsRepository.recordNotificationSent(aqi, now);
                }
                renderAlertLog();
                showSnackbar(getString(R.string.alerts_snackbar_live_triggered, aqi));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                binding.alertsBtnCheckLive.setEnabled(true);
                showSnackbar(getString(R.string.alerts_snackbar_live_error, errorMessage));
            }
        });
    }

    private void triggerSimulatedAlert() {
        SensitivityLevel sensitivity = getCurrentSensitivity();
        int threshold = prefsRepository.getEffectiveThreshold(sensitivity);
        int simulatedAqi = Math.min(250, Math.max(threshold + 20, 125));
        UmZone primaryZone = getPrimarySavedZone();
        long now = System.currentTimeMillis();

        AqiCategory category = AqiCategory.fromAqi(simulatedAqi);
        String title = AlertThresholdEvaluator.buildNotificationTitle(simulatedAqi, category, true);
        String body = AlertThresholdEvaluator.buildNotificationBody(
                primaryZone, simulatedAqi, threshold, sensitivity);

        boolean posted = AqiNotificationHelper.sendAqiAlertNotification(
                requireContext(), title, body, (int) (now & 0x7FFFFFFF));

        AlertLogItem logItem = AlertThresholdEvaluator.createAlertLogItem(
                primaryZone, simulatedAqi, threshold, sensitivity, true, now);
        prefsRepository.addAlertLog(logItem);
        renderAlertLog();

        if (posted) {
            showSnackbar(getString(R.string.alerts_snackbar_simulated_sent, simulatedAqi));
        } else {
            showSnackbar(getString(R.string.alerts_snackbar_simulated_logged_only, simulatedAqi));
        }
    }

    private void renderAll() {
        renderExposureCard();
        renderThresholdCard();
        updatePermissionBanner();
        renderAlertLog();
    }

    private void renderExposureCard() {
        SensitivityLevel sensitivity = getCurrentSensitivity();
        int effective = pendingSliderThreshold >= 0
                ? pendingSliderThreshold
                : prefsRepository.getEffectiveThreshold(sensitivity);
        renderExposureCard(effective);
    }

    private void renderExposureCard(int threshold) {
        int aqi = currentReading.getAqi();
        AqiCategory category = AqiCategory.fromAqi(aqi);
        SensitivityLevel sensitivity = getCurrentSensitivity();
        boolean enabled = prefsRepository.isAlertsEnabled();

        String aqiText = getString(R.string.alerts_live_aqi_value, aqi);
        if (currentReading.isFromCache()) {
            aqiText += getString(R.string.alerts_status_cached_suffix);
        }
        binding.alertsLiveAqiNumber.setText(aqiText);

        binding.alertsAqiBadge.setText(category.getLabel());
        int textColor = ContextCompat.getColor(requireContext(), category.getTextColorRes());
        int bgColor = ContextCompat.getColor(requireContext(), category.getBackgroundColorRes());
        binding.alertsAqiBadge.setTextColor(textColor);
        binding.alertsAqiBadge.setBackground(createRoundedBackground(bgColor, dpToPx(12f)));

        binding.alertsPollutantsLine.setText(getString(
                R.string.alerts_pollutants_format,
                currentReading.getPm25(),
                currentReading.getPm10(),
                currentReading.getOzone()
        ));

        binding.alertsSensitivityChip.setText(
                getString(R.string.alerts_sensitivity_chip, sensitivity.getDisplayName()));

        if (!enabled) {
            binding.alertsThresholdStatusBanner.setText(R.string.alerts_status_disabled);
            binding.alertsThresholdStatusBanner.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.udara_on_surface_muted));
            binding.alertsThresholdStatusBanner.setBackground(createRoundedBackground(
                    MaterialColors.getColor(binding.alertsThresholdStatusBanner,
                            com.google.android.material.R.attr.colorSurfaceVariant),
                    dpToPx(10f)));
        } else if (AlertThresholdEvaluator.shouldTriggerAlert(true, aqi, threshold)) {
            binding.alertsThresholdStatusBanner.setText(
                    getString(R.string.alerts_status_exceeded, aqi, threshold));
            binding.alertsThresholdStatusBanner.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.aqi_unhealthy));
            binding.alertsThresholdStatusBanner.setBackground(createRoundedBackground(
                    ContextCompat.getColor(requireContext(), R.color.aqi_unhealthy_bg), dpToPx(10f)));
        } else {
            binding.alertsThresholdStatusBanner.setText(
                    getString(R.string.alerts_status_within_limit, threshold));
            binding.alertsThresholdStatusBanner.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.aqi_good));
            binding.alertsThresholdStatusBanner.setBackground(createRoundedBackground(
                    ContextCompat.getColor(requireContext(), R.color.aqi_good_bg), dpToPx(10f)));
        }
    }

    private void renderThresholdCard() {
        SensitivityLevel sensitivity = getCurrentSensitivity();
        int recommended = AlertThresholdEvaluator.resolveRecommendedThreshold(sensitivity);
        boolean isCustom = prefsRepository.hasCustomThreshold();
        int effective = pendingSliderThreshold >= 0
                ? pendingSliderThreshold
                : prefsRepository.getEffectiveThreshold(sensitivity);
        boolean enabled = prefsRepository.isAlertsEnabled();

        updatingControlsProgrammatically = true;
        binding.alertsSwitchEnable.setChecked(enabled);
        binding.alertsThresholdSlider.setValue((float) effective);
        updatingControlsProgrammatically = false;

        renderThresholdLabels(effective, isCustom || pendingSliderThreshold >= 0);

        binding.alertsBtnUseRecommended.setText(
                getString(R.string.alerts_btn_use_recommended, recommended));
        binding.alertsBtnUseRecommended.setEnabled(isCustom);
    }

    private void renderThresholdLabels(int effective, boolean isCustom) {
        SensitivityLevel sensitivity = getCurrentSensitivity();
        binding.alertsThresholdLabel.setText(getString(R.string.alerts_threshold_label, effective));

        AqiCategory thresholdBand = AqiCategory.fromAqi(effective);
        if (isCustom) {
            binding.alertsThresholdSubtitle.setText(getString(
                    R.string.alerts_threshold_source_custom, thresholdBand.getLabel()));
        } else {
            binding.alertsThresholdSubtitle.setText(getString(
                    R.string.alerts_threshold_source_recommended,
                    thresholdBand.getLabel(),
                    sensitivity.getDisplayName()));
        }
    }

    private void confirmClearAlertLog() {
        int count = prefsRepository.getAlertLogs().size();
        if (count == 0) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.alerts_dialog_clear_title)
                .setMessage(getString(R.string.alerts_dialog_clear_message, count))
                .setNegativeButton(R.string.alerts_dialog_cancel, null)
                .setPositiveButton(R.string.alerts_dialog_clear_confirm, (dialog, which) -> {
                    prefsRepository.clearAlertLogs();
                    renderAlertLog();
                })
                .show();
    }

    private void updatePermissionBanner() {
        boolean granted = AqiNotificationHelper.hasNotificationPermission(requireContext());
        binding.alertsPermissionBanner.setVisibility(granted ? View.GONE : View.VISIBLE);
    }

    private void renderAlertLog() {
        List<AlertLogItem> logs = prefsRepository.getAlertLogs();
        int unread = 0;
        for (AlertLogItem item : logs) {
            if (!item.isAcknowledged()) unread++;
        }

        binding.alertsLogUnreadBadge.setText(getString(R.string.alerts_log_unread_badge, unread));
        int badgeBg = MaterialColors.getColor(
                binding.alertsLogUnreadBadge, com.google.android.material.R.attr.colorPrimaryContainer);
        binding.alertsLogUnreadBadge.setBackground(createRoundedBackground(badgeBg, dpToPx(12f)));

        boolean empty = logs.isEmpty();
        binding.alertsLogEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.alertsLogRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.alertsBtnMarkAllRead.setEnabled(unread > 0);
        binding.alertsBtnClearLog.setEnabled(!empty);

        logAdapter.submitList(logs);
    }

    @NonNull
    private SensitivityLevel getCurrentSensitivity() {
        return SensitivityLevel.fromId(currentProfile.getSensitivityLevelId());
    }

    @NonNull
    private UmZone getPrimarySavedZone() {
        List<String> saved = currentProfile.getSavedZoneIds();
        if (saved != null && !saved.isEmpty()) {
            return UmZone.fromId(saved.get(0));
        }
        return UmZone.FSKTM;
    }

    private void showSnackbar(@NonNull String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
        }
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    @NonNull
    private static GradientDrawable createRoundedBackground(int color, float radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }
}
