package com.example.udaraku.feature.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class FeedFilterEngineTest {

    @Test
    public void filterAndSort_appliesSearchZoneCategoryStatusAndSort() {
        HazardReport r1 = make("1", UmZone.FSKTM, HazardCategory.TRAFFIC_EXHAUST, "Bus exhaust bay", 5, false, 100L);
        HazardReport r2 = make("2", UmZone.KK12, HazardCategory.CONSTRUCTION_DUST, "Road dust", 8, false, 200L);
        HazardReport r3 = make("3", UmZone.FSKTM, HazardCategory.HAZE_SMOKE, "Old smoke", 1, true, 300L);

        List<HazardReport> activeOnly = FeedFilterEngine.filterAndSort(
                Arrays.asList(r1, r2, r3), "", null, null,
                FeedFilterEngine.StatusFilter.ACTIVE_ONLY,
                FeedFilterEngine.SortOrder.MOST_RECENT);
        assertEquals(2, activeOnly.size());
        assertEquals("2", activeOnly.get(0).getId());

        List<HazardReport> searchHit = FeedFilterEngine.filterAndSort(
                Arrays.asList(r1, r2, r3), "exhaust", UmZone.FSKTM, HazardCategory.TRAFFIC_EXHAUST,
                FeedFilterEngine.StatusFilter.ALL,
                FeedFilterEngine.SortOrder.MOST_CONFIRMED);
        assertEquals(1, searchHit.size());
        assertEquals("1", searchHit.get(0).getId());
    }

    @Test
    public void applyConfirmToggle_neverGoesNegative() {
        HazardReport r = make("1", UmZone.FSKTM, HazardCategory.HAZE_SMOKE, "note", 0, false, 100L);
        FeedFilterEngine.applyConfirmToggle(r, true);
        assertEquals(0, r.getConfirmCount());
        FeedFilterEngine.applyConfirmToggle(r, false);
        assertEquals(1, r.getConfirmCount());
    }

    @Test
    public void applyClearedToggle_autoClearsAtThreshold() {
        HazardReport r = make("1", UmZone.FSKTM, HazardCategory.HAZE_SMOKE, "note", 2, false, 100L);
        for (int i = 0; i < AppConstants.AUTO_CLEAR_THRESHOLD - 1; i++) {
            FeedFilterEngine.applyClearedToggle(r, false);
            assertFalse(r.isCleared());
        }
        FeedFilterEngine.applyClearedToggle(r, false);
        assertEquals(AppConstants.AUTO_CLEAR_THRESHOLD, r.getClearedCount());
        assertTrue(r.isCleared());

        // Removing a vote drops back below threshold
        FeedFilterEngine.applyClearedToggle(r, true);
        assertFalse(r.isCleared());
    }

    private static HazardReport make(String id, UmZone zone, HazardCategory cat, String note,
                                     int confirms, boolean cleared, long updatedAt) {
        return new HazardReport(id, "uid", zone.getId(), cat.getId(),
                HazardSeverity.MODERATE.getId(), note, null, confirms,
                cleared ? AppConstants.AUTO_CLEAR_THRESHOLD : 0, cleared, updatedAt, updatedAt);
    }
}
