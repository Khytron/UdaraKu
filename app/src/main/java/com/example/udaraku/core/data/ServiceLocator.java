package com.example.udaraku.core.data;

import androidx.annotation.NonNull;

import com.example.udaraku.core.data.stub.StubCoreDataProvider;

/**
 * Lightweight dependency registry for UdaraKu.
 * Initialized with StubCoreDataProvider in UdaraKuApplication; feature slices can register their
 * real Firebase/REST implementations here as each module is completed.
 */
public final class ServiceLocator {

    private static AuthProfileProvider authProfileProvider;
    private static AirQualityProvider airQualityProvider;
    private static HazardReportProvider hazardReportProvider;

    private ServiceLocator() {
    }

    public static synchronized void initDefaults() {
        StubCoreDataProvider stub = new StubCoreDataProvider();
        if (authProfileProvider == null) {
            authProfileProvider = stub;
        }
        if (airQualityProvider == null) {
            airQualityProvider = stub;
        }
        if (hazardReportProvider == null) {
            hazardReportProvider = stub;
        }
    }

    @NonNull
    public static synchronized AuthProfileProvider getAuthProfileProvider() {
        if (authProfileProvider == null) {
            initDefaults();
        }
        return authProfileProvider;
    }

    public static synchronized void setAuthProfileProvider(@NonNull AuthProfileProvider provider) {
        authProfileProvider = provider;
    }

    @NonNull
    public static synchronized AirQualityProvider getAirQualityProvider() {
        if (airQualityProvider == null) {
            initDefaults();
        }
        return airQualityProvider;
    }

    public static synchronized void setAirQualityProvider(@NonNull AirQualityProvider provider) {
        airQualityProvider = provider;
    }

    @NonNull
    public static synchronized HazardReportProvider getHazardReportProvider() {
        if (hazardReportProvider == null) {
            initDefaults();
        }
        return hazardReportProvider;
    }

    public static synchronized void setHazardReportProvider(@NonNull HazardReportProvider provider) {
        hazardReportProvider = provider;
    }
}
