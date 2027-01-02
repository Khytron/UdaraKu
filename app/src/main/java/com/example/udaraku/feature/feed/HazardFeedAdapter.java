package com.example.udaraku.feature.feed;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.format.DateUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.udaraku.R;
import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.ItemHazardFeedReportBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for binding live hazard reports in the community feed.
 */
public class HazardFeedAdapter extends RecyclerView.Adapter<HazardFeedAdapter.ReportViewHolder> {

    public interface OnReportActionListener {
        void onConfirmReport(@NonNull HazardReport report);

        void onClearReport(@NonNull HazardReport report);

        void onReportClick(@NonNull HazardReport report);
    }

    private final List<HazardReport> reports = new ArrayList<>();
    private final OnReportActionListener actionListener;
    private final FeedVotePreferences votePreferences;

    public HazardFeedAdapter(@NonNull OnReportActionListener actionListener) {
        this(actionListener, null);
    }

    public HazardFeedAdapter(@NonNull OnReportActionListener actionListener,
                             @Nullable FeedVotePreferences votePreferences) {
        this.actionListener = actionListener;
        this.votePreferences = votePreferences;
    }

    public void setReports(@NonNull List<HazardReport> newReports) {
        this.reports.clear();
        this.reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHazardFeedReportBinding binding = ItemHazardFeedReportBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ReportViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        holder.bind(reports.get(position));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    class ReportViewHolder extends RecyclerView.ViewHolder {

        private final ItemHazardFeedReportBinding binding;

        ReportViewHolder(@NonNull ItemHazardFeedReportBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HazardReport report) {
            UmZone zone = UmZone.fromId(report.getZoneId());
            HazardCategory category = HazardCategory.fromId(report.getCategoryId());
            HazardSeverity severity = HazardSeverity.fromId(report.getSeverityId());

            binding.feedItemZoneChip.setText(zone.getDisplayName());
            binding.feedItemCategoryChip.setText(category.getDisplayName());
            binding.feedItemSeverityChip.setText(severity.getDisplayName());

            // Relative timestamp
            long now = System.currentTimeMillis();
            CharSequence relativeTime = DateUtils.getRelativeTimeSpanString(
                    report.getCreatedAtMillis(),
                    now,
                    DateUtils.MINUTE_IN_MILLIS
            );
            binding.feedItemTimeAgo.setText(binding.getRoot().getContext().getString(
                    R.string.feed_report_time_ago, relativeTime));

            binding.feedItemNote.setText(report.getNote());

            // Base64 image thumbnail if present
            if (report.getPhotoBase64() != null && !report.getPhotoBase64().isEmpty()) {
                try {
                    byte[] decoded = Base64.decode(report.getPhotoBase64(), Base64.DEFAULT);
                    Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                    if (bitmap != null) {
                        binding.feedItemPhoto.setImageBitmap(bitmap);
                        binding.feedItemPhoto.setVisibility(View.VISIBLE);
                    } else {
                        binding.feedItemPhoto.setVisibility(View.GONE);
                    }
                } catch (Exception e) {
                    binding.feedItemPhoto.setVisibility(View.GONE);
                }
            } else {
                binding.feedItemPhoto.setVisibility(View.GONE);
            }

            // Voting status
            boolean hasConfirmed = votePreferences != null && votePreferences.hasUserConfirmed(report.getId());
            boolean hasCleared = votePreferences != null && votePreferences.hasUserCleared(report.getId());

            // Confirm button state
            if (hasConfirmed) {
                binding.feedItemBtnConfirm.setText(binding.getRoot().getContext().getString(
                        R.string.feed_button_confirmed, report.getConfirmCount()));
                binding.feedItemBtnConfirm.setEnabled(false);
            } else {
                binding.feedItemBtnConfirm.setText(binding.getRoot().getContext().getString(
                        R.string.feed_still_happening, report.getConfirmCount()));
                binding.feedItemBtnConfirm.setEnabled(true);
            }

            // Clear button state
            if (hasCleared) {
                binding.feedItemBtnClear.setText(binding.getRoot().getContext().getString(
                        R.string.feed_button_cleared, report.getClearedCount(), AppConstants.AUTO_CLEAR_THRESHOLD));
                binding.feedItemBtnClear.setEnabled(false);
            } else {
                binding.feedItemBtnClear.setText(binding.getRoot().getContext().getString(
                        R.string.feed_mark_cleared, report.getClearedCount(), AppConstants.AUTO_CLEAR_THRESHOLD));
                binding.feedItemBtnClear.setEnabled(true);
            }

            binding.feedItemBtnConfirm.setOnClickListener(v -> actionListener.onConfirmReport(report));
            binding.feedItemBtnClear.setOnClickListener(v -> actionListener.onClearReport(report));
            binding.getRoot().setOnClickListener(v -> actionListener.onReportClick(report));
        }
    }
}
