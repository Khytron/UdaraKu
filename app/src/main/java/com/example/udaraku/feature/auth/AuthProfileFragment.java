package com.example.udaraku.feature.auth;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.core.model.UserProfile;
import com.example.udaraku.databinding.FragmentAuthProfileBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Auth, Health Profile &amp; Saved Zones screen ({@code feature/auth}).
 * Uses {@link AuthPreferencesRepository} backed by Firebase Auth and private Cloud Firestore
 * {@code users/{uid}} documents without exposing student emails.
 */
public class AuthProfileFragment extends Fragment {

    private FragmentAuthProfileBinding binding;
    private AuthPreferencesRepository authRepository;

    private boolean isRegisterMode = false;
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
        binding.authModeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            isRegisterMode = checkedIds.contains(R.id.auth_chip_register);
            updateAuthModeUi();
        });

        binding.authBtnSubmit.setOnClickListener(v -> handleAuthSubmit());
        binding.authBtnForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        binding.authBtnDemo.setOnClickListener(v -> {
            setBusy(true);
            authRepository.signInDemoStudent((result, errorDetail) -> {
                if (!isAdded() || binding == null) {
                    return;
                }
                setBusy(false);
                if (result == AuthPreferencesRepository.AuthResult.OK) {
                    renderScreenState();
                    showSnackbar(getString(R.string.auth_msg_demo_success));
                } else {
                    showAuthError(result, errorDetail);
                }
            });
        });
    }

    private void setupProfileListeners() {
        binding.authBtnSignOut.setOnClickListener(v -> {
            authRepository.signOut();
            renderScreenState();
            showSnackbar(getString(R.string.auth_msg_signed_out));
        });

        binding.authBtnSaveProfile.setOnClickListener(v -> handleSaveProfile());
    }

    private void setBusy(boolean busy) {
        if (binding == null) {
            return;
        }
        binding.authBtnSubmit.setEnabled(!busy);
        binding.authBtnDemo.setEnabled(!busy);
        binding.authBtnForgotPassword.setEnabled(!busy);
        binding.authBtnSaveProfile.setEnabled(!busy);
        binding.authBtnSignOut.setEnabled(!busy);
    }

    private void updateAuthModeUi() {
        binding.authFormTitle.setText(
                isRegisterMode ? R.string.auth_card_title_register : R.string.auth_card_title_login);
        binding.authLayoutName.setVisibility(isRegisterMode ? View.VISIBLE : View.GONE);
        binding.authLayoutConfirmPassword.setVisibility(isRegisterMode ? View.VISIBLE : View.GONE);
        binding.authBtnSubmit.setText(
                isRegisterMode ? R.string.auth_btn_register : R.string.auth_btn_login);
        binding.authBtnForgotPassword.setVisibility(isRegisterMode ? View.GONE : View.VISIBLE);
        clearFormErrors();
    }

    private void clearFormErrors() {
        binding.authLayoutName.setError(null);
        binding.authLayoutEmail.setError(null);
        binding.authLayoutPassword.setError(null);
        binding.authLayoutConfirmPassword.setError(null);
    }

    private void handleAuthSubmit() {
        clearFormErrors();
        String name = getText(binding.authInputName);
        String email = getText(binding.authInputEmail);
        String password = getText(binding.authInputPassword);
        String confirm = getText(binding.authInputConfirmPassword);

        if (isRegisterMode) {
            if (!AuthValidator.isValidDisplayName(name)) {
                binding.authLayoutName.setError(getString(R.string.auth_err_name));
                return;
            }
            if (!AuthValidator.isValidEmail(email)) {
                binding.authLayoutEmail.setError(getString(R.string.auth_err_email));
                return;
            }
            if (!AuthValidator.isValidPassword(password)) {
                binding.authLayoutPassword.setError(getString(R.string.auth_err_password));
                return;
            }
            if (!password.equals(confirm)) {
                binding.authLayoutConfirmPassword.setError(getString(R.string.auth_err_password_mismatch));
                return;
            }

            setBusy(true);
            authRepository.register(name, email, password, (result, errorDetail) -> {
                if (!isAdded() || binding == null) {
                    return;
                }
                setBusy(false);
                if (result == AuthPreferencesRepository.AuthResult.OK) {
                    clearSensitiveInputs();
                    renderScreenState();
                    showSnackbar(getString(R.string.auth_msg_register_success));
                } else if (result == AuthPreferencesRepository.AuthResult.ACCOUNT_EXISTS) {
                    binding.authLayoutEmail.setError(getString(R.string.auth_err_account_exists));
                } else if (result == AuthPreferencesRepository.AuthResult.INVALID_PASSWORD) {
                    binding.authLayoutPassword.setError(getString(R.string.auth_err_password));
                } else {
                    showAuthError(result, errorDetail);
                }
            });
        } else {
            if (!AuthValidator.isValidEmail(email)) {
                binding.authLayoutEmail.setError(getString(R.string.auth_err_email));
                return;
            }
            if (!AuthValidator.isValidPassword(password)) {
                binding.authLayoutPassword.setError(getString(R.string.auth_err_password));
                return;
            }

            setBusy(true);
            authRepository.login(email, password, (result, errorDetail) -> {
                if (!isAdded() || binding == null) {
                    return;
                }
                setBusy(false);
                if (result == AuthPreferencesRepository.AuthResult.OK) {
                    clearSensitiveInputs();
                    renderScreenState();
                    showSnackbar(getString(R.string.auth_msg_login_success));
                } else if (result == AuthPreferencesRepository.AuthResult.INVALID_CREDENTIALS
                        || result == AuthPreferencesRepository.AuthResult.ACCOUNT_NOT_FOUND) {
                    binding.authLayoutPassword.setError(
                            getString(R.string.auth_err_invalid_credentials));
                } else {
                    showAuthError(result, errorDetail);
                }
            });
        }
    }

    private void showForgotPasswordDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 18f, getResources().getDisplayMetrics()));
        container.setPadding(pad, pad / 2, pad, 0);

        TextInputLayout emailLayout = new TextInputLayout(requireContext());
        emailLayout.setHint(getString(R.string.auth_hint_email));
        TextInputEditText emailInput = new TextInputEditText(requireContext());
        emailInput.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setText(getText(binding.authInputEmail));
        emailLayout.addView(emailInput);

        container.addView(emailLayout);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.auth_dialog_reset_title)
                .setMessage(R.string.auth_dialog_reset_message)
                .setView(container)
                .setNegativeButton(R.string.auth_dialog_cancel, null)
                .setPositiveButton(R.string.auth_dialog_reset_confirm, (dialog, which) -> {
                    String email = emailInput.getText() != null
                            ? emailInput.getText().toString().trim() : "";
                    setBusy(true);
                    authRepository.resetPassword(email, (result, errorDetail) -> {
                        if (!isAdded() || binding == null) {
                            return;
                        }
                        setBusy(false);
                        if (result == AuthPreferencesRepository.AuthResult.OK) {
                            showSnackbar(getString(R.string.auth_msg_reset_success));
                        } else if (result == AuthPreferencesRepository.AuthResult.INVALID_EMAIL) {
                            showSnackbar(getString(R.string.auth_err_email));
                        } else if (result == AuthPreferencesRepository.AuthResult.ACCOUNT_NOT_FOUND) {
                            showSnackbar(getString(R.string.auth_err_account_not_found));
                        } else {
                            showAuthError(result, errorDetail);
                        }
                    });
                })
                .show();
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
        } else {
            updateAuthModeUi();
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
        if (result == AuthPreferencesRepository.AuthResult.NETWORK_ERROR) {
            showSnackbar(getString(R.string.auth_err_network));
        } else if (result == AuthPreferencesRepository.AuthResult.INVALID_CREDENTIALS) {
            showSnackbar(getString(R.string.auth_err_invalid_credentials));
        } else if (result == AuthPreferencesRepository.AuthResult.ACCOUNT_NOT_FOUND) {
            showSnackbar(getString(R.string.auth_err_account_not_found));
        } else if (result == AuthPreferencesRepository.AuthResult.ACCOUNT_EXISTS) {
            showSnackbar(getString(R.string.auth_err_account_exists));
        } else {
            String detail = (errorDetail != null && !errorDetail.trim().isEmpty())
                    ? errorDetail.trim() : result.name();
            showSnackbar(getString(R.string.auth_err_generic, detail));
        }
    }

    private void clearSensitiveInputs() {
        binding.authInputPassword.setText("");
        binding.authInputConfirmPassword.setText("");
    }

    @NonNull
    private static String getText(@NonNull TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void showSnackbar(@NonNull String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
        }
    }
}
