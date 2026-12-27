package com.example.udaraku.core.model;

/**
 * Represents a recorded AQI alert event displayed in the in-app alert log (feature/alerts).
 */
public class AlertLogItem {
    private String id;
    private String zoneId;
    private int triggeredAqi;
    private int thresholdUsed;
    private String message;
    private long timestampMillis;
    private boolean acknowledged;

    public AlertLogItem() {
    }

    public AlertLogItem(String id, String zoneId, int triggeredAqi, int thresholdUsed,
                        String message, long timestampMillis, boolean acknowledged) {
        this.id = id;
        this.zoneId = zoneId;
        this.triggeredAqi = triggeredAqi;
        this.thresholdUsed = thresholdUsed;
        this.message = message;
        this.timestampMillis = timestampMillis;
        this.acknowledged = acknowledged;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getZoneId() {
        return zoneId;
    }

    public void setZoneId(String zoneId) {
        this.zoneId = zoneId;
    }

    public int getTriggeredAqi() {
        return triggeredAqi;
    }

    public void setTriggeredAqi(int triggeredAqi) {
        this.triggeredAqi = triggeredAqi;
    }

    public int getThresholdUsed() {
        return thresholdUsed;
    }

    public void setThresholdUsed(int thresholdUsed) {
        this.thresholdUsed = thresholdUsed;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public void setTimestampMillis(long timestampMillis) {
        this.timestampMillis = timestampMillis;
    }

    public boolean isAcknowledged() {
        return acknowledged;
    }

    public void setAcknowledged(boolean acknowledged) {
        this.acknowledged = acknowledged;
    }
}
