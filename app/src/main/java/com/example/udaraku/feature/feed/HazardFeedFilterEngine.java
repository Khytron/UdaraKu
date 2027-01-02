package com.example.udaraku.feature.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UmZone;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure Java engine for filtering, searching, and evaluating hazard report status.
 */
public final class HazardFeedFilterEngine {

    public static final String ALL_OPTION_ID = "ALL";

    private HazardFeedFilterEngine() {
        // Utility class
    }

    /**
     * Filters a list of hazard reports based on search text, selected zone, selected category,
     * and clears state. Sorts resulting list by creation time descending.
     */
    @NonNull
    public static List<HazardReport> filterReports(@Nullable List<HazardReport> reports,
                                                   @Nullable String query,
                                                   @Nullable String selectedZoneId,
                                                   @Nullable String selectedCategoryId) {
        List<HazardReport> result = new ArrayList<>();
        if (reports == null || reports.isEmpty()) {
            return result;
        }

        String cleanedQuery = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        boolean filterZone = selectedZoneId != null && !selectedZoneId.isEmpty()
                && !ALL_OPTION_ID.equalsIgnoreCase(selectedZoneId);
        boolean filterCategory = selectedCategoryId != null && !selectedCategoryId.isEmpty()
                && !ALL_OPTION_ID.equalsIgnoreCase(selectedCategoryId);

        for (HazardReport r : reports) {
            if (r == null || r.isCleared()) {
                continue;
            }

            if (filterZone && !selectedZoneId.equalsIgnoreCase(r.getZoneId())) {
                continue;
            }

            if (filterCategory && !selectedCategoryId.equalsIgnoreCase(r.getCategoryId())) {
                continue;
            }

            if (!cleanedQuery.isEmpty()) {
                boolean matchesNote = r.getNote() != null
                        && r.getNote().toLowerCase(Locale.ROOT).contains(cleanedQuery);
                
                UmZone zone = UmZone.fromId(r.getZoneId());
                boolean matchesZone = zone.getDisplayName().toLowerCase(Locale.ROOT).contains(cleanedQuery);

                HazardCategory category = HazardCategory.fromId(r.getCategoryId());
                boolean matchesCategory = category.getDisplayName().toLowerCase(Locale.ROOT).contains(cleanedQuery);

                if (!matchesNote && !matchesZone && !matchesCategory) {
                    continue;
                }
            }

            result.add(r);
        }

        result.sort((a, b) -> Long.compare(b.getCreatedAtMillis(), a.getCreatedAtMillis()));
        return result;
    }

    /**
     * Checks if a report's cleared count has reached or exceeded the auto-clear threshold.
     */
    public static boolean shouldAutoClear(int newClearedCount) {
        return newClearedCount >= AppConstants.AUTO_CLEAR_THRESHOLD;
    }
}
