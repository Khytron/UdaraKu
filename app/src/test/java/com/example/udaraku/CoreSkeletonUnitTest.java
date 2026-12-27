package com.example.udaraku;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;

import org.junit.Test;

/**
 * Unit tests verifying the shared core models and ServiceLocator defaults in the skeleton.
 */
public class CoreSkeletonUnitTest {

    @Test
    public void aqiCategory_mapsBoundaryValuesCorrectly() {
        assertEquals(AqiCategory.GOOD, AqiCategory.fromAqi(0));
        assertEquals(AqiCategory.GOOD, AqiCategory.fromAqi(50));
        assertEquals(AqiCategory.MODERATE, AqiCategory.fromAqi(51));
        assertEquals(AqiCategory.MODERATE, AqiCategory.fromAqi(100));
        assertEquals(AqiCategory.UNHEALTHY_FOR_SENSITIVE, AqiCategory.fromAqi(101));
        assertEquals(AqiCategory.UNHEALTHY_FOR_SENSITIVE, AqiCategory.fromAqi(150));
        assertEquals(AqiCategory.UNHEALTHY, AqiCategory.fromAqi(151));
        assertEquals(AqiCategory.UNHEALTHY, AqiCategory.fromAqi(200));
        assertEquals(AqiCategory.VERY_UNHEALTHY, AqiCategory.fromAqi(201));
        assertEquals(AqiCategory.VERY_UNHEALTHY, AqiCategory.fromAqi(300));
        assertEquals(AqiCategory.HAZARDOUS, AqiCategory.fromAqi(301));
    }

    @Test
    public void sensitivityLevel_thresholdsAndFallbackWork() {
        assertEquals(SensitivityLevel.NORMAL, SensitivityLevel.fromId("UNKNOWN"));
        assertEquals(SensitivityLevel.NORMAL, SensitivityLevel.fromId(null));
        assertEquals(SensitivityLevel.ASTHMA, SensitivityLevel.fromId("asthma"));
        assertTrue(
                "Asthma threshold should be stricter than Normal",
                SensitivityLevel.ASTHMA.getRecommendedAqiThreshold()
                        < SensitivityLevel.NORMAL.getRecommendedAqiThreshold()
        );
    }

    @Test
    public void umZone_lookupAndFallbackWork() {
        assertEquals(UmZone.KK12, UmZone.fromId("KK12"));
        assertEquals(UmZone.TASIK_VARSITI, UmZone.fromId("tasik_varsiti"));
        assertEquals(UmZone.FSKTM, UmZone.fromId("NON_EXISTENT_ZONE"));
        assertEquals(UmZone.FSKTM, UmZone.fromId(null));
    }

    @Test
    public void serviceLocator_providesNonNullDefaultStubs() {
        ServiceLocator.initDefaults();
        assertNotNull(ServiceLocator.getAuthProfileProvider());
        assertNotNull(ServiceLocator.getAirQualityProvider());
        assertNotNull(ServiceLocator.getHazardReportProvider());
        assertNotNull(ServiceLocator.getAuthProfileProvider().getCachedProfile());
        assertNotNull(ServiceLocator.getAirQualityProvider().getLatestCachedReading());
    }
}
