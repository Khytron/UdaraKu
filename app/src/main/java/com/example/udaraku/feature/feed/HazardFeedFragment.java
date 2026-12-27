package com.example.udaraku.feature.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentHazardFeedBinding;

/**
 * Skeleton placeholder for the Live Hazard Feed &amp; Community Verification slice
 * ({@code feature/feed}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Display campus hazard reports in a searchable RecyclerView with zone/category filter chips.</li>
 *     <li>Push a Report Detail sub-screen via
 *     {@link com.example.udaraku.core.ui.FeatureNavigator#pushSubFragment}.</li>
 *     <li>Support "Confirm / Still Happening" and "Mark Cleared" toggles using
 *     {@link com.example.udaraku.core.constants.AppConstants#AUTO_CLEAR_THRESHOLD}.</li>
 *     <li>Register the real {@link com.example.udaraku.core.data.HazardReportProvider} via
 *     {@link com.example.udaraku.core.data.ServiceLocator#setHazardReportProvider}.</li>
 * </ul>
 */
public class HazardFeedFragment extends Fragment {

    private FragmentHazardFeedBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHazardFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
