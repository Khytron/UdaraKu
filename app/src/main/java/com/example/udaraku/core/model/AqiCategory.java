package com.example.udaraku.core.model;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;

import com.example.udaraku.R;

/**
 * Standardized AQI safety bands and paired accessible colors shared across Dashboard, Alerts, and AI.
 */
public enum AqiCategory {
    GOOD("Good", "Air quality is satisfactory for campus outdoor activities.",
            R.color.aqi_good, R.color.aqi_good_bg),
    MODERATE("Moderate", "Acceptable air quality; sensitive students should monitor symptoms.",
            R.color.aqi_moderate, R.color.aqi_moderate_bg),
    UNHEALTHY_FOR_SENSITIVE("Unhealthy for Sensitive Groups",
            "Students with asthma or sinus sensitivity should limit prolonged outdoor exertion.",
            R.color.aqi_usg, R.color.aqi_usg_bg),
    UNHEALTHY("Unhealthy", "Move workouts indoors and wear a KN95/N95 mask if walking outdoors.",
            R.color.aqi_unhealthy, R.color.aqi_unhealthy_bg),
    VERY_UNHEALTHY("Very Unhealthy", "Avoid outdoor activities around campus; keep windows closed.",
            R.color.aqi_very_unhealthy, R.color.aqi_very_unhealthy_bg),
    HAZARDOUS("Hazardous", "Campus health alert: stay indoors and follow UM safety advisories.",
            R.color.aqi_hazardous, R.color.aqi_hazardous_bg);

    private final String label;
    private final String advice;
    private final int textColorRes;
    private final int backgroundColorRes;

    AqiCategory(@NonNull String label, @NonNull String advice,
                @ColorRes int textColorRes, @ColorRes int backgroundColorRes) {
        this.label = label;
        this.advice = advice;
        this.textColorRes = textColorRes;
        this.backgroundColorRes = backgroundColorRes;
    }

    @NonNull
    public String getLabel() {
        return label;
    }

    @NonNull
    public String getAdvice() {
        return advice;
    }

    @ColorRes
    public int getTextColorRes() {
        return textColorRes;
    }

    @ColorRes
    public int getBackgroundColorRes() {
        return backgroundColorRes;
    }

    @NonNull
    public static AqiCategory fromAqi(int aqi) {
        if (aqi <= 50) return GOOD;
        if (aqi <= 100) return MODERATE;
        if (aqi <= 150) return UNHEALTHY_FOR_SENSITIVE;
        if (aqi <= 200) return UNHEALTHY;
        if (aqi <= 300) return VERY_UNHEALTHY;
        return HAZARDOUS;
    }
}
