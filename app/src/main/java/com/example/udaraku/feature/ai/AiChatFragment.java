package com.example.udaraku.feature.ai;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.udaraku.core.data.AirQualityProvider;
import com.example.udaraku.core.data.AuthProfileProvider;
import com.example.udaraku.core.data.DataCallback;
import com.example.udaraku.core.data.HazardReportProvider;
import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.core.model.AirQualityReading;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.UserProfile;
import com.example.udaraku.databinding.FragmentAiChatBinding;
import com.google.android.material.card.MaterialCardView;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerativeBackend;

import java.util.ArrayList;
import java.util.List;

/**
 * AI Air-Health Assistant fragment powered by Firebase AI Logic (Gemini Developer API).
 * No hardcoded API key or local.properties secret is required — all teammates and users
 * authenticate cleanly through Firebase configuration (app/google-services.json).
 */
public class AiChatFragment extends Fragment {

    private static final String GEMINI_MODEL = "gemini-3.5-flash-lite";
    private static final String THINKING_TEXT = "⏳ Thinking...";

    // Static chat history list to persist conversation state across bottom navigation tab switches
    private static final List<ChatMessage> chatHistory = new ArrayList<>();

    private FragmentAiChatBinding binding;
    private GenerativeModelFutures geminiModel;

    private ChatMessage activeThinkingMessage;
    private View activeThinkingView;

    private static class ChatMessage {
        private final String text;
        private final boolean isUser;

        public ChatMessage(String text, boolean isUser) {
            this.text = text;
            this.isUser = isUser;
        }

        public String getText() {
            return text;
        }

        public boolean isUser() {
            return isUser;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAiChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (chatHistory.isEmpty()) {
            chatHistory.add(new ChatMessage("Ask, explore and understand your air quality.", false));
        }

        for (ChatMessage msg : chatHistory) {
            if (msg.isUser()) {
                renderUserMessageBubble(msg.getText());
            } else {
                renderAiMessageBubble(msg.getText());
            }
        }
        scrollToBottom();

        binding.btnSend.setOnClickListener(v -> {
            String prompt = binding.etUserPrompt.getText() != null
                    ? binding.etUserPrompt.getText().toString().trim()
                    : "";
            if (!prompt.isEmpty()) {
                binding.etUserPrompt.setText("");
                setLoadingState(true);

                chatHistory.add(new ChatMessage(prompt, true));
                renderUserMessageBubble(prompt);

                generateAiResponse(prompt);
            }
        });
    }

    @NonNull
    private GenerativeModelFutures getOrCreateModel() {
        if (geminiModel == null) {
            GenerativeModel rawModel = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                    .generativeModel(GEMINI_MODEL);
            geminiModel = GenerativeModelFutures.from(rawModel);
        }
        return geminiModel;
    }

    private int getThemeColor(int attrId) {
        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(attrId, typedValue, true);
        return typedValue.data;
    }

    private void setLoadingState(boolean isLoading) {
        if (binding == null) return;
        binding.btnSend.setEnabled(!isLoading);
        binding.etUserPrompt.setEnabled(!isLoading);
        binding.btnSend.setAlpha(isLoading ? 0.5f : 1.0f);
    }

    private View renderUserMessageBubble(String message) {
        if (binding == null) return null;

        TextView textView = new TextView(requireContext());
        textView.setText(message);
        textView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        textView.setTextColor(getThemeColor(com.google.android.material.R.attr.colorOnPrimaryContainer));
        textView.setPadding(32, 24, 32, 24);

        MaterialCardView cardView = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.END;
        params.setMargins(64, 8, 0, 16);
        cardView.setLayoutParams(params);
        cardView.setRadius(24f);
        cardView.setCardElevation(0f);
        cardView.setCardBackgroundColor(getThemeColor(com.google.android.material.R.attr.colorPrimaryContainer));
        cardView.addView(textView);

        binding.chatContainer.addView(cardView);
        return cardView;
    }

    private View renderAiMessageBubble(String response) {
        if (binding == null) return null;

        TextView textView = new TextView(requireContext());
        textView.setText(response);
        textView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        textView.setTextColor(getThemeColor(com.google.android.material.R.attr.colorOnSurfaceVariant));
        textView.setPadding(32, 24, 32, 24);

        MaterialCardView cardView = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 8, 64, 16);
        cardView.setLayoutParams(params);
        cardView.setRadius(24f);
        cardView.setCardElevation(0f);
        cardView.setCardBackgroundColor(getThemeColor(com.google.android.material.R.attr.colorSurfaceVariant));
        cardView.addView(textView);

        binding.chatContainer.addView(cardView);
        return cardView;
    }

    private void showThinkingBubble() {
        removeThinkingBubble();
        activeThinkingMessage = new ChatMessage(THINKING_TEXT, false);
        chatHistory.add(activeThinkingMessage);
        activeThinkingView = renderAiMessageBubble(THINKING_TEXT);
        scrollToBottom();
    }

    private void removeThinkingBubble() {
        if (activeThinkingMessage != null) {
            chatHistory.remove(activeThinkingMessage);
            activeThinkingMessage = null;
        }
        if (binding != null && activeThinkingView != null) {
            binding.chatContainer.removeView(activeThinkingView);
            activeThinkingView = null;
        }
    }

    private void addAiMessageAndSave(String response) {
        removeThinkingBubble();
        setLoadingState(false);
        chatHistory.add(new ChatMessage(response, false));
        renderAiMessageBubble(response);
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (binding == null) return;
        binding.chatScroll.post(() -> {
            if (binding != null) {
                binding.chatScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void generateAiResponse(String userPrompt) {
        showThinkingBubble();

        AuthProfileProvider authProvider = ServiceLocator.getAuthProfileProvider();
        AirQualityProvider aqiProvider = ServiceLocator.getAirQualityProvider();
        HazardReportProvider hazardProvider = ServiceLocator.getHazardReportProvider();

        UserProfile profile = authProvider.getCachedProfile();
        AirQualityReading reading = aqiProvider.getLatestCachedReading();

        hazardProvider.fetchRecentReports(new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                if (!isAdded() || binding == null) return;

                String systemPrompt = GeminiPromptBuilder.buildSystemPrompt();
                String contextPrompt = GeminiPromptBuilder.buildContextPrompt(
                        profile, reading, reports, userPrompt);
                callFirebaseAi(systemPrompt + "\n\n" + contextPrompt);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (!isAdded() || binding == null) return;
                addAiMessageAndSave("Failed to load provider context: " + errorMessage);
            }
        });
    }

    private void callFirebaseAi(@NonNull String combinedPrompt) {
        try {
            Content prompt = new Content.Builder()
                    .addText(combinedPrompt)
                    .build();

            ListenableFuture<GenerateContentResponse> future = getOrCreateModel().generateContent(prompt);
            Futures.addCallback(future, new FutureCallback<>() {
                @Override
                public void onSuccess(@Nullable GenerateContentResponse result) {
                    if (!isAdded() || binding == null) return;
                    String reply = (result != null && result.getText() != null && !result.getText().trim().isEmpty())
                            ? result.getText().trim()
                            : "I couldn't generate a response right now. Please try asking again.";
                    addAiMessageAndSave(reply);
                }

                @Override
                public void onFailure(@NonNull Throwable t) {
                    if (!isAdded() || binding == null) return;
                    String detail = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                    addAiMessageAndSave(formatFriendlyError(detail));
                }
            }, ContextCompat.getMainExecutor(requireContext()));
        } catch (Exception e) {
            if (!isAdded() || binding == null) return;
            String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            addAiMessageAndSave(formatFriendlyError(detail));
        }
    }

    @NonNull
    private String formatFriendlyError(@NonNull String detail) {
        String lower = detail.toLowerCase();
        if (lower.contains("api has not been used") || lower.contains("disabled")
                || lower.contains("permission_denied") || lower.contains("firebaseai")) {
            return "⚠️ Firebase AI Logic isn't activated yet on this Firebase project. Open Firebase Console → Build → AI Logic → Get started (Gemini Developer API), then try again.\n\nDetails: " + detail;
        }
        if (lower.contains("unable to resolve host") || lower.contains("timeout")
                || lower.contains("network") || lower.contains("failed to connect")) {
            return "❌ Connection issue reaching Gemini AI. Please check your internet connection and try again.";
        }
        return "❌ Unable to reach AI Air-Health Assistant: " + detail;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        removeThinkingBubble();
        binding = null;
    }
}
