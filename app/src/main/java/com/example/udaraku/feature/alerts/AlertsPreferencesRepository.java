package com.example.udaraku.feature.alerts;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.AlertLogItem;
import com.example.udaraku.core.model.SensitivityLevel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * SharedPreferences-backed persistence for alert preferences, cooldown tracking,
 * and the in-app alert history log (newest first, capped at 50 entries).
 */
public class AlertsPreferencesRepository {

    private static final String KEY_ALERTS_ENABLED = "alerts_enabled";
    private static final String KEY_HAS_CUSTOM_THRESHOLD = "has_custom_threshold";
    private static final String KEY_CUSTOM_THRESHOLD = "custom_threshold";
    private static final String KEY_LAST_NOTIFIED_AQI = "last_notified_aqi";
    private static final String KEY_LAST_NOTIFIED_AT = "last_notified_at";
    private static final String KEY_ALERT_LOGS_JSON = "alert_logs_json";

    private static final int MAX_LOG_ENTRIES = 50;

    private final SharedPreferences prefs;

    public AlertsPreferencesRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(AppConstants.PREFS_ALERTS, Context.MODE_PRIVATE);
    }

    public boolean isAlertsEnabled() {
        return prefs.getBoolean(KEY_ALERTS_ENABLED, true);
    }

    public void setAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply();
    }

    public boolean hasCustomThreshold() {
        return prefs.getBoolean(KEY_HAS_CUSTOM_THRESHOLD, false);
    }

    public int getEffectiveThreshold(@NonNull SensitivityLevel level) {
        if (hasCustomThreshold()) {
            int stored = prefs.getInt(KEY_CUSTOM_THRESHOLD, level.getRecommendedAqiThreshold());
            return AlertThresholdEvaluator.clampThreshold(stored);
        }
        return AlertThresholdEvaluator.resolveRecommendedThreshold(level);
    }

    public void setCustomThreshold(int threshold) {
        int clamped = AlertThresholdEvaluator.clampThreshold(threshold);
        prefs.edit()
                .putBoolean(KEY_HAS_CUSTOM_THRESHOLD, true)
                .putInt(KEY_CUSTOM_THRESHOLD, clamped)
                .apply();
    }

    public void resetToRecommended(@NonNull SensitivityLevel level) {
        prefs.edit()
                .putBoolean(KEY_HAS_CUSTOM_THRESHOLD, false)
                .putInt(KEY_CUSTOM_THRESHOLD, AlertThresholdEvaluator.resolveRecommendedThreshold(level))
                .apply();
    }

    public boolean shouldSuppressDuplicate(int aqi, long nowMillis) {
        long lastTime = prefs.getLong(KEY_LAST_NOTIFIED_AT, 0L);
        int lastAqi = prefs.getInt(KEY_LAST_NOTIFIED_AQI, -1);
        return AlertThresholdEvaluator.shouldSuppressDuplicate(
                aqi,
                lastAqi,
                nowMillis,
                lastTime,
                AlertThresholdEvaluator.DEFAULT_COOLDOWN_MILLIS,
                AlertThresholdEvaluator.DEFAULT_SPIKE_DELTA
        );
    }

    public void recordNotificationSent(int aqi, long nowMillis) {
        prefs.edit()
                .putInt(KEY_LAST_NOTIFIED_AQI, aqi)
                .putLong(KEY_LAST_NOTIFIED_AT, nowMillis)
                .apply();
    }

    @NonNull
    public List<AlertLogItem> getAlertLogs() {
        String rawJson = prefs.getString(KEY_ALERT_LOGS_JSON, "[]");
        List<AlertLogItem> items = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(rawJson);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                items.add(new AlertLogItem(
                        obj.optString("id", "alert-" + i),
                        obj.optString("zoneId", "FSKTM"),
                        obj.optInt("triggeredAqi", 0),
                        obj.optInt("thresholdUsed", 101),
                        obj.optString("message", ""),
                        obj.optLong("timestampMillis", 0L),
                        obj.optBoolean("acknowledged", false)
                ));
            }
        } catch (JSONException ignored) {
            // Corrupt local log cache resets gracefully to empty list
        }
        return items;
    }

    public void addAlertLog(@NonNull AlertLogItem item) {
        List<AlertLogItem> current = getAlertLogs();
        current.add(0, item);
        if (current.size() > MAX_LOG_ENTRIES) {
            current = new ArrayList<>(current.subList(0, MAX_LOG_ENTRIES));
        }
        saveAlertLogs(current);
    }

    public void markAcknowledged(@NonNull String id) {
        List<AlertLogItem> current = getAlertLogs();
        boolean changed = false;
        for (AlertLogItem item : current) {
            if (id.equals(item.getId()) && !item.isAcknowledged()) {
                item.setAcknowledged(true);
                changed = true;
                break;
            }
        }
        if (changed) {
            saveAlertLogs(current);
        }
    }

    public void markAllAcknowledged() {
        List<AlertLogItem> current = getAlertLogs();
        boolean changed = false;
        for (AlertLogItem item : current) {
            if (!item.isAcknowledged()) {
                item.setAcknowledged(true);
                changed = true;
            }
        }
        if (changed) {
            saveAlertLogs(current);
        }
    }

    public void clearAlertLogs() {
        prefs.edit().putString(KEY_ALERT_LOGS_JSON, "[]").apply();
    }

    private void saveAlertLogs(@NonNull List<AlertLogItem> items) {
        JSONArray array = new JSONArray();
        for (AlertLogItem item : items) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", item.getId());
                obj.put("zoneId", item.getZoneId());
                obj.put("triggeredAqi", item.getTriggeredAqi());
                obj.put("thresholdUsed", item.getThresholdUsed());
                obj.put("message", item.getMessage());
                obj.put("timestampMillis", item.getTimestampMillis());
                obj.put("acknowledged", item.isAcknowledged());
                array.put(obj);
            } catch (JSONException ignored) {
                // Skip invalid item
            }
        }
        prefs.edit().putString(KEY_ALERT_LOGS_JSON, array.toString()).apply();
    }
}
