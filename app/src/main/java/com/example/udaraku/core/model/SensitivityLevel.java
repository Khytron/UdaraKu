package com.example.udaraku.core.model;

import androidx.annotation.NonNull;

/**
 * Respiratory sensitivity profiles stored in the private user profile and used by Alerts and AI Chat.
 */
public enum SensitivityLevel {
    NORMAL("NORMAL", "Normal", 101, "Standard AQI guidance applies."),
    ASTHMA("ASTHMA", "Asthma", 51, "Stricter threshold: avoid outdoor exertion early and carry inhaler."),
    SINUS("SINUS", "Sinus / Allergic Rhinitis", 75, "Moderate-to-high dust or haze may trigger sinus irritation."),
    DUST_SENSITIVE("DUST_SENSITIVE", "Dust & Smoke Sensitive", 75, "Consider wearing a well-fitted mask near construction or haze.");

    private final String id;
    private final String displayName;
    private final int recommendedAqiThreshold;
    private final String guidance;

    SensitivityLevel(@NonNull String id, @NonNull String displayName,
                     int recommendedAqiThreshold, @NonNull String guidance) {
        this.id = id;
        this.displayName = displayName;
        this.recommendedAqiThreshold = recommendedAqiThreshold;
        this.guidance = guidance;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    public int getRecommendedAqiThreshold() {
        return recommendedAqiThreshold;
    }

    @NonNull
    public String getGuidance() {
        return guidance;
    }

    @NonNull
    public static SensitivityLevel fromId(String id) {
        if (id != null) {
            for (SensitivityLevel level : values()) {
                if (level.id.equalsIgnoreCase(id)) {
                    return level;
                }
            }
        }
        return NORMAL;
    }
}
