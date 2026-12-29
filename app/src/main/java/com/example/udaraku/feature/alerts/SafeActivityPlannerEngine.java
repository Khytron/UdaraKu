package com.example.udaraku.feature.alerts;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;

import com.example.udaraku.R;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.AqiCategory;
import com.example.udaraku.core.model.HourlyForecastPoint;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;

import java.util.List;

/**
 * Pure Java rule-based Safe Activity Planner for Universiti Malaya campus activities.
 * Combines live AQI, activity exertion level, and user respiratory sensitivity to recommend
 * safe outdoor plans or indoor UM alternatives.
 */
public final class SafeActivityPlannerEngine {

    private SafeActivityPlannerEngine() {
    }

    public enum CampusActivity {
        JOGGING("Jogging / Running", 20, UmZone.TASIK_VARSITI),
        OUTDOOR_SPORTS("Outdoor Sports", 20, UmZone.UM_SPORT_CENTRE),
        CYCLING("Cycling / Commute", 10, UmZone.KOMPLEKS_PERDANASISWA),
        WALKING_TO_CLASS("Walking to Class", 10, UmZone.FSKTM),
        OUTDOOR_STUDY("Outdoor Study / Break", 0, UmZone.MAIN_LIBRARY);

        private final String displayName;
        private final int exertionPenalty;
        private final UmZone defaultZone;

        CampusActivity(@NonNull String displayName, int exertionPenalty, @NonNull UmZone defaultZone) {
            this.displayName = displayName;
            this.exertionPenalty = exertionPenalty;
            this.defaultZone = defaultZone;
        }

        @NonNull
        public String getDisplayName() {
            return displayName;
        }

        public int getExertionPenalty() {
            return exertionPenalty;
        }

        @NonNull
        public UmZone getDefaultZone() {
            return defaultZone;
        }
    }

    public enum SafetyVerdict {
        SAFE_OUTDOORS("Safe Outdoors", R.color.aqi_good, R.color.aqi_good_bg),
        CAUTION("Caution — Modify Plan", R.color.aqi_moderate, R.color.aqi_moderate_bg),
        MOVE_INDOORS("Move Indoors Recommended", R.color.aqi_usg, R.color.aqi_usg_bg),
        STAY_INDOORS("Stay Indoors — High Risk", R.color.aqi_unhealthy, R.color.aqi_unhealthy_bg);

        private final String label;
        private final int textColorRes;
        private final int backgroundColorRes;

        SafetyVerdict(@NonNull String label,
                      @ColorRes int textColorRes,
                      @ColorRes int backgroundColorRes) {
            this.label = label;
            this.textColorRes = textColorRes;
            this.backgroundColorRes = backgroundColorRes;
        }

        @NonNull
        public String getLabel() {
            return label;
        }

        @ColorRes
        public int getTextColorRes() {
            return textColorRes;
        }

        @ColorRes
        public int getBackgroundColorRes() {
            return backgroundColorRes;
        }
    }

    public static final class ActivityRecommendation {
        private final SafetyVerdict verdict;
        private final String headline;
        private final String recommendedLocation;
        private final String indoorAlternative;
        private final String precautionNote;
        private final String bestWindowSummary;
        private final int effectiveAqi;
        private final CampusActivity activity;
        private final UmZone zone;
        private final SensitivityLevel sensitivity;

        public ActivityRecommendation(@NonNull SafetyVerdict verdict,
                                      @NonNull String headline,
                                      @NonNull String recommendedLocation,
                                      @NonNull String indoorAlternative,
                                      @NonNull String precautionNote,
                                      @NonNull String bestWindowSummary,
                                      int effectiveAqi,
                                      @NonNull CampusActivity activity,
                                      @NonNull UmZone zone,
                                      @NonNull SensitivityLevel sensitivity) {
            this.verdict = verdict;
            this.headline = headline;
            this.recommendedLocation = recommendedLocation;
            this.indoorAlternative = indoorAlternative;
            this.precautionNote = precautionNote;
            this.bestWindowSummary = bestWindowSummary;
            this.effectiveAqi = effectiveAqi;
            this.activity = activity;
            this.zone = zone;
            this.sensitivity = sensitivity;
        }

        @NonNull
        public SafetyVerdict getVerdict() {
            return verdict;
        }

        @NonNull
        public String getHeadline() {
            return headline;
        }

        @NonNull
        public String getRecommendedLocation() {
            return recommendedLocation;
        }

        @NonNull
        public String getIndoorAlternative() {
            return indoorAlternative;
        }

        @NonNull
        public String getPrecautionNote() {
            return precautionNote;
        }

        @NonNull
        public String getBestWindowSummary() {
            return bestWindowSummary;
        }

        public int getEffectiveAqi() {
            return effectiveAqi;
        }

        @NonNull
        public CampusActivity getActivity() {
            return activity;
        }

        @NonNull
        public UmZone getZone() {
            return zone;
        }

        @NonNull
        public SensitivityLevel getSensitivity() {
            return sensitivity;
        }
    }

    @NonNull
    public static ActivityRecommendation evaluate(@NonNull CampusActivity activity,
                                                    @NonNull UmZone zone,
                                                    @NonNull AirQualityReading reading,
                                                    @NonNull SensitivityLevel sensitivity) {
        int sensitivityPenalty = getSensitivityPenalty(sensitivity);
        int adjustedScore = reading.getAqi() + activity.getExertionPenalty() + sensitivityPenalty;

        SafetyVerdict verdict;
        String headline;
        String recommendedLocation;

        if (adjustedScore <= 65) {
            verdict = SafetyVerdict.SAFE_OUTDOORS;
            headline = activity.getDisplayName() + " looks safe outdoors at " + zone.getDisplayName() + ".";
            recommendedLocation = zone.getDisplayName() + " (Outdoor)";
        } else if (adjustedScore <= 105) {
            verdict = SafetyVerdict.CAUTION;
            headline = "Shorten duration or lower intensity for " + activity.getDisplayName()
                    + " around " + zone.getDisplayName() + ".";
            recommendedLocation = zone.getDisplayName() + " (or " + zone.getIndoorAlternative() + ")";
        } else if (adjustedScore <= 155) {
            verdict = SafetyVerdict.MOVE_INDOORS;
            headline = "Swap " + activity.getDisplayName() + " at " + zone.getDisplayName()
                    + " for an indoor UM venue.";
            recommendedLocation = zone.getIndoorAlternative() + " (Indoor alternative)";
        } else {
            verdict = SafetyVerdict.STAY_INDOORS;
            headline = "Avoid outdoor " + activity.getDisplayName().toLowerCase()
                    + " right now; stay indoors.";
            recommendedLocation = zone.getIndoorAlternative() + " (Air-conditioned / sheltered)";
        }

        String precautionNote = buildPrecautionNote(reading.getAqi(), sensitivity, verdict);
        String bestWindowSummary = findBestWindowSummary(reading.getHourlyForecast());

        return new ActivityRecommendation(
                verdict,
                headline,
                recommendedLocation,
                zone.getIndoorAlternative(),
                precautionNote,
                bestWindowSummary,
                adjustedScore,
                activity,
                zone,
                sensitivity
        );
    }

    private static int getSensitivityPenalty(@NonNull SensitivityLevel sensitivity) {
        switch (sensitivity) {
            case ASTHMA:
                return 35;
            case SINUS:
            case DUST_SENSITIVE:
                return 20;
            case NORMAL:
            default:
                return 0;
        }
    }

    @NonNull
    private static String buildPrecautionNote(int rawAqi,
                                              @NonNull SensitivityLevel sensitivity,
                                              @NonNull SafetyVerdict verdict) {
        String base = sensitivity.getGuidance();
        if (sensitivity == SensitivityLevel.ASTHMA && verdict != SafetyVerdict.SAFE_OUTDOORS) {
            return base + " Keep your reliever inhaler accessible and avoid peak traffic routes.";
        }
        if (verdict == SafetyVerdict.STAY_INDOORS || rawAqi > 150) {
            return base + " Wear a well-fitted KN95/N95 mask if you must commute between classes.";
        }
        if (verdict == SafetyVerdict.MOVE_INDOORS) {
            return base + " Consider wearing a mask outdoors and hydrate regularly.";
        }
        return base + " Current campus band: " + AqiCategory.fromAqi(rawAqi).getLabel() + ".";
    }

    @NonNull
    public static String findBestWindowSummary(List<HourlyForecastPoint> forecast) {
        if (forecast == null || forecast.isEmpty()) {
            return "Hourly forecast unavailable yet — refresh live AQI for cleaner time windows.";
        }
        HourlyForecastPoint cleanest = forecast.get(0);
        for (int i = 1; i < forecast.size(); i++) {
            HourlyForecastPoint candidate = forecast.get(i);
            if (candidate.getAqi() < cleanest.getAqi()) {
                cleanest = candidate;
            }
        }
        AqiCategory category = AqiCategory.fromAqi(cleanest.getAqi());
        return "Cleanest window: " + cleanest.getTimeIso()
                + " (AQI " + cleanest.getAqi() + " • " + category.getLabel() + ")";
    }
}
