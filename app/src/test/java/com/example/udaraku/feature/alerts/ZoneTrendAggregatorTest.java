package com.example.udaraku.feature.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ZoneTrendAggregatorTest {

    private static final long NOW = 1_700_000_000_000L;
    private static final long ONE_HOUR = 3_600_000L;
    private static final long EIGHT_DAYS = 8L * 24L * ONE_HOUR;

    @Test
    public void aggregateLast7Days_filtersOldReportsAndSortsHotspotsDescending() {
        List<HazardReport> reports = Arrays.asList(
                report("r1", UmZone.FSKTM, HazardCategory.TRAFFIC_EXHAUST, HazardSeverity.MODERATE, false, NOW - ONE_HOUR),
                report("r2", UmZone.FSKTM, HazardCategory.TRAFFIC_EXHAUST, HazardSeverity.HIGH, false, NOW - 2 * ONE_HOUR),
                report("r3", UmZone.FSKTM, HazardCategory.HAZE_SMOKE, HazardSeverity.LOW, true, NOW - 3 * ONE_HOUR),
                report("r4", UmZone.TASIK_VARSITI, HazardCategory.OPEN_BURNING, HazardSeverity.MODERATE, false, NOW - ONE_HOUR),
                // Older than 7 days -> must be ignored
                report("r5", UmZone.KK12, HazardCategory.CONSTRUCTION_DUST, HazardSeverity.HIGH, false, NOW - EIGHT_DAYS)
        );

        List<ZoneTrendAggregator.ZoneTrendSummary> result =
                ZoneTrendAggregator.aggregateLast7Days(reports, NOW, null);

        assertEquals(2, result.size());

        ZoneTrendAggregator.ZoneTrendSummary top = result.get(0);
        assertEquals(UmZone.FSKTM, top.getZone());
        assertEquals(3, top.getTotalReports());
        assertEquals(2, top.getActiveReports());
        assertEquals(1, top.getClearedReports());
        assertEquals(HazardCategory.TRAFFIC_EXHAUST, top.getDominantCategory());
        assertEquals(HazardSeverity.HIGH, top.getHighestSeverity());

        ZoneTrendAggregator.ZoneTrendSummary second = result.get(1);
        assertEquals(UmZone.TASIK_VARSITI, second.getZone());
        assertEquals(1, second.getTotalReports());
    }

    @Test
    public void aggregateLast7Days_respectsSavedZoneFilter() {
        List<HazardReport> reports = Arrays.asList(
                report("r1", UmZone.FSKTM, HazardCategory.TRAFFIC_EXHAUST, HazardSeverity.MODERATE, false, NOW - ONE_HOUR),
                report("r2", UmZone.KK12, HazardCategory.CONSTRUCTION_DUST, HazardSeverity.HIGH, false, NOW - ONE_HOUR)
        );
        Set<String> allowed = new HashSet<>(Collections.singletonList("kk12"));

        List<ZoneTrendAggregator.ZoneTrendSummary> result =
                ZoneTrendAggregator.aggregateLast7Days(reports, NOW, allowed);

        assertEquals(1, result.size());
        assertEquals(UmZone.KK12, result.get(0).getZone());
    }

    @Test
    public void aggregateLast7Days_handlesEmptyList() {
        assertTrue(ZoneTrendAggregator.aggregateLast7Days(Collections.emptyList(), NOW, null).isEmpty());
        assertTrue(ZoneTrendAggregator.aggregateLast7Days(null, NOW, null).isEmpty());
    }

    private static HazardReport report(String id,
                                       UmZone zone,
                                       HazardCategory category,
                                       HazardSeverity severity,
                                       boolean cleared,
                                       long createdAt) {
        return new HazardReport(
                id,
                "uid-1",
                zone.getId(),
                category.getId(),
                severity.getId(),
                "note",
                null,
                1,
                cleared ? 3 : 0,
                cleared,
                createdAt,
                createdAt
        );
    }
}
