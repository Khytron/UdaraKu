package com.example.udaraku.core.data.stub;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.data.AirQualityProvider;
import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.HazardReportProvider;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.HourlyForecastPoint;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Safe in-memory stub provider for the project skeleton.
 * Lets all 6 teammates build, run, and test their slices independently before Firebase and REST
 * implementations are wired into ServiceLocator.
 */
public class StubCoreDataProvider
        implements AuthProfileProvider, AirQualityProvider, HazardReportProvider {

    private final UserProfile stubProfile;
    private final AirQualityReading stubReading;
    private final List<HazardReport> stubReports;

    public StubCoreDataProvider() {
        long now = System.currentTimeMillis();

        stubProfile = new UserProfile(
                "stub-um-student-001",
                "UM Student (Demo)",
                SensitivityLevel.NORMAL.getId(),
                Arrays.asList(UmZone.FSKTM.getId(), UmZone.KK12.getId(), UmZone.MAIN_LIBRARY.getId()),
                SensitivityLevel.NORMAL.getRecommendedAqiThreshold(),
                true,
                now
        );

        List<HourlyForecastPoint> hourly = Arrays.asList(
                new HourlyForecastPoint("08:00", 48, 11.4, 21.0, 38.0),
                new HourlyForecastPoint("10:00", 62, 17.2, 29.5, 44.0),
                new HourlyForecastPoint("12:00", 78, 24.5, 39.0, 56.0),
                new HourlyForecastPoint("14:00", 85, 27.8, 42.1, 63.0),
                new HourlyForecastPoint("16:00", 72, 21.0, 33.4, 52.0)
        );
        stubReading = new AirQualityReading(62, 17.2, 29.5, 44.0, now, true, hourly);

        stubReports = new ArrayList<>();
        stubReports.add(new HazardReport(
                "stub-report-1",
                "stub-um-student-001",
                UmZone.FSKTM.getId(),
                HazardCategory.TRAFFIC_EXHAUST.getId(),
                HazardSeverity.MODERATE.getId(),
                "Sample stub report: heavy bus exhaust near FSKTM drop-off.",
                null,
                3,
                0,
                false,
                now - 3_600_000L,
                now - 3_600_000L
        ));
        stubReports.add(new HazardReport(
                "stub-report-2",
                "stub-um-student-002",
                UmZone.TASIK_VARSITI.getId(),
                HazardCategory.HAZE_SMOKE.getId(),
                HazardSeverity.LOW.getId(),
                "Sample stub report: light haze visible over Tasik Varsiti.",
                null,
                1,
                0,
                false,
                now - 7_200_000L,
                now - 7_200_000L
        ));
    }

    @Override
    public boolean isSignedIn() {
        return false;
    }

    @Nullable
    @Override
    public String getCurrentUid() {
        return stubProfile.getUid();
    }

    @NonNull
    @Override
    public UserProfile getCachedProfile() {
        return stubProfile;
    }

    @Override
    public void fetchUserProfile(@NonNull DataCallback<UserProfile> callback) {
        callback.onSuccess(stubProfile);
    }

    @NonNull
    @Override
    public AirQualityReading getLatestCachedReading() {
        return stubReading;
    }

    @Override
    public void fetchLiveAirQuality(@NonNull DataCallback<AirQualityReading> callback) {
        callback.onSuccess(stubReading);
    }

    @Override
    public void fetchRecentReports(@NonNull DataCallback<List<HazardReport>> callback) {
        callback.onSuccess(new ArrayList<>(stubReports));
    }

    @Override
    public void fetchReportsByZone(@NonNull String zoneId, @NonNull DataCallback<List<HazardReport>> callback) {
        List<HazardReport> filtered = new ArrayList<>();
        for (HazardReport report : stubReports) {
            if (zoneId.equalsIgnoreCase(report.getZoneId())) {
                filtered.add(report);
            }
        }
        callback.onSuccess(filtered);
    }
}
