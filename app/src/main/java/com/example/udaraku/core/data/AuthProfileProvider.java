package com.example.udaraku.core.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.model.UserProfile;

/**
 * Cross-module contract owned by feature/auth.
 * Other slices (Alerts, AI Chat, Report) read the signed-in user's sensitivity and saved zones
 * through this interface without exposing private email credentials.
 */
public interface AuthProfileProvider {
    boolean isSignedIn();

    @Nullable
    String getCurrentUid();

    @NonNull
    UserProfile getCachedProfile();

    void fetchUserProfile(@NonNull DataCallback<UserProfile> callback);
}
