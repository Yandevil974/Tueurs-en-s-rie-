# Où trouver la cause exacte du plantage

Ce guide sert quand ARENA//X se ferme ou reste bloquée. Il permet de lire
**la vraie erreur** au lieu de deviner.

---

## 1. Le moyen le plus rapide : l'écran de secours

À partir de la version 1.9, l'application affiche toujours un écran, même si
le moteur d'affichage d'Android est cassé. Tu vois :
« L'application est ouverte, mais la page n'a pas pu démarrer ».

Si tu vois cet écran, c'est déjà une information : **ce n'est pas ton
téléphone, c'est WebView**. Passe à la partie 3.

---

## 2. Récupérer le texte de l'erreur (2 minutes)

Android garde en mémoire les erreurs des applications récentes.

1. Ouvre l'application **Paramètres** du téléphone.
2. Cherche **« Rapport de bug »** ou **« Rapports d'erreur »**
   (sur Samsung : `Assistance` → `Diagnostic` ; sur Xiaomi : `Assistance` →
   `Rapport de bug`).
3. Choisis **« Rapport de bug complet »** ou **« Signalement de bug »**.
4. Un fichier se prépare, puis tu peux le **partager**.
5. Envoie-le moi, ou ouvre-le et cherche les lignes contenant
   `com.arenax.app`.

Ce que je cherche dedans :

- `FATAL EXCEPTION` ou `AndroidRuntime` → la cause exacte du plantage ;
- `WebView` / `chromium` → le moteur d'affichage ;
- `OutOfMemoryError` → mémoire insuffisante.

---

## 3. Vérifier WebView (le plus souvent en cause)

**Ne désinstalle jamais WebView.** Le désinstaller casse beaucoup d'autres
applications du téléphone.

1. Ouvre le **Play Store**.
2. Cherche **« Android System WebView »**.
3. S'il y a un bouton **Mettre à jour**, appuie dessus, puis redémarre le
   téléphone.
4. Si l'application n'apparaît pas : `Paramètres` → `Applications` →
   affiche **les applications système** → **Android System WebView** →
   vérifie qu'elle n'est pas **Désactivée**. Si elle l'est, appuie sur
   **Activer**.
5. Sur certains téléphones, c'est **Chrome** qui fournit le moteur :
   mets aussi Chrome à jour.

### Test simple

Ouvre **Chrome** et va sur un site quelconque.
- Si les pages s'affichent : WebView fonctionne, le problème est ailleurs.
- Si Chrome plante aussi : c'est WebView, et la 1.9 te le dira clairement.

---

## 4. Si l'application se ferme sans rien afficher

C'est le cas le plus dur : cela veut dire que le plantage a lieu **avant**
tout affichage.

Dans les versions 1.9 et suivantes, la cause est écrite dans un fichier
interne. Pour le lire :

1. `Paramètres` → `Applications` → **ARENA//X**.
2. Appuie sur **Stockage** puis **Données** (attention : ne touche pas à
   « Effacer les données », qui supprimerait clés et historique).
3. La taille affichée donne une indication. Si elle est énorme (> 200 Mo),
   c'est un problème de mémoire.

Sinon, la seule façon fiable est le **rapport de bug** de la partie 2.

---

## 5. Ce que je ne ferai jamais te demander

- Désinstaller WebView.
- Effacer les données de l'application (cela supprime les clés et
  l'historique).
- Désinstaller ARENA//X pour « réparer » : une mise à jour par-dessus suffit,
  et une désinstallation efface tout.

Si l'application refuse de s'installer par-dessus une ancienne version,
c'est un problème de **signature** : dis-le moi, la cause est dans le build,
pas dans ton téléphone.
