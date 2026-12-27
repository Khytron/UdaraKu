package com.example.udaraku.feature.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentDashboardBinding;

/**
 * Skeleton placeholder for the Live Air Quality Dashboard &amp; Hourly Forecast slice
 * ({@code feature/dashboard}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Fetch live &amp; hourly AQI, PM2.5, PM10, and O₃ from Open-Meteo REST API
 *     ({@link com.example.udaraku.core.constants.AppConstants#OPEN_METEO_BASE_URL}).</li>
 *     <li>Cache the last fetched snapshot in SharedPreferences
 *     ({@link com.example.udaraku.core.constants.AppConstants#PREFS_DASHBOARD_CACHE}).</li>
 *     <li>Register the real {@link com.example.udaraku.core.data.AirQualityProvider} via
 *     {@link com.example.udaraku.core.data.ServiceLocator#setAirQualityProvider}.</li>
 *     <li>Reuse {@link com.example.udaraku.core.model.AirQualityReading},
 *     {@link com.example.udaraku.core.model.HourlyForecastPoint}, and
 *     {@link com.example.udaraku.core.model.AqiCategory}.</li>
 * </ul>
 */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
