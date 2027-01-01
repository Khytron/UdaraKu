package com.example.udaraku.feature.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.ui.FeatureNavigator;
import com.example.udaraku.databinding.FragmentReportHazardBinding;

import java.util.ArrayList;
import java.util.List;

/** "My Reports" list with a button to submit a new report. */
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
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.reportList.setEmptyView(binding.reportEmpty);
        binding.reportBtnNew.setOnClickListener(v -> openForm(null, R.string.report_title));

        String uid = ServiceLocator.getAuthProfileProvider().getCurrentUid();
        new ReportStore().findByAuthor(uid, new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                if (!isAdded() || binding == null) return;
                List<String> rows = new ArrayList<>();
                for (HazardReport r : reports) {
                    rows.add(HazardCategory.fromId(r.getCategoryId()).getDisplayName()
                            + " (" + HazardSeverity.fromId(r.getSeverityId()).getDisplayName() + ")\n"
                            + UmZone.fromId(r.getZoneId()).getDisplayName() + "\n" + r.getNote());
                }
                binding.reportList.setAdapter(new ArrayAdapter<>(requireContext(),
                        android.R.layout.simple_list_item_1, rows));
                binding.reportList.setOnItemClickListener((parent, v, position, id) ->
                        openForm(reports.get(position).getId(), R.string.report_edit_title));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                Toast.makeText(requireContext(), R.string.report_load_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openForm(@Nullable String reportId, int titleRes) {
        ((FeatureNavigator) requireActivity()).pushSubFragment(
                ReportFormFragment.newInstance(reportId), "report_form", getString(titleRes));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
