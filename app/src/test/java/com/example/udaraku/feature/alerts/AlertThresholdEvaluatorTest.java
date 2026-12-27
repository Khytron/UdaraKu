package com.example.udaraku.feature.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.AlertLogItem;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;

import org.junit.Test;

public class AlertThresholdEvaluatorTest {

    @Test
    public void shouldTriggerAlert_respectsEnabledFlagAndBoundary() {
        assertFalse(AlertThresholdEvaluator.shouldTriggerAlert(false, 150, 50));
        assertFalse(AlertThresholdEvaluator.shouldTriggerAlert(true, 100, 101));
        assertTrue(AlertThresholdEvaluator.shouldTriggerAlert(true, 101, 101));
        assertTrue(AlertThresholdEvaluator.shouldTriggerAlert(true, 130, 101));
    }

    @Test
    public void resolveRecommendedThreshold_matchesSensitivityDefaults() {
        assertEquals(51, AlertThresholdEvaluator.resolveRecommendedThreshold(SensitivityLevel.ASTHMA));
        assertEquals(75, AlertThresholdEvaluator.resolveRecommendedThreshold(SensitivityLevel.SINUS));
        assertEquals(75, AlertThresholdEvaluator.resolveRecommendedThreshold(SensitivityLevel.DUST_SENSITIVE));
        assertEquals(101, AlertThresholdEvaluator.resolveRecommendedThreshold(SensitivityLevel.NORMAL));
    }

    @Test
    public void clampThreshold_restrictsToSupportedRange() {
        assertEquals(25, AlertThresholdEvaluator.clampThreshold(10));
        assertEquals(250, AlertThresholdEvaluator.clampThreshold(400));
        assertEquals(85, AlertThresholdEvaluator.clampThreshold(85));
    }

    @Test
    public void buildNotificationTitleAndLogItem_markSimulatedEntries() {
        String simTitle = AlertThresholdEvaluator.buildNotificationTitle(
                135, AqiCategory.UNHEALTHY_FOR_SENSITIVE, true);
        assertTrue(simTitle.startsWith("[Simulated]"));
        assertTrue(simTitle.contains("135"));

        String liveTitle = AlertThresholdEvaluator.buildNotificationTitle(
                135, AqiCategory.UNHEALTHY_FOR_SENSITIVE, false);
        assertFalse(liveTitle.contains("[Simulated]"));

        long now = 1_700_000_000_000L;
        AlertLogItem item = AlertThresholdEvaluator.createAlertLogItem(
                UmZone.FSKTM, 135, 51, SensitivityLevel.ASTHMA, true, now);
        assertEquals("alert-" + now, item.getId());
        assertEquals(UmZone.FSKTM.getId(), item.getZoneId());
        assertEquals(135, item.getTriggeredAqi());
        assertEquals(51, item.getThresholdUsed());
        assertFalse(item.isAcknowledged());
        assertTrue(item.getMessage().startsWith("[Simulated]"));
        assertTrue(item.getMessage().contains(UmZone.FSKTM.getIndoorAlternative()));
    }

    @Test
    public void shouldSuppressDuplicate_handlesCooldownAndSpikeOverride() {
        long now = 1_700_000_000_000L;
        long tenMinsAgo = now - (10L * 60L * 1000L);
        long thirtyOneMinsAgo = now - (31L * 60L * 1000L);

        // First notification is never suppressed
        assertFalse(AlertThresholdEvaluator.shouldSuppressDuplicate(
                120, -1, now, 0L,
                AlertThresholdEvaluator.DEFAULT_COOLDOWN_MILLIS,
                AlertThresholdEvaluator.DEFAULT_SPIKE_DELTA));

        // Duplicate within 30-min cooldown without large spike is suppressed
        assertTrue(AlertThresholdEvaluator.shouldSuppressDuplicate(
                125, 120, now, tenMinsAgo,
                AlertThresholdEvaluator.DEFAULT_COOLDOWN_MILLIS,
                AlertThresholdEvaluator.DEFAULT_SPIKE_DELTA));

        // +15 AQI spike overrides cooldown
        assertFalse(AlertThresholdEvaluator.shouldSuppressDuplicate(
                135, 120, now, tenMinsAgo,
                AlertThresholdEvaluator.DEFAULT_COOLDOWN_MILLIS,
                AlertThresholdEvaluator.DEFAULT_SPIKE_DELTA));

        // After cooldown expires, alert is allowed again
        assertFalse(AlertThresholdEvaluator.shouldSuppressDuplicate(
                120, 120, now, thirtyOneMinsAgo,
                AlertThresholdEvaluator.DEFAULT_COOLDOWN_MILLIS,
                AlertThresholdEvaluator.DEFAULT_SPIKE_DELTA));
    }
}
