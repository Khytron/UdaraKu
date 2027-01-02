package com.example.udaraku.feature.feed;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.constants.AppConstants;

import org.junit.Test;

public class HazardReportVerificationEvaluatorTest {

    @Test
    public void shouldAutoClear_belowThreshold_returnsFalse() {
        assertFalse(HazardFeedFilterEngine.shouldAutoClear(0));
        assertFalse(HazardFeedFilterEngine.shouldAutoClear(1));
        assertFalse(HazardFeedFilterEngine.shouldAutoClear(2));
    }

    @Test
    public void shouldAutoClear_atOrAboveThreshold_returnsTrue() {
        assertTrue(HazardFeedFilterEngine.shouldAutoClear(AppConstants.AUTO_CLEAR_THRESHOLD));
        assertTrue(HazardFeedFilterEngine.shouldAutoClear(AppConstants.AUTO_CLEAR_THRESHOLD + 1));
        assertTrue(HazardFeedFilterEngine.shouldAutoClear(5));
    }
}
