package com.example.udaraku.feature.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure Java aggregator producing a 7-day UM campus hazard summary per zone.
 * Used to highlight recurring hotspot areas on campus.
 */
public final class ZoneTrendAggregator {

    public static final long SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L;
    private static final long FUTURE_TOLERANCE_MILLIS = 60_000L;

    private ZoneTrendAggregator() {
    }

    public static final class ZoneTrendSummary {
        private final UmZone zone;
        private final int totalReports;
        private final int activeReports;
        private final int clearedReports;
        private final HazardCategory dominantCategory;
        private final HazardSeverity highestSeverity;
        private final long latestReportMillis;

        public ZoneTrendSummary(@NonNull UmZone zone,
                                int totalReports,
                                int activeReports,
                                int clearedReports,
                                @NonNull HazardCategory dominantCategory,
                                @NonNull HazardSeverity highestSeverity,
                                long latestReportMillis) {
            this.zone = zone;
            this.totalReports = totalReports;
            this.activeReports = activeReports;
            this.clearedReports = clearedReports;
            this.dominantCategory = dominantCategory;
            this.highestSeverity = highestSeverity;
            this.latestReportMillis = latestReportMillis;
        }

        @NonNull
        public UmZone getZone() {
            return zone;
        }

        public int getTotalReports() {
            return totalReports;
        }

        public int getActiveReports() {
            return activeReports;
        }

        public int getClearedReports() {
            return clearedReports;
        }

        @NonNull
        public HazardCategory getDominantCategory() {
            return dominantCategory;
        }

        @NonNull
        public HazardSeverity getHighestSeverity() {
            return highestSeverity;
        }

        public long getLatestReportMillis() {
            return latestReportMillis;
        }
    }

    private static final class MutableAccumulator {
        int total;
        int active;
        int cleared;
        final EnumMap<HazardCategory, Integer> categoryCounts = new EnumMap<>(HazardCategory.class);
        HazardSeverity highestSeverity = HazardSeverity.LOW;
        long latestMillis;
    }

    @NonNull
    public static List<ZoneTrendSummary> aggregateLast7Days(@Nullable List<HazardReport> reports,
                                                              long nowMillis,
                                                              @Nullable Set<String> allowedZoneIds) {
        if (reports == null || reports.isEmpty()) {
            return Collections.emptyList();
        }

        long cutoffMillis = nowMillis - SEVEN_DAYS_MILLIS;
        long maxAllowedMillis = nowMillis + FUTURE_TOLERANCE_MILLIS;

        Set<String> normalizedAllowed = null;
        if (allowedZoneIds != null && !allowedZoneIds.isEmpty()) {
            normalizedAllowed = new HashSet<>();
            for (String zoneId : allowedZoneIds) {
                if (zoneId != null && !zoneId.trim().isEmpty()) {
                    normalizedAllowed.add(zoneId.trim().toUpperCase(Locale.US));
                }
            }
            if (normalizedAllowed.isEmpty()) {
                normalizedAllowed = null;
            }
        }

        EnumMap<UmZone, MutableAccumulator> grouped = new EnumMap<>(UmZone.class);

        for (HazardReport report : reports) {
            if (report == null) {
                continue;
            }
            long createdAt = report.getCreatedAtMillis();
            if (createdAt < cutoffMillis || createdAt > maxAllowedMillis) {
                continue;
            }

            UmZone zone = UmZone.fromId(report.getZoneId());
            if (normalizedAllowed != null
                    && !normalizedAllowed.contains(zone.getId().toUpperCase(Locale.US))) {
                continue;
            }

            MutableAccumulator acc = grouped.get(zone);
            if (acc == null) {
                acc = new MutableAccumulator();
                grouped.put(zone, acc);
            }

            acc.total++;
            if (report.isCleared()) {
                acc.cleared++;
            } else {
                acc.active++;
            }

            HazardCategory category = HazardCategory.fromId(report.getCategoryId());
            Integer prevCount = acc.categoryCounts.get(category);
            acc.categoryCounts.put(category, prevCount == null ? 1 : prevCount + 1);

            HazardSeverity severity = HazardSeverity.fromId(report.getSeverityId());
            if (severityRank(severity) > severityRank(acc.highestSeverity)) {
                acc.highestSeverity = severity;
            }

            if (createdAt > acc.latestMillis) {
                acc.latestMillis = createdAt;
            }
        }

        List<ZoneTrendSummary> summaries = new ArrayList<>();
        for (Map.Entry<UmZone, MutableAccumulator> entry : grouped.entrySet()) {
            MutableAccumulator acc = entry.getValue();
            HazardCategory dominant = pickDominantCategory(acc.categoryCounts);
            summaries.add(new ZoneTrendSummary(
                    entry.getKey(),
                    acc.total,
                    acc.active,
                    acc.cleared,
                    dominant,
                    acc.highestSeverity,
                    acc.latestMillis
            ));
        }

        Collections.sort(summaries, (a, b) -> {
            int byTotal = Integer.compare(b.totalReports, a.totalReports);
            if (byTotal != 0) return byTotal;
            int byActive = Integer.compare(b.activeReports, a.activeReports);
            if (byActive != 0) return byActive;
            return Long.compare(b.latestReportMillis, a.latestReportMillis);
        });

        return summaries;
    }

    @NonNull
    private static HazardCategory pickDominantCategory(@NonNull EnumMap<HazardCategory, Integer> counts) {
        HazardCategory best = HazardCategory.HAZE_SMOKE;
        int bestCount = -1;
        for (HazardCategory category : HazardCategory.values()) {
            Integer count = counts.get(category);
            if (count != null && count > bestCount) {
                bestCount = count;
                best = category;
            }
        }
        return best;
    }

    private static int severityRank(@NonNull HazardSeverity severity) {
        switch (severity) {
            case HIGH:
                return 3;
            case MODERATE:
                return 2;
            case LOW:
            default:
                return 1;
        }
    }
}
