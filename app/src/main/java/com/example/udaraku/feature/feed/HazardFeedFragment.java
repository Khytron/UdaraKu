package com.example.udaraku.feature.feed;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.udaraku.R;
import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.ui.FeatureNavigator;
import com.example.udaraku.databinding.FragmentHazardFeedBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Real-time campus hazard feed with search, zone/category/status filters, sorting,
 * community verification toggles, and Report Detail navigation ({@code feature/feed}).
 */
public class HazardFeedFragment extends Fragment {

    private FragmentHazardFeedBinding binding;
    private HazardFeedRepository repository;
    private HazardFeedAdapter adapter;

    private String searchQuery = "";
    private UmZone selectedZoneFilter = null;
    private HazardCategory selectedCategoryFilter = null;
    private FeedFilterEngine.StatusFilter statusFilter = FeedFilterEngine.StatusFilter.ACTIVE_ONLY;
    private FeedFilterEngine.SortOrder sortOrder = FeedFilterEngine.SortOrder.MOST_RECENT;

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

        repository = new HazardFeedRepository(requireContext());
        ServiceLocator.setHazardReportProvider(repository);

        adapter = new HazardFeedAdapter(repository, new HazardFeedAdapter.OnFeedActionListener() {
            @Override
            public void onOpenDetail(@NonNull HazardReport report) {
                if (getActivity() instanceof FeatureNavigator) {
                    ((FeatureNavigator) getActivity()).pushSubFragment(
                            HazardDetailFragment.newInstance(report.getId()),
                            "hazard_detail",
                            getString(R.string.feed_detail_title));
                }
            }

            @Override
            public void onToggleConfirm(@NonNull HazardReport report) {
                boolean wasConfirmed = repository.hasUserConfirmed(report.getId());
                repository.toggleConfirm(report.getId());
                renderFeed();
                Snackbar.make(binding.getRoot(),
                        wasConfirmed ? R.string.feed_msg_unconfirmed : R.string.feed_msg_confirmed,
                        Snackbar.LENGTH_SHORT).show();
            }

            @Override
            public void onToggleCleared(@NonNull HazardReport report) {
                boolean wasCleared = repository.hasUserMarkedCleared(report.getId());
                HazardReport updated = repository.toggleMarkCleared(report.getId());
                renderFeed();
                if (updated != null) {
                    String msg;
                    if (wasCleared) {
                        msg = getString(R.string.feed_msg_uncleared);
                    } else if (updated.isCleared()) {
                        msg = getString(R.string.feed_msg_auto_cleared);
                    } else {
                        msg = getString(R.string.feed_msg_marked_cleared,
                                updated.getClearedCount(), AppConstants.AUTO_CLEAR_THRESHOLD);
                    }
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
                }
            }
        });

        binding.feedRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.feedRecycler.setAdapter(adapter);

        setupFilters();
        renderFeed();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && repository != null) {
            setupZoneDropdown();
            renderFeed();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupFilters() {
        binding.feedSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                renderFeed();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        setupZoneDropdown();

        binding.feedStatusChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.feed_chip_all)) {
                statusFilter = FeedFilterEngine.StatusFilter.ALL;
            } else if (checkedIds.contains(R.id.feed_chip_cleared)) {
                statusFilter = FeedFilterEngine.StatusFilter.CLEARED_ONLY;
            } else {
                statusFilter = FeedFilterEngine.StatusFilter.ACTIVE_ONLY;
            }
            renderFeed();
        });

        binding.feedCategoryChips.removeAllViews();
        Chip allChip = new Chip(requireContext());
        allChip.setId(View.generateViewId());
        allChip.setText(R.string.feed_cat_all);
        allChip.setCheckable(true);
        allChip.setChecked(selectedCategoryFilter == null);
        allChip.setOnClickListener(v -> {
            selectedCategoryFilter = null;
            renderFeed();
        });
        binding.feedCategoryChips.addView(allChip);

        for (HazardCategory category : HazardCategory.values()) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(category.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(selectedCategoryFilter == category);
            chip.setOnClickListener(v -> {
                selectedCategoryFilter = category;
                renderFeed();
            });
            binding.feedCategoryChips.addView(chip);
        }

        binding.feedBtnSort.setOnClickListener(v -> {
            sortOrder = sortOrder == FeedFilterEngine.SortOrder.MOST_RECENT
                    ? FeedFilterEngine.SortOrder.MOST_CONFIRMED
                    : FeedFilterEngine.SortOrder.MOST_RECENT;
            binding.feedBtnSort.setText(sortOrder == FeedFilterEngine.SortOrder.MOST_RECENT
                    ? R.string.feed_sort_recent
                    : R.string.feed_sort_confirmed);
            renderFeed();
        });

        binding.feedBtnRefresh.setOnClickListener(v -> renderFeed());
    }

    private void setupZoneDropdown() {
        UmZone[] zones = UmZone.values();
        List<String> labels = new ArrayList<>(zones.length + 1);
        labels.add(getString(R.string.feed_filter_zone_all));
        for (UmZone z : zones) {
            labels.add(z.getDisplayName());
        }
        binding.feedZoneFilter.setAdapter(new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, labels));
        String currentLabel = selectedZoneFilter == null
                ? getString(R.string.feed_filter_zone_all)
                : selectedZoneFilter.getDisplayName();
        binding.feedZoneFilter.setText(currentLabel, false);
        binding.feedZoneFilter.setOnItemClickListener((parent, view, position, id) -> {
            selectedZoneFilter = position == 0 ? null : zones[position - 1];
            renderFeed();
        });
    }

    private void renderFeed() {
        List<HazardReport> all = repository.getAllReports();
        int activeTotal = 0;
        for (HazardReport r : all) {
            if (!r.isCleared()) activeTotal++;
        }

        List<HazardReport> filtered = FeedFilterEngine.filterAndSort(
                all, searchQuery, selectedZoneFilter, selectedCategoryFilter, statusFilter, sortOrder);

        binding.feedSummaryText.setText(
                getString(R.string.feed_summary_count, filtered.size(), activeTotal));

        boolean empty = filtered.isEmpty();
        binding.feedEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.feedRecycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        adapter.submitList(filtered);
    }
}
