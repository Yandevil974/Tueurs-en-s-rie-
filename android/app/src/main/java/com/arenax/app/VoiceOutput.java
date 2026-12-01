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
    /* Une seule annonce de fin par lecture : le moteur appelle onDone pour
       CHAQUE morceau, ce qui rendait le bouton « arrêter » incohérent. */
    private final java.util.Set<String> pending = new java.util.HashSet<>();
    private boolean active = false;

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
                @Override public void onStart(String id) {
                    try {
                        if (!active) {
                            active = true;
                            if (callback != null) callback.onStart();
                        }
                    } catch (Exception ignored) { }
                }
                @Override public void onDone(String id) { chunkDone(id, false); }
                @Override public void onError(String id) { chunkDone(id, true); }
                @Override public void onStop(String id, boolean interrupted) { chunkDone(id, interrupted); }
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
    private void chunkDone(String id, boolean error) {
        if (id != null) pending.remove(id);
        if (error) pending.clear();
        if (!pending.isEmpty()) return;   /* il reste des morceaux à lire */
        if (!active) return;
        active = false;
        try {
            if (callback != null) callback.onDone(id, false);
        } catch (Exception ignored) {
            /* Le rappel JavaScript ne doit pas tuer le processus. */
        }
    }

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
            String uid = UUID.randomUUID().toString();
            pending.add(uid);
            tts.speak(chunk, TextToSpeech.QUEUE_ADD, null, uid);
            start = end;
        }
    }

    void stop() {
        pending.clear();
        boolean was = active;
        active = false;
        if (tts != null) {
            try { tts.stop(); } catch (Exception ignored) { }
        }
        if (was && callback != null) {
            try { callback.onDone(null, true); } catch (Exception ignored) { }
        }
    }

    void shutdown() {
        if (tts != null) {
            try { tts.stop(); tts.shutdown(); } catch (Exception ignored) { }
            tts = null;
        }
    }
}
