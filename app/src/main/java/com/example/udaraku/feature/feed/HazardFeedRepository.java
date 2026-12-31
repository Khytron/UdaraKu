package com.example.udaraku.feature.feed;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.HazardReportProvider;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * {@link HazardReportProvider} backed by the shared {@code "report_store"} SharedPreferences
 * namespace (identical JSON schema to {@code feature/report}) plus per-device vote tracking.
 * Seeds 4 realistic UM campus hazard reports on first run so the live feed is immediately usable.
 */
public class HazardFeedRepository implements HazardReportProvider {

    private static final String PREFS_REPORTS = "report_store";
    private static final String PREFS_VOTES = "udaraku_feed_votes";
    private static final String KEY_SEEDED = "initial_seed_done";
    private static final String KEY_CONFIRMED_IDS = "confirmed_ids";
    private static final String KEY_CLEARED_IDS = "cleared_ids";

    private final SharedPreferences reportsPrefs;
    private final SharedPreferences votesPrefs;

    public HazardFeedRepository(@NonNull Context context) {
        Context app = context.getApplicationContext();
        this.reportsPrefs = app.getSharedPreferences(PREFS_REPORTS, Context.MODE_PRIVATE);
        this.votesPrefs = app.getSharedPreferences(PREFS_VOTES, Context.MODE_PRIVATE);
        seedIfEmpty();
    }

    @Override
    public void fetchRecentReports(@NonNull DataCallback<List<HazardReport>> callback) {
        callback.onSuccess(getAllReports());
    }

    @Override
    public void fetchReportsByZone(@NonNull String zoneId,
                                   @NonNull DataCallback<List<HazardReport>> callback) {
        List<HazardReport> filtered = new ArrayList<>();
        for (HazardReport report : getAllReports()) {
            if (zoneId.equalsIgnoreCase(report.getZoneId())) {
                filtered.add(report);
            }
        }
        callback.onSuccess(filtered);
    }

    @NonNull
    public List<HazardReport> getAllReports() {
        List<HazardReport> result = new ArrayList<>();
        for (String key : reportsPrefs.getAll().keySet()) {
            HazardReport r = readReport(key);
            if (r != null) {
                result.add(r);
            }
        }
        result.sort((a, b) -> Long.compare(b.getUpdatedAtMillis(), a.getUpdatedAtMillis()));
        return result;
    }

    @Nullable
    public HazardReport findById(@NonNull String id) {
        return readReport(id);
    }

    public boolean hasUserConfirmed(@NonNull String id) {
        return getVoteSet(KEY_CONFIRMED_IDS).contains(id);
    }

    public boolean hasUserMarkedCleared(@NonNull String id) {
        return getVoteSet(KEY_CLEARED_IDS).contains(id);
    }

    @Nullable
    public HazardReport toggleConfirm(@NonNull String id) {
        HazardReport report = readReport(id);
        if (report == null) return null;

        Set<String> confirmed = new HashSet<>(getVoteSet(KEY_CONFIRMED_IDS));
        boolean wasConfirmed = confirmed.contains(id);
        FeedFilterEngine.applyConfirmToggle(report, wasConfirmed);
        if (wasConfirmed) {
            confirmed.remove(id);
        } else {
            confirmed.add(id);
        }
        saveVoteSet(KEY_CONFIRMED_IDS, confirmed);
        writeReport(report);
        return report;
    }

    @Nullable
    public HazardReport toggleMarkCleared(@NonNull String id) {
        HazardReport report = readReport(id);
        if (report == null) return null;

        Set<String> cleared = new HashSet<>(getVoteSet(KEY_CLEARED_IDS));
        boolean wasCleared = cleared.contains(id);
        FeedFilterEngine.applyClearedToggle(report, wasCleared);
        if (wasCleared) {
            cleared.remove(id);
        } else {
            cleared.add(id);
        }
        saveVoteSet(KEY_CLEARED_IDS, cleared);
        writeReport(report);
        return report;
    }

    @Nullable
    public static Bitmap decodeThumbnail(@Nullable String base64) {
        if (base64 == null || base64.trim().isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (Exception e) {
            return null;
        }
    }

    private void seedIfEmpty() {
        if (votesPrefs.getBoolean(KEY_SEEDED, false) || !reportsPrefs.getAll().isEmpty()) {
            votesPrefs.edit().putBoolean(KEY_SEEDED, true).apply();
            return;
        }
        long now = System.currentTimeMillis();
        long hour = 3_600_000L;

        writeReport(new HazardReport(
                "seed-fsktm-exhaust",
                "seed-student-01",
                UmZone.FSKTM.getId(),
                HazardCategory.TRAFFIC_EXHAUST.getId(),
                HazardSeverity.MODERATE.getId(),
                "Heavy shuttle bus idling and exhaust fumes near FSKTM drop-off bay.",
                null,
                5,
                0,
                false,
                now - 2 * hour,
                now - hour
        ));
        writeReport(new HazardReport(
                "seed-tasik-haze",
                "seed-student-02",
                UmZone.TASIK_VARSITI.getId(),
                HazardCategory.HAZE_SMOKE.getId(),
                HazardSeverity.LOW.getId(),
                "Light afternoon haze reducing visibility across Tasik Varsiti jogging track.",
                null,
                3,
                1,
                false,
                now - 6 * hour,
                now - 5 * hour
        ));
        writeReport(new HazardReport(
                "seed-kk12-dust",
                "seed-student-03",
                UmZone.KK12.getId(),
                HazardCategory.CONSTRUCTION_DUST.getId(),
                HazardSeverity.HIGH.getId(),
                "Strong dust clouds drifting past KK12 walkway from nearby road maintenance.",
                null,
                7,
                0,
                false,
                now - 10 * hour,
                now - 8 * hour
        ));
        writeReport(new HazardReport(
                "seed-kps-burning",
                "seed-student-04",
                UmZone.KOMPLEKS_PERDANASISWA.getId(),
                HazardCategory.OPEN_BURNING.getId(),
                HazardSeverity.MODERATE.getId(),
                "Brief burning smell behind KPS carpark earlier today; now dissipating.",
                null,
                2,
                3,
                true,
                now - 36 * hour,
                now - 24 * hour
        ));

        votesPrefs.edit().putBoolean(KEY_SEEDED, true).apply();
    }

    @Nullable
    private HazardReport readReport(@NonNull String id) {
        String raw = reportsPrefs.getString(id, null);
        if (raw == null) return null;
        try {
            JSONObject o = new JSONObject(raw);
            String photo = o.optString("photoBase64", "");
            return new HazardReport(
                    o.getString("id"),
                    o.getString("authorUid"),
                    o.getString("zoneId"),
                    o.getString("categoryId"),
                    o.getString("severityId"),
                    o.getString("note"),
                    photo.isEmpty() ? null : photo,
                    o.optInt("confirmCount", 0),
                    o.optInt("clearedCount", 0),
                    o.optBoolean("cleared", false),
                    o.getLong("createdAt"),
                    o.getLong("updatedAt")
            );
        } catch (JSONException e) {
            return null;
        }
    }

    private void writeReport(@NonNull HazardReport r) {
        try {
            JSONObject o = new JSONObject()
                    .put("id", r.getId())
                    .put("authorUid", r.getAuthorUid())
                    .put("zoneId", r.getZoneId())
                    .put("categoryId", r.getCategoryId())
                    .put("severityId", r.getSeverityId())
                    .put("note", r.getNote())
                    .put("photoBase64", r.getPhotoBase64() == null ? "" : r.getPhotoBase64())
                    .put("confirmCount", r.getConfirmCount())
                    .put("clearedCount", r.getClearedCount())
                    .put("cleared", r.isCleared())
                    .put("createdAt", r.getCreatedAtMillis())
                    .put("updatedAt", r.getUpdatedAtMillis());
            reportsPrefs.edit().putString(r.getId(), o.toString()).commit();
        } catch (JSONException ignored) {
            // Skip invalid report
        }
    }

    @NonNull
    private Set<String> getVoteSet(@NonNull String key) {
        return votesPrefs.getStringSet(key, new HashSet<>());
    }

    private void saveVoteSet(@NonNull String key, @NonNull Set<String> values) {
        votesPrefs.edit().putStringSet(key, values).apply();
    }
}
