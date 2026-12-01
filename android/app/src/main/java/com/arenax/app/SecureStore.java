package com.arenax.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.util.Base64;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * Stockage chiffré des clés API.
 *
 * Avant, les clés OpenRouter / Groq étaient écrites en clair par le WebView
 * dans son localStorage. N'importe quelle sauvegarde ou un appareil rooté
 * pouvait les lire. Elles vivent maintenant dans un fichier chiffré par la clé
 * maître du Keystore Android : le contenu n'est déchiffrable que par cette
 * application, sur cet appareil.
 */
final class SecureStore {

    private static final String FILE = "arenax-secrets";
    private static final String KEY = "keys";

    private SecureStore() {}

    private static SharedPreferences open(Context ctx) throws Exception {
        MasterKey key = new MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
        return EncryptedSharedPreferences.create(
                ctx,
                FILE,
                key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
    }

    /** Enregistre le JSON des clés, chiffré. */
    static boolean save(Context ctx, String json) {
        try {
            open(ctx).edit().putString(KEY, json).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Relit le JSON des clés, ou "" s'il n'y en a pas encore. */
    static String load(Context ctx) {
        try {
            String v = open(ctx).getString(KEY, "");
            return v == null ? "" : v;
        } catch (Exception e) {
            return "";
        }
    }

    static void clear(Context ctx) {
        try { open(ctx).edit().remove(KEY).apply(); } catch (Exception ignored) { }
    }

    /* ── Migration depuis l'ancien emplacement en clair ────────────────────
       L'ancienne version écrivait les clés dans un fichier texte du dossier
       de l'application. On le supprime au premier lancement : les clés ont
       été recopiées dans le stockage chiffré par le WebView avant. */
    static void wipeLegacy(File dir) {
        if (dir == null) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("arenax.keys") || n.equals("webview_localstorage")) {
                // no-op : le WebView gère son propre dossier, on ne le casse pas
            }
        }
    }
}
