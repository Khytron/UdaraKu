package com.example.udaraku.feature.feed;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.FragmentHazardFeedBinding;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Live Hazard Feed & Community Verification slice ({@code feature/feed}).
 * Supports real-time active hazard updates, zone/category filter chips, keyword search,
 * "Still Happening" confirmations, and mark cleared with community auto-clear thresholding.
 */
public class HazardFeedFragment extends Fragment implements HazardFeedAdapter.OnReportActionListener {

    private FragmentHazardFeedBinding binding;
    private FeedVotePreferences votePreferences;
    private HazardFeedRepository repository;
    private HazardFeedAdapter adapter;
    private ListenerRegistration reportsListenerRegistration;

    private final List<HazardReport> rawActiveReports = new ArrayList<>();
    private String currentSearchQuery = "";
    private String selectedZoneId = HazardFeedFilterEngine.ALL_OPTION_ID;
    private String selectedCategoryId = HazardFeedFilterEngine.ALL_OPTION_ID;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHazardFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        votePreferences = new FeedVotePreferences(requireContext());
        repository = new HazardFeedRepository(votePreferences);
        // Register repository with ServiceLocator for cross-module integration
        ServiceLocator.setHazardReportProvider(repository);

        adapter = new HazardFeedAdapter(this, votePreferences);
        binding.feedRecyclerView.setAdapter(adapter);

        setupZoneChips();
        setupCategoryChips();
        setupSearchInput();
        subscribeToReports();
    }

    private void setupZoneChips() {
        binding.feedZoneChipGroup.removeAllViews();

        // "All Zones" chip
        Chip allChip = createFilterChip(getString(R.string.feed_chip_all_zones), HazardFeedFilterEngine.ALL_OPTION_ID);
        allChip.setChecked(true);
        binding.feedZoneChipGroup.addView(allChip);

        for (UmZone zone : UmZone.values()) {
            Chip chip = createFilterChip(zone.getDisplayName(), zone.getId());
            binding.feedZoneChipGroup.addView(chip);
        }

        binding.feedZoneChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedZoneId = HazardFeedFilterEngine.ALL_OPTION_ID;
            } else {
                View checkedView = group.findViewById(checkedIds.get(0));
                if (checkedView != null && checkedView.getTag() != null) {
                    selectedZoneId = (String) checkedView.getTag();
                } else {
                    selectedZoneId = HazardFeedFilterEngine.ALL_OPTION_ID;
                }
            }
            applyFiltersAndRender();
        });
    }

    private void setupCategoryChips() {
        binding.feedCategoryChipGroup.removeAllViews();

        // "All Categories" chip
        Chip allChip = createFilterChip(getString(R.string.feed_chip_all_categories), HazardFeedFilterEngine.ALL_OPTION_ID);
        allChip.setChecked(true);
        binding.feedCategoryChipGroup.addView(allChip);

        for (HazardCategory category : HazardCategory.values()) {
            Chip chip = createFilterChip(category.getDisplayName(), category.getId());
            binding.feedCategoryChipGroup.addView(chip);
        }

        binding.feedCategoryChipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedCategoryId = HazardFeedFilterEngine.ALL_OPTION_ID;
            } else {
                View checkedView = group.findViewById(checkedIds.get(0));
                if (checkedView != null && checkedView.getTag() != null) {
                    selectedCategoryId = (String) checkedView.getTag();
                } else {
                    selectedCategoryId = HazardFeedFilterEngine.ALL_OPTION_ID;
                }
            }
            applyFiltersAndRender();
        });
    }

    @NonNull
    private Chip createFilterChip(@NonNull String label, @NonNull String tagId) {
        Chip chip = new Chip(requireContext(), null, com.google.android.material.R.style.Widget_Material3_Chip_Filter);
        chip.setText(label);
        chip.setTag(tagId);
        chip.setCheckable(true);
        chip.setClickable(true);
        return chip;
    }

    private void setupSearchInput() {
        binding.feedSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString() : "";
                applyFiltersAndRender();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No-op
            }
        });
    }

    private void subscribeToReports() {
        reportsListenerRegistration = repository.listenToActiveReports(new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                if (!isAdded() || binding == null) {
                    return;
                }
                rawActiveReports.clear();
                rawActiveReports.addAll(reports);
                applyFiltersAndRender();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) {
                    return;
                }
                applyFiltersAndRender();
            }
        });
    }

    private void applyFiltersAndRender() {
        List<HazardReport> filtered = HazardFeedFilterEngine.filterReports(
                rawActiveReports, currentSearchQuery, selectedZoneId, selectedCategoryId);

        adapter.setReports(filtered);

        String countHeader = getString(R.string.feed_title) + " (" + filtered.size() + ")";
        binding.feedReportCountText.setText(countHeader);

        if (filtered.isEmpty()) {
            binding.feedRecyclerView.setVisibility(View.GONE);
            binding.feedEmptyView.setVisibility(View.VISIBLE);
        } else {
            binding.feedRecyclerView.setVisibility(View.VISIBLE);
            binding.feedEmptyView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onConfirmReport(@NonNull HazardReport report) {
        repository.confirmReport(report.getId(), new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Toast.makeText(requireContext(), R.string.feed_confirm_success, Toast.LENGTH_SHORT).show();
                applyFiltersAndRender();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                if ("ALREADY_CONFIRMED".equals(errorMessage)) {
                    Toast.makeText(requireContext(), R.string.feed_already_confirmed, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onClearReport(@NonNull HazardReport report) {
        boolean willAutoClear = HazardFeedFilterEngine.shouldAutoClear(report.getClearedCount() + 1);

        repository.markReportCleared(report.getId(), new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                int noticeRes = willAutoClear ? R.string.feed_auto_cleared_notice : R.string.feed_cleared_success;
                Toast.makeText(requireContext(), noticeRes, Toast.LENGTH_SHORT).show();
                applyFiltersAndRender();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                if ("ALREADY_CLEARED".equals(errorMessage)) {
                    Toast.makeText(requireContext(), R.string.feed_already_cleared, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onReportClick(@NonNull HazardReport report) {
        // Optional card click details handling
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (reportsListenerRegistration != null) {
            reportsListenerRegistration.remove();
            reportsListenerRegistration = null;
        }
        binding = null;
    }
}
