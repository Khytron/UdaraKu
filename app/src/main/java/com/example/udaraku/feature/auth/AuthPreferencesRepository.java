package com.example.udaraku.feature.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Firebase Authentication (Google / UM SiswaMail) + Cloud Firestore-backed
 * {@link AuthProfileProvider} with local SharedPreferences caching for offline resilience.
 *
 * <p>Stores private health profiles at {@code users/{uid}} strictly omitting student emails so
 * sensitivity levels and saved UM zones can be read safely across feature slices.
 */
public class AuthPreferencesRepository implements AuthProfileProvider {

    private static final String PREFS_NAME = "udaraku_auth_prefs";
    private static final String KEY_PROFILE_PREFIX = "profile_";

    private static final String GUEST_UID = "guest-um-student";
    private static final String GUEST_NAME = "Guest";
    private static final String DEFAULT_NAME = "UM Student";

    private final SharedPreferences prefs;
    private final FirebaseAuth firebaseAuth;
    private final FirebaseFirestore firestore;

    public enum AuthResult {
        OK,
        INVALID_NAME,
        INVALID_CREDENTIALS,
        NOT_SIGNED_IN,
        SISWAMAIL_REQUIRED,
        NETWORK_ERROR,
        ERROR
    }

    public interface AuthCallback {
        void onComplete(@NonNull AuthResult result, @Nullable String errorDetail);
    }

    public AuthPreferencesRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.firebaseAuth = FirebaseAuth.getInstance();
        this.firestore = FirebaseFirestore.getInstance();
    }

    @Override
    public boolean isSignedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    public boolean isCurrentUserSiswaMail() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && AuthValidator.isSiswaMail(user.getEmail());
    }

    public boolean isCurrentUserAnonymous() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && user.isAnonymous();
    }

    @Nullable
    @Override
    public String getCurrentUid() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? user.getUid() : GUEST_UID;
    }

    @NonNull
    @Override
    public UserProfile getCachedProfile() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        String uid = user != null ? user.getUid() : GUEST_UID;
        UserProfile stored = readProfile(uid);
        if (stored != null) {
            return stored;
        }
        return createDefaultProfile(uid, resolveFallbackName(user));
    }

    @Override
    public void fetchUserProfile(@NonNull DataCallback<UserProfile> callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            callback.onSuccess(getCachedProfile());
            return;
        }

        String uid = user.getUid();
        firestore.collection(AppConstants.COLLECTION_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        UserProfile profile = sanitizeFirestoreProfile(doc, uid, user);
                        writeProfile(profile);
                        callback.onSuccess(profile);
                    } else {
                        UserProfile defaultProfile =
                                createDefaultProfile(uid, resolveFallbackName(user));
                        writeProfile(defaultProfile);
                        firestore.collection(AppConstants.COLLECTION_USERS)
                                .document(uid)
                                .set(defaultProfile);
                        callback.onSuccess(defaultProfile);
                    }
                })
                .addOnFailureListener(e -> callback.onSuccess(getCachedProfile()));
    }

    /**
     * Exchanges a Google ID token from Credential Manager for a Firebase Auth session.
     * When {@code requireSiswaMail} is true, non-UM accounts are signed out immediately.
     */
    public void signInWithGoogleIdToken(@NonNull String idToken,
                                        boolean requireSiswaMail,
                                        @NonNull AuthCallback callback) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        callback.onComplete(AuthResult.ERROR, "Unable to retrieve user session.");
                        return;
                    }
                    if (requireSiswaMail && !AuthValidator.isSiswaMail(user.getEmail())) {
                        firebaseAuth.signOut();
                        callback.onComplete(AuthResult.SISWAMAIL_REQUIRED, null);
                        return;
                    }
                    fetchUserProfile(new DataCallback<UserProfile>() {
                        @Override
                        public void onSuccess(UserProfile data) {
                            callback.onComplete(AuthResult.OK, null);
                        }

                        @Override
                        public void onError(String message) {
                            callback.onComplete(AuthResult.OK, null);
                        }
                    });
                })
                .addOnFailureListener(e ->
                        callback.onComplete(mapFirebaseException(e), e.getLocalizedMessage()));
    }

    public void signInAsGuest(@NonNull AuthCallback callback) {
        firebaseAuth.signInAnonymously()
                .addOnSuccessListener(authResult -> fetchUserProfile(new DataCallback<UserProfile>() {
                    @Override
                    public void onSuccess(UserProfile data) {
                        callback.onComplete(AuthResult.OK, null);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onComplete(AuthResult.OK, null);
                    }
                }))
                .addOnFailureListener(e ->
                        callback.onComplete(mapFirebaseException(e), e.getLocalizedMessage()));
    }

    public void signOut() {
        firebaseAuth.signOut();
    }

    public void saveProfile(@NonNull String displayName,
                            @NonNull SensitivityLevel sensitivity,
                            @NonNull List<String> savedZoneIds,
                            @NonNull AuthCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            callback.onComplete(AuthResult.NOT_SIGNED_IN, null);
            return;
        }
        if (!AuthValidator.isValidDisplayName(displayName)) {
            callback.onComplete(AuthResult.INVALID_NAME, null);
            return;
        }

        String uid = user.getUid();
        UserProfile profile = AuthValidator.buildPrivateProfile(
                uid, displayName, sensitivity, savedZoneIds, System.currentTimeMillis());

        UserProfileChangeRequest nameUpdate = new UserProfileChangeRequest.Builder()
                .setDisplayName(profile.getDisplayName())
                .build();
        user.updateProfile(nameUpdate);

        // Cache locally immediately so offline usage reflects the latest preferences.
        writeProfile(profile);

        firestore.collection(AppConstants.COLLECTION_USERS)
                .document(uid)
                .set(profile)
                .addOnSuccessListener(unused -> callback.onComplete(AuthResult.OK, null))
                .addOnFailureListener(e -> {
                    AuthResult mapped = e instanceof FirebaseNetworkException
                            ? AuthResult.NETWORK_ERROR : AuthResult.ERROR;
                    callback.onComplete(mapped, e.getLocalizedMessage());
                });
    }

    @NonNull
    private UserProfile sanitizeFirestoreProfile(@NonNull DocumentSnapshot doc,
                                                 @NonNull String uid,
                                                 @NonNull FirebaseUser user) {
        UserProfile profile = doc.toObject(UserProfile.class);
        if (profile == null) {
            return createDefaultProfile(uid, resolveFallbackName(user));
        }
        profile.setUid(uid);
        if (profile.getDisplayName() == null || profile.getDisplayName().trim().isEmpty()) {
            profile.setDisplayName(resolveFallbackName(user));
        }
        SensitivityLevel level = SensitivityLevel.fromId(profile.getSensitivityLevelId());
        profile.setSensitivityLevelId(level.getId());
        if (profile.getSavedZoneIds() == null) {
            profile.setSavedZoneIds(new ArrayList<>());
        }
        if (profile.getAqiAlertThreshold() <= 0) {
            profile.setAqiAlertThreshold(level.getRecommendedAqiThreshold());
        }
        return profile;
    }

    @NonNull
    private static String resolveFallbackName(@Nullable FirebaseUser user) {
        if (user == null) {
            return DEFAULT_NAME;
        }
        String displayName = user.getDisplayName();
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName.trim();
        }
        return user.isAnonymous() ? GUEST_NAME : DEFAULT_NAME;
    }

    @NonNull
    private static AuthResult mapFirebaseException(@Nullable Exception e) {
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return AuthResult.INVALID_CREDENTIALS;
        }
        if (e instanceof FirebaseNetworkException) {
            return AuthResult.NETWORK_ERROR;
        }
        return AuthResult.ERROR;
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
                    obj.optString("displayName", DEFAULT_NAME),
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
