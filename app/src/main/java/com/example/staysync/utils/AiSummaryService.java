package com.example.staysync.utils;

import android.os.Handler;
import android.os.Looper;

import com.example.staysync.model.Review;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Fitur AI: ringkasan review penginapan lewat OkHttp.
 * API key dibaca dari BuildConfig / local.properties (AI_API_KEY).
 * Bila request gagal / key kosong, otomatis fallback ke ringkasan lokal.
 */
public class AiSummaryService {

    public interface Callback {
        void onResult(String summary, boolean fromAi);
    }

    private static final String API_URL = "https://openrouter.ai/api/v1/chat/completions";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    private final String apiKey;

    public AiSummaryService(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public void summarizeReviews(List<Review> reviews, String propertyName, Callback cb) {
        if (reviews == null || reviews.isEmpty()) {
            cb.onResult("Belum ada review untuk penginapan ini.", false);
            return;
        }
        if (apiKey.isEmpty()) {
            cb.onResult(localSummary(reviews), false);
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (Review r : reviews) {
            sb.append(String.format(Locale.US, "- %d/5: %s%n", r.rating, r.comment));
        }

        executor.execute(() -> {
            String result = null;
            try {
                JSONObject body = new JSONObject();
                body.put("model", "google/gemini-2.0-flash-exp:free");
                JSONArray messages = new JSONArray();
                JSONObject msg = new JSONObject();
                msg.put("role", "user");
                msg.put("content", "Ringkasasan review penginapan \"" + propertyName
                        + "\" berikut dalam 2-3 kalimat bahasa Indonesia yang ramah, "
                        + "sebutkan kelebihan utama dan catatan perbaikan bila ada:\n"
                        + sb.toString());
                messages.put(msg);
                body.put("messages", messages);

                Request request = new Request.Builder()
                        .url(API_URL)
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .post(RequestBody.create(body.toString(), JSON))
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful() && response.body() != null) {
                        JSONObject resp = new JSONObject(response.body().string());
                        JSONArray choices = resp.getJSONArray("choices");
                        if (choices.length() > 0) {
                            result = choices.getJSONObject(0)
                                    .getJSONObject("message")
                                    .getString("content");
                        }
                    }
                }
            } catch (Exception e) {
                result = null;
            }

            String summary = (result == null || result.trim().isEmpty())
                    ? localSummary(reviews)
                    : result.trim();
            boolean fromAi = result != null && !result.trim().isEmpty();

            String finalSummary = summary;
            main.post(() -> cb.onResult(finalSummary, fromAi));
        });
    }

    /** Fallback tanpa internet: statistik sederhana dari data review. */
    public static String localSummary(List<Review> reviews) {
        double avg = 0;
        int positive = 0;
        for (Review r : reviews) {
            avg += r.rating;
            if (r.rating >= 4) positive++;
        }
        avg /= reviews.size();

        String tone = avg >= 4 ? "Mayoritas tamu memberi penilaian positif"
                : avg >= 3 ? "Penilaian tamu cukup baik"
                : "Penilaian tamu perlu diperbaiki";
        return String.format(Locale.US,
                "%s — rata-rata %.1f dari 5 (%d review, %d positif).",
                tone, avg, reviews.size(), positive);
    }
}
