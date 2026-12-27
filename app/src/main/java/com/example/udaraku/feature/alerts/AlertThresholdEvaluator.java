package com.example.udaraku.feature.alerts;

import androidx.annotation.NonNull;

import com.example.udaraku.core.model.AlertLogItem;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;

/**
 * Pure Java evaluator for threshold-based AQI alerts and notification copy.
 * Kept free of Android framework dependencies for straightforward unit testing.
 */
public final class AlertThresholdEvaluator {

    public static final int MIN_THRESHOLD = 25;
    public static final int MAX_THRESHOLD = 250;
    public static final long DEFAULT_COOLDOWN_MILLIS = 30L * 60L * 1000L;
    public static final int DEFAULT_SPIKE_DELTA = 15;

    private AlertThresholdEvaluator() {
    }

    public static boolean shouldTriggerAlert(boolean alertsEnabled, int currentAqi, int threshold) {
        return alertsEnabled && currentAqi >= threshold;
    }

    public static boolean shouldSuppressDuplicate(int currentAqi,
                                                  int lastNotifiedAqi,
                                                  long nowMillis,
                                                  long lastNotifiedAtMillis,
                                                  long cooldownMillis,
                                                  int spikeDeltaOverride) {
        if (lastNotifiedAtMillis <= 0L || lastNotifiedAqi < 0) {
            return false;
        }
        boolean withinCooldown = (nowMillis - lastNotifiedAtMillis) < cooldownMillis;
        boolean significantSpike = (currentAqi - lastNotifiedAqi) >= spikeDeltaOverride;
        return withinCooldown && !significantSpike;
    }

    public static int resolveRecommendedThreshold(@NonNull SensitivityLevel level) {
        return clampThreshold(level.getRecommendedAqiThreshold());
    }

    public static int clampThreshold(int value) {
        if (value < MIN_THRESHOLD) {
            return MIN_THRESHOLD;
        }
        if (value > MAX_THRESHOLD) {
            return MAX_THRESHOLD;
        }
        return value;
    }

    @NonNull
    public static String buildNotificationTitle(int aqi,
                                                  @NonNull AqiCategory category,
                                                  boolean simulated) {
        if (simulated) {
            return "[Simulated] AQI " + aqi + " • " + category.getLabel();
        }
        return "UM Air Alert: AQI " + aqi + " (" + category.getLabel() + ")";
    }

    @NonNull
    public static String buildNotificationBody(@NonNull UmZone zone,
                                                 int aqi,
                                                 int threshold,
                                                 @NonNull SensitivityLevel sensitivity) {
        return zone.getDisplayName() + " reached AQI " + aqi
                + " (limit " + threshold + "). "
                + sensitivity.getGuidance()
                + " Consider moving to " + zone.getIndoorAlternative() + ".";
    }

    @NonNull
    public static AlertLogItem createAlertLogItem(@NonNull UmZone zone,
                                                    int currentAqi,
                                                    int threshold,
                                                    @NonNull SensitivityLevel sensitivity,
                                                    boolean simulated,
                                                    long nowMillis) {
        AqiCategory category = AqiCategory.fromAqi(currentAqi);
        String prefix = simulated ? "[Simulated] " : "";
        String message = prefix + category.getLabel() + " air at " + zone.getDisplayName()
                + " (limit " + threshold + "). " + sensitivity.getGuidance()
                + " Indoor option: " + zone.getIndoorAlternative() + ".";

        return new AlertLogItem(
                "alert-" + nowMillis,
                zone.getId(),
                currentAqi,
                threshold,
                message,
                nowMillis,
                false
        );
    }
}
