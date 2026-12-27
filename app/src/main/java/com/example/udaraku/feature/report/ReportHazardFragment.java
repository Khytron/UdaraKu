package com.example.udaraku.feature.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentReportHazardBinding;

/**
 * Skeleton placeholder for the Hazard Reporting &amp; My Reports slice ({@code feature/report}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Build the submission form (zone, category, severity, short note, optional compressed photo)
 *     and a My Reports screen to view, edit, and delete the user's own entries.</li>
 *     <li>Read the current author UID via
 *     {@link com.example.udaraku.core.data.ServiceLocator#getAuthProfileProvider()}.</li>
 *     <li>Write/update reports in Firestore collection
 *     {@link com.example.udaraku.core.constants.AppConstants#COLLECTION_HAZARD_REPORTS}.</li>
 *     <li>Reuse {@link com.example.udaraku.core.model.HazardReport},
 *     {@link com.example.udaraku.core.model.HazardCategory},
 *     {@link com.example.udaraku.core.model.HazardSeverity}, and
 *     {@link com.example.udaraku.core.model.UmZone}.</li>
 * </ul>
 */
public class ReportHazardFragment extends Fragment {

    private FragmentReportHazardBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReportHazardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
