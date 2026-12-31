package com.example.udaraku.feature.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UmZone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Pure Java filtering, sorting, and community verification logic for {@code feature/feed}.
 */
public final class FeedFilterEngine {

    public enum StatusFilter {
        ACTIVE_ONLY,
        ALL,
        CLEARED_ONLY
    }

    public enum SortOrder {
        MOST_RECENT,
        MOST_CONFIRMED
    }

    private FeedFilterEngine() {
    }

    @NonNull
    public static List<HazardReport> filterAndSort(@Nullable List<HazardReport> reports,
                                                   @Nullable String query,
                                                   @Nullable UmZone zoneFilter,
                                                   @Nullable HazardCategory categoryFilter,
                                                   @NonNull StatusFilter statusFilter,
                                                   @NonNull SortOrder sortOrder) {
        if (reports == null || reports.isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.US);
        List<HazardReport> filtered = new ArrayList<>();

        for (HazardReport report : reports) {
            if (report == null) continue;

            if (statusFilter == StatusFilter.ACTIVE_ONLY && report.isCleared()) continue;
            if (statusFilter == StatusFilter.CLEARED_ONLY && !report.isCleared()) continue;

            UmZone zone = UmZone.fromId(report.getZoneId());
            if (zoneFilter != null && zone != zoneFilter) continue;

            HazardCategory category = HazardCategory.fromId(report.getCategoryId());
            if (categoryFilter != null && category != categoryFilter) continue;

            if (!normalizedQuery.isEmpty() && !matchesQuery(report, zone, category, normalizedQuery)) {
                continue;
            }
            filtered.add(report);
        }

        filtered.sort((a, b) -> {
            if (sortOrder == SortOrder.MOST_CONFIRMED) {
                int byConfirms = Integer.compare(b.getConfirmCount(), a.getConfirmCount());
                if (byConfirms != 0) return byConfirms;
            }
            return Long.compare(b.getUpdatedAtMillis(), a.getUpdatedAtMillis());
        });

        return filtered;
    }

    /**
     * Toggles a user's "Confirm / Still Happening" vote without dropping below zero.
     */
    public static void applyConfirmToggle(@NonNull HazardReport report, boolean currentlyConfirmed) {
        int next = currentlyConfirmed
                ? Math.max(0, report.getConfirmCount() - 1)
                : report.getConfirmCount() + 1;
        report.setConfirmCount(next);
    }

    /**
     * Toggles a user's "Mark Cleared" vote and automatically updates {@code cleared}
     * once votes reach {@link AppConstants#AUTO_CLEAR_THRESHOLD}.
     */
    public static void applyClearedToggle(@NonNull HazardReport report, boolean currentlyCleared) {
        int next = currentlyCleared
                ? Math.max(0, report.getClearedCount() - 1)
                : report.getClearedCount() + 1;
        report.setClearedCount(next);
        report.setCleared(next >= AppConstants.AUTO_CLEAR_THRESHOLD);
    }

    private static boolean matchesQuery(@NonNull HazardReport report,
                                        @NonNull UmZone zone,
                                        @NonNull HazardCategory category,
                                        @NonNull String normalizedQuery) {
        String note = report.getNote() == null ? "" : report.getNote().toLowerCase(Locale.US);
        String zoneId = zone.getId().toLowerCase(Locale.US);
        String zoneName = zone.getDisplayName().toLowerCase(Locale.US);
        String catName = category.getDisplayName().toLowerCase(Locale.US);
        return note.contains(normalizedQuery)
                || zoneId.contains(normalizedQuery)
                || zoneName.contains(normalizedQuery)
                || catName.contains(normalizedQuery);
    }
}
