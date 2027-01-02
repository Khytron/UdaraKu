package com.example.udaraku.feature.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class HazardFeedFilterEngineTest {

    private List<HazardReport> testReports;

    @Before
    public void setUp() {
        long now = System.currentTimeMillis();
        testReports = new ArrayList<>();

        testReports.add(new HazardReport(
                "report-1", "author-1", UmZone.FSKTM.getId(), HazardCategory.TRAFFIC_EXHAUST.getId(),
                HazardSeverity.MODERATE.getId(), "Heavy bus smoke near FSKTM bus stop", null,
                2, 0, false, now - 1000L, now - 1000L
        ));

        testReports.add(new HazardReport(
                "report-2", "author-2", UmZone.TASIK_VARSITI.getId(), HazardCategory.HAZE_SMOKE.getId(),
                HazardSeverity.HIGH.getId(), "Thick open burning smoke visible", null,
                5, 1, false, now - 5000L, now - 5000L
        ));

        testReports.add(new HazardReport(
                "report-3", "author-3", UmZone.FSKTM.getId(), HazardCategory.CONSTRUCTION_DUST.getId(),
                HazardSeverity.LOW.getId(), "Dust cloud near construction area", null,
                0, 3, true, now - 2000L, now - 2000L
        ));
    }

    @Test
    public void filterReports_excludesClearedReports() {
        List<HazardReport> result = HazardFeedFilterEngine.filterReports(testReports, null, null, null);
        assertEquals(2, result.size());
        assertFalse(result.stream().anyMatch(HazardReport::isCleared));
    }

    @Test
    public void filterReports_filtersByZone() {
        List<HazardReport> result = HazardFeedFilterEngine.filterReports(
                testReports, null, UmZone.FSKTM.getId(), null);
        assertEquals(1, result.size());
        assertEquals("report-1", result.get(0).getId());
    }

    @Test
    public void filterReports_filtersByCategory() {
        List<HazardReport> result = HazardFeedFilterEngine.filterReports(
                testReports, null, null, HazardCategory.HAZE_SMOKE.getId());
        assertEquals(1, result.size());
        assertEquals("report-2", result.get(0).getId());
    }

    @Test
    public void filterReports_filtersBySearchQuery() {
        List<HazardReport> result = HazardFeedFilterEngine.filterReports(
                testReports, "smoke", null, null);
        assertEquals(2, result.size());

        List<HazardReport> resultZoneMatch = HazardFeedFilterEngine.filterReports(
                testReports, "Tasik", null, null);
        assertEquals(1, resultZoneMatch.size());
        assertEquals("report-2", resultZoneMatch.get(0).getId());
    }

    @Test
    public void filterReports_sortsNewestFirst() {
        List<HazardReport> result = HazardFeedFilterEngine.filterReports(testReports, null, null, null);
        assertEquals("report-1", result.get(0).getId());
        assertEquals("report-2", result.get(1).getId());
    }
}
