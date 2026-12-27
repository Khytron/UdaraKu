package com.example.udaraku.feature.alerts;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentAlertsBinding;

/**
 * Skeleton placeholder for the Smart Alerts, Safe Activity Planner &amp; Zone Trends slice
 * ({@code feature/alerts}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Send threshold-based AQI alerts using Android's NotificationManager and channel
 *     {@link com.example.udaraku.core.constants.AppConstants#CHANNEL_ID_AQI_ALERTS}.</li>
 *     <li>Read sensitivity &amp; saved zones from
 *     {@link com.example.udaraku.core.data.ServiceLocator#getAuthProfileProvider()},
 *     live AQI from {@link com.example.udaraku.core.data.ServiceLocator#getAirQualityProvider()},
 *     and 7-day report counts from
 *     {@link com.example.udaraku.core.data.ServiceLocator#getHazardReportProvider()}.</li>
 *     <li>Reuse {@link com.example.udaraku.core.model.AlertLogItem},
 *     {@link com.example.udaraku.core.model.SensitivityLevel}, and
 *     {@link com.example.udaraku.core.model.UmZone#getIndoorAlternative()}.</li>
 * </ul>
 */
public class AlertsFragment extends Fragment {

    private FragmentAlertsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAlertsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
