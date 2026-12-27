package com.example.udaraku.core.data;

import androidx.annotation.NonNull;

import com.example.udaraku.core.model.AirQualityReading;

/**
 * Cross-module contract owned by feature/dashboard.
 * Provides live/cached UM air quality readings to Smart Alerts and AI Air-Health Assistant.
 */
public interface AirQualityProvider {
    @NonNull
    AirQualityReading getLatestCachedReading();

    void fetchLiveAirQuality(@NonNull DataCallback<AirQualityReading> callback);
}
