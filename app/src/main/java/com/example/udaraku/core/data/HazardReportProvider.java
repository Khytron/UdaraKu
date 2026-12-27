package com.example.udaraku.core.data;

import androidx.annotation.NonNull;

import com.example.udaraku.core.model.HazardReport;

import java.util.List;

/**
 * Cross-module contract for reading campus hazard reports across Feed, Alerts (7-day trends),
 * and AI Chat (one-tap zone summary).
 */
public interface HazardReportProvider {
    void fetchRecentReports(@NonNull DataCallback<List<HazardReport>> callback);

    void fetchReportsByZone(@NonNull String zoneId, @NonNull DataCallback<List<HazardReport>> callback);
}
