package com.example.udaraku.feature.alerts;

import android.content.Context;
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
import com.example.udaraku.core.model.AlertLogItem;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.ItemAlertsLogBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying recorded AQI alerts in {@link AlertsFragment}.
 */
public class AlertLogAdapter extends RecyclerView.Adapter<AlertLogAdapter.ViewHolder> {

    public interface OnAcknowledgeClickListener {
        void onAcknowledge(@NonNull AlertLogItem item);
    }

    private final List<AlertLogItem> items = new ArrayList<>();
    private final OnAcknowledgeClickListener listener;

    public AlertLogAdapter(@NonNull OnAcknowledgeClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@NonNull List<AlertLogItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAlertsLogBinding binding = ItemAlertsLogBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAlertsLogBinding binding;

        ViewHolder(@NonNull ItemAlertsLogBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull AlertLogItem item, @NonNull OnAcknowledgeClickListener listener) {
            Context ctx = binding.getRoot().getContext();
            AqiCategory category = AqiCategory.fromAqi(item.getTriggeredAqi());
            UmZone zone = UmZone.fromId(item.getZoneId());

            binding.alertsLogAqiPill.setText(ctx.getString(R.string.alerts_live_aqi_value, item.getTriggeredAqi()));
            int textColor = ContextCompat.getColor(ctx, category.getTextColorRes());
            int bgColor = ContextCompat.getColor(ctx, category.getBackgroundColorRes());
            binding.alertsLogAqiPill.setTextColor(textColor);
            float radiusPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 12f, ctx.getResources().getDisplayMetrics());
            binding.alertsLogAqiPill.setBackground(createRoundedBackground(bgColor, radiusPx));

            binding.alertsLogZone.setText(zone.getDisplayName());
            CharSequence relative = DateUtils.getRelativeTimeSpanString(
                    item.getTimestampMillis(),
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
            );
            binding.alertsLogTime.setText(relative);
            binding.alertsLogMessage.setText(item.getMessage());
            binding.alertsLogComparison.setText(
                    ctx.getString(R.string.alerts_log_comparison, item.getTriggeredAqi(), item.getThresholdUsed()));

            if (item.isAcknowledged()) {
                binding.alertsLogBtnAck.setVisibility(View.GONE);
                binding.alertsLogReadBadge.setVisibility(View.VISIBLE);
                binding.getRoot().setAlpha(0.75f);
            } else {
                binding.alertsLogBtnAck.setVisibility(View.VISIBLE);
                binding.alertsLogReadBadge.setVisibility(View.GONE);
                binding.getRoot().setAlpha(1.0f);
                binding.alertsLogBtnAck.setOnClickListener(v -> listener.onAcknowledge(item));
            }
        }

        private static GradientDrawable createRoundedBackground(int color, float radiusPx) {
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setColor(color);
            drawable.setCornerRadius(radiusPx);
            return drawable;
        }
    }
}
