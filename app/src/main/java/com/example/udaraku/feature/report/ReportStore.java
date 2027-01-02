package com.example.udaraku.feature.report;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.model.HazardReport;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Cloud Firestore storage for hazard reports under {@code hazard_reports}. */
class ReportStore {

    private final CollectionReference collection;

    ReportStore() {
        this.collection = FirebaseFirestore.getInstance()
                .collection(AppConstants.COLLECTION_HAZARD_REPORTS);
    }

    /** Creates or overwrites the report with this id in Firestore. */
    void save(@NonNull HazardReport report, @NonNull DataCallback<Void> callback) {
        collection.document(report.getId())
                .set(report)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(messageOf(e)));
    }

    /** Deletes the report with this id from Firestore. */
    void delete(@NonNull String id, @NonNull DataCallback<Void> callback) {
        collection.document(id)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(messageOf(e)));
    }

    void find(@NonNull String id, @NonNull DataCallback<HazardReport> callback) {
        collection.document(id)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onError("Report not found");
                        return;
                    }
                    HazardReport report = toReport(doc);
                    if (report == null) {
                        callback.onError("Could not parse report");
                        return;
                    }
                    callback.onSuccess(report);
                })
                .addOnFailureListener(e -> callback.onError(messageOf(e)));
    }

    /** This user's reports, sorted client-side most recently updated first (no composite index needed). */
    void findByAuthor(@Nullable String uid, @NonNull DataCallback<List<HazardReport>> callback) {
        if (uid == null) {
            callback.onSuccess(Collections.emptyList());
            return;
        }
        collection.whereEqualTo("authorUid", uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<HazardReport> mine = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        HazardReport report = toReport(doc);
                        if (report != null) {
                            mine.add(report);
                        }
                    }
                    mine.sort((a, b) -> Long.compare(b.getUpdatedAtMillis(), a.getUpdatedAtMillis()));
                    callback.onSuccess(mine);
                })
                .addOnFailureListener(e -> callback.onError(messageOf(e)));
    }

    @Nullable
    private static HazardReport toReport(@NonNull DocumentSnapshot doc) {
        HazardReport report = doc.toObject(HazardReport.class);
        if (report != null && (report.getId() == null || report.getId().isEmpty())) {
            report.setId(doc.getId());
        }
        return report;
    }

    @NonNull
    private static String messageOf(@NonNull Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
