package com.example.udaraku.feature.feed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.format.DateUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.udaraku.R;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.ItemFeedReportBinding;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying crowdsourced UM hazard reports with live Confirm and Cleared toggles.
 */
public class HazardFeedAdapter extends RecyclerView.Adapter<HazardFeedAdapter.ViewHolder> {

    public interface OnFeedActionListener {
        void onOpenDetail(@NonNull HazardReport report);

        void onToggleConfirm(@NonNull HazardReport report);

        void onToggleCleared(@NonNull HazardReport report);
    }

    private final List<HazardReport> items = new ArrayList<>();
    private final HazardFeedRepository repository;
    private final OnFeedActionListener listener;

    public HazardFeedAdapter(@NonNull HazardFeedRepository repository,
                             @NonNull OnFeedActionListener listener) {
        this.repository = repository;
        this.listener = listener;
    }

    public void submitList(@NonNull List<HazardReport> reports) {
        items.clear();
        items.addAll(reports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFeedReportBinding binding = ItemFeedReportBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), repository, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemFeedReportBinding binding;

        ViewHolder(@NonNull ItemFeedReportBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HazardReport report,
                  @NonNull HazardFeedRepository repository,
                  @NonNull OnFeedActionListener listener) {
            Context ctx = binding.getRoot().getContext();
            UmZone zone = UmZone.fromId(report.getZoneId());
            HazardCategory category = HazardCategory.fromId(report.getCategoryId());
            HazardSeverity severity = HazardSeverity.fromId(report.getSeverityId());

            binding.feedItemZone.setText(zone.getDisplayName());
            binding.feedItemCategory.setText(category.getDisplayName());
            binding.feedItemSeverity.setText(severity.getDisplayName());
            binding.feedItemSeverity.setTextColor(ContextCompat.getColor(ctx, severity.getColorRes()));
            binding.feedItemNote.setText(report.getNote());

            CharSequence relative = DateUtils.getRelativeTimeSpanString(
                    report.getUpdatedAtMillis(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
            );
            binding.feedItemTime.setText(relative);

            GradientDrawable pill = new GradientDrawable();
            pill.setCornerRadius(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 10f, ctx.getResources().getDisplayMetrics()));
            if (report.isCleared()) {
                pill.setColor(MaterialColors.getColor(
                        binding.feedItemStatus,
                        com.google.android.material.R.attr.colorSurfaceVariant));
                binding.feedItemStatus.setText(R.string.feed_badge_cleared);
                binding.feedItemStatus.setTextColor(
                        ContextCompat.getColor(ctx, R.color.udara_on_surface_muted));
            } else {
                pill.setColor(ContextCompat.getColor(ctx, R.color.aqi_usg_bg));
                binding.feedItemStatus.setText(R.string.feed_badge_active);
                binding.feedItemStatus.setTextColor(ContextCompat.getColor(ctx, R.color.aqi_usg));
            }
            binding.feedItemStatus.setBackground(pill);

            Bitmap photo = HazardFeedRepository.decodeThumbnail(report.getPhotoBase64());
            if (photo != null) {
                binding.feedItemPhoto.setVisibility(View.VISIBLE);
                binding.feedItemPhoto.setImageBitmap(photo);
            } else {
                binding.feedItemPhoto.setVisibility(View.GONE);
                binding.feedItemPhoto.setImageDrawable(null);
            }

            boolean confirmed = repository.hasUserConfirmed(report.getId());
            boolean clearedVoted = repository.hasUserMarkedCleared(report.getId());

            binding.feedItemBtnConfirm.setText(ctx.getString(
                    confirmed ? R.string.feed_btn_confirmed : R.string.feed_btn_confirm,
                    report.getConfirmCount()));
            int confirmTint = confirmed
                    ? MaterialColors.getColor(binding.feedItemBtnConfirm, com.google.android.material.R.attr.colorPrimaryContainer)
                    : 0;
            binding.feedItemBtnConfirm.setBackgroundColor(confirmTint);

            binding.feedItemBtnCleared.setText(
                    ctx.getString(R.string.feed_btn_mark_cleared, report.getClearedCount()));
            int clearedTint = clearedVoted
                    ? ContextCompat.getColor(ctx, R.color.aqi_good_bg)
                    : 0;
            binding.feedItemBtnCleared.setBackgroundColor(clearedTint);

            binding.getRoot().setOnClickListener(v -> listener.onOpenDetail(report));
            binding.feedItemBtnConfirm.setOnClickListener(v -> listener.onToggleConfirm(report));
            binding.feedItemBtnCleared.setOnClickListener(v -> listener.onToggleCleared(report));
        }
    }
}
