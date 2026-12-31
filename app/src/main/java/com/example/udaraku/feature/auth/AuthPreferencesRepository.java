package com.example.udaraku.feature.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Local SharedPreferences-backed {@link AuthProfileProvider} implementing login, registration,
 * password reset, session persistence, and private health profile storage without exposing emails.
 *
 * <p>Drop-in contract ready to be backed by Firebase Auth + Firestore once {@code google-services.json}
 * is added to the project.
 */
public class AuthPreferencesRepository implements AuthProfileProvider {

    private static final String PREFS_NAME = "udaraku_auth_prefs";
    private static final String KEY_ACCOUNTS_JSON = "accounts_json";
    private static final String KEY_ACTIVE_UID = "active_uid";
    private static final String KEY_PROFILE_PREFIX = "profile_";

    private static final String DEMO_UID = "demo-um-student-001";
    private static final String DEMO_NAME = "UM Student (Demo)";

    private final SharedPreferences prefs;

    public enum AuthResult {
        OK,
        INVALID_EMAIL,
        INVALID_PASSWORD,
        INVALID_NAME,
        ACCOUNT_EXISTS,
        INVALID_CREDENTIALS,
        ACCOUNT_NOT_FOUND,
        NOT_SIGNED_IN
    }

    public AuthPreferencesRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public boolean isSignedIn() {
        String uid = prefs.getString(KEY_ACTIVE_UID, null);
        return uid != null && !uid.isEmpty();
    }

    @Nullable
    @Override
    public String getCurrentUid() {
        String uid = prefs.getString(KEY_ACTIVE_UID, null);
        if (uid != null && !uid.isEmpty()) {
            return uid;
        }
        return DEMO_UID;
    }

    @NonNull
    @Override
    public UserProfile getCachedProfile() {
        String uid = getCurrentUid();
        if (uid == null) {
            return createDefaultProfile(DEMO_UID, DEMO_NAME);
        }
        UserProfile stored = readProfile(uid);
        return stored != null ? stored : createDefaultProfile(uid, DEMO_NAME);
    }

    @Override
    public void fetchUserProfile(@NonNull DataCallback<UserProfile> callback) {
        callback.onSuccess(getCachedProfile());
    }

    @NonNull
    public AuthResult register(@NonNull String displayName,
                               @NonNull String email,
                               @NonNull String password) {
        if (!AuthValidator.isValidDisplayName(displayName)) {
            return AuthResult.INVALID_NAME;
        }
        if (!AuthValidator.isValidEmail(email)) {
            return AuthResult.INVALID_EMAIL;
        }
        if (!AuthValidator.isValidPassword(password)) {
            return AuthResult.INVALID_PASSWORD;
        }

        String normalizedEmail = AuthValidator.normalizeEmail(email);
        JSONObject accounts = readAccountsObject();
        if (accounts.has(normalizedEmail)) {
            return AuthResult.ACCOUNT_EXISTS;
        }

        String uid = "um-" + UUID.randomUUID().toString();
        String passwordHash = AuthValidator.sha256Hex(password);
        try {
            JSONObject entry = new JSONObject()
                    .put("uid", uid)
                    .put("displayName", displayName.trim())
                    .put("passwordHash", passwordHash);
            accounts.put(normalizedEmail, entry);
            prefs.edit()
                    .putString(KEY_ACCOUNTS_JSON, accounts.toString())
                    .putString(KEY_ACTIVE_UID, uid)
                    .apply();
        } catch (JSONException e) {
            return AuthResult.INVALID_CREDENTIALS;
        }

        UserProfile initial = AuthValidator.buildPrivateProfile(
                uid,
                displayName.trim(),
                SensitivityLevel.NORMAL,
                Arrays.asList(UmZone.FSKTM.getId(), UmZone.MAIN_LIBRARY.getId()),
                System.currentTimeMillis()
        );
        writeProfile(initial);
        return AuthResult.OK;
    }

    @NonNull
    public AuthResult login(@NonNull String email, @NonNull String password) {
        if (!AuthValidator.isValidEmail(email)) {
            return AuthResult.INVALID_EMAIL;
        }
        if (!AuthValidator.isValidPassword(password)) {
            return AuthResult.INVALID_PASSWORD;
        }

        String normalizedEmail = AuthValidator.normalizeEmail(email);
        JSONObject accounts = readAccountsObject();
        JSONObject entry = accounts.optJSONObject(normalizedEmail);
        if (entry == null) {
            return AuthResult.INVALID_CREDENTIALS;
        }

        String expectedHash = entry.optString("passwordHash", "");
        String actualHash = AuthValidator.sha256Hex(password);
        if (!expectedHash.equals(actualHash)) {
            return AuthResult.INVALID_CREDENTIALS;
        }

        String uid = entry.optString("uid", "");
        String displayName = entry.optString("displayName", "UM Student");
        prefs.edit().putString(KEY_ACTIVE_UID, uid).apply();

        if (readProfile(uid) == null) {
            writeProfile(createDefaultProfile(uid, displayName));
        }
        return AuthResult.OK;
    }

    @NonNull
    public AuthResult resetPassword(@NonNull String email, @NonNull String newPassword) {
        if (!AuthValidator.isValidEmail(email)) {
            return AuthResult.INVALID_EMAIL;
        }
        if (!AuthValidator.isValidPassword(newPassword)) {
            return AuthResult.INVALID_PASSWORD;
        }

        String normalizedEmail = AuthValidator.normalizeEmail(email);
        JSONObject accounts = readAccountsObject();
        JSONObject entry = accounts.optJSONObject(normalizedEmail);
        if (entry == null) {
            return AuthResult.ACCOUNT_NOT_FOUND;
        }
        try {
            entry.put("passwordHash", AuthValidator.sha256Hex(newPassword));
            accounts.put(normalizedEmail, entry);
            prefs.edit().putString(KEY_ACCOUNTS_JSON, accounts.toString()).apply();
            return AuthResult.OK;
        } catch (JSONException e) {
            return AuthResult.INVALID_CREDENTIALS;
        }
    }

    public void signInDemoStudent() {
        prefs.edit().putString(KEY_ACTIVE_UID, DEMO_UID).apply();
        if (readProfile(DEMO_UID) == null) {
            writeProfile(createDefaultProfile(DEMO_UID, DEMO_NAME));
        }
    }

    public void signOut() {
        prefs.edit().remove(KEY_ACTIVE_UID).apply();
    }

    @NonNull
    public AuthResult saveProfile(@NonNull String displayName,
                                  @NonNull SensitivityLevel sensitivity,
                                  @NonNull List<String> savedZoneIds) {
        if (!isSignedIn()) {
            return AuthResult.NOT_SIGNED_IN;
        }
        if (!AuthValidator.isValidDisplayName(displayName)) {
            return AuthResult.INVALID_NAME;
        }
        String uid = prefs.getString(KEY_ACTIVE_UID, DEMO_UID);
        UserProfile profile = AuthValidator.buildPrivateProfile(
                uid, displayName, sensitivity, savedZoneIds, System.currentTimeMillis());
        writeProfile(profile);
        return AuthResult.OK;
    }

    @NonNull
    private JSONObject readAccountsObject() {
        String raw = prefs.getString(KEY_ACCOUNTS_JSON, "{}");
        try {
            return new JSONObject(raw);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    @Nullable
    private UserProfile readProfile(@NonNull String uid) {
        String raw = prefs.getString(KEY_PROFILE_PREFIX + uid, null);
        if (raw == null) {
            return null;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            List<String> zoneIds = new ArrayList<>();
            JSONArray zones = obj.optJSONArray("savedZoneIds");
            if (zones != null) {
                for (int i = 0; i < zones.length(); i++) {
                    zoneIds.add(zones.optString(i));
                }
            }
            SensitivityLevel level = SensitivityLevel.fromId(
                    obj.optString("sensitivityLevelId", SensitivityLevel.NORMAL.getId()));
            return new UserProfile(
                    obj.optString("uid", uid),
                    obj.optString("displayName", DEMO_NAME),
                    level.getId(),
                    zoneIds,
                    obj.optInt("aqiAlertThreshold", level.getRecommendedAqiThreshold()),
                    obj.optBoolean("alertsEnabled", true),
                    obj.optLong("updatedAtMillis", 0L)
            );
        } catch (JSONException e) {
            return null;
        }
    }

    private void writeProfile(@NonNull UserProfile profile) {
        JSONObject obj = new JSONObject();
        try {
            JSONArray zones = new JSONArray();
            for (String zoneId : profile.getSavedZoneIds()) {
                zones.put(zoneId);
            }
            obj.put("uid", profile.getUid());
            obj.put("displayName", profile.getDisplayName());
            obj.put("sensitivityLevelId", profile.getSensitivityLevelId());
            obj.put("savedZoneIds", zones);
            obj.put("aqiAlertThreshold", profile.getAqiAlertThreshold());
            obj.put("alertsEnabled", profile.isAlertsEnabled());
            obj.put("updatedAtMillis", profile.getUpdatedAtMillis());
            prefs.edit().putString(KEY_PROFILE_PREFIX + profile.getUid(), obj.toString()).apply();
        } catch (JSONException ignored) {
            // Skip invalid serialization
        }
    }

    @NonNull
    private static UserProfile createDefaultProfile(@NonNull String uid, @NonNull String name) {
        return AuthValidator.buildPrivateProfile(
                uid,
                name,
                SensitivityLevel.NORMAL,
                Arrays.asList(UmZone.FSKTM.getId(), UmZone.KK12.getId(), UmZone.MAIN_LIBRARY.getId()),
                System.currentTimeMillis()
        );
    }
}
