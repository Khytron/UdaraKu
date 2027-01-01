package com.example.udaraku.feature.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.HazardReportProvider;
import com.example.udaraku.core.data.stub.StubCoreDataProvider;
import com.example.udaraku.core.model.HazardReport;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Firestore-backed repository for live hazard reports with real-time snapshot listening,
 * report confirmation ("Still Happening"), mark cleared with auto-clear threshold enforcement,
 * and automatic stub fallback.
 */
public class HazardFeedRepository implements HazardReportProvider {

    private final CollectionReference collection;
    private final StubCoreDataProvider stubProvider;
    private final FeedVotePreferences votePreferences;
    private final List<HazardReport> localFallbackReports = new ArrayList<>();

    public HazardFeedRepository() {
        this(null);
    }

    public HazardFeedRepository(@Nullable FeedVotePreferences votePreferences) {
        this.votePreferences = votePreferences;
        CollectionReference col = null;
        try {
            col = FirebaseFirestore.getInstance()
                    .collection(AppConstants.COLLECTION_HAZARD_REPORTS);
        } catch (Exception ignored) {
            // Firebase not initialized
        }
        this.collection = col;
        this.stubProvider = new StubCoreDataProvider();
        this.stubProvider.fetchRecentReports(new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                localFallbackReports.addAll(reports);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                // Ignore
            }
        });
    }

    /**
     * Subscribes to real-time active hazard reports (`cleared == false`).
     * Falls back to local in-memory reports if Firestore fails or is unavailable.
     */
    public ListenerRegistration listenToActiveReports(@NonNull DataCallback<List<HazardReport>> callback) {
        if (collection == null) {
            callback.onSuccess(getFilteredLocalReports());
            return () -> {};
        }

        return collection.whereEqualTo("cleared", false)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        callback.onSuccess(getFilteredLocalReports());
                        return;
                    }

                    List<HazardReport> reports = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        HazardReport report = doc.toObject(HazardReport.class);
                        if (report != null) {
                            if (report.getId() == null || report.getId().isEmpty()) {
                                report.setId(doc.getId());
                            }
                            reports.add(report);
                        }
                    }

                    // Sync local cache
                    localFallbackReports.clear();
                    localFallbackReports.addAll(reports);

                    callback.onSuccess(reports);
                });
    }

    /**
     * Increments the "Still Happening" confirm count for a hazard report.
     */
    public void confirmReport(@NonNull String reportId, @NonNull DataCallback<Void> callback) {
        if (votePreferences != null && votePreferences.hasUserConfirmed(reportId)) {
            callback.onError("ALREADY_CONFIRMED");
            return;
        }
        if (votePreferences != null) {
            votePreferences.recordUserConfirm(reportId);
        }

        long now = System.currentTimeMillis();

        // Update local fallback copy first
        for (HazardReport r : localFallbackReports) {
            if (reportId.equalsIgnoreCase(r.getId())) {
                r.setConfirmCount(r.getConfirmCount() + 1);
                r.setUpdatedAtMillis(now);
                break;
            }
        }

        if (collection == null) {
            callback.onSuccess(null);
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("confirmCount", FieldValue.increment(1));
        updates.put("updatedAtMillis", now);

        collection.document(reportId)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> {
                    // Success for client resilience even if offline
                    callback.onSuccess(null);
                });
    }

    /**
     * Increments the cleared count for a hazard report.
     * Automatically sets `cleared = true` if the updated cleared count reaches `AUTO_CLEAR_THRESHOLD` (3).
     */
    public void markReportCleared(@NonNull String reportId, @NonNull DataCallback<Void> callback) {
        if (votePreferences != null && votePreferences.hasUserCleared(reportId)) {
            callback.onError("ALREADY_CLEARED");
            return;
        }
        if (votePreferences != null) {
            votePreferences.recordUserClear(reportId);
        }

        long now = System.currentTimeMillis();

        int currentClearedCount = 0;
        HazardReport target = null;
        for (HazardReport r : localFallbackReports) {
            if (reportId.equalsIgnoreCase(r.getId())) {
                target = r;
                currentClearedCount = r.getClearedCount();
                break;
            }
        }

        int newClearedCount = currentClearedCount + 1;
        boolean willAutoClear = HazardFeedFilterEngine.shouldAutoClear(newClearedCount);

        if (target != null) {
            target.setClearedCount(newClearedCount);
            if (willAutoClear) {
                target.setCleared(true);
            }
            target.setUpdatedAtMillis(now);
        }

        if (collection == null) {
            callback.onSuccess(null);
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("clearedCount", FieldValue.increment(1));
        if (willAutoClear) {
            updates.put("cleared", true);
        }
        updates.put("updatedAtMillis", now);

        collection.document(reportId)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onSuccess(null));
    }

    @Override
    public void fetchRecentReports(@NonNull DataCallback<List<HazardReport>> callback) {
        if (collection == null) {
            callback.onSuccess(getFilteredLocalReports());
            return;
        }
        collection.whereEqualTo("cleared", false)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<HazardReport> reports = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        HazardReport report = doc.toObject(HazardReport.class);
                        if (report != null) {
                            if (report.getId() == null || report.getId().isEmpty()) {
                                report.setId(doc.getId());
                            }
                            reports.add(report);
                        }
                    }
                    callback.onSuccess(reports);
                })
                .addOnFailureListener(e -> callback.onSuccess(getFilteredLocalReports()));
    }

    @Override
    public void fetchReportsByZone(@NonNull String zoneId, @NonNull DataCallback<List<HazardReport>> callback) {
        fetchRecentReports(new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                List<HazardReport> filtered = new ArrayList<>();
                for (HazardReport r : reports) {
                    if (zoneId.equalsIgnoreCase(r.getZoneId())) {
                        filtered.add(r);
                    }
                }
                callback.onSuccess(filtered);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                callback.onError(errorMessage);
            }
        });
    }

    private List<HazardReport> getFilteredLocalReports() {
        List<HazardReport> active = new ArrayList<>();
        for (HazardReport r : localFallbackReports) {
            if (!r.isCleared()) {
                active.add(r);
            }
        }
        return active;
    }
}
