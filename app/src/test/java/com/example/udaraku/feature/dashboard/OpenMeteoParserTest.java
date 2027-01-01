package com.example.udaraku.feature.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HourlyForecastPoint;

import org.junit.Test;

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
