# Comment construire une arène d'IA performante en un seul fichier HTML

Ce guide accompagne `ai-arena/index.html` — un fichier autonome d'environ 190 Ko qui propose
**deux modes** : en collaboration, plusieurs modèles rédigent des brouillons en parallèle puis
un synthétiseur produit une réponse finale unique ; en solo, un seul modèle répond directement.
Streaming, métriques, crédits OpenRouter suivis à chaque manche, sauvegarde JSON automatique.
Il explique **les décisions techniques** et **ce qu'il faut éviter**.

---

## 1. Pourquoi un seul fichier ?

| Contrainte | Un seul fichier HTML | Projet React/Vite classique |
|---|---|---|
| Mise en route | double-clic, `file://` suffit | `npm install` + build |
| Requêtes avant le premier pixel | **0** | JS + CSS + fonts |
| Hébergement | GitHub Pages, un dossier, une clé USB | build + pipeline |
| Mobile (Acode, Termux) | le fichier s'ouvre directement | build impossible |
| Débogage | un seul endroit | source maps, bundler |

Pour une arène d'IA, **95 % du temps est passé à attendre les fournisseurs** : le poids du
frontend est donc négligeable devant la latence réseau. Un fichier unique supprime les
requêtes bloquantes et rend l'outil transportable. C'est le bon compromis ici — pas pour une
application à 50 écrans.

---

## 2. Les leviers de performance réellement utilisés

### 2.1 Zéro ressource externe bloquante

Aucun CDN, aucune police web, aucun `fetch` au chargement :

```html
<!-- à éviter : 3 requêtes bloquantes avant le premier rendu -->
<script src="https://tailwindcss.com"></script>
<link href="https://fonts.googleapis.com/css2?family=Inter" rel="stylesheet">
```

À la place : **CSS inline dans `<style>`**, **SVG en sprite inline** pour les icônes,
**pile de polices système**.

```css
--sans: ui-sans-serif, system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
--mono: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
```

Une police système s'affiche **immédiatement** (0 octet, 0 FOUT) et reste lisible. Les
icônes sont des `<symbol>` réutilisés par `<use>` : quelques centaines d'octets au lieu
d'une police d'icônes de 50 Ko.

### 2.2 Le thème est décidé avant le premier pixel

Un script de 8 lignes dans `<head>` lit `localStorage` et pose `data-theme` **avant** le
rendu : aucun flash blanc au rechargement. Le reste du CSS bascule par variables :

```css
:root { --bg: #07080b; --text: #e9edf5; }
[data-theme="light"] { --bg: #f6f6f1; --text: #15181e; }
```

### 2.3 Le streaming est la performance perçue

Attendre la réponse complète de GPT-4o = 5 à 20 s d'écran figé. En streaming, le premier
token arrive en ~300 ms. On affiche donc **au fil de l'eau**, avec `fetch` + `ReadableStream` :

```js
const reader = res.body.getReader();
const decoder = new TextDecoder();
let buffer = "";

function pump() {
  return reader.read().then(({ done, value }) => {
    if (done) return;
    buffer += decoder.decode(value, { stream: true });
    let i;
    while ((i = buffer.indexOf("\n")) !== -1) {   // SSE = une ligne = un événement
      const line = buffer.slice(0, i).replace(/\r$/, "");
      buffer = buffer.slice(i + 1);
      if (line.startsWith("data:")) {
        const data = line.slice(5).trim();
        if (data === "[DONE]") return;
        const json = JSON.parse(data);
        const delta = json.choices?.[0]?.delta?.content;
        if (delta) onDelta(delta);                // texte brut, pas d'innerHTML
      }
    }
    return pump();
  });
}
```

Points importants :

- `TextDecoder(..., { stream: true })` : un caractère UTF-8 peut être coupé entre deux
  paquets réseau. Sans ça, « é » devient « Ã© ».
- Le parseur SSE **tolère** les lignes vides, les commentaires (`: OPENROUTER PROCESSING`)
  et les `data:` multi-lignes.
- `stream_options: { include_usage: true }` (OpenRouter) renvoie les **vrais** tokens.
  Chez Groq, les modèles classiques renvoient `usage` dans le dernier chunk.

### 2.4 Les mises à jour DOM sont limitées à une par image

```js
function onDelta(text) {
  raw += text;
  if (!frame) frame = requestAnimationFrame(flush);  // max 60 rendus/s
}
```

Sans ce garde-fou, un modèle rapide (Groq : 300–800 tok/s) déclenche des centaines de
réécritures par seconde et fait chauffer le téléphone.

Le Markdown n'est **analysé qu'à la fin** du stream (pendant le stream on affiche du texte
brut) : c'est le meilleur rapport simplicité / coût.

### 2.5 Défilement : un seul calcul par frame

```js
window.addEventListener("scroll", () => {
  if (scrollRaf) return;                       // déjà planifié
  state.stick = innerHeight + scrollY >= scrollHeight - 210;
}, { passive: true });
```

`passive: true` évite de bloquer le défilement. Et si l'utilisateur remonte lire une
réponse, **on arrête de le tirer vers le bas** : un bouton « Dernière réponse » apparaît.

### 2.6 Sauvegarde différée

`localStorage.setItem` est synchrone et peut coûter plusieurs millisecondes. On écrit :

- pendant le stream : au maximum toutes les 600 ms (`saveChatSoon`),
- à la fin de chaque réponse,
- dans `pagehide` / `beforeunload` pour ne rien perdre.

Et si le quota est dépassé, on **dégrade proprement** : on garde les 4 derniers échanges et
on prévient l'utilisateur, au lieu de planter.

### 2.7 Mesures honnêtes

Trois nombres utiles, mesurés avec `performance.now()` :

| Mesure | Calcul | Pourquoi |
|---|---|---|
| **TTFT** | premier delta − départ | réactivité perçue |
| **tok/s** | tokens ÷ (fin − premier delta) | débit réel pendant la génération |
| **coût** | tokens × tarif ÷ 1 000 000 | ordre de grandeur |

Les tokens sont ceux de l'API quand elle les fournit ; sinon on estime (≈ 4 caractères par
token) et on l'indique par « ≈ ». Les tarifs sont dans une table en haut du fichier :
**ils changent**, et un prix affiché faux est pire que pas de prix.

---

## 3. Sécurité : trois règles non négociables

### 3.1 Ne jamais interpréter le HTML du modèle

Une réponse peut contenir `<img src=x onerror=...>`. Ici **tout le texte est échappé**
avant d'être transformé en Markdown, et le HTML brut s'affiche comme du texte :

```js
const ESCAPES = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };
const escHtml = (v) => String(v).replace(/[&<>"']/g, (c) => ESCAPES[c]);
```

Seul le Markdown *produit par notre propre parseur* finit dans `innerHTML`, avec des liens
forcés en `rel="noopener noreferrer nofollow"`.

### 3.2 Les clés API ne vont que chez le fournisseur

- saisies dans l'interface, jamais dans le code ni dans le dépôt ;
- stockées dans `localStorage` (ou `sessionStorage` si « mémoriser » est décoché) ;
- envoyées **directement** à `openrouter.ai` / `api.groq.com`, sans serveur intermédiaire.

C'est acceptable pour un usage personnel sur un appareil de confiance. Pour un site public,
il faut un proxy serveur (voir §6) : sinon n'importe qui peut lire les clés dans le
navigateur.

### 3.3 `.gitignore`

```
.env
.env.*
!.env.example
*.pem
*.key
```

Une clé poussée sur GitHub est compromise **immédiatement** (les robots scannent). Il faut
la révoquer, pas seulement supprimer le commit.

---

## 4. Ce qui n'allait pas dans `Yanis ia`, et les corrections

Le fichier `Yanis ia` déposé à la racine du dépôt partait d'une bonne idée (les 8 gratuites
ou les 8 payantes « collaborent », boutons 👍 / 👎). Dans son état, il ne pouvait pas
s'exécuter. Voici les défauts concrets, tous corrigés dans `ai-arena/index.html` :

| Problème | Conséquence | Correction |
|---|---|---|
| `fetch("https://groq.com")` | 405 / HTML au lieu du JSON | `https://api.groq.com/openai/v1/chat/completions` |
| `fetch("https://openrouter.ai")` | idem | `https://openrouter.ai/api/v1/chat/completions` |
| `"Authorization": Bearer${key}` | `ReferenceError`, en-tête invalide | `"Bearer " + key` |
| Template strings non fermées (`res-${...}`, `` Bearer${key}` ``) | **toute la page** ne parse pas | chaînes concaténées, `node --check` en pré-commit |
| Du texte Markdown collé à la fin du `<script>` | SyntaxError | fichier valide, séparé en sections commentées |
| `div.innerHTML = &lt;input …&gt;` | le HTML est échappé, aucun contrôle ne s'affiche | `document.createElement("input")` |
| `<script src="https://tailwindcss.com">` | ce n'est pas un CDN Tailwind (mauvais MIME + bloquant) | CSS maison, 0 requête |
| Classes `hidden` de Tailwind | aucun style sans Tailwind | `[hidden] { display: none !important }` et CSS propre |
| `id` contenant `/` (`res-meta-llama/...`) | `getElementById` ne le retrouve pas | identifiants indexés (`data-ti` / `data-ri`) |
| Aucun `AbortController` | impossible d'arrêter, pas de délai max | `AbortController` + bouton Stop + timeout 150 s |
| Aucune gestion d'erreur | écran figé « Calcul… » | messages par code HTTP (401, 402, 429, 5xx…) + détails dépliables |
| Clés en clair mais non persistées | à ressaisir à chaque rechargement | stockage local avec case « mémoriser » |
| Modèles retirés (Mixtral, Gemma 2, Llama 3.1 70B…) | erreurs 400/404 garanties | identifiants actuels + message explicite pour les modèles historiques |

---

## 5. Les identifiants de modèles vieillissent vite

Ta liste date de 2024. Depuis, les fournisseurs ont retiré plusieurs modèles :

| Modèle de ta liste | Statut | Remplaçant |
|---|---|---|
| Mixtral 8x7B (Groq) | retiré le 20/03/2025 | `openai/gpt-oss-120b` |
| Gemma 2 9B (Groq) | retiré | `openai/gpt-oss-20b` |
| Llama 3.1 70B `llama-3.1-70b-versatile` (Groq) | retiré le 24/01/2025 | `openai/gpt-oss-120b` |
| `llama-3.1-8b-instant` (Groq) | annoncé retiré en 2026 | `openai/gpt-oss-20b` |
| Gemini Flash 1.5 `:free`, Pixtral 12B `:free`, DeepSeek Chat `:free`, Llama 3.3 70B `:free` | plus « gratuits » sur OpenRouter (paliers supprimés) | `openrouter/free`, `nvidia/nemotron-3-super-120b-a12b:free` |

Le roster gratuit embarqué contient le routeur `openrouter/free`, les quatre modèles Groq
(`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `qwen/qwen3.8-27b`,
`openai/gpt-oss-safeguard-20b`) et les meilleurs `:free` d'OpenRouter
(`openai/gpt-oss-120b:free`, `google/gemma-4-31b-it:free`,
`google/gemma-4-26b-a4b-it:free`, `nvidia/nemotron-3-super-120b-a12b:free`).
`mergeCatalog()` réinjecte le routeur et les Groq s'ils manquent au catalogue distant. Quand l'API répond « modèle inexistant », la carte
affiche un message clair au lieu d'un écran muet. Pour remettre à jour la liste : `GET https://openrouter.ai/api/v1/models`
et `GET https://api.groq.com/openai/v1/models` (avec ta clé).

---

## 5 bis. Deux modes de réponse : collaboration et solo

Le même fichier sert deux stratégies, sans dupliquer le moteur :

```
state.style = "collab"                 state.style = "solo"
  panels[mode]  → N brouillons           soloModels[mode] → 1 modèle
  synths[mode]  → 1 synthétiseur         runSolo()        → 1 appel direct
  runRound() → runDraft() × N + runSynth()
```

- **Choix persisté** : `style`, `soloFree`, `soloPaid` sont stockés avec les autres réglages
  (`arenax.settings.v3`). Un modèle solo **par catalogue** : changer Gratuit/Premium ne
  perd pas la sélection de l'autre côté.
- **Source unique de vérité** : `currentKeys()` renvoie toujours `{ drafts, synth, solo, mode }`.
  Les deux moteurs (`runRound`, `runSolo`) et les deux rendus (`buildTurn`) lisent cette
  structure, donc le reste du code (crédits, historique, sauvegarde JSON) est partagé.
- **Une manche solo = un seul appel**, donc un seul contrôleur d'annulation
  (`turn.id + ":solo"`), une seule carte dans le fil, et une seule ligne de métriques
  (« réponse N tok · coût réponse »). L'état de l'étape unique est dérivé de `turn.synth`.
- **Le panneau s'adapte** : en Solo, la liste devient une sélection unique (radio) et les
  onglets Brouillons/Synthèse ainsi que les presets disparaissent — pas de bouton inutile.
- **Catalogue piloté par les clés** : `pools()` masque un fournisseur dont la clé est absente
  (sauf si aucune clé n'existe, pour garder la démo utilisable). Le panneau gratuit par
  défaut prend **quatre brouillons répartis sur les deux fournisseurs** (Nemotron 3 Ultra,
  Gemma 4 31B et Inkling sur OpenRouter, gpt-oss-120b sur Groq) et **Qwen3.8 27B · Groq
  en synthèse**. Avec une clé Groq seule, on reste à 2 brouillons + 1 synthèse (palier
  8 000 tokens/minute) et `ensurePanels()` revalide brouillons, synthèse **et** modèle solo
  après chaque changement de clé.
- **Pourquoi Qwen3.8 27B et pas le routeur gratuit** : `openrouter/free` n'est pas un modèle,
  c'est un **routeur qui tire un modèle libre au hasard** à chaque requête (en filtrant sur
  les capacités demandées). Deux questions identiques peuvent donc recevoir deux qualités
  très différentes, et la limite est de **50 requêtes par jour** (1 000 après 10 $ de crédits
  achetés une fois) contre ~1 000 par jour chez Groq. Qwen3.8 27B est en plus le mieux noté
  des modèles gratuits : **34** sur l'indice AA v4.3.2, contre 12 pour gpt-oss-120b, 25 pour
  Inkling et 22,9 pour Nemotron 3 Ultra. Il reste joignable à la main pour qui préfère le
  routeur, et il est toujours utilisé en secours.
- **Premium sans crédits = repli réel, pas démo** : `hasPaidAccess()` exige une clé
  OpenRouter et, si le solde est connu, un solde > 0. Sinon `pools().paid` renvoie le roster
  gratuit, la manche porte `degraded: true` et l'interface affiche « premium non activé ».
  Dès que `refreshCredits()` voit un solde positif, `ensurePanels()` remplace le roster et
  les modèles payants reviennent — sans rechargement.
- **Limitation de débit Groq** : un sémaphore maison garde au maximum **2 requêtes Groq
  simultanées** ; les suivantes attendent leur tour (et sont annulées proprement par
  « Arrêter »), ce qui évite les 429 sur le palier gratuit.

---

## 5 ter. Sauvegarde GitHub en direct (API Contents)

L'app écrit dans un dépôt sans serveur : trois appels suffisent.

```
GET  /repos/{repo}/contents/{path}?ref={branch}   → { content (base64), sha }
PUT  /repos/{repo}/contents/{path}                → { message, content (base64), branch, sha? }
```

- **Le `sha` est obligatoire pour une mise à jour**, absent pour une création : on relit donc
  systématiquement le fichier avant d'écrire (`ghGetFile()` → `ghPutFile()`). Un 404 est
  traité comme « fichier absent », pas comme une erreur.
- **Encodage** : l'API exige du base64 sur de l'UTF-8. `TextEncoder` → `btoa` par tranches de
  32 Ko (sinon `String.fromCharCode.apply` explose sur les grosses sauvegardes), et
  `atob` → `TextDecoder` pour la lecture. Les accents français survivent.
- **Jeton** : *fine-grained*, portée limitée à un dépôt, permission `Contents: write`.
  Il vit dans une clé de stockage **séparée** (`arenax.github.v3`) et n'entre jamais dans
  `backupPayload()` : une sauvegarde partagée ne fuit pas le jeton.
- **Erreurs traduites** : 401 jeton invalide, 403 droit manquant, 404 dépôt/branche introuvable,
  409 conflit — au lieu d'un « HTTP 4xx » opaque.
- **Sauvegarde auto** : `maybeAutoBackup()` télécharge le fichier local **et** pousse sur GitHub
  si la configuration est complète, donc les deux copies restent alignées.

---

## 5 quater. Historique : plusieurs conversations, un tiroir à gauche

L'application garde désormais **plusieurs conversations**, listées dans un tiroir qui
s'ouvre par le bouton hamburger en haut à gauche (ou `Ctrl` + `Maj` + `H`).

```
arenax.chats.v3 = {
  v: 3,
  current: "cmvq…",                    // conversation ouverte
  list: [{ id, title, ts, updated, mode, style, turns: [ … ] }, …]
}
```

- **Migration silencieuse** : au premier démarrage de cette version, l'ancienne clé unique
  `arenax.chat.v3` est convertie en une conversation, puis supprimée. Rien à faire à la main.
- **Titre = premier prompt** (54 caractères max, tronqué proprement) : pas de titre inventé
  par un modèle, donc pas d'appel payant rien que pour nommer un fil.
- **Date honnête** : `turnsSig()` (nombre d'échanges + identifiant et taille de la dernière
  réponse) décide si `updated` bouge. Un simple rendu de l'interface ne fait pas remonter
  une conversation dans la liste.
- **Volumes** : 24 conversations, 8 échanges pour les conversations fermées, 32 pour celle
  qui est ouverte. Si le quota du navigateur est atteint, l'écriture réessaie en divisant
  le nombre de conversations puis le nombre d'échanges, et prévient une seule fois.
  Aucune écriture n'est tentée quand la mémoire est vide : un état transitoire ne peut pas
  effacer un historique relu partiellement.
- **Ce qui est sauvegardé** : conversation ouverte (identifiant + mode + style), puis
  réouverture directe au rechargement. Supprimer demande confirmation et est définitif ;
  il n'y a pas encore de renommage.
- **Sauvegarde JSON** : `backupPayload()` ajoute `chats` (toutes les conversations) à côté
  de `turns` (la conversation ouverte, conservé pour la compatibilité). Une restauration
  qui contient `chats` remplace l'historique, sinon l'ancien format reste accepté.
### Le fil se suit : mémoire des tours précédents

Avant, chaque question repartait de zéro : « et la deuxième ? » n'avait aucun
sens pour le modèle, puisqu'il ne recevait que la question du moment. Le fil
est désormais renvoyé au fournisseur sous forme de vraies paires
`user` / `assistant` : la question posée, puis **la réponse finale qui a été
affichée** (synthèse, ou à défaut le brouillon le plus complet).

Trois fonctions, dans l'ordre d'appel :

| Fonction | Rôle |
|---|---|
| `turnAnswer(t)` | la réponse visible d'un tour : synthèse, sinon meilleur brouillon |
| `historyMessages(turn, kind)` | les N derniers tours, tronqués, prêts pour l'API |
| `historyTokens(msgs)` | ce que cet historique coûte, pour ne pas dépasser la limite Groq |

Les bornes sont basses **exprès** : `HISTORY_DRAFTS_TURNS = 2` (brouillons),
`HISTORY_SYNTH_TURNS = 4` (synthèse), `HISTORY_Q_CHARS = 500`,
`HISTORY_DRAFTS_A_CHARS = 900`, `HISTORY_SYNTH_A_CHARS = 1600`.

Pourquoi si peu : la limite gratuite de Groq est d'environ **8 000 tokens par
minute**, partagés par les quatre brouillons. Un historique complet ferait
attendre l'utilisateur plusieurs minutes avant la première réponse. La synthèse
a droit au double de recul parce qu'elle a besoin de comprendre l'enchaînement,
pas les brouillons.

Cas particulier : **une photo jointe n'est pas renvoyée** dans l'historique. Le
texte de la question et de la réponse l'est, l'image non — sinon quatre
brouillons paieraient l'image une deuxième fois.

### Réponse coupée : plafond, reprise, bouton

Deux causes distinctes, corrigées ensemble :

1. **Le plafond était trop bas.** Toutes les réponses étaient limitées à
   **1 024 tokens** (≈ 700 mots), et la limite n'était jamais relevée. Une
   réponse en six parties — le format de la consigne d'auto-formation —
   s'arrêtait donc vers la troisième. Nouveau défaut : **4 096**, et surtout
   un plancher `ANSWER_FLOOR = 4096` appliqué à la **réponse finale** (synthèse
   et solo), même si le réglage du panneau est resté bas. Les brouillons n'ont
   pas ce plancher : ce sont des matériaux bruts, pas la réponse qu'on lit.
2. **Rien ne reprenait.** Quand le fournisseur renvoie `finish_reason: "length"`,
   l'application relance maintenant le modèle sur sa propre suite
   (`streamComplete`, 2 reprises maximum) avec la consigne
   `CONTINUE_PROMPT` — « continue exactement là où tu t'es arrêté, sans
   répéter ». Les morceaux sont recollés par `resumeJoin`, qui ne colle un
   espace que si nécessaire (`phrase.` + `Suite` → « phrase. Suite » mais
   `phrase` + `, suite` → « phrase, suite »).

Si la réponse est **encore** coupée après les deux reprises, l'application ne
fait plus semblant : un bandeau **« coupée »** et un bouton **Continuer**
apparaissent sous la réponse. Le compteur `metrics.resumes` indique au passage
combien de reprises ont eu lieu.

Coût : chaque reprise est un appel payant comme un autre. En gratuit, 0 $ ; en
premium, compter le prix d'une seconde génération de la longueur du
dépassement. C'est mesuré, pas estimé au doigt mouillé : `usage` des deux
appels est additionné (`sumUsage`).

### Un seul flux : plus de blancs pendant la réponse

Trois défauts d'affichage donnaient l'impression que la réponse « se coupait »,
alors que le texte arrivait bien :

| Symptôme | Cause mesurée | Correctif |
|---|---|---|
| Écran vide pendant la consultation | La carte de réponse n'était créée qu'à la fin de la consultation (10–20 s) | `buildSynth` est appelée dès la construction du tour, avec l'état « en préparation » |
| Trou entre brouillons et réponse | Les 4 brouillons s'ouvraient en grand et grandissaient, puis se refermaient d'un coup | Repliés par défaut, hauteur plafonnée (`min(46vh, 420px)`), 5 lignes par carte en cours |
| Page qui saute à l'arrivée de la synthèse | `follow()` collait au bas du document — donc au bas des brouillons | `follow()` cale maintenant le **bas de la carte de réponse** à 85 % de la hauteur visible |

En plus : `paintSynth` met la carte à jour **en place** (`replaceChildren`) au
lieu de la remplacer, ce qui évite de perdre l'ancrage du défilement ; l'aperçu
(`livePreview`) affiche le brouillon le plus avancé, mis à jour à chaque
morceau reçu par `syncPreview` ; et une barre de progression indéterminée
montre que ça travaille.

Mesures au navigateur, en simulant un vrai flux morceau par morceau : premier
texte visible à **~600 ms**, passage à la réponse finale vers 2,4 s, **zéro saut
de mise en page de plus de 150 px**, zéro erreur console. L'ordre du DOM est
vérifié : `collab-head` → `synth` → `drafts-wrap`.

### Preset « Photo »

Un cinquième bouton dans le panneau (`data-preset="photo"`, icône appareil photo) pré-sélectionne
d'un coup les modèles qui **lisent une image**, sans toucher au reste :

| Mode | Brouillons | Synthèse | Coût d'une question avec 1 photo |
| --- | --- | --- | --- |
| Gratuit | Nemotron 3 Nano Omni, Gemma 4 26B, Qwen3.8 27B | **Gemma 4 31B** | **0 $** |
| Premium | Gemini 3.1 Pro, GPT‑5.6 Luna, Gemini 3.5 Flash | **Claude Sonnet 5.5** | **≈ 0,027 $** |
| Solo premium | — | **Claude Opus 5.5** | ≈ 0,052 $ |

- En solo, seul ce bouton reste visible : les autres presets n'ont pas de sens sans brouillons.
- Un clic sur un modèle à la main désactive le preset (on repasse en sélection libre).
- Chaque ligne du sélecteur affiche une **pastille image** quand le modèle déclare lire les images.
- L'estimation de coût compte **900 tokens d'entrée par photo** (`EST_IMAGE`), sinon le prix
  affiché serait celui d'une question texte.
- Si aucun modèle du panneau ne lit les images, le bouton refuse avec la raison exacte :
  clé OpenRouter absente, crédits épuisés, ou catalogue sans modèle vision.

- **Pourquoi `localStorage` et pas IndexedDB** : l'écriture est synchrone, donc un
  `pagehide` sur Android peut sauver la dernière réponse ; pas de transaction à gérer,
  pas de dépendance, et le fichier reste unique.

Le tiroir est du HTML simple (`aside#drawer` + `div#drawerScrim`), animé par
`transform: translateX()`, refermé par le voile, `Échap` ou la croix. Sur mobile, la barre
du haut ne garde que le hamburger (le bouton « + » y est masqué) pour ne pas la surcharger.

---

## 5 quinquies. Pièces jointes : photos et fichiers texte

Le bouton trombone du champ d'écriture (ou un collage `Ctrl+V`, ou un glisser-déposer)
ajoute jusqu'à **3 photos** et **2 fichiers texte** par question.

- **Photos** : redimensionnées à 1 400 px sur le côté long en JPEG 82 %, l'aperçu envoyé
  au modèle fait donc quelques centaines de Ko au plus. Une photo de téléphone de 4 000 px
  coûte cher en tokens d'entrée pour aucun gain de lecture.
- **Fichiers texte** : `.txt .md .csv .json .log` et code (`.js .py .html .css .sql…`),
  1 Mo maximum, **24 000 caractères** conservés — le reste est coupé et l'interface le dit.
- **Vision réelle, pas supposée** : OpenRouter publie `architecture.input_modalities`.
  Si l'image n'y figure pas, le modèle ne reçoit pas la photo. Le panneau est donc
  **restreint aux modèles qui lisent les images** le temps du tour, classés par
  `BEST_VISION_FREE` / `BEST_VISION_PAID` (Gemma 4 31B et Nemotron Nano Omni en gratuit,
  Gemini 3.1 Pro / GPT‑5.6 Sol / Opus 5.5 en premium). En solo, un modèle non vision est
  remplacé par le meilleur modèle vision du panneau. Si aucun modèle n'est vision, l'envoi
  est **bloqué** avec un message qui dit *quelle clé manque* : côté Groq, Llama 4 (le seul
  modèle image du fournisseur) a été retiré du palier gratuit le 17 juillet 2026, donc
  « gratuit avec Groq seul » ne peut pas lire une photo. Avec une **clé OpenRouter
  gratuite** (sans carte), Gemma 4 31B la lit pour 0 $ — c'est le chemin recommandé.
- **Format du message** : contenu multimodal standard OpenAI, donc accepté par Groq comme
  par OpenRouter : `[{type:"text"}, {type:"image_url", image_url:{url:"data:image/jpeg;base64,…"}}]`.
  Les fichiers texte, eux, sont insérés dans le prompt sous `--- FICHIER JOINT : nom ---`.
- **Historique** : seule la **vignette 240 px** est conservée en `localStorage`, jamais
  l'image pleine définition (24 conversations feraient exploser le quota). Le texte des
  fichiers joints n'est pas rejoué non plus : la bulle garde le nom et le nombre de
  caractères. La photo reste donc visible dans le fil après rechargement, mais l'original
  n'est pas rejouable vers les modèles.
- **Limite assumée** : l'application lit les images, elle n'en produit pas. Les modèles du
  panneau (Opus 5.5, GPT‑5.6, Gemini 3.1 Pro, DeepSeek) renvoient **du texte
  uniquement**. Une retouche photo demande un modèle image (`gemini-3.1-flash-image`,
  `gpt-image`…) et une vidéo un modèle vidéo (Veo 3.1, Sora) : ce sont d'autres appels,
  facturés à l'image (≈ 0,04 à 0,15 $) ou à la seconde (≈ 0,05 à 0,40 $). Hors périmètre
  de ce panneau pour l'instant.

---

## 6. Passer en production (site public)

Un fichier statique ne peut pas cacher une clé. Le schéma minimal :

```
Navigateur ──► ton serveur (/api/chat) ──► OpenRouter / Groq
                 │ clé en variable d'environnement
                 │ limitation de débit par IP
                 └ quotas + journal d'usage
```

- **Le serveur relaie le flux tel quel** (`res.body` → `ReadableStream`), sinon tu perds le
  streaming et donc tout l'intérêt.
- Vercel / Cloudflare Workers : une fonction edge de ~30 lignes suffit.
- Ajoute `Access-Control-Allow-Origin` **uniquement** sur ton domaine.
- Prévois un quota : 8 modèles × 10 requêtes = 80 appels par clic ; sans limite, ta facture
  suit le premier visiteur curieux.

Pour un usage **personnel**, le fichier unique reste le plus rapide à déployer : GitHub
Pages, ou même ouverture locale.

---

## 7. Héberger et tester

```bash
# ouverture directe (tout fonctionne, y compris le stockage local)
xdg-open ai-arena/index.html

# ou service local, utile pour tester sur téléphone
python3 -m http.server 8000 --bind 0.0.0.0 --directory ai-arena
```

Sur GitHub : *Settings → Pages → Deploy from a branch*, dossier `/` puis l'URL
`…/ai-arena/`. Sur mobile, Acode ouvre le fichier et le rend avec le moteur du téléphone.

**Checklist de test** avant de partager :

1. sans clé : réponses en démo, vote, classement, export ;
2. avec clé OpenRouter puis Groq : streaming réel, métriques, erreurs 401/429 ;
3. coupure réseau en pleine réponse → message et bouton « Réessayer » ;
4. rechargement → conversation, thème, réglages, notes conservés ;
5. mobile 390 px : rien ne déborde, le clavier ne masque pas le champ ;
6. mode multi : 8 modèles maximum, notes 👍/👎 fusionnées dans le classement.

---

## 5 sexies. Les six améliorations du tour 23

Ces six points ont été demandés en bloc. Ils sont tous dans la version 1.2 de l'application
(APK signée, publiée par le workflow `android.yml`).

### 1. Parler plutôt que taper

Le champ de question accepte la dictée. Trois chemins, essayés dans cet ordre :

| Ordre | Chemin | Coût | Condition |
|---|---|---|---|
| 1 | `SpeechRecognizer` du téléphone (classe `VoiceInput.java`) | 0 $, fonctionne hors ligne | un moteur de reconnaissance installé |
| 2 | `MediaRecorder` → Whisper de Groq (`whisper-large-v3-turbo`) | 0 $ jusqu'à 2 000 requêtes/jour, plafond 25 Mo | une clé Groq |
| 3 | `SpeechRecognition` du navigateur (ordinateur) | 0 $ | Chrome/Edge récents |

Le bouton micro n'apparaît que si l'un des trois est disponible. Les résultats partiels
remplacent la dictée en cours au lieu de s'y ajouter ; le texte déjà écrit avant l'appui
reste devant. En cas de refus du micro, Android affiche la demande système une seule fois :
`ensureMicPermission()` la déclenche, et la dictée ne démarre qu'une fois l'accord obtenu.

La lecture de la réponse utilise le moteur `TextToSpeech` du téléphone (`VoiceOutput.java`).
Le texte est découpé par phrases de 3 000 caractères au plus, et une seule annonce de fin
est envoyée par lecture — sinon le bouton « arrêter » clignotait à chaque morceau.

### 2. Une coupure réseau ne perd plus la réponse

`streamWithNetworkRetry()` réessaie le même appel deux fois, avec 1,2 s puis 2,4 s d'attente,
uniquement pour les erreurs réseau (`TypeError: Failed to fetch`, statut 0, « timeout »).
Une erreur 401/402/429 n'est **pas** réessayée : la clé ou le crédit ne se répare pas en
attendant. Un abandon volontaire (`AbortError`) n'est jamais réessayé non plus.

### 3. Les clés ne sont plus en clair

- **Application Android** : `EncryptedSharedPreferences` (Keystore matériel du téléphone),
  fichier `arenax-secrets`, clé `keys`. Le JavaScript appelle `saveKeys(json)` /
  `loadKeys()` sur le pont ; plus rien n'est écrit dans `localStorage`.
- **Navigateur** : le stockage web reste utilisé (il n'y a pas de Keystore), et l'écran de
  réglages le dit.

Conséquence pratique : sauvegarder le dossier de l'application ne suffit plus à voler les
clés — il faut aussi la clé du Keystore, liée au téléphone.

### 4. Mémoire longue par résumé

Garder 20 tours en clair coûte cher en tokens et finit par saturer la fenêtre de contexte.
La version 1.2 garde les **4 derniers tours** en clair et replie les précédents dans un
**résumé de 5 à 8 lignes**, produit une seule fois puis rangé avec le tour concerné
(`state.summaries`, persisté dans l'historique). Le résumé est injecté dans le message
système des brouillons, de la synthèse et du mode solo.

Coût : un appel court tous les 4 échanges. En gratuit (Groq, OpenRouter `:free`), 0 $.

### 5. Trois brouillons par défaut

`bestPanel()` passe de 4 à 3 brouillons : le quatrième est presque toujours un doublon
d'angle, facturé plein tarif, et il allonge l'attente. `MAX_DRAFTS` reste à 6 pour les
panneaux composés à la main.

### 6. Partager vers l'application

Deux intents sont acceptés :

- `ACTION_SEND` (`text/plain`) : « Partager vers Arena X » depuis Chrome, WhatsApp, etc.
  Le texte arrive dans `window.__axSharedText(text)` et devient la question, sans envoi
  automatique.
- `com.arenax.app.NEW_QUESTION` : une question neuve, fil vidé
  (`window.__axNewQuestion()`).

L'activité est en `launchMode="singleTask"` : c'est ce qui permet à `onNewIntent` de
recevoir un partage alors que l'application est déjà ouverte. Avec le mode par défaut,
Android aurait créé une seconde fenêtre.

### 7. Garde-fou anti-dépense (ajouté après un solde vidé)

Quatre appels par manche, plusieurs manches : un solde peut disparaître sans qu'on ait
vu un seul chiffre. Trois protections, toutes dans l'application :

- **Plafond quotidien** (⚙ → *Plafond de dépense par jour*), **1 $ par défaut**.
  Il ne bloque que les modèles **payants** : le mode Gratuit reste toujours disponible,
  même plafond atteint. Le compteur se remet à zéro chaque nuit.
- **Estimation avant de passer en Premium**, une fois : « une manche ≈ 0,04 $ (3 brouillons
  + 1 synthèse) ». Le chiffre est calculé sur les tarifs réels du panneau.
- **Alerte à 80 %** du plafond, puis blocage net avec message explicite.

Le compteur est visible dans les réglages : « Dépensé aujourd'hui : 0,12 $ sur un plafond
de 1,00 $ ». Il est alimenté par les métriques renvoyées par le fournisseur, pas par une
estimation.

### 8. Clés qui ne se sauvegardaient pas (bug de la 1.2)

Deux causes, toutes deux corrigées dans la 1.3 :

1. **Sauvegarde Android restaurée.** `allowBackup="true"` faisait sauvegarder par Google le
   fichier chiffré des clés. Restauré sur un autre appareil, ce fichier est illisible — la
   clé du Keystore ne suit pas — et les clés semblaient avoir disparu. `allowBackup="false"`
   désormais : sauvegarde et restauration échouent ensemble, jamais l'une sans l'autre.
2. **Échec silencieux du Keystore.** `saveKeys()` renvoie un booléen ; le JavaScript
   l'ignorait. Si le coffre refusait, la clé n'était gardée qu'en mémoire et disparaissait
   au redémarrage, sans aucun message. Maintenant : message explicite
   « clé saisie mais NON enregistrée », et un coffre existant ne peut plus être écrasé par
   une saisie vide.

**Récupération** : au premier lancement de la 1.3, si le coffre est vide mais qu'une clé
de l'ancienne version traîne encore dans le stockage web, elle est reprise et rangée dans
le coffre, puis effacée du stockage en clair.

### 9. Lire le solde sans se tromper (leçon de la capture OpenRouter)

OpenRouter distingue deux choses qu'on confond vite :

| Ce que dit l'écran OpenRouter → Keys | Ce que ça veut dire |
|---|---|
| `$0.000 Used` | cette clé n'a **rien** dépensé |
| `$100 TOTAL` | plafond **de la clé** (limit), pas solde du compte |
| `/key` → `limit_remaining` | ce qu'il reste **sous ce plafond** |
| `/credits` (clé de gestion) | solde **réel du compte** |

L'application lisait `limit_remaining` et l'étiquetait « solde restant ». Sur un compte
de 100 $ avec une clé plafonnée à 1 $, elle affichait donc « 1 $ restants » — de quoi
croire que tout était perdu alors que l'argent était intact.

Corrigé en 1.4 :
- l'étiquette dit « **sous plafond** », jamais « solde » ;
- un plafond atteint affiche « **plafond · clé bloquée** », avec le message
  « TON COMPTE N'EST PAS VIDE » et la marche à suivre ;
- pour voir le vrai solde du compte, il faut une **clé de gestion** (OpenRouter →
  Settings → Management keys), champ dédié dans les réglages.

**Comment vérifier en 10 secondes** : la page Activity d'OpenRouter liste chaque appel
avec son prix. Si le total des lignes est proche de 0, le compte est intact et c'est
seulement la clé qui est plafonnée.

---

## 10. Limites assumées

- **Appels directs = clé visible** par quiconque a accès à l'appareil *et* au navigateur ;
  dans l'application Android, les clés sont chiffrées par le Keystore.
- **Voix** : la reconnaissance du téléphone dépend d'un moteur installé ; sans lui, il faut
  une clé Groq (Whisper) ou passer par l'ordinateur. La synthèse dépend d'une voix française
  installée dans Android (Paramètres → Synthèse vocale).
- **CORS** : certains fournisseurs bloquent les appels navigateur ; ici OpenRouter et Groq
  l'autorisent, mais un modèle peut échouer pour cette raison (message dédié).
- **Tarifs et identifiants** sont des données vivantes : table à maintenir.
- **Tokens estimés** quand l'API ne les renvoie pas ; c'est indiqué par « ≈ ».
- **Pas de multi-tour par modèle en multi** : chaque modèle reçoit son propre historique
  (sinon les réponses des autres pollueraient le sien).
