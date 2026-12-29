package com.example.udaraku.feature.report;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.model.HazardReport;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Temporary on-device storage. Replace with Firestore once Firebase is set up. */
class ReportStore {
    private final SharedPreferences prefs;

    ReportStore(@NonNull Context context) {
        prefs = context.getSharedPreferences("report_store", Context.MODE_PRIVATE);
    }

    /** Creates or overwrites the report with this id. */
    boolean save(@NonNull HazardReport r) {
        try {
            JSONObject o = new JSONObject()
                    .put("id", r.getId())
                    .put("authorUid", r.getAuthorUid())
                    .put("zoneId", r.getZoneId())
                    .put("categoryId", r.getCategoryId())
                    .put("severityId", r.getSeverityId())
                    .put("note", r.getNote())
                    .put("createdAt", r.getCreatedAtMillis())
                    .put("updatedAt", r.getUpdatedAtMillis());
            return prefs.edit().putString(r.getId(), o.toString()).commit();
        } catch (JSONException e) {
            return false;
        }
    }

    @Nullable
    HazardReport find(@NonNull String id) {
        String json = prefs.getString(id, null);
        if (json == null) return null;
        try {
            JSONObject o = new JSONObject(json);
            return new HazardReport(o.getString("id"), o.getString("authorUid"),
                    o.getString("zoneId"), o.getString("categoryId"),
                    o.getString("severityId"), o.getString("note"), null, 0, 0, false,
                    o.getLong("createdAt"), o.getLong("updatedAt"));
        } catch (JSONException e) {
            return null;
        }
    }

    /** This user's reports, most recently updated first. */
    @NonNull
    List<HazardReport> findByAuthor(@Nullable String uid) {
        List<HazardReport> mine = new ArrayList<>();
        for (String id : prefs.getAll().keySet()) {
            HazardReport r = find(id);
            if (r != null && r.getAuthorUid().equals(uid)) mine.add(r);
        }
        mine.sort((a, b) -> Long.compare(b.getUpdatedAtMillis(), a.getUpdatedAtMillis()));
        return mine;
    }
}
