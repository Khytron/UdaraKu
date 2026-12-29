package com.example.udaraku.feature.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HourlyForecastPoint;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SafeActivityPlannerEngineTest {

    @Test
    public void joggingAtTasikVarsitiWithAsthma_recommendsIndoorSportsCentreAtModerateAqi() {
        List<HourlyForecastPoint> forecast = Arrays.asList(
                new HourlyForecastPoint("08:00", 42, 10.0, 18.0, 30.0),
                new HourlyForecastPoint("10:00", 65, 18.0, 28.0, 42.0),
                new HourlyForecastPoint("14:00", 98, 32.0, 49.0, 65.0)
        );
        AirQualityReading reading = new AirQualityReading(65, 18.0, 28.0, 42.0, 0L, false, forecast);

        SafeActivityPlannerEngine.ActivityRecommendation rec =
                SafeActivityPlannerEngine.evaluate(
                        SafeActivityPlannerEngine.CampusActivity.JOGGING,
                        UmZone.TASIK_VARSITI,
                        reading,
                        SensitivityLevel.ASTHMA
                );

        // 65 (AQI) + 20 (Jogging) + 35 (Asthma) = 120 -> MOVE_INDOORS
        assertEquals(120, rec.getEffectiveAqi());
        assertEquals(SafeActivityPlannerEngine.SafetyVerdict.MOVE_INDOORS, rec.getVerdict());
        assertTrue(rec.getRecommendedLocation().contains(UmZone.TASIK_VARSITI.getIndoorAlternative()));
        assertTrue(rec.getPrecautionNote().toLowerCase().contains("inhaler"));
        assertTrue(rec.getBestWindowSummary().contains("08:00"));
        assertTrue(rec.getBestWindowSummary().contains("AQI 42"));
    }

    @Test
    public void normalProfileAtGoodAqi_isSafeOutdoors() {
        AirQualityReading reading = new AirQualityReading(
                35, 8.0, 15.0, 25.0, 0L, false, Collections.emptyList());

        SafeActivityPlannerEngine.ActivityRecommendation rec =
                SafeActivityPlannerEngine.evaluate(
                        SafeActivityPlannerEngine.CampusActivity.WALKING_TO_CLASS,
                        UmZone.FSKTM,
                        reading,
                        SensitivityLevel.NORMAL
                );

        // 35 + 10 + 0 = 45 -> SAFE_OUTDOORS
        assertEquals(45, rec.getEffectiveAqi());
        assertEquals(SafeActivityPlannerEngine.SafetyVerdict.SAFE_OUTDOORS, rec.getVerdict());
        assertTrue(rec.getBestWindowSummary().contains("unavailable"));
    }

    @Test
    public void highAqi_triggersStayIndoorsWithMaskGuidance() {
        AirQualityReading reading = new AirQualityReading(
                165, 72.0, 110.0, 90.0, 0L, false, Collections.emptyList());

        SafeActivityPlannerEngine.ActivityRecommendation rec =
                SafeActivityPlannerEngine.evaluate(
                        SafeActivityPlannerEngine.CampusActivity.CYCLING,
                        UmZone.KOMPLEKS_PERDANASISWA,
                        reading,
                        SensitivityLevel.NORMAL
                );

        // 165 + 10 + 0 = 175 -> STAY_INDOORS
        assertEquals(SafeActivityPlannerEngine.SafetyVerdict.STAY_INDOORS, rec.getVerdict());
        assertTrue(rec.getPrecautionNote().contains("KN95/N95"));
    }
}
