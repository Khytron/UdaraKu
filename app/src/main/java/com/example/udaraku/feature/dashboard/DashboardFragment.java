package com.example.udaraku.feature.dashboard;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.udaraku.R;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.HourlyForecastPoint;
import com.example.udaraku.core.ui.FeatureNavigator;
import com.example.udaraku.databinding.FragmentDashboardBinding;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Home Dashboard displaying live &amp; hourly UM air quality powered by the Open-Meteo REST API
 * with offline SharedPreferences caching ({@code feature/dashboard}).
 */
public class DashboardFragment extends Fragment {

    private static final long AUTO_REFRESH_INTERVAL_MS = 15L * 60L * 1000L;
    private static final long STALE_THRESHOLD_MS = 5L * 60L * 1000L;

    private FragmentDashboardBinding binding;
    private OpenMeteoAirQualityRepository repository;
    private HourlyForecastAdapter adapter;
    private long lastFetchedAtMillis = 0L;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || binding == null) {
                return;
            }
            fetchLive(false);
            refreshHandler.postDelayed(this, AUTO_REFRESH_INTERVAL_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = new OpenMeteoAirQualityRepository(requireContext());
        ServiceLocator.setAirQualityProvider(repository);

        adapter = new HourlyForecastAdapter();
        binding.dashboardHourlyRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.dashboardHourlyRecycler.setAdapter(adapter);

        binding.dashboardBtnRefresh.setOnClickListener(v -> fetchLive(true));
        binding.dashboardBtnAlerts.setOnClickListener(v -> {
            if (getActivity() instanceof FeatureNavigator) {
                ((FeatureNavigator) getActivity()).openAlerts();
            }
        });
        binding.dashboardBtnReport.setOnClickListener(v -> {
            if (getActivity() instanceof FeatureNavigator) {
                ((FeatureNavigator) getActivity()).openReportForm();
            }
        });

        renderReading(repository.getLatestCachedReading());
        fetchLive(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
        refreshHandler.postDelayed(autoRefreshRunnable, AUTO_REFRESH_INTERVAL_MS);
        if (lastFetchedAtMillis > 0L) {
            long now = System.currentTimeMillis();
            boolean stale = (now - lastFetchedAtMillis) > STALE_THRESHOLD_MS;
            boolean hourChanged = (now / DateUtils.HOUR_IN_MILLIS)
                    != (lastFetchedAtMillis / DateUtils.HOUR_IN_MILLIS);
            if (stale || hourChanged) {
                fetchLive(false);
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
        binding = null;
    }

    private void fetchLive(boolean userTriggered) {
        if (binding == null) return;
        binding.dashboardProgress.setVisibility(View.VISIBLE);
        binding.dashboardBtnRefresh.setEnabled(false);

        repository.fetchLiveAirQuality(new DataCallback<AirQualityReading>() {
            @Override
            public void onSuccess(@NonNull AirQualityReading data) {
                if (!isAdded() || binding == null) return;
                binding.dashboardProgress.setVisibility(View.GONE);
                binding.dashboardBtnRefresh.setEnabled(true);
                lastFetchedAtMillis = System.currentTimeMillis();
                renderReading(data);
                if (userTriggered) {
                    int msgRes = data.isFromCache()
                            ? R.string.dashboard_snackbar_offline
                            : R.string.dashboard_snackbar_refreshed;
                    Snackbar.make(binding.getRoot(), getString(msgRes, data.getAqi()),
                            Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                binding.dashboardProgress.setVisibility(View.GONE);
                binding.dashboardBtnRefresh.setEnabled(true);
                if (userTriggered) {
                    Snackbar.make(binding.getRoot(),
                            getString(R.string.dashboard_snackbar_error, errorMessage),
                            Snackbar.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void renderReading(@NonNull AirQualityReading reading) {
        AqiCategory category = AqiCategory.fromAqi(reading.getAqi());
        int textColor = ContextCompat.getColor(requireContext(), category.getTextColorRes());
        int bgColor = ContextCompat.getColor(requireContext(), category.getBackgroundColorRes());

        binding.dashboardAqiValue.setText(String.valueOf(reading.getAqi()));
        binding.dashboardCategoryBadge.setText(category.getLabel());
        binding.dashboardCategoryBadge.setTextColor(textColor);
        binding.dashboardCategoryBadge.setBackground(createRoundedBg(bgColor, 12f));
        binding.dashboardAdviceText.setText(category.getAdvice());

        if (reading.isFromCache()) {
            int cacheBg = MaterialColors.getColor(
                    binding.dashboardSourceBadge,
                    com.google.android.material.R.attr.colorSurfaceVariant);
            binding.dashboardSourceBadge.setText(R.string.dashboard_source_cache);
            binding.dashboardSourceBadge.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.udara_on_surface_muted));
            binding.dashboardSourceBadge.setBackground(createRoundedBg(cacheBg, 10f));
        } else {
            int liveBg = ContextCompat.getColor(requireContext(), R.color.aqi_good_bg);
            binding.dashboardSourceBadge.setText(R.string.dashboard_source_live);
            binding.dashboardSourceBadge.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.aqi_good));
            binding.dashboardSourceBadge.setBackground(createRoundedBg(liveBg, 10f));
        }

        CharSequence relative = DateUtils.getRelativeTimeSpanString(
                reading.getFetchedAtMillis(),
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
        );
        binding.dashboardUpdatedText.setText(getString(R.string.dashboard_updated_format, relative));

        binding.dashboardPm25Value.setText(getString(R.string.dashboard_value_ug, reading.getPm25()));
        binding.dashboardPm10Value.setText(getString(R.string.dashboard_value_ug, reading.getPm10()));
        binding.dashboardOzoneValue.setText(getString(R.string.dashboard_value_ug, reading.getOzone()));

        List<HourlyForecastPoint> points = reading.getHourlyForecast();
        HourlyForecastPoint cleanest = OpenMeteoParser.findCleanestWindow(points);
        if (cleanest != null) {
            AqiCategory cleanCat = AqiCategory.fromAqi(cleanest.getAqi());
            binding.dashboardCleanWindowText.setText(getString(
                    R.string.dashboard_clean_window_format,
                    OpenMeteoParser.formatWindowSlotLabel(cleanest.getTimeIso(), points),
                    cleanest.getAqi(),
                    cleanCat.getLabel()
            ));
        } else {
            binding.dashboardCleanWindowText.setText(R.string.dashboard_clean_window_empty);
        }

        boolean empty = points == null || points.isEmpty();
        binding.dashboardHourlyEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.dashboardHourlyRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (!empty) {
            adapter.submitList(points);
        }
    }

    @NonNull
    private GradientDrawable createRoundedBg(int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, radiusDp, getResources().getDisplayMetrics()));
        return drawable;
    }
}
