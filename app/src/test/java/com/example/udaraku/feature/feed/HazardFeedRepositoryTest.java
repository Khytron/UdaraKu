package com.example.udaraku.feature.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.udaraku.core.data.DataCallback;

import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class HazardFeedRepositoryTest {

    private FeedVotePreferences votePreferences;
    private HazardFeedRepository repository;

    @Before
    public void setUp() {
        votePreferences = new FeedVotePreferences(null);
        repository = new HazardFeedRepository(votePreferences);
    }

    @Test
    public void confirmReport_firstTime_succeeds() {
        AtomicBoolean success = new AtomicBoolean(false);
        repository.confirmReport("report-1", new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {
                success.set(true);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                // Fail
            }
        });
        assertTrue(success.get());
    }

    @Test
    public void confirmReport_secondTime_failsWithAlreadyConfirmed() {
        repository.confirmReport("report-1", new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {}
            @Override
            public void onError(@NonNull String errorMessage) {}
        });

        AtomicReference<String> error = new AtomicReference<>();
        repository.confirmReport("report-1", new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {}
            @Override
            public void onError(@NonNull String errorMessage) {
                error.set(errorMessage);
            }
        });
        assertEquals("ALREADY_CONFIRMED", error.get());
    }

    @Test
    public void markReportCleared_secondTime_failsWithAlreadyCleared() {
        repository.markReportCleared("report-1", new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {}
            @Override
            public void onError(@NonNull String errorMessage) {}
        });

        AtomicReference<String> error = new AtomicReference<>();
        repository.markReportCleared("report-1", new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull Void unused) {}
            @Override
            public void onError(@NonNull String errorMessage) {
                error.set(errorMessage);
            }
        });
        assertEquals("ALREADY_CLEARED", error.get());
    }
}
