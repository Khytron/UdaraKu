package com.example.udaraku.feature.ai;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UserProfile;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class GeminiPromptBuilderTest {

    @Test
    public void buildSystemPrompt_returnsNonEmptyPersona() {
        String systemPrompt = GeminiPromptBuilder.buildSystemPrompt();
        assertNotNull(systemPrompt);
        assertTrue(systemPrompt.contains("UdaraKu AI Air-Health Assistant"));
        assertTrue(systemPrompt.contains("English"));
        assertTrue(systemPrompt.contains("Bahasa Melayu"));
    }

    @Test
    public void buildContextPrompt_includesUserAndEnvironmentalData() {
        UserProfile profile = new UserProfile("u123", "Test User", "asthma", Collections.emptyList(), 100, true, System.currentTimeMillis());
        AirQualityReading reading = new AirQualityReading(85, 28.5, 45.0, 0.4, System.currentTimeMillis(), false, Collections.emptyList());
        HazardReport report = new HazardReport("h1", "u123", "KK12", "smoke", "moderate", "Smoke reported near dining hall", null, 1, 0, false, System.currentTimeMillis(), System.currentTimeMillis());
        List<HazardReport> reports = Collections.singletonList(report);

        String contextPrompt = GeminiPromptBuilder.buildContextPrompt(profile, reading, reports, "Is it safe to exercise?");
        assertNotNull(contextPrompt);
        assertTrue(contextPrompt.contains("Test User"));
        assertTrue(contextPrompt.contains("asthma"));
        assertTrue(contextPrompt.contains("Current AQI: 85"));
        assertTrue(contextPrompt.contains("Is it safe to exercise?"));
    }
}
