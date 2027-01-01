package com.example.udaraku.feature.dashboard;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.udaraku.core.data.AirQualityProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HourlyForecastPoint;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * {@link AirQualityProvider} backed by the live Open-Meteo Air Quality REST API with
 * offline {@link DashboardCacheRepository} fallback for spotty UM campus Wi-Fi.
 */
public class OpenMeteoAirQualityRepository implements AirQualityProvider {

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    private final DashboardCacheRepository cacheRepository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile AirQualityReading memoryCache;

    public OpenMeteoAirQualityRepository(@NonNull Context context) {
        this.cacheRepository = new DashboardCacheRepository(context);
        this.memoryCache = cacheRepository.load();
    }

    @NonNull
    @Override
    public AirQualityReading getLatestCachedReading() {
        AirQualityReading cached = memoryCache;
        if (cached != null) {
            return cached;
        }
        cached = cacheRepository.load();
        if (cached != null) {
            memoryCache = cached;
            return cached;
        }
        return createFallbackSampleReading();
    }

    @Override
    public void fetchLiveAirQuality(@NonNull DataCallback<AirQualityReading> callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(OpenMeteoParser.buildRequestUrl());
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("Accept", "application/json");

                int statusCode = connection.getResponseCode();
                if (statusCode < 200 || statusCode >= 300) {
                    throw new IllegalStateException("HTTP " + statusCode);
                }

                String responseBody = readStream(connection.getInputStream());
                AirQualityReading reading =
                        OpenMeteoParser.parseResponseJson(responseBody, System.currentTimeMillis());
                memoryCache = reading;
                cacheRepository.save(reading);
                mainHandler.post(() -> callback.onSuccess(reading));
            } catch (Exception e) {
                AirQualityReading cached = cacheRepository.load();
                if (cached != null) {
                    memoryCache = cached;
                    final AirQualityReading offlineReading = cached;
                    mainHandler.post(() -> callback.onSuccess(offlineReading));
                } else {
                    String message = e.getMessage() != null ? e.getMessage() : "Network error";
                    mainHandler.post(() -> callback.onError(message));
                }
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    @NonNull
    private static String readStream(@NonNull InputStream inputStream) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    @NonNull
    private static AirQualityReading createFallbackSampleReading() {
        long now = System.currentTimeMillis();
        List<HourlyForecastPoint> hourly = Arrays.asList(
                new HourlyForecastPoint("08:00", 48, 11.4, 21.0, 38.0),
                new HourlyForecastPoint("10:00", 62, 17.2, 29.5, 44.0),
                new HourlyForecastPoint("12:00", 78, 24.5, 39.0, 56.0),
                new HourlyForecastPoint("14:00", 85, 27.8, 42.1, 63.0),
                new HourlyForecastPoint("16:00", 72, 21.0, 33.4, 52.0)
        );
        return new AirQualityReading(62, 17.2, 29.5, 44.0, now, true, hourly);
    }
}
