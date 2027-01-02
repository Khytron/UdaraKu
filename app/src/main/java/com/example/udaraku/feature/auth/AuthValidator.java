package com.example.udaraku.feature.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure Java validation, hashing, and private profile builder for {@code feature/auth}.
 * Free of Android framework and org.json dependencies so JVM unit tests run directly.
 */
public final class AuthValidator {

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_NAME_LENGTH = 2;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private AuthValidator() {
    }

    public static boolean isValidEmail(@Nullable String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim();
        return !trimmed.isEmpty() && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isSiswaMail(@Nullable String email) {
        if (!isValidEmail(email)) {
            return false;
        }
        String normalized = normalizeEmail(email);
        return normalized.endsWith("@siswa.um.edu.my") || normalized.endsWith("@um.edu.my");
    }

    public static boolean isValidPassword(@Nullable String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    public static boolean isValidDisplayName(@Nullable String displayName) {
        return displayName != null && displayName.trim().length() >= MIN_NAME_LENGTH;
    }

    @NonNull
    public static String normalizeEmail(@NonNull String email) {
        return email.trim().toLowerCase(Locale.US);
    }

    @NonNull
    public static String sha256Hex(@NonNull String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format(Locale.US, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Builds a private {@link UserProfile} without storing email, ensuring sensitivity defaults
     * and deduplicated valid UM zone IDs.
     */
    @NonNull
    public static UserProfile buildPrivateProfile(@NonNull String uid,
                                                  @NonNull String displayName,
                                                  @NonNull SensitivityLevel sensitivity,
                                                  @Nullable List<String> savedZoneIds,
                                                  long nowMillis) {
        Set<String> dedupedZones = new LinkedHashSet<>();
        if (savedZoneIds != null) {
            for (String zoneId : savedZoneIds) {
                if (zoneId != null && !zoneId.trim().isEmpty()) {
                    dedupedZones.add(UmZone.fromId(zoneId).getId());
                }
            }
        }
        return new UserProfile(
                uid,
                displayName.trim(),
                sensitivity.getId(),
                new ArrayList<>(dedupedZones),
                sensitivity.getRecommendedAqiThreshold(),
                true,
                nowMillis
        );
    }
}
