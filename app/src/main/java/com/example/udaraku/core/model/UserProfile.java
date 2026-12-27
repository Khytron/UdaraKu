package com.example.udaraku.core.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Private Firestore user health profile. Intentionally omits email so student emails are not
 * exposed when sensitivity or saved zones are read to personalize alerts and AI replies.
 */
public class UserProfile {
    private String uid;
    private String displayName;
    private String sensitivityLevelId = SensitivityLevel.NORMAL.getId();
    private List<String> savedZoneIds = new ArrayList<>();
    private int aqiAlertThreshold = SensitivityLevel.NORMAL.getRecommendedAqiThreshold();
    private boolean alertsEnabled = true;
    private long updatedAtMillis;

    public UserProfile() {
        // Required empty constructor for Firestore deserialization
    }

    public UserProfile(String uid, String displayName, String sensitivityLevelId,
                       List<String> savedZoneIds, int aqiAlertThreshold,
                       boolean alertsEnabled, long updatedAtMillis) {
        this.uid = uid;
        this.displayName = displayName;
        if (sensitivityLevelId != null) {
            this.sensitivityLevelId = sensitivityLevelId;
        }
        if (savedZoneIds != null) {
            this.savedZoneIds = savedZoneIds;
        }
        this.aqiAlertThreshold = aqiAlertThreshold;
        this.alertsEnabled = alertsEnabled;
        this.updatedAtMillis = updatedAtMillis;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getSensitivityLevelId() {
        return sensitivityLevelId;
    }

    public void setSensitivityLevelId(String sensitivityLevelId) {
        this.sensitivityLevelId = sensitivityLevelId;
    }

    public List<String> getSavedZoneIds() {
        return savedZoneIds;
    }

    public void setSavedZoneIds(List<String> savedZoneIds) {
        this.savedZoneIds = savedZoneIds != null ? savedZoneIds : new ArrayList<>();
    }

    public int getAqiAlertThreshold() {
        return aqiAlertThreshold;
    }

    public void setAqiAlertThreshold(int aqiAlertThreshold) {
        this.aqiAlertThreshold = aqiAlertThreshold;
    }

    public boolean isAlertsEnabled() {
        return alertsEnabled;
    }

    public void setAlertsEnabled(boolean alertsEnabled) {
        this.alertsEnabled = alertsEnabled;
    }

    public long getUpdatedAtMillis() {
        return updatedAtMillis;
    }

    public void setUpdatedAtMillis(long updatedAtMillis) {
        this.updatedAtMillis = updatedAtMillis;
    }
}
