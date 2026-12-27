package com.example.udaraku.core.constants;

/**
 * Shared application constants agreed across all 6 UdaraKu feature slices.
 */
public final class AppConstants {

    private AppConstants() {
        // Utility class
    }

    // Universiti Malaya (Kuala Lumpur) campus center coordinates
    public static final double UM_LATITUDE = 3.1209;
    public static final double UM_LONGITUDE = 101.6538;

    // Open-Meteo Air Quality REST API
    public static final String OPEN_METEO_BASE_URL =
            "https://air-quality-api.open-meteo.com/v1/air-quality";

    // Firestore collection names
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_HAZARD_REPORTS = "hazard_reports";

    // SharedPreferences names
    public static final String PREFS_DASHBOARD_CACHE = "udaraku_dashboard_cache";
    public static final String PREFS_ALERTS = "udaraku_alerts_prefs";

    // Android Notification Channel
    public static final String CHANNEL_ID_AQI_ALERTS = "udaraku_aqi_alerts";
    public static final String CHANNEL_NAME_AQI_ALERTS = "Air Quality Alerts";

    // Community verification threshold
    public static final int AUTO_CLEAR_THRESHOLD = 3;
}
