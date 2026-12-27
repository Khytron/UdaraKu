package com.example.udaraku.feature.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentAuthProfileBinding;

/**
 * Skeleton placeholder for the Auth, Health Profile &amp; Saved Zones slice ({@code feature/auth}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Implement Login, Registration, Forgot Password, and Health Profile UI flows.</li>
 *     <li>Integrate Firebase Auth and private Firestore persistence (no student email exposed publicly).</li>
 *     <li>Register the real {@link com.example.udaraku.core.data.AuthProfileProvider} implementation
 *     via {@link com.example.udaraku.core.data.ServiceLocator#setAuthProfileProvider}.</li>
 *     <li>Reuse {@link com.example.udaraku.core.model.UserProfile},
 *     {@link com.example.udaraku.core.model.SensitivityLevel}, and
 *     {@link com.example.udaraku.core.model.UmZone}.</li>
 * </ul>
 */
public class AuthProfileFragment extends Fragment {

    private FragmentAuthProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAuthProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
