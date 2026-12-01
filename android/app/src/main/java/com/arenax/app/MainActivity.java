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
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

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
    private static final String BOOT_URL = "https://appassets.androidplatform.net/assets/boot.html";
    private static final int REQ_FILE = 1001;
    private static final int REQ_MIC = 1002;
    /* Redémarrage automatique : si deux plantages se suivent en moins de
       trois secondes, l'application se contente de l'écran d'erreur. */
    private static final String PREFS = "arenax-app";
    private static final String PREF_LAST_CRASH = "lastCrash";
    private static final long RELANCE_MIN_MS = 3000;

    private WebView web;
    private FrameLayout root;
    /* Superposition native : tant que la page n'a pas confirmé qu'elle est
       prête, elle recouvre le WebView. On ne voit donc jamais un écran noir. */
    private LinearLayout voile;
    private TextView voileEtat;
    private TextView voileDetail;
    private View page;
    private boolean pagePrete;
    private boolean crashed;
    private WebViewAssetLoader assetLoader;
    private ValueCallback<Uri[]> fileCallback;
    private final VoiceInput voiceIn = new VoiceInput(this);
    private VoiceOutput voiceOut;
    private PermissionRequest pendingMic;

    /** Exécute du JavaScript dans la page, sans casser si elle est absente. */
    private void runJs(final String code) {
        runOnUiThread(() -> {
            WebView w = web;
            if (w == null) return;
            try { w.evaluateJavascript(code, null); } catch (Exception ignored) { }
        });
    }

    /** Détruit la page courante, sans jamais faire tomber l'application. */
    private void dropWeb() {
        final WebView w = web;
        web = null;
        if (w == null) return;
        try { root.removeView(w); } catch (Exception ignored) { }
        try { w.stopLoading(); } catch (Exception ignored) { }
        try { w.setWebChromeClient(null); } catch (Exception ignored) { }
        try { w.destroy(); } catch (Exception ignored) { }
    }

    /** Charge la page de secours : elle n'utilise aucun script de l'appli. */
    private void loadBootPage(final String raison) {
        runOnUiThread(() -> {
            try {
                dropWeb();
                final WebView w = new WebView(MainActivity.this);
                w.setBackgroundColor(0xFF05060A);
                w.getSettings().setJavaScriptEnabled(true);
                w.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                        Uri uri = request.getUrl();
                        if (uri != null && "appassets.androidplatform.net".equals(uri.getHost())) return false;
                        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) { }
                        return true;
                    }
                    @Override
                    public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                        /* Même l'écran de secours a cédé : on le dit, sans mourir. */
                        try { root.removeAllViews(); } catch (Exception ignored) { }
                        return true;
                    }
                });
                w.addJavascriptInterface(new BootBridge(), "ArenaAndroid");
                root.removeAllViews();
                root.addView(w, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                web = w;
                w.loadUrl(BOOT_URL + (raison == null || raison.isEmpty() ? "" :
                        "?r=" + Uri.encode(raison.length() > 160 ? raison.substring(0, 160) : raison)));
            } catch (Throwable t) {
                Log.e(TAG, "page de secours impossible", t);
                showEngineScreen(t);
            }
        });
    }

    /** Pont minimal de la page de secours : un seul geste utile. */
    public class BootBridge {
        @JavascriptInterface
        public String platform() { return "android"; }

        /** Recharge la page principale sans toucher au stockage. */
        @JavascriptInterface
        public void bootFix() {
            runOnUiThread(MainActivity.this::reloadMain);
        }
    }

    /** Recharge la page principale par-dessus : clés et historique conservés. */
    private void reloadMain() {
        try {
            dropWeb();
            startMain();
        } catch (Throwable t) {
            Log.e(TAG, "rechargement impossible", t);
            loadBootPage(String.valueOf(t));
        }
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installCrashGuard();
        /* 1) On affiche d'ABORD un écran natif, sans le moindre WebView. Il est
              donc visible même si le moteur d'affichage est cassé : l'utilisateur
              voit que l'application démarre, au lieu d'un écran noir.
           2) On construit ensuite la page principale, et elle remplace cet écran.
              Si elle échoue, l'écran natif reste affiché avec la cause écrite. */
        try {
            prepare();
            showBootingScreen();
        } catch (Throwable t) {
            Log.e(TAG, "prepare impossible", t);
        }
        /* Un court délai : l'écran natif apparaît AVANT que le WebView ne soit
           créé, donc il est réellement visible si la création bloque. */
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                if (!isFinishing()) startMain();
            } catch (Throwable t) {
                Log.e(TAG, "demarrage de la page impossible", t);
                /* Le voile reste affiché et porte l'erreur : l'utilisateur peut
                   nous la montrer au lieu de rester devant un écran noir. */
                direVoile("La page n'a pas pu démarrer", String.valueOf(t));
            }
        }, 350);
    }

    /** Partie commune : racine d'affichage, chargeur d'assets, partage. */
    private void prepare() {
        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        handleIntent(getIntent());

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF05060A);
        setContentView(root);
    }

    /** Construit et affiche la page principale. Réutilisable après un incident. */
    private void startMain() {
        /* Créer un WebView peut échouer sur un téléphone dont le moteur
           d'affichage est cassé, désactivé ou en cours de mise à jour. Avant,
           cette exception tuait l'application au démarrage. Maintenant on
           affiche un écran qui explique quoi faire. */
        try {
            web = new WebView(this);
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
            public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                /* Le moteur de rendu Android a planté (mémoire insuffisante sur
                   une très longue réponse). Sans cette méthode, Android ferme
                   l'application : on la remplace par un écran de secours. */
                crashed = true;
                try { root.removeView(view); view.destroy(); } catch (Exception ignored) { }
                web = null;
                showCrashScreen(detail != null && detail.didCrash());
                return true;
            }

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
                try {
                    view.evaluateJavascript(SHIM, null);
                    /* Confirmation immédiate : la page a été chargée. Si son
                       script échoue ensuite, elle appelle pageErreur(). */
                    view.evaluateJavascript(
                        "try{(function(){var A=window.ArenaAndroid;if(A&&A.pagePrete)A.pagePrete();})()}catch(e){}",
                        null);
                } catch (Exception ignored) { }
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

        if (voiceOut == null) {
            try {
                voiceOut = new VoiceOutput(this);
            } catch (Exception e) {
                Log.w(TAG, "synthese vocale indisponible", e);
                voiceOut = null;
            }
        }
        if (voiceOut != null) {
            try {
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
            } catch (Exception e) {
                Log.w(TAG, "lecture vocale indisponible", e);
            }
        }

            web.addJavascriptInterface(new Bridge(), "ArenaAndroid");
            pagePrete = false;
            root.addView(web, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            /* Le voile natif repasse au-dessus : tant que la page n'a pas dit
               « je suis prête », on voit un écran utile, jamais du noir. */
            if (voile == null) showBootingScreen();
            else voile.bringToFront();
            web.loadUrl(START_URL);
            /* Filet : si la page ne dit rien au bout de 12 s, on affiche la
               raison possible au lieu de laisser « Démarrage… » indéfiniment. */
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                if (!pagePrete) {
                    direVoile("La page ne répond pas encore",
                            "Le moteur web d'Android est peut-être en cause. Tu peux mettre " +
                            "« Android System WebView » à jour, puis relancer l'application.");
                }
            }, 12000);
        } catch (Throwable t) {
            /* Moteur d'affichage absent ou cassé : on explique au lieu de fermer. */
            Log.e(TAG, "WebView inutilisable", t);
            web = null;
            showNativeFallback(t);
        }
    }

    /** Écran de secours quand le moteur de rendu a planté : l'appli reste ouverte. */
    private void showCrashScreen(final boolean crashed) {
        if (isFinishing()) return;
        root.removeAllViews();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(28), dp(28), dp(28), dp(28));
        box.setBackgroundColor(0xFF05060A);

        TextView titre = new TextView(this);
        titre.setText(crashed ? "L'affichage a été interrompu" : "L'affichage a manqué de mémoire");
        titre.setTextColor(0xFFE8ECF5);
        titre.setTextSize(20);
        titre.setGravity(Gravity.CENTER);

        TextView corps = new TextView(this);
        corps.setText("Ton historique et tes clés sont intacts.\n\n" +
                "C'est le moteur d'affichage d'Android qui a cédé sur une réponse trop longue, " +
                "pas l'application. Recharge l'écran pour continuer.");
        corps.setTextColor(0xFF9AA6BD);
        corps.setTextSize(15);
        corps.setGravity(Gravity.CENTER);
        corps.setPadding(0, dp(14), 0, dp(22));

        Button bouton = new Button(this);
        bouton.setText("Recharger l'écran");
        bouton.setOnClickListener(v -> recreate());

        Button avis = new Button(this);
        avis.setText("Un moteur d'affichage à jour évite ce plantage");
        avis.setOnClickListener(v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + "com.google.android.webview")));
            } catch (Exception e) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
                catch (Exception ignored) { }
            }
        });

        box.addView(titre);
        box.addView(corps);
        box.addView(bouton);
        box.addView(avis);
        root.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /**
     * Le moteur d'affichage (WebView) est absent, cassé ou en cours de mise à
     * jour. Sans ce message, l'application se fermait sans rien expliquer.
     */
    private void showEngineScreen(Throwable cause) {
        if (root == null) {
            root = new FrameLayout(this);
            root.setBackgroundColor(0xFF05060A);
            setContentView(root);
        }
        root.removeAllViews();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(26), dp(26), dp(26), dp(26));

        TextView titre = new TextView(this);
        titre.setText("Le moteur d'affichage d'Android ne répond pas");
        titre.setTextColor(0xFFE8ECF5);
        titre.setTextSize(20);
        titre.setGravity(Gravity.CENTER);

        TextView corps = new TextView(this);
        corps.setText("ARENA//X se sert de « Android System WebView », le composant qui affiche " +
                "les pages dans toutes les applications. Il est peut-être désactivé, ou en cours " +
                "de mise à jour.\n\nTes clés et ton historique ne sont pas touchés.\n\n" +
                "1. Ouvre le Play Store et mets « Android System WebView » à jour.\n" +
                "2. Dans les réglages du téléphone, vérifie qu'il n'est pas DÉSACTIVÉ.\n" +
                "3. Reviens ici et appuie sur Réessayer.");
        corps.setTextColor(0xFF9AA6BD);
        corps.setTextSize(15);
        corps.setGravity(Gravity.CENTER);
        corps.setPadding(0, dp(14), 0, dp(22));

        Button store = new Button(this);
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

        Button reglages = new Button(this);
        reglages.setText("Voir WebView dans les réglages");
        reglages.setOnClickListener(v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:com.google.android.webview")));
            } catch (Exception e) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
                catch (Exception ignored) { }
            }
        });

        Button reessayer = new Button(this);
        reessayer.setText("Réessayer");
        reessayer.setOnClickListener(v -> recreate());

        box.addView(titre);
        box.addView(corps);
        box.addView(reessayer);
        box.addView(store);
        box.addView(reglages);
        root.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /**
     * Écran affiché pendant la construction : 100 % natif, aucun WebView.
     * Si la page principale est lente ou impossible à créer, l'utilisateur
     * voit quand même que l'application est ouverte.
     */
    private void showBootingScreen() {
        if (root == null) return;
        pagePrete = false;
        voile = new LinearLayout(this);
        voile.setOrientation(LinearLayout.VERTICAL);
        voile.setGravity(Gravity.CENTER);
        voile.setPadding(dp(26), dp(26), dp(26), dp(26));
        voile.setBackgroundColor(0xFF05060A);
        voile.setClickable(true);          /* on ne clique pas « à travers » */

        TextView logo = new TextView(this);
        logo.setText("ARENA//X");
        logo.setTextColor(0xFFE8ECF5);
        logo.setTextSize(22);
        logo.setGravity(Gravity.CENTER);

        voileEtat = new TextView(this);
        voileEtat.setText("Démarrage…");
        voileEtat.setTextColor(0xFF9AA6BD);
        voileEtat.setTextSize(15);
        voileEtat.setGravity(Gravity.CENTER);
        voileEtat.setPadding(0, dp(14), 0, 0);

        /* Diagnostic toujours visible, même si rien d'autre ne s'affiche. */
        TextView diag = new TextView(this);
        diag.setText(diagnosticTexte());
        diag.setTextColor(0xFF6B7488);
        diag.setTextSize(11);
        diag.setGravity(Gravity.CENTER);
        diag.setPadding(0, dp(10), 0, 0);
        diag.setTextIsSelectable(true);

        voileDetail = new TextView(this);
        voileDetail.setTextColor(0xFF6B7488);
        voileDetail.setTextSize(11);
        voileDetail.setGravity(Gravity.CENTER);
        voileDetail.setPadding(0, dp(10), 0, 0);
        voileDetail.setVisibility(View.GONE);
        voileDetail.setTextIsSelectable(true);   /* on peut copier l'erreur */

        voile.addView(logo);
        voile.addView(voileEtat);
        voile.addView(diag);
        voile.addView(voileDetail);
        root.addView(voile, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    /**
     * Petit rapport lisible sur l'état du moteur d'affichage. Affiché dès le
     * démarrage : si l'application ne va pas plus loin, l'utilisateur voit
     * au moins la version de WebView et du paquet, et peut les montrer.
     */
    private String diagnosticTexte() {
        StringBuilder b = new StringBuilder();
        try {
            b.append("WebView : ");
            android.content.pm.PackageInfo wv = android.webkit.WebView.getCurrentWebViewPackage();
            b.append(wv == null ? "aucun moteur installé" :
                    String.valueOf(wv.packageName) + " " + String.valueOf(wv.versionName));
        } catch (Throwable t) {
            b.append("inconnu (" + t.getClass().getSimpleName() + ")");
        }
        try {
            android.content.pm.PackageInfo moi = getPackageManager().getPackageInfo(getPackageName(), 0);
            b.append("\nVersion : ").append(moi.versionName)
             .append(" (").append(moi.versionCode).append(")");
        } catch (Throwable ignored) { }
        try {
            b.append("\nAndroid : ").append(android.os.Build.VERSION.RELEASE)
             .append(" · ").append(android.os.Build.MANUFACTURER)
             .append(" ").append(android.os.Build.MODEL);
        } catch (Throwable ignored) { }
        return b.toString();
    }

    /** Écrit un état (et un détail lisible) sur le voile natif. */
    private void direVoile(final String etat, final String detail) {
        runOnUiThread(() -> {
            try {
                if (voileEtat != null && etat != null) voileEtat.setText(etat);
                if (voileDetail != null && detail != null && !detail.isEmpty()) {
                    voileDetail.setText(detail.length() > 400 ? detail.substring(0, 400) : detail);
                    voileDetail.setVisibility(View.VISIBLE);
                }
            } catch (Exception ignored) { }
        });
    }

    /** Retire le voile : la page a confirmé qu'elle est prête. */
    private void leverVoile() {
        runOnUiThread(() -> {
            try {
                ViewGroup parent = voile == null ? null : (ViewGroup) voile.getParent();
                if (parent != null) parent.removeView(voile);
            } catch (Exception ignored) { }
            voile = null;
            voileEtat = null;
            voileDetail = null;
        });
    }

    /**
     * Secours SANS WebView : visible même si le moteur d'affichage est hors
     * service. C'est le dernier filet de l'application.
     */
    private void showNativeFallback(Throwable cause) {
        if (root == null) {
            root = new FrameLayout(this);
            root.setBackgroundColor(0xFF05060A);
            setContentView(root);
        }
        root.removeAllViews();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(26), dp(26), dp(26), dp(26));

        TextView titre = new TextView(this);
        titre.setText("L'application est ouverte, mais la page n'a pas pu démarrer");
        titre.setTextColor(0xFFE8ECF5);
        titre.setTextSize(19);
        titre.setGravity(Gravity.CENTER);

        TextView corps = new TextView(this);
        corps.setText("Tes clés et ton historique ne sont pas effacés.\n\n" +
                diagnosticTexte() + "\n\n" +
                "Si le moteur web est absent ou cassé, mets « Android System WebView » à jour " +
                "dans le Play Store, puis appuie sur Réessayer.\n\n" +
                (cause == null ? "" : "Détail : " + String.valueOf(cause.getMessage()).substring(0,
                        Math.min(160, String.valueOf(cause.getMessage()).length()))));
        corps.setTextColor(0xFF9AA6BD);
        corps.setTextSize(14);
        corps.setGravity(Gravity.CENTER);
        corps.setPadding(0, dp(14), 0, dp(22));
        corps.setTextIsSelectable(true);

        Button reessayer = new Button(this);
        reessayer.setText("Réessayer");
        reessayer.setOnClickListener(v -> {
            try {
                showBootingScreen();
                startMain();
            } catch (Throwable t) {
                showNativeFallback(t);
            }
        });

        Button store = new Button(this);
        store.setText("Mettre WebView à jour");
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

        Button reglages = new Button(this);
        reglages.setText("Voir WebView dans les réglages");
        reglages.setOnClickListener(v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:com.google.android.webview")));
            } catch (Exception e) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
                catch (Exception ignored) { }
            }
        });

        box.addView(titre);
        box.addView(corps);
        box.addView(reessayer);
        box.addView(store);
        box.addView(reglages);
        root.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /**
     * Filet de sécurité : sans lui, la moindre exception Java non prévue tue le
     * processus et Android affiche « l'application s'est fermée car elle comporte
     * un bug ». Ici, on note la cause dans un fichier, puis on relance l'écran
     * (une seule fois : si ça se reproduit tout de suite, on s'arrête).
     */
    private void installCrashGuard() {
        final Thread.UncaughtExceptionHandler precedent = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            String trace = Log.getStackTraceString(error);
            try {
                File f = new File(getFilesDir(), "derniere-erreur.txt");
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write((error.getClass().getName() + "\n" + trace).getBytes(StandardCharsets.UTF_8));
                }
            } catch (Exception ignored) { }
            Log.e(TAG, "erreur non rattrapée", error);

            /* On n'essaie PAS de relancer l'écran ici : une relance immédiate
               peut boucler à l'infini si le démarrage est lent, et l'écran ne
               s'ouvre alors jamais. On laisse Android afficher l'application
               comme arrêtée ; au lancement suivant, la cause est dans le
               fichier « derniere-erreur.txt ». */
            if (precedent != null) precedent.uncaughtException(thread, error);
            else android.os.Process.killProcess(android.os.Process.myPid());
        });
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
        try {
            if (web != null && web.canGoBack()) {
                web.goBack();
                return;
            }
        } catch (Exception ignored) { }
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
        try { if (web != null) web.onPause(); } catch (Exception ignored) { }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { if (web != null) web.onResume(); } catch (Exception ignored) { }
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
         * Appelée par la page dès qu'elle est affichée : c'est la preuve que le
         * moteur web fonctionne. Le voile natif se retire alors, et pas avant.
         */
        @JavascriptInterface
        public void pagePrete() {
            pagePrete = true;
            leverVoile();
        }

        /** La page a échoué : on affiche le message sur le voile natif. */
        @JavascriptInterface
        public void pageErreur(final String message) {
            direVoile("La page a échoué", message);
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
