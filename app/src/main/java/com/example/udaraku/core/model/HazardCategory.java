package com.example.udaraku.core.model;

import androidx.annotation.NonNull;

/**
 * Categories for crowdsourced campus air hazard reports.
 */
public enum HazardCategory {
    HAZE_SMOKE("HAZE_SMOKE", "Haze / Smoke"),
    OPEN_BURNING("OPEN_BURNING", "Open Burning"),
    CONSTRUCTION_DUST("CONSTRUCTION_DUST", "Construction Dust"),
    TRAFFIC_EXHAUST("TRAFFIC_EXHAUST", "Heavy Traffic Exhaust");

    private final String id;
    private final String displayName;

    HazardCategory(@NonNull String id, @NonNull String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    @NonNull
    public static HazardCategory fromId(String id) {
        if (id != null) {
            for (HazardCategory category : values()) {
                if (category.id.equalsIgnoreCase(id)) {
                    return category;
                }
            }
        }
        return HAZE_SMOKE;
    }
}
