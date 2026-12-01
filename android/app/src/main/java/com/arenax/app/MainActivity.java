package com.arenax.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.speech.RecognizerIntent;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.PermissionRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * ARENA//X — coque Android.
 *
 * L'application est entièrement embarquée dans les assets (arena-x.html) : elle
 * fonctionne hors ligne, sans serveur. Les fichiers sont servis par
 * WebViewAssetLoader sur une origine https, ce qui donne un vrai contexte
 * sécurisé : localStorage persistant et appels fetch vers les fournisseurs d'IA
 * sans blocage CORS.
 */
public class MainActivity extends Activity {

    private static final String TAG = "ARENA-X";
    private static final String START_URL = "https://appassets.androidplatform.net/assets/arena-x.html";
    private static final int REQ_FILE = 1001;
    private static final int REQ_MIC = 1002;

    private WebView web;
    private WebViewAssetLoader assetLoader;
    private ValueCallback<Uri[]> fileCallback;
    private final VoiceInput voiceIn = new VoiceInput(this);
    private VoiceOutput voiceOut;
    private PermissionRequest pendingMic;

    /** Exécute du JavaScript dans la page, sans casser si elle est absente. */
    private void runJs(final String code) {
        if (web == null) return;
        runOnUiThread(() -> {
            try { web.evaluateJavascript(code, null); } catch (Exception ignored) { }
        });
    }

    /** Échappe une chaîne pour la passer à evaluateJavascript. */
    private static String jsStr(String s) {
        if (s == null) return "\"\"";
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20 || c > 0x7e) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        return b.append("\"").toString();
    }

    /**
     * Texte partagé vers l'application (« Partager → ARENA/X »), ou demande de
     * nouvelle question depuis l'appui long sur l'icône.
     */
    private String pendingShare = null;

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action) && "text/plain".equals(intent.getType())) {
            String t = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (t != null && !t.trim().isEmpty()) {
                pendingShare = t.trim();
                deliverShare();
            }
        } else if ("com.arenax.app.NEW_QUESTION".equals(action)) {
            runJs("window.__axNewQuestion && window.__axNewQuestion()");
        }
    }

    private void deliverShare() {
        if (pendingShare == null) return;
        final String payload = pendingShare;
        pendingShare = null;
        runJs("window.__axSharedText && window.__axSharedText(" + jsStr(payload) + ")");
    }

    /** Pont injecté après le chargement : comble les manques du WebView. */
    private static final String SHIM =
        "(function(){" +
        "  if (window.__axBridge) return; window.__axBridge = 1;" +
        "  if (!window.ArenaAndroid) return;" +
        "  var blobs = {};" +
        "  var create = URL.createObjectURL;" +
        "  URL.createObjectURL = function(o){ var u = create.call(URL, o); blobs[u] = o; return u; };" +
        "  document.addEventListener('click', function(e){" +
        "    var a = e.target && e.target.closest ? e.target.closest('a[download]') : null;" +
        "    if (!a) return;" +
        "    var href = a.getAttribute('href') || '';" +
        "    var blob = blobs[href];" +
        "    if (blob && blob.text) {" +
        "      e.preventDefault(); e.stopPropagation();" +
        "      blob.text().then(function(t){" +
        "        window.ArenaAndroid.saveFile(a.getAttribute('download') || 'arena-x.json', t);" +
        "      });" +
        "    }" +
        "  }, true);" +
        "  try {" +
        "    navigator.share = function(d){" +
        "      if (!d || !d.files || !d.files.length) return Promise.reject(new Error('partage non disponible'));" +
        "      var f = d.files[0];" +
        "      return f.text().then(function(t){ window.ArenaAndroid.saveFile(f.name || 'arena-x.json', t); });" +
        "    };" +
        "    navigator.canShare = function(d){ return !!(d && d.files && d.files.length); };" +
        "  } catch (err) {}" +
        "})();";

    /** Message natif si le moteur d'affichage ne peut pas être créé. */
    private void afficherEcranSecours(Throwable cause) {
        try {
            android.widget.LinearLayout box = new android.widget.LinearLayout(this);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setBackgroundColor(0xFF05060A);
            int pad = Math.round(26 * getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, pad);

            android.widget.TextView titre = new android.widget.TextView(this);
            titre.setText("ARENA//X");
            titre.setTextColor(0xFFE8ECF5);
            titre.setTextSize(22);

            android.widget.TextView msg = new android.widget.TextView(this);
            String detail = cause == null ? "" : String.valueOf(cause.getMessage());
            msg.setText("Le moteur d'affichage d'Android ne répond pas.\n\n" +
                    "Tes clés et ton historique sont intacts. Mets « Android System WebView » " +
                    "à jour dans le Play Store, puis relance l'application.\n\n" +
                    (detail.length() > 200 ? detail.substring(0, 200) : detail));
            msg.setTextColor(0xFF9AA6BD);
            msg.setTextSize(14);
            msg.setPadding(0, pad, 0, pad);

            android.widget.Button store = new android.widget.Button(this);
            store.setText("Ouvrir le Play Store");
            store.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("market://details?id=com.google.android.webview")));
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.webview")));
                    } catch (Exception ignored) { }
                }
            });

            box.addView(titre);
            box.addView(msg);
            box.addView(store);
            setContentView(box);
        } catch (Throwable ignored) { }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        handleIntent(getIntent());

        /* Une seule différence avec la 1.5 (qui s'ouvrait) : si Android refuse
           de créer le moteur d'affichage, on affiche un message au lieu de
           fermer l'application. Rien d'autre n'a changé. */
        try {
            web = new WebView(this);
        } catch (Throwable t) {
            Log.e(TAG, "WebView impossible a creer", t);
            web = null;
            afficherEcranSecours(t);
            return;
        }
        web.setBackgroundColor(0xFF05060A);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setUseWideViewPort(false);
        s.setLoadWithOverviewMode(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setUserAgentString(s.getUserAgentString() + " ArenaXApp/1.0");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && "appassets.androidplatform.net".equals(uri.getHost())) return false;
                /* Liens externes (clés API, crédits, dépôt) : navigateur du téléphone. */
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                catch (Exception e) { Log.w(TAG, "lien externe non ouvrable: " + uri, e); }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(SHIM, null);
                deliverShare();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                final boolean mic = hasAudio(request.getResources());
                runOnUiThread(() -> {
                    if (!mic) { request.deny(); return; }
                    pendingMic = request;
                    if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                        pendingMic = null;
                    } else {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
                    }
                });
            }

            private boolean hasAudio(String[] resources) {
                for (String r : resources) if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) return true;
                return false;
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, final JsResult result) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                        .setNegativeButton(android.R.string.cancel, (d, w) -> result.cancel())
                        .setOnCancelListener(d -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(intent, "Choisir une sauvegarde JSON"), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    Toast.makeText(MainActivity.this, "Aucune application de fichiers trouvée.", Toast.LENGTH_LONG).show();
                    return false;
                }
            }
        });

        /* Téléchargements http(s) éventuels (aucun aujourd'hui, mais sans risque). */
        web.setDownloadListener((url, userAgent, contentDisposition, mimeType, length) -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
            catch (Exception ignored) { }
        });

        voiceOut = new VoiceOutput(this);
        voiceOut.setCallback(new VoiceOutput.Callback() {
            /* Fin de la LECTURE : nom distinct de la fin de dictée, sinon le
               champ de saisie se retrouvait déverrouillé au mauvais moment. */
            @Override public void onDone(String id, boolean interrupted) {
                runJs("window.__axOnSpeechDone && window.__axOnSpeechDone(" + interrupted + ")");
            }
            @Override public void onStart() {
                /* Rien à signaler : le bouton est déjà passé en « arrêter ». */
            }
        });

        web.addJavascriptInterface(new Bridge(), "ArenaAndroid");
        setContentView(web);
        web.loadUrl(START_URL);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_MIC) return;
        boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (pendingMic != null) {
            if (ok) pendingMic.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
            else pendingMic.deny();
            pendingMic = null;
        }
        if (!ok) Toast.makeText(this, "Micro refusé : la voix ne peut pas fonctionner.", Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                result = new Uri[]{data.getData()};
            }
            if (fileCallback != null) {
                fileCallback.onReceiveValue(result);
                fileCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        voiceIn.stop();
        if (voiceOut != null) { voiceOut.stop(); voiceOut.shutdown(); }
        super.onDestroy();
    }

    /** API exposée au JavaScript sous le nom window.ArenaAndroid. */
    public class Bridge {

        @JavascriptInterface
        public String platform() {
            return "android";
        }

        /* ── Voix ────────────────────────────────────────────────────────── */

        /** Le téléphone sait-il écouter ? */
        @JavascriptInterface
        public boolean speechAvailable() {
            return voiceIn.available();
        }

        /** Demande l'autorisation micro (une seule fois par installation). */
        @JavascriptInterface
        public boolean ensureMicPermission() {
            if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) return true;
            runOnUiThread(() -> requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC));
            return false;
        }

        /** Démarre l'écoute ; le résultat arrive par window.__axOnSpeech. */
        @JavascriptInterface
        public void startListening(final String lang) {
            voiceIn.setLanguage(lang);
            runOnUiThread(() -> voiceIn.start((text, error, finalResult) ->
                runJs("window.__axOnSpeech && window.__axOnSpeech(" + jsStr(text) + "," +
                        jsStr(error) + "," + finalResult + ")")));
        }

        @JavascriptInterface
        public void stopListening() {
            runOnUiThread(() -> voiceIn.stop());
        }

        /** Le moteur de synthèse est-il disponible ? */
        @JavascriptInterface
        public boolean speechOutputAvailable() {
            return voiceOut != null && (voiceOut.ready() || !voiceOut.failed());
        }

        @JavascriptInterface
        public void speak(final String text, final String lang) {
            if (voiceOut == null) return;
            runOnUiThread(() -> {
                voiceOut.setLanguage(lang);
                voiceOut.speak(text);
            });
        }

        @JavascriptInterface
        public void stopSpeaking() {
            if (voiceOut != null) runOnUiThread(() -> voiceOut.stop());
        }

        /* ── Clés chiffrées ─────────────────────────────────────────────── */

        /** Enregistre les clés dans le stockage chiffré (Keystore Android). */
        @JavascriptInterface
        public boolean saveKeys(final String json) {
            return SecureStore.save(MainActivity.this, json);
        }

        /** Relit les clés chiffrées ; "" s'il n'y en a pas. */
        @JavascriptInterface
        public String loadKeys() {
            return SecureStore.load(MainActivity.this);
        }

        @JavascriptInterface
        public void clearKeys() {
            SecureStore.clear(MainActivity.this);
        }

        @JavascriptInterface
        public String version() {
            return "1.0";
        }

        /**
         * Écrit un fichier texte dans les Téléchargements du téléphone.
         * Remplace le téléchargement blob du navigateur, absent du WebView.
         */
        @JavascriptInterface
        public void saveFile(final String name, final String text) {
            final String safe = (name == null || name.trim().isEmpty())
                    ? "arena-x.json"
                    : name.replaceAll("[^A-Za-z0-9._-]", "_");
            final String body = text == null ? "" : text;

            runOnUiThread(() -> {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                        values.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                        values.put(MediaStore.Downloads.IS_PENDING, 1);
                        ContentResolver resolver = getContentResolver();
                        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                        if (uri == null) throw new IllegalStateException("écriture refusée");
                        try (OutputStream out = resolver.openOutputStream(uri)) {
                            if (out != null) out.write(body.getBytes(StandardCharsets.UTF_8));
                        }
                        values.clear();
                        values.put(MediaStore.Downloads.IS_PENDING, 0);
                        resolver.update(uri, values, null, null);
                        Toast.makeText(MainActivity.this, "Enregistré dans Téléchargements : " + safe, Toast.LENGTH_LONG).show();
                    } else {
                        File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                        if (dir == null) dir = getFilesDir();
                        File file = new File(dir, safe);
                        try (FileOutputStream out = new FileOutputStream(file)) {
                            out.write(body.getBytes(StandardCharsets.UTF_8));
                        }
                        Toast.makeText(MainActivity.this, "Enregistré : " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "saveFile a échoué", e);
                    Toast.makeText(MainActivity.this, "Échec de l'enregistrement : " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }
    }
}
