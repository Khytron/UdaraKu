package com.example.udaraku.feature.dashboard;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HourlyForecastPoint;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds Open-Meteo requests and parses live + hourly air quality responses for Universiti Malaya.
 * Pure helper methods avoid {@code org.json} so they are directly testable on the JVM.
 */
public final class OpenMeteoParser {

    private static final int MAX_HOURLY_POINTS = 24;

    private OpenMeteoParser() {
    }

    @NonNull
    public static String buildRequestUrl() {
        return AppConstants.OPEN_METEO_BASE_URL
                + "?latitude=" + AppConstants.UM_LATITUDE
                + "&longitude=" + AppConstants.UM_LONGITUDE
                + "&current=us_aqi,pm2_5,pm10,ozone"
                + "&hourly=us_aqi,pm2_5,pm10,ozone"
                + "&timezone=Asia/Kuala_Lumpur"
                + "&forecast_days=1";
    }

    @NonNull
    public static String formatHourLabel(@Nullable String isoTime) {
        if (isoTime == null || isoTime.trim().isEmpty()) {
            return "--:--";
        }
        String trimmed = isoTime.trim();
        int tIndex = trimmed.indexOf('T');
        if (tIndex >= 0 && tIndex + 6 <= trimmed.length()) {
            return trimmed.substring(tIndex + 1, tIndex + 6);
        }
        return trimmed;
    }

    /**
     * Falls back to an approximate US AQI from PM2.5 when Open-Meteo omits {@code us_aqi}.
     */
    public static int computeEffectiveAqi(int reportedAqi, double pm25) {
        if (reportedAqi > 0) {
            return reportedAqi;
        }
        if (pm25 <= 0) {
            return 0;
        }
        if (pm25 <= 12.0) {
            return (int) Math.round((50.0 / 12.0) * pm25);
        } else if (pm25 <= 35.4) {
            return (int) Math.round(51.0 + ((99.0 - 51.0) / (35.4 - 12.1)) * (pm25 - 12.1));
        } else if (pm25 <= 55.4) {
            return (int) Math.round(101.0 + ((150.0 - 101.0) / (55.4 - 35.5)) * (pm25 - 35.5));
        } else if (pm25 <= 150.4) {
            return (int) Math.round(151.0 + ((200.0 - 151.0) / (150.4 - 55.5)) * (pm25 - 55.5));
        } else {
            return (int) Math.min(500, Math.round(201.0 + (pm25 - 150.5)));
        }
    }

    @Nullable
    public static HourlyForecastPoint findCleanestWindow(@Nullable List<HourlyForecastPoint> points) {
        if (points == null || points.isEmpty()) {
            return null;
        }
        HourlyForecastPoint cleanest = points.get(0);
        for (int i = 1; i < points.size(); i++) {
            HourlyForecastPoint candidate = points.get(i);
            if (candidate.getAqi() < cleanest.getAqi()) {
                cleanest = candidate;
            }
        }
        return cleanest;
    }

    /**
     * Parses an Open-Meteo Air Quality JSON response on Android runtime.
     */
    @NonNull
    public static AirQualityReading parseResponseJson(@NonNull String rawJson, long nowMillis)
            throws JSONException {
        JSONObject root = new JSONObject(rawJson);
        JSONObject current = root.optJSONObject("current");

        int currentAqi = 0;
        double currentPm25 = 0.0;
        double currentPm10 = 0.0;
        double currentOzone = 0.0;
        if (current != null) {
            currentPm25 = optSafeDouble(current, "pm2_5");
            currentPm10 = optSafeDouble(current, "pm10");
            currentOzone = optSafeDouble(current, "ozone");
            currentAqi = computeEffectiveAqi(current.optInt("us_aqi", 0), currentPm25);
        }

        List<HourlyForecastPoint> forecast = new ArrayList<>();
        JSONObject hourly = root.optJSONObject("hourly");
        if (hourly != null) {
            JSONArray times = hourly.optJSONArray("time");
            JSONArray aqis = hourly.optJSONArray("us_aqi");
            JSONArray pm25s = hourly.optJSONArray("pm2_5");
            JSONArray pm10s = hourly.optJSONArray("pm10");
            JSONArray ozones = hourly.optJSONArray("ozone");
            if (times != null) {
                int count = Math.min(times.length(), MAX_HOURLY_POINTS);
                for (int i = 0; i < count; i++) {
                    String timeLabel = formatHourLabel(times.optString(i, ""));
                    double pm25 = pm25s != null ? optSafeDouble(pm25s, i) : 0.0;
                    double pm10 = pm10s != null ? optSafeDouble(pm10s, i) : 0.0;
                    double ozone = ozones != null ? optSafeDouble(ozones, i) : 0.0;
                    int rawAqi = (aqis != null && !aqis.isNull(i)) ? aqis.optInt(i, 0) : 0;
                    int aqi = computeEffectiveAqi(rawAqi, pm25);
                    forecast.add(new HourlyForecastPoint(timeLabel, aqi, pm25, pm10, ozone));
                }
            }
        }

        if (currentAqi == 0 && !forecast.isEmpty()) {
            HourlyForecastPoint first = forecast.get(0);
            currentAqi = first.getAqi();
            currentPm25 = first.getPm25();
            currentPm10 = first.getPm10();
            currentOzone = first.getOzone();
        }

        return new AirQualityReading(
                currentAqi,
                round1(currentPm25),
                round1(currentPm10),
                round1(currentOzone),
                nowMillis,
                false,
                forecast
        );
    }

    private static double optSafeDouble(@NonNull JSONObject obj, @NonNull String key) {
        double value = obj.optDouble(key, 0.0);
        return Double.isNaN(value) || Double.isInfinite(value) ? 0.0 : value;
    }

    private static double optSafeDouble(@NonNull JSONArray array, int index) {
        if (array.isNull(index)) {
            return 0.0;
        }
        double value = array.optDouble(index, 0.0);
        return Double.isNaN(value) || Double.isInfinite(value) ? 0.0 : value;
    }

    private static double round1(double value) {
        return Double.parseDouble(String.format(Locale.US, "%.1f", value));
    }
}
