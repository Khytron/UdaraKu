package com.example.udaraku.feature.auth;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;
import com.example.udaraku.databinding.FragmentAuthProfileBinding;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Auth, Health Profile &amp; Saved Zones screen ({@code feature/auth}).
 * Uses passwordless Google / UM SiswaMail sign-in via AndroidX Credential Manager + Firebase Auth
 * and syncs private health profiles to Cloud Firestore {@code users/{uid}} without exposing emails.
 */
public class AuthProfileFragment extends Fragment {

    private static final String SISWAMAIL_DOMAIN = "siswa.um.edu.my";

    private FragmentAuthProfileBinding binding;
    private AuthPreferencesRepository authRepository;
    private CredentialManager credentialManager;

    private SensitivityLevel selectedSensitivity = SensitivityLevel.NORMAL;
    private final Set<String> selectedZoneIds = new LinkedHashSet<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAuthProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AuthProfileProvider existing = ServiceLocator.getAuthProfileProvider();
        if (existing instanceof AuthPreferencesRepository) {
            authRepository = (AuthPreferencesRepository) existing;
        } else {
            authRepository = new AuthPreferencesRepository(requireContext());
            ServiceLocator.setAuthProfileProvider(authRepository);
        }
        credentialManager = CredentialManager.create(requireContext());

        setupAuthFormListeners();
        setupProfileListeners();
        renderScreenState();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupAuthFormListeners() {
        binding.authBtnSiswamail.setOnClickListener(v -> startGoogleSignIn(true));
        binding.authBtnGoogle.setOnClickListener(v -> startGoogleSignIn(false));
        binding.authBtnGuest.setOnClickListener(v -> {
            setBusy(true);
            authRepository.signInAsGuest((result, errorDetail) -> {
                if (!isAdded() || binding == null) {
                    return;
                }
                setBusy(false);
                if (result == AuthPreferencesRepository.AuthResult.OK) {
                    renderScreenState();
                    showSnackbar(getString(R.string.auth_msg_guest_success));
                } else {
                    showAuthError(result, errorDetail);
                }
            });
        });
    }

    private void setupProfileListeners() {
        binding.authBtnSignOut.setOnClickListener(v -> handleSignOut());
        binding.authBtnSaveProfile.setOnClickListener(v -> handleSaveProfile());
    }

    private void setBusy(boolean busy) {
        if (binding == null) {
            return;
        }
        binding.authBtnSiswamail.setEnabled(!busy);
        binding.authBtnGoogle.setEnabled(!busy);
        binding.authBtnGuest.setEnabled(!busy);
        binding.authBtnSaveProfile.setEnabled(!busy);
        binding.authBtnSignOut.setEnabled(!busy);
    }

    private void startGoogleSignIn(boolean requireSiswaMail) {
        String webClientId = getString(R.string.default_web_client_id);
        GetSignInWithGoogleOption.Builder optionBuilder =
                new GetSignInWithGoogleOption.Builder(webClientId);
        if (requireSiswaMail) {
            optionBuilder.setHostedDomainFilter(SISWAMAIL_DOMAIN);
        }

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(optionBuilder.build())
                .build();

        setBusy(true);
        credentialManager.getCredentialAsync(
                requireActivity(),
                request,
                null,
                ContextCompat.getMainExecutor(requireContext()),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(@NonNull GetCredentialResponse response) {
                        if (!isAdded() || binding == null) {
                            return;
                        }
                        handleCredentialResponse(response, requireSiswaMail);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (!isAdded() || binding == null) {
                            return;
                        }
                        setBusy(false);
                        if (e instanceof GetCredentialCancellationException) {
                            return;
                        }
                        if (e instanceof NoCredentialException) {
                            showSnackbar(getString(requireSiswaMail
                                    ? R.string.auth_err_no_siswamail_account
                                    : R.string.auth_err_no_google_account));
                            return;
                        }
                        String detail = e.getLocalizedMessage() != null
                                ? e.getLocalizedMessage() : e.getClass().getSimpleName();
                        showSnackbar(getString(R.string.auth_err_generic, detail));
                    }
                }
        );
    }

    private void handleCredentialResponse(@NonNull GetCredentialResponse response,
                                          boolean requireSiswaMail) {
        Credential credential = response.getCredential();
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(
                credential.getType())) {
            setBusy(false);
            showSnackbar(getString(R.string.auth_err_generic, "Unexpected credential type."));
            return;
        }

        final String idToken;
        try {
            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(credential.getData());
            idToken = googleCredential.getIdToken();
        } catch (Exception e) {
            setBusy(false);
            showSnackbar(getString(R.string.auth_err_generic, e.getLocalizedMessage()));
            return;
        }

        authRepository.signInWithGoogleIdToken(idToken, requireSiswaMail, (result, errorDetail) -> {
            if (!isAdded() || binding == null) {
                return;
            }
            setBusy(false);
            if (result == AuthPreferencesRepository.AuthResult.OK) {
                renderScreenState();
                showSnackbar(getString(authRepository.isCurrentUserSiswaMail()
                        ? R.string.auth_msg_siswamail_success
                        : R.string.auth_msg_login_success));
            } else {
                showAuthError(result, errorDetail);
            }
        });
    }

    private void handleSignOut() {
        authRepository.signOut();
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                null,
                ContextCompat.getMainExecutor(requireContext()),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                        // Credential state cleared so the next sign-in shows account selection.
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        // Non-fatal: Firebase session is already signed out.
                    }
                }
        );
        renderScreenState();
        showSnackbar(getString(R.string.auth_msg_signed_out));
    }

    private void renderScreenState() {
        boolean signedIn = authRepository.isSignedIn();
        binding.authCardSignedOut.setVisibility(signedIn ? View.GONE : View.VISIBLE);
        binding.authContainerSignedIn.setVisibility(signedIn ? View.VISIBLE : View.GONE);

        if (signedIn) {
            renderProfileSection(authRepository.getCachedProfile());
            authRepository.fetchUserProfile(new DataCallback<UserProfile>() {
                @Override
                public void onSuccess(UserProfile data) {
                    if (!isAdded() || binding == null || !authRepository.isSignedIn()) {
                        return;
                    }
                    renderProfileSection(data);
                }

                @Override
                public void onError(String message) {
                    // Keep cached profile visible when offline.
                }
            });
        }
    }

    private void renderProfileSection(@NonNull UserProfile profile) {
        int badgeBg = MaterialColors.getColor(
                binding.authProfilePrivacyBadge,
                com.google.android.material.R.attr.colorPrimaryContainer);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(badgeBg);
        pill.setCornerRadius(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12f, getResources().getDisplayMetrics()));
        binding.authProfilePrivacyBadge.setBackground(pill);
        int badgeTextRes;
        if (authRepository.isCurrentUserSiswaMail()) {
            badgeTextRes = R.string.auth_privacy_badge_siswamail;
        } else if (authRepository.isCurrentUserAnonymous()) {
            badgeTextRes = R.string.auth_privacy_badge_guest;
        } else {
            badgeTextRes = R.string.auth_privacy_badge;
        }
        binding.authProfilePrivacyBadge.setText(badgeTextRes);

        binding.authProfileInputName.setText(profile.getDisplayName());
        selectedSensitivity = SensitivityLevel.fromId(profile.getSensitivityLevelId());

        selectedZoneIds.clear();
        if (profile.getSavedZoneIds() != null) {
            selectedZoneIds.addAll(profile.getSavedZoneIds());
        }

        populateSensitivityChips();
        populateZoneChips();
        updateSensitivityGuidance();
        updateZonesHeader();
    }

    private void populateSensitivityChips() {
        binding.authSensitivityChips.removeAllViews();
        for (SensitivityLevel level : SensitivityLevel.values()) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(level.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(level == selectedSensitivity);
            chip.setOnClickListener(v -> {
                selectedSensitivity = level;
                updateSensitivityGuidance();
            });
            binding.authSensitivityChips.addView(chip);
        }
    }

    private void populateZoneChips() {
        binding.authZonesChips.removeAllViews();
        for (UmZone zone : UmZone.values()) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(zone.getId());
            chip.setContentDescription(zone.getDisplayName());
            chip.setCheckable(true);
            chip.setChecked(selectedZoneIds.contains(zone.getId()));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedZoneIds.add(zone.getId());
                } else {
                    selectedZoneIds.remove(zone.getId());
                }
                updateZonesHeader();
            });
            binding.authZonesChips.addView(chip);
        }
    }

    private void updateSensitivityGuidance() {
        binding.authSensitivityGuidance.setText(getString(
                R.string.auth_recommended_limit,
                selectedSensitivity.getRecommendedAqiThreshold(),
                selectedSensitivity.getGuidance()));
    }

    private void updateZonesHeader() {
        binding.authZonesHeader.setText(
                getString(R.string.auth_section_zones, selectedZoneIds.size()));
    }

    private void handleSaveProfile() {
        String name = getText(binding.authProfileInputName);
        List<String> zones = new ArrayList<>(selectedZoneIds);
        setBusy(true);
        authRepository.saveProfile(name, selectedSensitivity, zones, (result, errorDetail) -> {
            if (!isAdded() || binding == null) {
                return;
            }
            setBusy(false);
            if (result == AuthPreferencesRepository.AuthResult.OK) {
                showSnackbar(getString(R.string.auth_msg_profile_saved));
            } else if (result == AuthPreferencesRepository.AuthResult.INVALID_NAME) {
                showSnackbar(getString(R.string.auth_err_name));
            } else {
                showAuthError(result, errorDetail);
            }
        });
    }

    private void showAuthError(@NonNull AuthPreferencesRepository.AuthResult result,
                               @Nullable String errorDetail) {
        if (result == AuthPreferencesRepository.AuthResult.SISWAMAIL_REQUIRED) {
            showSnackbar(getString(R.string.auth_err_siswamail_required));
        } else if (result == AuthPreferencesRepository.AuthResult.NETWORK_ERROR) {
            showSnackbar(getString(R.string.auth_err_network));
        } else {
            String detail = (errorDetail != null && !errorDetail.trim().isEmpty())
                    ? errorDetail.trim() : result.name();
            showSnackbar(getString(R.string.auth_err_generic, detail));
        }
    }

    @NonNull
    private static String getText(@NonNull TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void showSnackbar(@NonNull String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        }
    }
}
