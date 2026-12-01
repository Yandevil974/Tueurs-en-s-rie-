package com.arenax.app;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/**
 * Reconnaissance vocale native.
 *
 * Le WebView Android n'expose pas le Web Speech API (webkitSpeechRecognition
 * est absent) : sans cette classe, le bouton micro ne pourrait pas fonctionner
 * dans l'application. On passe donc par le service de reconnaissance du
 * téléphone, qui transcrit sur l'appareil ou via Google selon le modèle.
 *
 * Le résultat est renvoyé au JavaScript par ArenaAndroid.onSpeech(...).
 */
final class VoiceInput {

    /* Sur Android 12+, un contexte d'ACTIVITÉ fait planter createSpeechRecognizer()
       quand l'activité n'est pas au premier plan. Le contexte d'application
       fonctionne dans tous les cas ; seul le résultat doit revenir sur le fil
       principal, ce que MainActivity fait déjà via runOnUiThread. */
    private final android.content.Context context;

    interface Callback {
        /** @param text la transcription, ou "" en cas d'échec
         *  @param error message lisible, ou "" si tout va bien */
        void onResult(String text, String error, boolean finalResult);
    }

    private SpeechRecognizer recognizer;
    private Callback callback;

    VoiceInput(android.app.Activity activity) {
        this.context = activity.getApplicationContext();
    }

    boolean available() {
        try {
            return SpeechRecognizer.isRecognitionAvailable(context);
        } catch (Exception e) {
            return false;
        }
    }

    /** Remonte un résultat au WebView sans jamais laisser filer une exception. */
    private static void safe(Callback cb, String text, String error, boolean fin) {
        try {
            cb.onResult(text == null ? "" : text, error == null ? "" : error, fin);
        } catch (Exception ignored) {
            /* Un rappel qui échoue ne doit pas tuer l'application. */
        }
    }

    void start(final Callback cb) {
        this.callback = cb;
        if (!available()) {
            safe(cb, "", "Reconnaissance vocale indisponible sur ce téléphone. Installe « Reconnaissance vocale et synthèse » dans le Play Store.", true);
            return;
        }
        stop();
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context);
        } catch (Exception e) {
            safe(cb, "", "Impossible de démarrer le micro : " + e.getMessage(), true);
            return;
        }
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { safe(cb, "", "", false); }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rmsdB) { }
            @Override public void onBufferReceived(byte[] buffer) { }
            @Override public void onEndOfSpeech() { }

            @Override
            public void onError(int error) {
                safe(cb, "", errorMessage(error), true);
            }

            @Override
            public void onResults(Bundle results) {
                safe(cb, best(results), "", true);
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
                try {
                    String t = best(partialResults);
                    if (t != null && !t.isEmpty()) safe(cb, t, "", false);
                } catch (Exception ignored) { }
            }

            @Override public void onEvent(int eventType, Bundle params) { }
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        /* Français par défaut ; le WebView peut demander une autre langue. */
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            recognizer.startListening(intent);
        } catch (Exception e) {
            safe(cb, "", "Micro refusé : " + e.getMessage(), true);
        }
    }

    private String lang = "fr-FR";

    void setLanguage(String code) {
        if (code != null && code.matches("[a-zA-Z-]{2,10}")) lang = code;
    }

    void stop() {
        if (recognizer != null) {
            try { recognizer.stopListening(); } catch (Exception ignored) { }
            try { recognizer.destroy(); } catch (Exception ignored) { }
            recognizer = null;
        }
    }

    private static String best(Bundle b) {
        if (b == null) return "";
        ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list == null || list.isEmpty()) return "";
        return list.get(0) == null ? "" : list.get(0);
    }

    private static String errorMessage(int code) {
        switch (code) {
            case SpeechRecognizer.ERROR_AUDIO: return "Problème de micro.";
            case SpeechRecognizer.ERROR_CLIENT: return "Micro interrompu.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Autorisation micro refusée.";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Réseau indisponible pour la reconnaissance.";
            case SpeechRecognizer.ERROR_NO_MATCH: return "Je n'ai rien compris, réessaie.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Le micro est déjà occupé.";
            case SpeechRecognizer.ERROR_SERVER: return "Le service de reconnaissance a refusé.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "Je n'ai entendu personne.";
            default: return "Reconnaissance vocale impossible (code " + code + ").";
        }
    }
}
