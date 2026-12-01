package com.arenax.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;
import java.util.UUID;

/**
 * Synthèse vocale du téléphone.
 *
 * Le WebView Android n'expose pas non plus speechSynthesis : c'est le moteur
 * TTS du téléphone qui parle, gratuitement et hors ligne, piloté par cette
 * classe. Une file d'attente évite que deux réponses se parlent par-dessus ;
 * `stop()` permet de couper une lecture en cours (et d'éviter que le micro
 * entende la voix de l'application).
 */
final class VoiceOutput implements TextToSpeech.OnInitListener {

    interface Callback {
        void onDone(String utteranceId, boolean interrupted);
        void onStart();
    }

    private TextToSpeech tts;
    private boolean ready = false;
    private boolean initFailed = false;
    private Callback callback;
    private String lang = "fr-FR";

    VoiceOutput(Context ctx) {
        tts = new TextToSpeech(ctx.getApplicationContext(), this);
    }

    @Override
    public void onInit(int status) {
        ready = status == TextToSpeech.SUCCESS;
        initFailed = !ready;
        if (ready) {
            try {
                tts.setLanguage(new Locale("fr", "FR"));
                tts.setSpeechRate(1.0f);
                tts.setPitch(1.0f);
            } catch (Exception ignored) { }
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { if (callback != null) callback.onStart(); }
                @Override public void onDone(String id) { if (callback != null) callback.onDone(id, false); }
                @Override public void onError(String id) { if (callback != null) callback.onDone(id, false); }
                @Override public void onStop(String id, boolean interrupted) {
                    if (callback != null) callback.onDone(id, interrupted);
                }
            });
        }
    }

    boolean ready() { return ready; }
    boolean failed() { return initFailed; }

    void setCallback(Callback cb) { this.callback = cb; }

    void setLanguage(String code) {
        if (code == null || !code.matches("[a-zA-Z-]{2,10}")) return;
        lang = code;
        if (!ready) return;
        String[] parts = code.split("-");
        Locale loc = parts.length > 1 ? new Locale(parts[0], parts[1]) : new Locale(parts[0]);
        try { tts.setLanguage(loc); } catch (Exception ignored) { }
    }

    /**
     * Lit un texte. Le texte est découpé par phrases : certains moteurs TTS
     * tronquent au-delà de 4 000 caractères, et la découpe rend l'interruption
     * plus rapide.
     */
    void speak(String text) {
        if (!ready || text == null) return;
        String clean = text.trim();
        if (clean.isEmpty()) return;
        int max = 3000;
        int start = 0;
        while (start < clean.length()) {
            int end = Math.min(clean.length(), start + max);
            if (end < clean.length()) {
                int cut = Math.max(clean.lastIndexOf(". ", end), clean.lastIndexOf("\n", end));
                if (cut > start + 200) end = cut + 1;
            }
            String chunk = clean.substring(start, end);
            tts.speak(chunk, TextToSpeech.QUEUE_ADD, null, UUID.randomUUID().toString());
            start = end;
        }
    }

    void stop() {
        if (tts != null) {
            try { tts.stop(); } catch (Exception ignored) { }
        }
    }

    void shutdown() {
        if (tts != null) {
            try { tts.stop(); tts.shutdown(); } catch (Exception ignored) { }
            tts = null;
        }
    }
}
