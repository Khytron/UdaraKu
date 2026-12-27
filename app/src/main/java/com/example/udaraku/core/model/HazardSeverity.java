package com.example.udaraku.core.model;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;

import com.example.udaraku.R;

/**
 * Severity levels for crowdsourced campus hazard reports.
 */
public enum HazardSeverity {
    LOW("LOW", "Low", R.color.severity_low),
    MODERATE("MODERATE", "Moderate", R.color.severity_moderate),
    HIGH("HIGH", "High", R.color.severity_high);

    private final String id;
    private final String displayName;
    private final int colorRes;

    HazardSeverity(@NonNull String id, @NonNull String displayName, @ColorRes int colorRes) {
        this.id = id;
        this.displayName = displayName;
        this.colorRes = colorRes;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    @ColorRes
    public int getColorRes() {
        return colorRes;
    }

    @NonNull
    public static HazardSeverity fromId(String id) {
        if (id != null) {
            for (HazardSeverity severity : values()) {
                if (severity.id.equalsIgnoreCase(id)) {
                    return severity;
                }
            }
        }
        return MODERATE;
    }
}
