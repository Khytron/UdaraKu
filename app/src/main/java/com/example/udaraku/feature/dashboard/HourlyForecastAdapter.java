package com.example.udaraku.feature.dashboard;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.udaraku.R;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.HourlyForecastPoint;
import com.example.udaraku.databinding.ItemDashboardHourlyBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying hourly Open-Meteo air quality forecast entries.
 */
public class HourlyForecastAdapter extends RecyclerView.Adapter<HourlyForecastAdapter.ViewHolder> {

    private final List<HourlyForecastPoint> items = new ArrayList<>();

    public void submitList(@NonNull List<HourlyForecastPoint> points) {
        items.clear();
        items.addAll(points);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDashboardHourlyBinding binding = ItemDashboardHourlyBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), items);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardHourlyBinding binding;

        ViewHolder(@NonNull ItemDashboardHourlyBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HourlyForecastPoint point,
                  @NonNull List<HourlyForecastPoint> windowPoints) {
            Context ctx = binding.getRoot().getContext();
            AqiCategory category = AqiCategory.fromAqi(point.getAqi());

            binding.dashboardHourlyTime.setText(
                    OpenMeteoParser.formatTwelveHourLabel(point.getTimeIso()));
            String dayLabel = OpenMeteoParser.formatRelativeDayLabel(
                    point.getTimeIso(), windowPoints);
            if (dayLabel.isEmpty()) {
                binding.dashboardHourlyDay.setVisibility(View.GONE);
            } else {
                binding.dashboardHourlyDay.setVisibility(View.VISIBLE);
                binding.dashboardHourlyDay.setText(dayLabel);
            }
            binding.dashboardHourlyCategory.setText(category.getLabel());
            binding.dashboardHourlyMetrics.setText(ctx.getString(
                    R.string.dashboard_hourly_metrics,
                    point.getPm25(),
                    point.getPm10(),
                    point.getOzone()
            ));

            binding.dashboardHourlyAqiPill.setText(
                    ctx.getString(R.string.dashboard_hourly_aqi, point.getAqi()));
            int textColor = ContextCompat.getColor(ctx, category.getTextColorRes());
            int bgColor = ContextCompat.getColor(ctx, category.getBackgroundColorRes());
            binding.dashboardHourlyAqiPill.setTextColor(textColor);

            GradientDrawable pill = new GradientDrawable();
            pill.setColor(bgColor);
            pill.setCornerRadius(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 12f, ctx.getResources().getDisplayMetrics()));
            binding.dashboardHourlyAqiPill.setBackground(pill);
        }
    }
}
