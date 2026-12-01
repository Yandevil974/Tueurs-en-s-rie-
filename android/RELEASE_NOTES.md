## ARENA//X pour Android — version 1.3

APK autonome : l'interface complète est embarquée dans l'application, aucun serveur, aucun compte à créer pour l'ouvrir.

**Installation**
1. Télécharge `ARENA-X.apk` ci-dessous.
2. Ouvre le fichier depuis les notifications (ou *Fichiers → Téléchargements*).
3. Android demande d'autoriser l'installation depuis cette source : accepte.
4. Lance **ARENA//X**, puis ⚙ → colle ta clé **Groq** (`gsk_…`) → Enregistrer.

**⚠️ Une seule fois : désinstalle l'ancienne version avant celle-ci.**
Les APK précédents étaient signés avec une clé de debug régénérée à chaque build :
Android refuse de les mettre à jour (signatures différentes). Cette version utilise une
clé **stable**, donc **toutes les mises à jour suivantes s'installeront par-dessus**,
sans désinstallation. Avant de désinstaller, pense à faire une sauvegarde
(⚙ → Sauvegarde GitHub) : la clé Groq, elle, devra être ressaisie.

**Nouveautés de la 1.3 — correctifs importants**
- **Clés qui ne restaient pas enregistrées** : corrigé. Un refus du coffre chiffré
  affiche désormais un message au lieu d'échouer en silence. Une sauvegarde Android
  restaurée (`allowBackup`) pouvait aussi rendre le coffre illisible : désactivé.
- **Récupération automatique** : une clé restée dans l'ancien stockage est reprise au
  premier lancement et mise dans le coffre chiffré.
- **Garde-fou anti-dépense** : plafond quotidien réglable, **1 $ par jour par défaut**.
  Le mode Gratuit reste toujours disponible, même plafond atteint.
- **Estimation avant le Premium** : « une manche ≈ 0,04 $ », calculée sur les tarifs réels.
- **Alerte à 80 %** du plafond, puis blocage avec message clair.

**Nouveautés de la 1.2**
- **Dictée vocale** : le bouton micro écrit ta question. Le téléphone reconnaît la voix
  directement ; sans moteur de reconnaissance, l'audio part chez **Whisper (Groq)**,
  gratuit jusqu'à 2 000 dictées par jour. Le texte déjà écrit avant l'appui reste en place.
- **Lecture des réponses** : le bouton haut-parleur (à droite de « relancer ») lit la
  réponse finale avec la voix du téléphone, gratuitement et hors ligne.
- **Coupure réseau** : un appel interrompu est relancé deux fois automatiquement
  (1,2 s puis 2,4 s) au lieu de perdre la réponse. Plus de mots en double.
- **Clés chiffrées** : les clés ne sont plus stockées en clair, elles sont protégées par
  le Keystore Android. Une copie du dossier de l'application ne suffit plus à les voler.
- **Mémoire longue** : au-delà de 4 échanges, les anciens tours sont résumés
  (5 à 8 lignes) pour garder le fil sans saturer la fenêtre de contexte.
- **3 brouillons** par défaut au lieu de 4 : le quatrième était un doublon d'angle,
  facturé plein tarif. Réponses plus rapides, coût plus bas.
- **Partage** : « Partager vers Arena X » depuis une autre application dépose le texte
  dans le champ de question, sans l'envoyer.
- **Correctif de compilation** : conflit de versions Kotlin qui empêchait la production
  de l'APK depuis la 1.1 (l'application elle-même n'était pas en cause).

**Contenu**
- 9 modèles gratuits (Groq, routeur `openrouter/free`, `:free`) et 9 premium
- **Collaboration** (brouillons + synthèse) ou **Solo** (un seul modèle)
- Réponse finale affichée en premier, brouillons repliés
- Sauvegarde JSON dans les *Téléchargements* du téléphone, et sauvegarde GitHub
- Fonctionne hors ligne pour l'interface ; les clés restent chiffrées sur l'appareil
- **Voix** : dépend des moteurs vocaux installés (Paramètres Android → Synthèse vocale).
  Si la reconnaissance du téléphone manque, ajoute une clé Groq : Whisper prend le relais.
