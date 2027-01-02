package com.example.udaraku.feature.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HourlyForecastPoint;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class OpenMeteoParserTest {

    @Test
    public void buildRequestUrl_containsUmCoordinatesAndRequiredParameters() {
        String url = OpenMeteoParser.buildRequestUrl();
        assertTrue(url.startsWith(AppConstants.OPEN_METEO_BASE_URL));
        assertTrue(url.contains("latitude=" + AppConstants.UM_LATITUDE));
        assertTrue(url.contains("longitude=" + AppConstants.UM_LONGITUDE));
        assertTrue(url.contains("us_aqi,pm2_5,pm10,ozone"));
        assertTrue(url.contains("Asia/Kuala_Lumpur"));
        assertTrue(url.contains("forecast_days=2"));
    }

    @Test
    public void findNext24HoursStartIndex_startsAfterCurrentHour() {
        List<String> times = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            times.add(String.format("2027-01-02T%02d:00", h));
        }
        for (int h = 0; h < 24; h++) {
            times.add(String.format("2027-01-03T%02d:00", h));
        }
        assertEquals(22, OpenMeteoParser.findNext24HoursStartIndex(times, "2027-01-02T21:00"));
        assertEquals(22, OpenMeteoParser.findNext24HoursStartIndex(times, "2027-01-02T21:46"));
        assertEquals(24, OpenMeteoParser.findNext24HoursStartIndex(times, "2027-01-02T23:30"));
        assertEquals("2027-01-03T21:00", times.get(22 + 23));
    }

    @Test
    public void formatTwelveHourLabel_formatsMidnightNoonAndEvening() {
        assertEquals("12 AM", OpenMeteoParser.formatTwelveHourLabel("2027-01-03T00:00"));
        assertEquals("9 AM", OpenMeteoParser.formatTwelveHourLabel("2027-01-03T09:00"));
        assertEquals("12 PM", OpenMeteoParser.formatTwelveHourLabel("2027-01-03T12:00"));
        assertEquals("10 PM", OpenMeteoParser.formatTwelveHourLabel("2027-01-02T22:00"));
        assertEquals("8:30 AM", OpenMeteoParser.formatTwelveHourLabel("08:30"));
        assertEquals("--:--", OpenMeteoParser.formatTwelveHourLabel(""));
    }

    @Test
    public void formatRelativeDayLabel_handlesTonightTodayAndTomorrow() {
        List<HourlyForecastPoint> rollingEvening = Arrays.asList(
                new HourlyForecastPoint("2027-01-02T22:00", 50, 12.0, 20.0, 40.0),
                new HourlyForecastPoint("2027-01-02T23:00", 48, 11.0, 19.0, 39.0),
                new HourlyForecastPoint("2027-01-03T00:00", 45, 10.0, 18.0, 38.0),
                new HourlyForecastPoint("2027-01-03T21:00", 55, 14.0, 22.0, 42.0)
        );
        assertEquals("Tonight",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-02T22:00", rollingEvening));
        assertEquals("Tomorrow",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-03T00:00", rollingEvening));
        assertEquals("Tomorrow",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-03T21:00", rollingEvening));

        List<HourlyForecastPoint> afternoon = Arrays.asList(
                new HourlyForecastPoint("2027-01-02T14:00", 70, 20.0, 30.0, 50.0),
                new HourlyForecastPoint("2027-01-02T19:00", 60, 16.0, 26.0, 45.0),
                new HourlyForecastPoint("2027-01-03T09:00", 42, 9.0, 17.0, 36.0)
        );
        assertEquals("Today",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-02T14:00", afternoon));
        assertEquals("Tonight",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-02T19:00", afternoon));
        assertEquals("Tomorrow",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-03T09:00", afternoon));

        List<HourlyForecastPoint> nextDayMidnightStart = Arrays.asList(
                new HourlyForecastPoint("2027-01-03T00:00", 45, 10.0, 18.0, 38.0),
                new HourlyForecastPoint("2027-01-03T23:00", 50, 12.0, 20.0, 40.0)
        );
        assertEquals("Tomorrow",
                OpenMeteoParser.formatRelativeDayLabel("2027-01-03T00:00", nextDayMidnightStart));
    }

    @Test
    public void formatHourLabel_extractsTimePortion() {
        assertEquals("14:00", OpenMeteoParser.formatHourLabel("2026-12-31T14:00"));
        assertEquals("08:30", OpenMeteoParser.formatHourLabel("08:30"));
        assertEquals("--:--", OpenMeteoParser.formatHourLabel(""));
        assertEquals("--:--", OpenMeteoParser.formatHourLabel(null));
    }

    @Test
    public void computeEffectiveAqi_prefersReportedAndFallsBackToPm25() {
        assertEquals(88, OpenMeteoParser.computeEffectiveAqi(88, 50.0));
        assertEquals(50, OpenMeteoParser.computeEffectiveAqi(0, 12.0));
        assertTrue(OpenMeteoParser.computeEffectiveAqi(0, 40.0) > 100);
    }

    @Test
    public void findCleanestWindow_selectsLowestAqiOrNull() {
        assertNull(OpenMeteoParser.findCleanestWindow(Collections.emptyList()));
        List<HourlyForecastPoint> points = Arrays.asList(
                new HourlyForecastPoint("08:00", 60, 15.0, 25.0, 40.0),
                new HourlyForecastPoint("10:00", 38, 9.0, 16.0, 32.0),
                new HourlyForecastPoint("14:00", 92, 31.0, 48.0, 62.0)
        );
        HourlyForecastPoint cleanest = OpenMeteoParser.findCleanestWindow(points);
        assertNotNull(cleanest);
        assertEquals("10:00", cleanest.getTimeIso());
        assertEquals(38, cleanest.getAqi());
    }
}
