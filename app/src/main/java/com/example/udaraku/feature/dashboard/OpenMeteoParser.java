package com.example.udaraku.feature.dashboard;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HourlyForecastPoint;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Builds Open-Meteo requests and parses live + rolling next 24-hour air quality responses for
 * Universiti Malaya. Pure helper methods avoid {@code org.json} so they are directly testable on
 * the JVM.
 */
public final class OpenMeteoParser {

    public static final String TIMEZONE_ID = "Asia/Kuala_Lumpur";
    private static final int MAX_HOURLY_POINTS = 24;
    private static final int ISO_DATE_LENGTH = 10;
    private static final int ISO_MINUTE_LENGTH = 16;

    private OpenMeteoParser() {
    }

    @NonNull
    public static String buildRequestUrl() {
        return AppConstants.OPEN_METEO_BASE_URL
                + "?latitude=" + AppConstants.UM_LATITUDE
                + "&longitude=" + AppConstants.UM_LONGITUDE
                + "&current=us_aqi,pm2_5,pm10,ozone"
                + "&hourly=us_aqi,pm2_5,pm10,ozone"
                + "&timezone=" + TIMEZONE_ID
                + "&forecast_days=2";
    }

    @NonNull
    public static String formatMalaysiaIsoTime(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone(TIMEZONE_ID));
        return sdf.format(new Date(epochMillis));
    }

    /**
     * Returns the first index strictly after {@code referenceIso} (normalized to
     * {@code yyyy-MM-dd'T'HH:mm}) so the forecast covers the next 24 upcoming hours.
     */
    public static int findNext24HoursStartIndex(@NonNull List<String> isoTimes,
                                                 @Nullable String referenceIso) {
        if (isoTimes.isEmpty() || referenceIso == null || referenceIso.trim().isEmpty()) {
            return 0;
        }
        String normalizedRef = normalizeIsoMinute(referenceIso);
        for (int i = 0; i < isoTimes.size(); i++) {
            String candidate = normalizeIsoMinute(isoTimes.get(i));
            if (!candidate.isEmpty() && candidate.compareTo(normalizedRef) > 0) {
                return i;
            }
        }
        return 0;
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
     * Formats an ISO timestamp or {@code HH:mm} label into 12-hour clock form (e.g., {@code 10 PM},
     * {@code 12 AM}, {@code 8:30 AM}).
     */
    @NonNull
    public static String formatTwelveHourLabel(@Nullable String isoTime) {
        String hhmm = formatHourLabel(isoTime);
        int colon = hhmm.indexOf(':');
        if (colon <= 0 || colon + 3 > hhmm.length()) {
            return "--:--";
        }
        try {
            int hour24 = Integer.parseInt(hhmm.substring(0, colon));
            int minute = Integer.parseInt(hhmm.substring(colon + 1, colon + 3));
            if (hour24 < 0 || hour24 > 23 || minute < 0 || minute > 59) {
                return "--:--";
            }
            String period = hour24 >= 12 ? "PM" : "AM";
            int hour12 = hour24 % 12;
            if (hour12 == 0) {
                hour12 = 12;
            }
            if (minute == 0) {
                return hour12 + " " + period;
            }
            return String.format(Locale.US, "%d:%02d %s", hour12, minute, period);
        } catch (NumberFormatException e) {
            return "--:--";
        }
    }

    /**
     * Derives {@code Today}, {@code Tonight}, or {@code Tomorrow} solely from the window's own ISO
     * dates so mismatched emulator clocks never corrupt labels.
     */
    @NonNull
    public static String formatRelativeDayLabel(@Nullable String pointIso,
                                                @Nullable List<HourlyForecastPoint> windowPoints) {
        String pointDate = extractIsoDate(pointIso);
        int hour = extractHour(pointIso);
        if (pointDate == null || hour < 0) {
            return "";
        }
        if (windowPoints == null || windowPoints.isEmpty()) {
            return hour >= 18 ? "Tonight" : "Today";
        }

        String firstDate = null;
        int firstHour = -1;
        boolean allSameDate = true;
        for (HourlyForecastPoint point : windowPoints) {
            String date = extractIsoDate(point.getTimeIso());
            if (date == null) {
                continue;
            }
            if (firstDate == null) {
                firstDate = date;
                firstHour = extractHour(point.getTimeIso());
            } else if (!firstDate.equals(date)) {
                allSameDate = false;
            }
        }

        if (firstDate == null) {
            return hour >= 18 ? "Tonight" : "Today";
        }
        if (allSameDate && firstHour == 0) {
            return "Tomorrow";
        }
        if (pointDate.equals(firstDate)) {
            return hour >= 18 ? "Tonight" : "Today";
        }
        return "Tomorrow";
    }

    @NonNull
    public static String formatWindowSlotLabel(@Nullable String pointIso,
                                               @Nullable List<HourlyForecastPoint> windowPoints) {
        String time = formatTwelveHourLabel(pointIso);
        String day = formatRelativeDayLabel(pointIso, windowPoints);
        if (day.isEmpty()) {
            return time;
        }
        return time + " (" + day + ")";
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
     * Parses an Open-Meteo Air Quality JSON response on Android runtime, keeping the rolling next
     * 24 hours starting strictly after {@code current.time}.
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
        String referenceIso = "";
        if (current != null) {
            currentPm25 = optSafeDouble(current, "pm2_5");
            currentPm10 = optSafeDouble(current, "pm10");
            currentOzone = optSafeDouble(current, "ozone");
            currentAqi = computeEffectiveAqi(current.optInt("us_aqi", 0), currentPm25);
            referenceIso = current.optString("time", "");
        }
        if (referenceIso.trim().isEmpty()) {
            referenceIso = formatMalaysiaIsoTime(nowMillis);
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
                List<String> allTimes = new ArrayList<>(times.length());
                for (int i = 0; i < times.length(); i++) {
                    allTimes.add(times.optString(i, ""));
                }
                int startIndex = findNext24HoursStartIndex(allTimes, referenceIso);
                int endIndex = Math.min(times.length(), startIndex + MAX_HOURLY_POINTS);
                for (int i = startIndex; i < endIndex; i++) {
                    String fullIso = allTimes.get(i);
                    double pm25 = pm25s != null ? optSafeDouble(pm25s, i) : 0.0;
                    double pm10 = pm10s != null ? optSafeDouble(pm10s, i) : 0.0;
                    double ozone = ozones != null ? optSafeDouble(ozones, i) : 0.0;
                    int rawAqi = (aqis != null && !aqis.isNull(i)) ? aqis.optInt(i, 0) : 0;
                    int aqi = computeEffectiveAqi(rawAqi, pm25);
                    forecast.add(new HourlyForecastPoint(fullIso, aqi, pm25, pm10, ozone));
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

    @NonNull
    private static String normalizeIsoMinute(@Nullable String isoTime) {
        if (isoTime == null) {
            return "";
        }
        String trimmed = isoTime.trim();
        if (trimmed.length() >= ISO_MINUTE_LENGTH) {
            return trimmed.substring(0, ISO_MINUTE_LENGTH);
        }
        return trimmed;
    }

    @Nullable
    private static String extractIsoDate(@Nullable String isoTime) {
        if (isoTime == null) {
            return null;
        }
        String trimmed = isoTime.trim();
        if (trimmed.length() > ISO_DATE_LENGTH && trimmed.charAt(ISO_DATE_LENGTH) == 'T') {
            return trimmed.substring(0, ISO_DATE_LENGTH);
        }
        return null;
    }

    private static int extractHour(@Nullable String isoTime) {
        String hhmm = formatHourLabel(isoTime);
        int colon = hhmm.indexOf(':');
        if (colon <= 0) {
            return -1;
        }
        try {
            int hour = Integer.parseInt(hhmm.substring(0, colon));
            return (hour >= 0 && hour <= 23) ? hour : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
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
