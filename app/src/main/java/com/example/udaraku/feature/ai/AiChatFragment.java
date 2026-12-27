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
import androidx.fragment.app.Fragment;

import com.example.udaraku.BuildConfig;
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

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * AI Air Health Assistant fragment.
 * Consumes AuthProfileProvider, AirQualityProvider, and HazardReportProvider from ServiceLocator,
 * builds context-aware prompts via GeminiPromptBuilder, makes live REST calls to the Gemini API,
 * maintains a loading/wait state on inputs, and preserves chat history across tab switches.
 */
public class AiChatFragment extends Fragment {

    private static final String GEMINI_MODEL = "gemini-3.8-flash";

    // Static chat history list to persist conversation state across bottom navigation tab switches
    private static final List<ChatMessage> chatHistory = new ArrayList<>();

    private FragmentAiChatBinding binding;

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

        // Initialize chat history with greeting if empty
        if (chatHistory.isEmpty()) {
            chatHistory.add(new ChatMessage("Ask, explore and understand your air quality.", false));
        }

        // Render all saved messages into container
        for (ChatMessage msg : chatHistory) {
            if (msg.isUser()) {
                renderUserMessageBubble(msg.getText());
            } else {
                renderAiMessageBubble(msg.getText());
            }
        }
        scrollToBottom();

        // Send button click
        binding.btnSend.setOnClickListener(v -> {
            String prompt = binding.etUserPrompt.getText() != null ? binding.etUserPrompt.getText().toString().trim() : "";
            if (!prompt.isEmpty()) {
                binding.etUserPrompt.setText("");
                setLoadingState(true);

                // Save user message and render
                chatHistory.add(new ChatMessage(prompt, true));
                renderUserMessageBubble(prompt);

                generateAiResponse(prompt);
            }
        });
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

    private void renderUserMessageBubble(String message) {
        if (binding == null) return;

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
    }

    private void renderAiMessageBubble(String response) {
        if (binding == null) return;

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
    }

    private void addAiMessageAndSave(String response) {
        setLoadingState(false);
        chatHistory.add(new ChatMessage(response, false));
        renderAiMessageBubble(response);
        scrollToBottom();
    }

    private void scrollToBottom() {
        binding.chatScroll.post(() -> binding.chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void generateAiResponse(String userPrompt) {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        if (apiKey == null || apiKey.isEmpty()) {
            addAiMessageAndSave("⚠️ Gemini API Key not found in local.properties. Please add GEMINI_API_KEY=your_key to local.properties and rebuild.");
            return;
        }

        // Show thinking indicator bubble and save to history
        String thinkingMsg = "⏳ Thinking...";
        chatHistory.add(new ChatMessage(thinkingMsg, false));
        renderAiMessageBubble(thinkingMsg);
        scrollToBottom();

        AuthProfileProvider authProvider = ServiceLocator.getAuthProfileProvider();
        AirQualityProvider aqiProvider = ServiceLocator.getAirQualityProvider();
        HazardReportProvider hazardProvider = ServiceLocator.getHazardReportProvider();

        UserProfile profile = authProvider.getCachedProfile();
        AirQualityReading reading = aqiProvider.getLatestCachedReading();

        hazardProvider.fetchRecentReports(new DataCallback<>() {
            @Override
            public void onSuccess(@NonNull List<HazardReport> reports) {
                if (binding == null) return;

                // Remove the temporary "Thinking..." message from history and UI
                if (!chatHistory.isEmpty()) {
                    chatHistory.remove(chatHistory.size() - 1);
                    int count = binding.chatContainer.getChildCount();
                    if (count > 0) {
                        binding.chatContainer.removeViewAt(count - 1);
                    }
                }

                // Build context-aware system and user prompts using GeminiPromptBuilder
                String systemPrompt = GeminiPromptBuilder.buildSystemPrompt();
                String contextPrompt = GeminiPromptBuilder.buildContextPrompt(profile, reading, reports, userPrompt);

                // Call live Gemini REST API using GEMINI_MODEL on v1 endpoint
                callGeminiApi(systemPrompt, contextPrompt, apiKey);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                if (binding != null) {
                    // Remove temporary thinking message and show error
                    if (!chatHistory.isEmpty()) {
                        chatHistory.remove(chatHistory.size() - 1);
                        int count = binding.chatContainer.getChildCount();
                        if (count > 0) {
                            binding.chatContainer.removeViewAt(count - 1);
                        }
                    }
                    addAiMessageAndSave("Failed to load provider context: " + errorMessage);
                }
            }
        });
    }

    private static final int MAX_RETRIES = 4;
    private static final long INITIAL_DELAY_MS = 1000L;
    private static final long MAX_DELAY_MS = 60000L;

    private boolean isTransientError(int responseCode) {
        return responseCode == 429 || responseCode == 408 || (responseCode >= 500 && responseCode < 600);
    }

    private void callGeminiApi(String systemPrompt, String contextPrompt, String apiKey) {
        Executors.newSingleThreadExecutor().execute(() -> {
            int attempt = 0;
            while (attempt <= MAX_RETRIES) {
                if (attempt > 0) {
                    // Exponential backoff with random jitter
                    long backoff = (long) (INITIAL_DELAY_MS * Math.pow(2, attempt - 1));
                    long jitter = (long) (Math.random() * Math.min(backoff, 1000L));
                    long delayMs = Math.min(backoff + jitter, MAX_DELAY_MS);
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }

                try {
                    URL url = new URL("https://generativelanguage.googleapis.com/v1/models/" + GEMINI_MODEL + ":generateContent?key=" + apiKey);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; utf-8");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(15000);
                    conn.setDoOutput(true);

                    String combinedText = systemPrompt + "\n\n" + contextPrompt;
                    String escapedText = combinedText.replace("\\", "\\\\")
                            .replace("\"", "\\\"")
                            .replace("\n", "\\n")
                            .replace("\r", "");

                    String jsonInputString = "{\n" +
                            "  \"contents\": [\n" +
                            "    {\n" +
                            "      \"parts\": [\n" +
                            "        { \"text\": \"" + escapedText + "\" }\n" +
                            "      ]\n" +
                            "    }\n" +
                            "  ]\n" +
                            "}";

                    try (OutputStream os = conn.getOutputStream()) {
                        byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                        os.write(input, 0, input.length);
                    }

                    int responseCode = conn.getResponseCode();
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                            StringBuilder response = new StringBuilder();
                            String line;
                            while ((line = br.readLine()) != null) {
                                response.append(line.trim());
                            }

                            String parsedResponse = extractGeminiText(response.toString());

                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    if (binding != null) {
                                        addAiMessageAndSave(parsedResponse);
                                    }
                                });
                            }
                        }
                        return;
                    }

                    // Retry only on transient status codes (429, 408, 5xx)
                    boolean isTransient = isTransientError(responseCode);
                    if (isTransient && attempt < MAX_RETRIES) {
                        attempt++;
                        conn.disconnect();
                        continue;
                    }

                    // Non-transient client errors (400, 401, 403, 404, etc.) or max retries exhausted
                    StringBuilder errorResponse = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            errorResponse.append(line.trim());
                        }
                    } catch (Exception ignored) {
                    }

                    String errorMsg = errorResponse.toString();
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (binding != null) {
                                addAiMessageAndSave("❌ Gemini API Error (HTTP " + responseCode + "):\n" + (errorMsg.isEmpty() ? "Please check your API key or model name." : errorMsg));
                            }
                        });
                    }
                    return;

                } catch (Exception e) {
                    // Retry on network exception if under max retries
                    if (attempt < MAX_RETRIES) {
                        attempt++;
                        continue;
                    }
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (binding != null) {
                                addAiMessageAndSave("❌ Network Error connecting to Gemini API: " + e.getMessage());
                            }
                        });
                    }
                    return;
                }
            }
        });
    }

    private String extractGeminiText(String json) {
        try {
            int textIndex = json.indexOf("\"text\":");
            if (textIndex != -1) {
                int startQuote = json.indexOf("\"", textIndex + 7);
                if (startQuote != -1) {
                    StringBuilder sb = new StringBuilder();
                    boolean escaped = false;
                    for (int i = startQuote + 1; i < json.length(); i++) {
                        char c = json.charAt(i);
                        if (escaped) {
                            if (c == 'n') sb.append('\n');
                            else if (c == 't') sb.append('\t');
                            else sb.append(c);
                            escaped = false;
                        } else if (c == '\\') {
                            escaped = true;
                        } else if (c == '"') {
                            break;
                        } else {
                            sb.append(c);
                        }
                    }
                    return sb.toString();
                }
            }
        } catch (Exception ignored) {
        }
        return json;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
