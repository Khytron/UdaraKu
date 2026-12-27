package com.example.udaraku.feature.ai;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.udaraku.databinding.FragmentAiChatBinding;

/**
 * Skeleton placeholder for the AI Air-Health Assistant &amp; Zone Summarizer slice
 * ({@code feature/ai-chat}).
 *
 * <p>Owner TODO:
 * <ul>
 *     <li>Call the Gemini REST API using {@code BuildConfig.GEMINI_API_KEY}
 *     (never commit the key; configure it in {@code local.properties}).</li>
 *     <li>Inject current AQI from
 *     {@link com.example.udaraku.core.data.ServiceLocator#getAirQualityProvider()}
 *     and respiratory sensitivity from
 *     {@link com.example.udaraku.core.data.ServiceLocator#getAuthProfileProvider()}.</li>
 *     <li>Implement one-tap "Summarize This Zone" using
 *     {@link com.example.udaraku.core.data.ServiceLocator#getHazardReportProvider()}.</li>
 * </ul>
 */
public class AiChatFragment extends Fragment {

    private FragmentAiChatBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAiChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
