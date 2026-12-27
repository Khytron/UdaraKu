package com.example.udaraku.feature.alerts;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.udaraku.R;
import com.example.udaraku.databinding.ItemAlertsZoneTrendBinding;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter showing 7-day hazard report counts per UM campus zone.
 */
public class ZoneTrendAdapter extends RecyclerView.Adapter<ZoneTrendAdapter.ViewHolder> {

    private final List<ZoneTrendAggregator.ZoneTrendSummary> items = new ArrayList<>();
    private int maxReportCount = 1;

    public void submitList(@NonNull List<ZoneTrendAggregator.ZoneTrendSummary> newItems) {
        items.clear();
        items.addAll(newItems);
        maxReportCount = 1;
        for (ZoneTrendAggregator.ZoneTrendSummary item : items) {
            if (item.getTotalReports() > maxReportCount) {
                maxReportCount = item.getTotalReports();
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAlertsZoneTrendBinding binding = ItemAlertsZoneTrendBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), maxReportCount);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAlertsZoneTrendBinding binding;

        ViewHolder(@NonNull ItemAlertsZoneTrendBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull ZoneTrendAggregator.ZoneTrendSummary summary, int maxCount) {
            Context ctx = binding.getRoot().getContext();
            binding.alertsTrendZoneName.setText(summary.getZone().getDisplayName());
            binding.alertsTrendCountBadge.setText(
                    ctx.getString(R.string.alerts_trends_report_count, summary.getTotalReports()));

            int badgeBg = MaterialColors.getColor(
                    binding.alertsTrendCountBadge, com.google.android.material.R.attr.colorPrimaryContainer);
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(badgeBg);
            float radiusPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 12f, ctx.getResources().getDisplayMetrics());
            pill.setCornerRadius(radiusPx);
            binding.alertsTrendCountBadge.setBackground(pill);

            int progress = Math.max(8, Math.round((summary.getTotalReports() * 100f) / maxCount));
            binding.alertsTrendProgress.setProgress(progress);

            int severityColor = ContextCompat.getColor(ctx, summary.getHighestSeverity().getColorRes());
            binding.alertsTrendProgress.setIndicatorColor(severityColor);

            binding.alertsTrendActiveCleared.setText(ctx.getString(
                    R.string.alerts_trends_active_cleared,
                    summary.getActiveReports(),
                    summary.getClearedReports()));
            binding.alertsTrendSeverityPill.setText(summary.getHighestSeverity().getDisplayName());
            binding.alertsTrendSeverityPill.setTextColor(severityColor);

            binding.alertsTrendDominant.setText(ctx.getString(
                    R.string.alerts_trends_dominant_format,
                    summary.getDominantCategory().getDisplayName(),
                    summary.getHighestSeverity().getDisplayName()));
        }
    }
}
