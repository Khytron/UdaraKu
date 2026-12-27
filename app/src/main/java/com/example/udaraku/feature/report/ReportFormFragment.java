package com.example.udaraku.feature.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.FragmentReportFormBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One form for both submitting a new report and editing an existing one. */
public class ReportFormFragment extends Fragment {

    private static final String ARG_ID = "report_id";

    private FragmentReportFormBinding binding;

    static ReportFormFragment newInstance(@Nullable String reportId) {
        ReportFormFragment fragment = new ReportFormFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, reportId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReportFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        List<String> zones = new ArrayList<>();
        for (UmZone z : UmZone.values()) zones.add(z.getDisplayName());
        List<String> categories = new ArrayList<>();
        for (HazardCategory c : HazardCategory.values()) categories.add(c.getDisplayName());
        List<String> severities = new ArrayList<>();
        for (HazardSeverity s : HazardSeverity.values()) severities.add(s.getDisplayName());
        fill(binding.reportZone, zones);
        fill(binding.reportCategory, categories);
        fill(binding.reportSeverity, severities);

        ReportStore store = new ReportStore(requireContext());
        String id = requireArguments().getString(ARG_ID);
        HazardReport existing = id == null ? null : store.find(id);

        if (existing != null) {
            binding.reportBtnSave.setText(R.string.report_save);
            // Only prefill on first open, so unsaved changes aren't overwritten.
            if (savedInstanceState == null) {
                binding.reportZone.setSelection(UmZone.fromId(existing.getZoneId()).ordinal());
                binding.reportCategory.setSelection(
                        HazardCategory.fromId(existing.getCategoryId()).ordinal());
                binding.reportSeverity.setSelection(
                        HazardSeverity.fromId(existing.getSeverityId()).ordinal());
                binding.reportNote.setText(existing.getNote());
            }
        }

        binding.reportBtnSave.setOnClickListener(v -> {
            String note = binding.reportNote.getText().toString().trim();
            if (note.isEmpty()) {
                binding.reportNote.setError(getString(R.string.report_note_required));
                return;
            }
            String uid = ServiceLocator.getAuthProfileProvider().getCurrentUid();
            if (uid == null) {
                toast(R.string.report_sign_in);
                return;
            }

            long now = System.currentTimeMillis();
            HazardReport report = existing;
            if (report == null) {
                report = new HazardReport();
                report.setId(UUID.randomUUID().toString());
                report.setAuthorUid(uid);
                report.setCreatedAtMillis(now);
            }
            report.setZoneId(UmZone.values()[binding.reportZone.getSelectedItemPosition()].getId());
            report.setCategoryId(HazardCategory
                    .values()[binding.reportCategory.getSelectedItemPosition()].getId());
            report.setSeverityId(HazardSeverity
                    .values()[binding.reportSeverity.getSelectedItemPosition()].getId());
            report.setNote(note);
            report.setUpdatedAtMillis(now);

            if (store.save(report)) {
                getParentFragmentManager().popBackStack();
            } else {
                toast(R.string.report_save_failed);
            }
        });
    }

    private void fill(Spinner spinner, List<String> items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void toast(int message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
