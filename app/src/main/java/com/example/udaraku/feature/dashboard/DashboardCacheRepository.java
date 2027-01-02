package com.example.udaraku.feature.dashboard;

import android.content.Context;
import android.content.SharedPreferences;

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

/**
 * Lightweight SharedPreferences cache storing the last fetched Open-Meteo reading so
 * UM students still see air quality data when campus Wi-Fi drops.
 */
public class DashboardCacheRepository {

    private static final String KEY_READING_JSON = "last_reading_json";
    private final SharedPreferences prefs;

    public DashboardCacheRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(AppConstants.PREFS_DASHBOARD_CACHE, Context.MODE_PRIVATE);
    }

    public void save(@NonNull AirQualityReading reading) {
        JSONObject root = new JSONObject();
        try {
            root.put("aqi", reading.getAqi());
            root.put("pm25", reading.getPm25());
            root.put("pm10", reading.getPm10());
            root.put("ozone", reading.getOzone());
            root.put("fetchedAtMillis", reading.getFetchedAtMillis());

            JSONArray hourlyArray = new JSONArray();
            for (HourlyForecastPoint point : reading.getHourlyForecast()) {
                JSONObject item = new JSONObject()
                        .put("timeIso", point.getTimeIso())
                        .put("aqi", point.getAqi())
                        .put("pm25", point.getPm25())
                        .put("pm10", point.getPm10())
                        .put("ozone", point.getOzone());
                hourlyArray.put(item);
            }
            root.put("hourlyForecast", hourlyArray);
            prefs.edit().putString(KEY_READING_JSON, root.toString()).apply();
        } catch (JSONException ignored) {
            // Skip invalid cache write
        }
    }

    @Nullable
    public AirQualityReading load() {
        String raw = prefs.getString(KEY_READING_JSON, null);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            JSONObject root = new JSONObject(raw);
            List<HourlyForecastPoint> points = new ArrayList<>();
            JSONArray hourlyArray = root.optJSONArray("hourlyForecast");
            if (hourlyArray != null) {
                for (int i = 0; i < hourlyArray.length(); i++) {
                    JSONObject obj = hourlyArray.optJSONObject(i);
                    if (obj == null) continue;
                    points.add(new HourlyForecastPoint(
                            obj.optString("timeIso", "--:--"),
                            obj.optInt("aqi", 0),
                            obj.optDouble("pm25", 0.0),
                            obj.optDouble("pm10", 0.0),
                            obj.optDouble("ozone", 0.0)
                    ));
                }
            }
            return new AirQualityReading(
                    root.optInt("aqi", 0),
                    root.optDouble("pm25", 0.0),
                    root.optDouble("pm10", 0.0),
                    root.optDouble("ozone", 0.0),
                    root.optLong("fetchedAtMillis", 0L),
                    true,
                    points
            );
        } catch (JSONException e) {
            return null;
        }
    }
}
