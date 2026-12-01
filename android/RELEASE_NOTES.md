## ARENA//X pour Android — version 1.14

**Retour au code de la 1.5, celui qui s'ouvrait sur ton téléphone.**

Entre la 1.5 et la 1.13, j'avais ajouté 589 lignes dans le fichier Android
central. L'application ne s'ouvrait plus. Je suis donc revenu **à l'identique**
au code de la 1.5, et je n'ai ajouté qu'**une seule chose** : si Android refuse
de créer le moteur d'affichage, un message s'affiche au lieu de fermer
l'application.

**Ce qui est conservé de tes demandes :**
- les bandes blanches sont corrigées (rendu de la mise en forme pendant l'écriture) ;
- le mode gratuit passe d'abord par Groq, qui ne tombe plus en erreur 429 ;
- les messages d'erreur sont honnêtes (modèle retiré, quota, page HTML) ;
- le texte incomplet qui bloquait l'application ne la bloque plus.

**Ce qui n'est plus là :** tous les écrans intermédiaires que j'avais ajoutés
entre-temps (voile de démarrage, diagnostic, écran de secours web).

APK autonome : l'interface complète est embarquée dans l'application, aucun
serveur, aucun compte à créer pour l'ouvrir.

**Si le fichier APK ne s'ouvre pas du tout quand tu appuies dessus**
(rien ne se passe, ou Android dit qu'il ne peut pas l'ouvrir), ce n'est pas
l'application : c'est le fichier téléchargé qui est incomplet ou non reconnu.
Trois essais, du plus simple au plus complet :

1. **Retélécharge** en gardant l'écran allumé : un téléchargement interrompu
   donne exactement ce symptôme. La taille doit être de **3 092 xxx octets**,
   voir la ligne « Taille » ci-dessous.
2. **Ouvre depuis Téléchargements** : application *Fichiers* → *Téléchargements*
   → appui long sur `ARENA-X.apk` → **Installer**. Passer par le navigateur
   peut bloquer l'installation.
3. **Autorise l'installation** : Paramètres → Applications → **ARENA//X** →
   *Installer des applications inconnues* → **Autoriser**.

Empreinte du fichier publié (SHA-256) : elle est affichée dans le résumé du
build GitHub. Si ton fichier a la même empreinte, il est intact et le problème
vient du téléphone ; sinon, le téléchargement est à refaire.

APK autonome : l'interface complète est embarquée dans l'application, aucun serveur, aucun compte à créer pour l'ouvrir.

**Installation**
1. Télécharge `ARENA-X.apk` ci-dessous.
2. Ouvre le fichier depuis les notifications (ou *Fichiers → Téléchargements*).
3. Android demande d'autoriser l'installation depuis cette source : accepte.
4. Lance **ARENA//X**, puis ⚙ → colle ta clé **Groq** (`gsk_…`) → Enregistrer.

**NE DÉSINSTALLE PAS.** Installe simplement par-dessus l'ancienne version : Android
accepte la mise à jour, et tes clés, ton historique et tes réglages sont conservés.
Désinstaller efface TOUT le dossier de l'application et il n'y a aucune récupération
possible. Le message « désinstalle d'abord » des versions 1.2 et 1.3 était **faux** :
la signature est stable depuis la 1.1, la mise à jour passe toute seule.

**Nouveautés de la 1.12 — l'application affiche son propre diagnostic**
- Dès le démarrage, l'écran indique **la version de WebView installée**, la
  version d'ARENA//X, la version d'Android et le modèle du téléphone.
- Ce texte est **sélectionnable** : on peut le copier pour le transmettre.
- Si l'application s'arrête là, ce diagnostic reste visible : il dit à lui seul
  si WebView est absent, cassé ou simplement ancien.

**Nouveautés de la 1.11 — diagnostic visible et écran de démarrage honnête**
- Un **écran natif reste affiché par-dessus** la page tant qu'elle n'a pas
  confirmé qu'elle est prête. Plus jamais d'écran noir : soit l'application
  s'ouvre, soit elle affiche **la cause exacte**.
- Si la page échoue, son erreur s'affiche en clair sur cet écran natif
  (lisible même si le rendu de la page est cassé).
- Si rien ne répond au bout de 12 secondes, un message propose de mettre
  WebView à jour au lieu de laisser « Démarrage… » pour toujours.

**Nouveautés de la 1.10 — la vraie cause du « ça ne s'ouvre pas »**
- **Trouvée et reproduite** : quand le stockage du téléphone est saturé,
  l'application ne démarrait pas du tout. Elle restait noire ou se fermait.
  C'est exactement le profil d'un téléphone qu'Android invite à nettoyer.
- L'application démarre maintenant **même avec un stockage plein**, et affiche
  un bandeau rouge : *« Stockage du téléphone plein : tes réglages et ton
  historique ne seront pas conservés tant que tu n'auras pas libéré de la
  place. »* Les conversations fonctionnent quand même.
- Tout accès au stockage est protégé : plus aucune exception ne peut empêcher
  l'écran de s'afficher.

**Nouveautés de la 1.9 — l'écran s'affiche avant même le moteur web**
- **Cause probable du « ça ne s'ouvre pas »** : une relance automatique ajoutée
  en 1.7 pouvait boucler sans fin. Elle est **supprimée**.
- L'application affiche désormais un **écran natif immédiat** (« ARENA//X —
  Démarrage… ») qui ne dépend pas de WebView. Si le moteur web est cassé,
  cet écran reste, avec un message clair et trois boutons : **Réessayer**,
  **Mettre WebView à jour**, **Voir WebView dans les réglages**.
- La page web est construite **350 ms après** cet écran : si elle bloque,
  tu vois tout de même que l'application est ouverte.
- Guide `DIAGNOSTIC.md` ajouté : comment trouver la vraie cause et lire le
  rapport de bug Android, en 2 minutes.

**Nouveautés de la 1.8 — l'application s'ouvre toujours**

Si la page principale n'arrive pas à démarrer, l'application affiche maintenant
un **écran de secours** au lieu de rester noire ou de se fermer :

- *« L'écran principal n'a pas démarré »*, avec trois boutons :
  **Réessayer**, **Mettre WebView à jour**, **Réinitialiser la page**.
- Tes clés et ton historique ne sont **jamais** effacés par ces boutons.
- Si même la page principale échoue dans son script, elle affiche son propre
  message avec un bouton **Réessayer** (plus jamais d'écran noir).
- Une seule page reste en mémoire à la fois : avant, l'écran de secours
  s'ajoutait par-dessus l'ancienne page sans la détruire, ce qui fatiguait
  la mémoire du téléphone.

**Nouveautés de la 1.7 — l'application ne se ferme plus au démarrage**
- **Cause** : sur un téléphone où le composant « Android System WebView » est
  cassé, désactivé ou en cours de mise à jour, l'application se fermait
  immédiatement avec le message « elle comporte un bug ». Elle affiche
  maintenant un écran clair : *Le moteur d'affichage d'Android ne répond pas*,
  avec **Réessayer**, **Ouvrir le Play Store** et **Voir WebView dans les réglages**.
- **Filet général** : toute erreur Java inattendue est désormais écrite dans un
  fichier (`derniere-erreur.txt`) et l'écran se réouvre une fois, au lieu de
  fermer l'application.
- **Voix blindée** : un échec du micro ou de la synthèse vocale ne peut plus
  faire tomber l'application.
- La correction de la 1.6 (blocage de 10 secondes puis fermeture pendant une
  réponse) reste incluse.

**Nouveautés de la 1.6 — correction du blocage**
- **L'application ne se bloque plus et ne se ferme plus.** La cause est trouvée :
  une puce de liste vide (`- `) ou un titre vide (`##`) pendant que le modèle
  écrit faisait tourner l'affichage en boucle infinie. Android, voyant
  l'application ne plus répondre, la fermait au bout de quelques secondes.
  C'est exactement le « ça cherche 10 secondes puis ça se ferme ».
- **Moins de travail pour le téléphone.** L'écran n'est plus reconstruit en
  entier à chaque mot reçu : seuls les nouveaux paragraphes sont ajoutés, et
  le rythme de rafraîchissement s'adapte à la longueur du texte.
- **Écran de secours.** Si le moteur d'affichage d'Android cède quand même
  (très grosse réponse), l'application reste ouverte avec un bouton
  « Recharger l'écran » : historique et clés intacts.
  **Ne désinstalle jamais WebView** si Android le propose.
- **Réponses très longues** : au-delà de 60 000 caractères, l'écran s'arrête
  avec un message clair. Le texte complet reste dans l'historique.
- **Erreur 403** : le message dit maintenant les deux causes possibles
  (clé refusée ou plafond du jour atteint) au lieu de laisser une page brute.

**Nouveautés de la 1.5**
- **Plus de bandes blanches pendant la réponse.** Le texte s'affiche avec sa mise en
  forme dès le premier mot : titres, listes et gras, sans trous entre les paragraphes.
  Au passage, plus de `**` ni de `###` visibles pendant l'écriture.
- **Groq d'abord en mode Gratuit.** Deux brouillons sur trois passaient par OpenRouter,
  qui limite à 50 requêtes par jour : la manche tombait en erreur 429. Le panneau
  gratuit prend maintenant Groq en priorité, OpenRouter seulement en secours.
- **Erreurs honnêtes** : un modèle retiré du catalogue est annoncé comme tel, plus comme
  un « problème réseau ». Une réponse en page HTML ne s'affiche plus comme un bug.
- **Quota journalier** : plus d'attente de 30 secondes inutile. Message clair avec le
  délai, et le mode Gratuit continue de fonctionner.

**Nouveautés de la 1.4**
- **Le solde affiché ne ment plus.** L'application montre le plafond de la **clé**
  OpenRouter, pas le solde du compte. Une puce « plafond · clé bloquée » veut dire que
  la clé a atteint sa limite, **pas** que le compte est vide.
- Les clés OpenRouter ont un **plafond** (limit) et un compteur d'usage : sur 100 $ de
  compte avec une clé plafonnée à 1 $, l'application affichait « 1 $ restants », ce qui
  laissait croire à une ruine alors que l'argent était bien là.
- Message clair quand le plafond est atteint, avec la marche à suivre pour le relever.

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
