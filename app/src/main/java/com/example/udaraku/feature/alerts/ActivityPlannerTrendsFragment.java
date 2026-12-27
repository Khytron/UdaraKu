package com.example.udaraku.feature.alerts;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.udaraku.R;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;
import com.example.udaraku.databinding.FragmentAlertsPlannerTrendsBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Secondary screen for the {@code feature/alerts} slice combining:
 * <ol>
 *     <li>Rule-based Safe Activity Planner (indoor vs. outdoor UM alternatives).</li>
 *     <li>7-day campus zone hazard report trend summary.</li>
 * </ol>
 */
public class ActivityPlannerTrendsFragment extends Fragment {

    private FragmentAlertsPlannerTrendsBinding binding;
    private ZoneTrendAdapter trendAdapter;

    private AirQualityReading currentReading;
    private UserProfile currentProfile;
    private List<HazardReport> recentReports = Collections.emptyList();

    private SafeActivityPlannerEngine.CampusActivity selectedActivity =
            SafeActivityPlannerEngine.CampusActivity.JOGGING;
    private UmZone selectedZone = UmZone.TASIK_VARSITI;
    private SensitivityLevel selectedSensitivity = SensitivityLevel.NORMAL;
    private boolean userPickedZoneManually = false;
    private boolean userPickedSensitivityManually = false;
    private boolean filterSavedZonesOnly = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAlertsPlannerTrendsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currentProfile = ServiceLocator.getAuthProfileProvider().getCachedProfile();
        currentReading = ServiceLocator.getAirQualityProvider().getLatestCachedReading();
        selectedSensitivity = SensitivityLevel.fromId(currentProfile.getSensitivityLevelId());

        setupActivityChips();
        setupZoneDropdown();
        setupSensitivityChips();
        setupTrendsSection();

        renderPlannerRecommendation();
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            setupZoneDropdown();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupActivityChips() {
        binding.alertsPlannerActivityChips.removeAllViews();
        for (SafeActivityPlannerEngine.CampusActivity activity :
                SafeActivityPlannerEngine.CampusActivity.values()) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(activity.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(activity == selectedActivity);
            chip.setOnClickListener(v -> {
                selectedActivity = activity;
                if (!userPickedZoneManually) {
                    selectedZone = activity.getDefaultZone();
                    binding.alertsPlannerZoneDropdown.setText(selectedZone.getDisplayName(), false);
                }
                renderPlannerRecommendation();
            });
            binding.alertsPlannerActivityChips.addView(chip);
        }
    }

    private void setupZoneDropdown() {
        UmZone[] zones = UmZone.values();
        List<String> labels = new ArrayList<>(zones.length);
        for (UmZone zone : zones) {
            labels.add(zone.getDisplayName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, labels);
        binding.alertsPlannerZoneDropdown.setAdapter(adapter);
        binding.alertsPlannerZoneDropdown.setText(selectedZone.getDisplayName(), false);
        binding.alertsPlannerZoneDropdown.setOnItemClickListener((parent, view, position, id) -> {
            userPickedZoneManually = true;
            selectedZone = zones[position];
            renderPlannerRecommendation();
        });
    }

    private void setupSensitivityChips() {
        binding.alertsPlannerSensitivityChips.removeAllViews();
        for (SensitivityLevel level : SensitivityLevel.values()) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(level.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(level == selectedSensitivity);
            chip.setTag(level);
            chip.setOnClickListener(v -> {
                userPickedSensitivityManually = true;
                selectedSensitivity = level;
                renderPlannerRecommendation();
            });
            binding.alertsPlannerSensitivityChips.addView(chip);
        }
    }

    private void setupTrendsSection() {
        trendAdapter = new ZoneTrendAdapter();
        binding.alertsTrendsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.alertsTrendsRecycler.setAdapter(trendAdapter);

        binding.alertsTrendsFilterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            filterSavedZonesOnly = checkedIds.contains(R.id.alerts_trends_chip_saved);
            renderZoneTrends();
        });

        binding.alertsTrendsBtnRefresh.setOnClickListener(v -> loadReports());
    }

    private void loadData() {
        ServiceLocator.getAuthProfileProvider().fetchUserProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(@NonNull UserProfile data) {
                if (!isAdded() || binding == null) return;
                currentProfile = data;
                if (!userPickedSensitivityManually) {
                    SensitivityLevel profileSensitivity =
                            SensitivityLevel.fromId(data.getSensitivityLevelId());
                    if (profileSensitivity != selectedSensitivity) {
                        selectedSensitivity = profileSensitivity;
                        syncSensitivityChipSelection();
                        renderPlannerRecommendation();
                    }
                }
                if (filterSavedZonesOnly) {
                    renderZoneTrends();
                }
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
                renderPlannerRecommendation();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                // Keep cached reading gracefully
            }
        });

        loadReports();
    }

    private void loadReports() {
        binding.alertsTrendsBtnRefresh.setEnabled(false);
        ServiceLocator.getHazardReportProvider().fetchRecentReports(new DataCallback<List<HazardReport>>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> data) {
                if (!isAdded() || binding == null) return;
                binding.alertsTrendsBtnRefresh.setEnabled(true);
                recentReports = data;
                renderZoneTrends();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                binding.alertsTrendsBtnRefresh.setEnabled(true);
                Snackbar.make(
                        binding.getRoot(),
                        getString(R.string.alerts_trends_error, errorMessage),
                        Snackbar.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void renderPlannerRecommendation() {
        SafeActivityPlannerEngine.ActivityRecommendation rec =
                SafeActivityPlannerEngine.evaluate(
                        selectedActivity, selectedZone, currentReading, selectedSensitivity);

        SafeActivityPlannerEngine.SafetyVerdict verdict = rec.getVerdict();
        int textColor = ContextCompat.getColor(requireContext(), verdict.getTextColorRes());
        int bgColor = ContextCompat.getColor(requireContext(), verdict.getBackgroundColorRes());

        binding.alertsPlannerVerdictPill.setText(verdict.getLabel());
        binding.alertsPlannerVerdictPill.setTextColor(textColor);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(bgColor);
        float radiusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12f, getResources().getDisplayMetrics());
        pill.setCornerRadius(radiusPx);
        binding.alertsPlannerVerdictPill.setBackground(pill);

        binding.alertsPlannerScore.setText(getString(
                R.string.alerts_planner_score_format,
                currentReading.getAqi(),
                rec.getEffectiveAqi()
        ));
        binding.alertsPlannerHeadline.setText(rec.getHeadline());
        binding.alertsPlannerVenue.setText(rec.getRecommendedLocation());
        binding.alertsPlannerPrecaution.setText(rec.getPrecautionNote());
        binding.alertsPlannerBestWindow.setText(rec.getBestWindowSummary());
    }

    private void syncSensitivityChipSelection() {
        int count = binding.alertsPlannerSensitivityChips.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = binding.alertsPlannerSensitivityChips.getChildAt(i);
            if (child instanceof Chip && child.getTag() == selectedSensitivity) {
                ((Chip) child).setChecked(true);
                break;
            }
        }
    }

    private void renderZoneTrends() {
        Set<String> allowedZones = null;
        if (filterSavedZonesOnly) {
            List<String> saved = currentProfile.getSavedZoneIds();
            if (saved != null && !saved.isEmpty()) {
                allowedZones = new HashSet<>(saved);
            } else {
                // Saved-zones filter active but user has no saved zones -> show empty state
                trendAdapter.submitList(Collections.emptyList());
                binding.alertsTrendsStatTotalVal.setText("0");
                binding.alertsTrendsStatActiveVal.setText("0");
                binding.alertsTrendsStatTopZoneVal.setText("—");
                binding.alertsTrendsEmpty.setVisibility(View.VISIBLE);
                binding.alertsTrendsRecycler.setVisibility(View.GONE);
                return;
            }
        }

        List<ZoneTrendAggregator.ZoneTrendSummary> summaries =
                ZoneTrendAggregator.aggregateLast7Days(
                        recentReports, System.currentTimeMillis(), allowedZones);

        int totalReports = 0;
        int totalActive = 0;
        for (ZoneTrendAggregator.ZoneTrendSummary summary : summaries) {
            totalReports += summary.getTotalReports();
            totalActive += summary.getActiveReports();
        }

        binding.alertsTrendsStatTotalVal.setText(String.valueOf(totalReports));
        binding.alertsTrendsStatActiveVal.setText(String.valueOf(totalActive));
        if (!summaries.isEmpty()) {
            binding.alertsTrendsStatTopZoneVal.setText(summaries.get(0).getZone().getId());
        } else {
            binding.alertsTrendsStatTopZoneVal.setText("—");
        }

        boolean empty = summaries.isEmpty();
        binding.alertsTrendsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.alertsTrendsRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        trendAdapter.submitList(summaries);
    }
}
