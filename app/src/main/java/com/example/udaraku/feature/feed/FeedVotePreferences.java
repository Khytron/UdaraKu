package com.example.udaraku.feature.feed;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Manages persistent user vote history (confirmations & cleared votes) per report ID
 * to prevent duplicate spamming from a single device/user.
 */
public class FeedVotePreferences {

    private static final String PREFS_NAME = "udaraku_feed_votes";
    private static final String KEY_CONFIRMED_REPORTS = "confirmed_report_ids";
    private static final String KEY_CLEARED_REPORTS = "cleared_report_ids";

    private final SharedPreferences preferences;
    private final Set<String> memoryConfirmed = new HashSet<>();
    private final Set<String> memoryCleared = new HashSet<>();

    public FeedVotePreferences(@Nullable Context context) {
        if (context != null) {
            this.preferences = context.getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        } else {
            this.preferences = null;
        }
    }

    public boolean hasUserConfirmed(@NonNull String reportId) {
        if (preferences != null) {
            Set<String> confirmed = preferences.getStringSet(KEY_CONFIRMED_REPORTS, new HashSet<>());
            return confirmed != null && confirmed.contains(reportId);
        }
        return memoryConfirmed.contains(reportId);
    }

    public void recordUserConfirm(@NonNull String reportId) {
        if (preferences != null) {
            Set<String> confirmed = new HashSet<>(
                    preferences.getStringSet(KEY_CONFIRMED_REPORTS, new HashSet<>()));
            confirmed.add(reportId);
            preferences.edit().putStringSet(KEY_CONFIRMED_REPORTS, confirmed).apply();
        } else {
            memoryConfirmed.add(reportId);
        }
    }

    public boolean hasUserCleared(@NonNull String reportId) {
        if (preferences != null) {
            Set<String> cleared = preferences.getStringSet(KEY_CLEARED_REPORTS, new HashSet<>());
            return cleared != null && cleared.contains(reportId);
        }
        return memoryCleared.contains(reportId);
    }

    public void recordUserClear(@NonNull String reportId) {
        if (preferences != null) {
            Set<String> cleared = new HashSet<>(
                    preferences.getStringSet(KEY_CLEARED_REPORTS, new HashSet<>()));
            cleared.add(reportId);
            preferences.edit().putStringSet(KEY_CLEARED_REPORTS, cleared).apply();
        } else {
            memoryCleared.add(reportId);
        }
    }
}
