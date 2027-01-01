package com.example.udaraku.feature.feed;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class FeedVotePreferencesTest {

    private FeedVotePreferences preferences;

    @Before
    public void setUp() {
        preferences = new FeedVotePreferences(null);
    }

    @Test
    public void confirmReport_recordsVote_preventsDuplicateConfirm() {
        String reportId = "report-123";
        assertFalse(preferences.hasUserConfirmed(reportId));

        preferences.recordUserConfirm(reportId);
        assertTrue(preferences.hasUserConfirmed(reportId));
    }

    @Test
    public void clearReport_recordsVote_preventsDuplicateClear() {
        String reportId = "report-456";
        assertFalse(preferences.hasUserCleared(reportId));

        preferences.recordUserClear(reportId);
        assertTrue(preferences.hasUserCleared(reportId));
    }
}
