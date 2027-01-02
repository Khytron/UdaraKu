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
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.FragmentReportFormBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One form for submitting, editing, and deleting a report in Firestore. */
public class ReportFormFragment extends Fragment {

    private static final String ARG_ID = "report_id";

    private FragmentReportFormBinding binding;
    private HazardReport existingReport;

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

        ReportStore store = new ReportStore();
        String id = requireArguments().getString(ARG_ID);

        if (id != null) {
            setBusy(true);
            store.find(id, new DataCallback<>() {
                @Override
                public void onSuccess(@NonNull HazardReport report) {
                    if (!isAdded() || binding == null) return;
                    existingReport = report;
                    setBusy(false);
                    binding.reportBtnSave.setText(R.string.report_save);
                    binding.reportBtnDelete.setVisibility(View.VISIBLE);
                    // Only prefill on first open, so unsaved changes aren't overwritten.
                    if (savedInstanceState == null) {
                        binding.reportZone.setSelection(UmZone.fromId(report.getZoneId()).ordinal());
                        binding.reportCategory.setSelection(
                                HazardCategory.fromId(report.getCategoryId()).ordinal());
                        binding.reportSeverity.setSelection(
                                HazardSeverity.fromId(report.getSeverityId()).ordinal());
                        binding.reportNote.setText(report.getNote());
                    }
                }

                @Override
                public void onError(@NonNull String errorMessage) {
                    if (!isAdded() || binding == null) return;
                    setBusy(false);
                    toast(R.string.report_load_failed);
                    getParentFragmentManager().popBackStack();
                }
            });
        }

        binding.reportBtnSave.setOnClickListener(v -> saveReport(store));
        binding.reportBtnDelete.setOnClickListener(v -> confirmDelete(store));
    }

    private void saveReport(@NonNull ReportStore store) {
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
        HazardReport report = existingReport;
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

        setBusy(true);
        store.save(report, new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {
                if (!isAdded() || binding == null) return;
                setBusy(false);
                getParentFragmentManager().popBackStack();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                setBusy(false);
                toast(R.string.report_save_failed);
            }
        });
    }

    private void confirmDelete(@NonNull ReportStore store) {
        if (existingReport == null) return;
        String reportId = existingReport.getId();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.report_delete_confirm_title)
                .setMessage(R.string.report_delete_confirm_message)
                .setNegativeButton(R.string.report_cancel, null)
                .setPositiveButton(R.string.report_delete_confirm, (dialog, which) -> {
                    setBusy(true);
                    store.delete(reportId, new DataCallback<>() {
                        @Override
                        public void onSuccess(@NonNull Void unused) {
                            if (!isAdded() || binding == null) return;
                            setBusy(false);
                            getParentFragmentManager().popBackStack();
                        }

                        @Override
                        public void onError(@NonNull String errorMessage) {
                            if (!isAdded() || binding == null) return;
                            setBusy(false);
                            toast(R.string.report_delete_failed);
                        }
                    });
                })
                .show();
    }

    private void setBusy(boolean busy) {
        binding.reportBtnSave.setEnabled(!busy);
        binding.reportBtnDelete.setEnabled(!busy);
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
