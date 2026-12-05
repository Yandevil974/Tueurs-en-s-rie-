# YANIS — première version

Environnement intelligent personnel. Fichier unique, sans installation, sans compilation.

## Ce que c'est

`yanis/index.html` — 59 816 octets, aucune dépendance externe, aucun build.
Ouvre-le dans n'importe quel navigateur (ou dans une WebView Android) et il fonctionne.

## Ce qui marche réellement

- **Réacteur central** : 7 états (VEILLE, ÉCOUTE, COMPRÉHENSION, RÉFLEXION, ACTION, RÉPONSE,
  ERREUR), couleur, vitesse et amplitude pilotées par l'état réel du moteur — pas une animation
  décorative.
- **Fenêtres dynamiques** : déplaçables, redimensionnables, réductibles, refermables, mises en
  mosaïque, sauvegardées et restaurées au rechargement.
- **Six types de contenu** : liste (cochable), tableau (éditable en place), planning, document,
  kanban, graphique.
- **Cerveau** : Groq ou OpenRouter. Le modèle renvoie un plan JSON que le moteur exécute :
  ouverture et remplissage de fenêtres, ajout de lignes, mémoire.
- **Mémoire** : conversation (16 derniers messages) + mémoire longue (clé/valeur) + fenêtres
  ouvertes, tout réinjecté dans le contexte à chaque tour.
- **Voix** : entrée par le pont natif Android (`ArenaAndroid`) ou `SpeechRecognition`, sortie par
  `SpeechSynthesis` ou le pont natif.
- **Sauvegarde automatique** : chaque édition, déplacement, redimensionnement est persisté.

## Ce qui n'est pas encore fait

- Aucune revendication au-delà de ce qui est mesuré ci-dessous.
- Pas de test sur appareil réel (aucun téléphone connecté au dépôt).
- Pas de reconnaissance de mot-clé hors ligne.
- Pas de synchronisation multi-appareils.
- Pas de fabrique de composants (phase 3 du cahier).

## Mesures

`/tmp/recette-yanis.js` — 38/38 contrôles (interface seule, sans réseau, sans pont natif).
`/tmp/recette-ia.js` — 25/25 contrôles (circuit IA complet avec réseau simulé : appel, en-têtes,
contexte, mémoire, ajout ciblé, erreur 401, réponse non-JSON, panne réseau, mode démonstration).

Défauts trouvés et corrigés pendant ces tests :

1. Une fenêtre ouverte par le code n'était pas sauvegardée avant rechargement.
2. Le retour à VEILLE écrasait l'état ERREUR : l'erreur disparaissait au bout de 2,4 s.
3. Un second envoi pouvait être écrasé par le retour différé du premier (course entre envois).
4. Le cerveau de démonstration restait muet sur une demande sans mot-clé reconnu.

## Syntaxe

ES5 strict vérifié : `?.` = 0, `=>` = 0, `const` = 0, `let` = 0, template string = 0,
`async` = 0. Un `node --check` passe sur les 1 283 lignes du script.

## Utilisation

1. Ouvrir le fichier.
2. Roue dentée → choisir Groq → coller la clé `gsk_…` → Enregistrer → Tester.
3. Parler ou écrire : « prépare ma réunion de famille ».

Sans clé, le mode démonstration produit des espaces de travail réels mais génériques, et le
dit clairement.
