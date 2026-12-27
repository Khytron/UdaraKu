package com.example.udaraku.core.model;

/**
 * Firestore-compatible POJO representing a crowdsourced UM campus air hazard report.
 * Owned by feature/report (create, edit, delete) and read/verified by feature/feed, feature/alerts, and feature/ai-chat.
 */
public class HazardReport {
    private String id;
    private String authorUid;
    private String zoneId;
    private String categoryId;
    private String severityId;
    private String note;
    private String photoBase64;
    private int confirmCount;
    private int clearedCount;
    private boolean cleared;
    private long createdAtMillis;
    private long updatedAtMillis;

    public HazardReport() {
        // Required empty constructor for Firestore deserialization
    }

    public HazardReport(String id, String authorUid, String zoneId, String categoryId,
                        String severityId, String note, String photoBase64,
                        int confirmCount, int clearedCount, boolean cleared,
                        long createdAtMillis, long updatedAtMillis) {
        this.id = id;
        this.authorUid = authorUid;
        this.zoneId = zoneId;
        this.categoryId = categoryId;
        this.severityId = severityId;
        this.note = note;
        this.photoBase64 = photoBase64;
        this.confirmCount = confirmCount;
        this.clearedCount = clearedCount;
        this.cleared = cleared;
        this.createdAtMillis = createdAtMillis;
        this.updatedAtMillis = updatedAtMillis;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAuthorUid() {
        return authorUid;
    }

    public void setAuthorUid(String authorUid) {
        this.authorUid = authorUid;
    }

    public String getZoneId() {
        return zoneId;
    }

    public void setZoneId(String zoneId) {
        this.zoneId = zoneId;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getSeverityId() {
        return severityId;
    }

    public void setSeverityId(String severityId) {
        this.severityId = severityId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getPhotoBase64() {
        return photoBase64;
    }

    public void setPhotoBase64(String photoBase64) {
        this.photoBase64 = photoBase64;
    }

    public int getConfirmCount() {
        return confirmCount;
    }

    public void setConfirmCount(int confirmCount) {
        this.confirmCount = confirmCount;
    }

    public int getClearedCount() {
        return clearedCount;
    }

    public void setClearedCount(int clearedCount) {
        this.clearedCount = clearedCount;
    }

    public boolean isCleared() {
        return cleared;
    }

    public void setCleared(boolean cleared) {
        this.cleared = cleared;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
        this.createdAtMillis = createdAtMillis;
    }

    public long getUpdatedAtMillis() {
        return updatedAtMillis;
    }

    public void setUpdatedAtMillis(long updatedAtMillis) {
        this.updatedAtMillis = updatedAtMillis;
    }
}
