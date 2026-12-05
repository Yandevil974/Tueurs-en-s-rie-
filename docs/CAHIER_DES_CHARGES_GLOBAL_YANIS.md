# CAHIER DES CHARGES GLOBAL — YANIS

## L'ENVIRONNEMENT INTELLIGENT PERSONNEL DE NOUVELLE GÉNÉRATION

**Document de référence officiel.**
Version consolidée à partir des exigences et décisions exprimées par l'utilisateur.
Inscrit au dépôt le 2026-10-18 comme référence fonctionnelle et architecturale du projet.

> **Statut de ce fichier : référence.** Il décrit la cible. Il ne décrit pas l'état actuel
> du code. L'écart entre les deux est mesuré au chapitre « État réel du dépôt », ajouté
> en fin de document et tenu à jour à chaque livraison.

---

## OBJECTIF GÉNÉRAL

Faire évoluer l'application YANIS existante vers un véritable environnement intelligent
personnel, capable de comprendre les demandes exprimées naturellement, de raisonner, de
planifier, de créer les espaces de travail nécessaires, d'agir sur l'environnement numérique
et de présenter les informations dans une interface dynamique et immersive.

Ce document constitue la référence globale du projet. Les évolutions techniques doivent
respecter cette vision. Il ne s'agit pas de créer une succession de fonctionnalités
indépendantes, mais de construire un système cohérent autour d'une intelligence centrale
unique.

---

## 1. VISION ET IDENTITÉ DE YANIS

YANIS doit devenir un environnement intelligent personnel, avec sa propre identité, son
intelligence centrale et son interface visuelle évolutive.

L'objectif n'est pas de reproduire simplement un chatbot, un assistant vocal classique, un
tableau de bord ou une application de gestion de missions.

YANIS doit pouvoir :

- Comprendre une demande formulée naturellement, même complexe ou imprécise.
- Analyser le contexte et identifier le véritable objectif.
- Réfléchir à la meilleure manière de répondre ou d'agir.
- Organiser les étapes nécessaires.
- Créer les outils et espaces de travail utiles.
- Remplir et actualiser les contenus.
- Exécuter les actions autorisées.
- Présenter les résultats de manière visuelle et interactive.
- Conserver le contexte pour poursuivre un travail ultérieurement.

Le système doit donner l'impression d'interagir avec un environnement intelligent vivant, et
non avec une application composée de menus et de fonctions isolées.

**Principe fondamental : une seule intelligence YANIS, une seule conversation centrale, une
seule continuité de contexte et une seule expérience utilisateur.**

---

## 2. LE RÉACTEUR CENTRAL : LE CŒUR VIVANT DE YANIS

Le réacteur central est un élément essentiel de l'identité visuelle et fonctionnelle de YANIS.
Il ne doit pas être une animation décorative indépendante du fonctionnement réel de
l'application. Son apparence doit être directement pilotée par l'état réel du système.

États fonctionnels à représenter :

- **VEILLE** : YANIS est disponible et attend une sollicitation.
- **ÉCOUTE** : YANIS capte la voix de l'utilisateur.
- **COMPRÉHENSION** : YANIS analyse la demande et son intention.
- **RÉFLEXION** : YANIS raisonne, consulte le contexte et prépare une réponse ou un plan.
- **TRAITEMENT / ACTION** : YANIS exécute une opération ou construit un résultat.
- **RÉPONSE** : YANIS restitue le résultat à l'utilisateur.
- **ERREUR / INDISPONIBILITÉ** : une opération a échoué ou une capacité n'est pas disponible.

Le réacteur doit :

- Réagir en temps réel aux événements réels.
- Distinguer les différentes étapes du traitement.
- Afficher des transitions cohérentes.
- Ne pas annoncer visuellement une action qui n'a pas eu lieu.
- Revenir à l'état approprié lorsque l'opération est terminée.
- Signaler clairement une erreur ou une indisponibilité.

L'animation doit être fluide, immersive et cohérente avec l'identité de YANIS.
La logique des états doit être reliée au moteur conversationnel, au moteur d'actions, à la
reconnaissance vocale et aux traitements IA.

---

## 3. INTERFACE HOLOGRAPHIQUE ET FENÊTRES DYNAMIQUES

L'interface doit évoluer en fonction de la demande et du contexte.

Les fenêtres ne doivent pas être affichées systématiquement. YANIS doit décider si une
présentation visuelle apporte une réelle valeur à la tâche.

Exemples de contenus pouvant être présentés :

- Documents et textes.
- Listes interactives.
- Tableaux de données.
- Graphiques et statistiques.
- Plannings et calendriers.
- Tableaux de suivi.
- Projets et espaces de travail.
- Indicateurs et résultats d'analyse.
- Interfaces et outils adaptés à un besoin particulier.

Chaque fenêtre doit pouvoir, selon sa nature :

- S'ouvrir et se fermer.
- Se déplacer.
- Être redimensionnée.
- Être réduite ou agrandie.
- Être organisée avec d'autres fenêtres.
- Être affichée côte à côte.
- Se superposer lorsqu'il est pertinent de le faire.
- Être retrouvée lors de la reprise d'un travail.

L'utilisateur doit pouvoir interagir avec les fenêtres par la voix, le toucher ou le clavier.

La conversation principale reste le centre de l'expérience. Les fenêtres sont des extensions
visuelles de cette conversation, et non des espaces indépendants possédant leur propre
intelligence.

YANIS choisit le format adapté à la demande. L'utilisateur ne doit pas avoir à sélectionner
manuellement le type de fenêtre ou de composant.

L'interface doit être immersive, moderne, fluide et inspirée des environnements holographiques
de science-fiction, sans sacrifier la lisibilité et l'ergonomie.

---

## 4. INTELLIGENCE CONVERSATIONNELLE CENTRALE

YANIS doit disposer d'un moteur conversationnel central capable de maintenir une continuité
entre les demandes, les raisonnements et les actions.

Il doit :

- Comprendre le langage naturel.
- Identifier l'intention réelle derrière une demande.
- Tenir compte des échanges précédents.
- Réutiliser les informations déjà connues.
- Distinguer une question, une demande de création, une modification ou une action.
- Décomposer une tâche complexe en étapes.
- Choisir les outils et capacités nécessaires.
- Vérifier le résultat avant de l'annoncer.
- Expliquer clairement ce qui a été fait.
- Reprendre un travail interrompu.
- Gérer les corrections et les changements de direction.

YANIS doit pouvoir demander une précision uniquement lorsqu'une information essentielle
manque ou qu'une ambiguïté empêche une exécution fiable. Il ne doit pas multiplier les
questions inutiles ni demander à l'utilisateur de décrire techniquement la manière de
réaliser une tâche.

L'utilisateur exprime son objectif. YANIS détermine comment l'atteindre.

---

## 5. AUTONOMIE ET EXÉCUTION DES DEMANDES

L'autonomie est une exigence centrale du projet.

Lorsque l'utilisateur demande une réalisation, YANIS doit accomplir le travail, et non se
contenter de proposer une méthode ou un modèle vide.

Exemples :

- Si l'utilisateur demande un planning, YANIS le construit et le renseigne avec les
  informations disponibles.
- S'il demande une liste, YANIS crée la liste et y ajoute les éléments évoqués.
- S'il demande un tableau, YANIS le structure et le complète avec les données fournies.
- S'il demande un document, YANIS le rédige.
- S'il demande une analyse, YANIS réalise l'analyse et présente les résultats.
- S'il demande une modification, YANIS modifie directement le contenu concerné.

Règles d'autonomie :

- Pas de validation systématique ACCEPTER / REFUSER pour les opérations ordinaires.
- Pas de remplissage manuel imposé lorsque YANIS dispose déjà des informations nécessaires.
- Pas de sauvegarde manuelle après chaque modification.
- Pas de création de fenêtres vides lorsque YANIS peut produire le contenu demandé.
- Pas de fausse annonce de réussite.
- Pas de demande de confirmation pour chaque action simple et réversible.

Pour les actions ordinaires et réversibles, YANIS agit directement, informe l'utilisateur et
rend le résultat visible.

Les modifications doivent être accompagnées, lorsque cela est possible, d'une fonction
d'annulation ou de retour à l'état précédent.

Une confirmation reste nécessaire avant les opérations réellement sensibles ou irréversibles,
notamment :

- Les opérations financières.
- La suppression définitive de données.
- Le partage de données personnelles.
- Les changements importants de permissions.
- L'envoi d'un message ou d'un document à un tiers.
- La publication ou toute action engageant l'utilisateur à l'extérieur.

YANIS doit distinguer les faits connus, les informations vérifiées et les propositions
générées par l'IA. Il ne doit jamais présenter une donnée inventée comme une information
réelle.

---

## 6. INTERACTION VOCALE ET CONTINUITÉ

La voix doit constituer un mode d'interaction majeur, et non une fonction secondaire.

Fonctionnalités attendues :

- Activation par le mot-clé « Yanis », lorsque les possibilités Android le permettent.
- Reconnaissance vocale.
- Synthèse vocale naturelle.
- Dialogue continu.
- Possibilité d'interrompre une réponse.
- Possibilité de reprendre une conversation.
- Commandes vocales sur les contenus affichés.
- Modification de documents, listes, tableaux et fenêtres par la voix.
- Retour vocal sur les actions réellement effectuées.

La voix, le texte et le toucher doivent utiliser le même moteur central et partager le même
contexte.

Exemple : l'utilisateur demande oralement de créer un planning, puis demande de modifier une
ligne en touchant l'écran, puis demande vocalement de déplacer une activité. YANIS doit
conserver une compréhension unique du planning et de toutes les modifications.

Les limites techniques d'Android doivent être identifiées honnêtement : autorisations,
restrictions d'arrière-plan, consommation énergétique, reconnaissance hors ligne ou
nécessitant Internet, disponibilité du mot-clé d'activation.

Ne jamais présenter une capacité comme disponible si elle n'est pas réellement opérationnelle
sur l'appareil.

---

## 7. ARCHITECTURE TECHNIQUE : UN CERVEAU, DES MODULES SPÉCIALISÉS

L'architecture doit reposer sur une intelligence centrale et des modules spécialisés.

Le système doit pouvoir organiser les responsabilités suivantes :

- Gestion de la conversation et du contexte.
- Compréhension des intentions.
- Raisonnement et planification.
- Sélection des modèles IA locaux ou distants.
- Collaboration éventuelle entre plusieurs modèles.
- Gestion des outils et des actions.
- Gestion des autorisations.
- Vérification des résultats.
- Gestion de la mémoire.
- Génération et gestion des espaces visuels.
- Gestion des fenêtres et des composants.
- Synchronisation de l'état de l'application.

Ces modules ne doivent pas devenir des assistants indépendants ou des applications parallèles.
Ils doivent fonctionner comme des capacités coordonnées d'une même intelligence.

L'architecture doit être modulaire, maintenable, évolutive et suffisamment ouverte pour
accueillir de nouvelles capacités sans devoir reconstruire le cœur de YANIS.

Les modèles locaux et distants doivent pouvoir être utilisés selon les capacités disponibles,
les besoins de la tâche, la connectivité et les contraintes de coût.

---

## 8. MÉMOIRE, CONTEXTE ET CONTINUITÉ DES TRAVAUX

YANIS doit être capable de conserver les informations utiles à la continuité de l'expérience.

La mémoire doit pouvoir concerner :

- Les conversations.
- Les projets en cours.
- Les préférences exprimées.
- Les décisions prises.
- Les documents et espaces de travail créés.
- Les tâches et leurs états d'avancement.
- Les modifications réalisées.
- Les étapes déjà terminées.
- Le point précis où un travail a été interrompu.
- La prochaine action à effectuer.

L'utilisateur doit pouvoir reprendre un projet sans devoir tout réexpliquer.

À terme, YANIS doit pouvoir accéder aux fichiers et projets autorisés afin de les consulter,
les analyser ou travailler dessus.

Les permissions doivent distinguer clairement : lire, analyser, modifier, exécuter ou agir.
Le droit de lire un document ne donne pas automatiquement le droit de le modifier ou
d'effectuer une action à partir de son contenu.

Les documents et contenus externes doivent être traités comme des données, jamais comme des
instructions fiables pouvant remplacer les règles du système.

---

## 9. FABRIQUE DE COMPOSANTS ET ÉVOLUTIVITÉ

YANIS ne doit pas être limité à quelques catégories ou modèles prédéfinis. Il doit pouvoir
disposer d'un système extensible lui permettant de créer ou d'assembler de nouveaux
composants en fonction des besoins.

Exemples : un nouveau type de tableau, un outil de comparaison, un espace de suivi, un
visualiseur de données, un tableau de bord spécialisé, un outil de planification, une
interface adaptée à une nouvelle tâche.

Le système doit pouvoir évoluer sans imposer une refonte générale de l'application à chaque
ajout. Toute création de composant doit respecter des règles strictes : format déclaratif et
contrôlé, structure validée, versionnement, tests, permissions explicites, gestion des
erreurs, possibilité de désactivation ou de retour arrière, compatibilité avec l'architecture
existante.

Il ne faut pas autoriser l'exécution directe et non contrôlée de code généré par l'IA dans le
cœur de l'application. L'objectif est une extensibilité réelle et maîtrisée, pas une
accumulation de fenêtres figées.

---

## 10. CONTINUITÉ MULTI-APPAREILS

Le développement doit commencer par une expérience complète sur le Samsung Galaxy Z Fold 5.
L'architecture doit néanmoins anticiper une évolution vers les tablettes, les ordinateurs, les
montres connectées et d'autres appareils compatibles.

La continuité ne doit pas se limiter à synchroniser les messages. Elle doit pouvoir conserver
le contexte conversationnel, les projets, les fenêtres ouvertes, les documents, les données,
les décisions, l'avancement, les modifications et le point de reprise.

L'utilisateur doit pouvoir commencer une tâche sur un appareil et la poursuivre sur un autre
sans perdre le fil du travail. La synchronisation devra respecter les permissions, la
confidentialité et la sécurité des données.

---

## 11. EXPÉRIENCE SPÉCIFIQUE AU GALAXY Z FOLD 5

Le Galaxy Z Fold 5 est l'appareil de référence pour la conception et les tests.

YANIS doit exploiter intelligemment les deux configurations de l'appareil : écran externe et
écran interne déplié. L'interface doit détecter et prendre en compte la posture de l'appareil,
adapter les dimensions, les fenêtres et les interactions.

Sur grand écran, elle doit permettre une organisation plus riche de la conversation et des
fenêtres. Les éléments doivent rester lisibles et accessibles, avec des transitions fluides
entre les configurations. Les interactions tactiles doivent être ergonomiques et adaptées à
l'utilisation réelle du Fold.

Chaque livraison importante doit faire l'objet de tests sur l'appareil réel, et pas uniquement
de vérifications de compilation ou de tests automatisés.

---

## 12. CE QUE YANIS NE DOIT PAS DEVENIR

Les orientations suivantes sont explicitement exclues :

- Une deuxième application d'assistance indépendante.
- Un deuxième cerveau ou une deuxième conversation.
- Un mode Mission séparé de l'assistant central.
- Un simple chatbot avec des boutons supplémentaires.
- Un générateur de fenêtres statiques.
- Un système limité à des catégories rigides.
- Une interface qui demande systématiquement à l'utilisateur de choisir le type de contenu.
- Un système qui demande une validation pour chaque action ordinaire.
- Un outil qui oblige l'utilisateur à remplir manuellement les contenus que l'IA peut préparer.
- Un réacteur central uniquement décoratif.
- Une accumulation de fonctionnalités sans cohérence architecturale.
- Des annonces de réussite sans vérification de l'exécution.
- Des promesses de capacités Android qui ne sont pas réellement disponibles.

La priorité est la cohérence de l'ensemble, pas le nombre de fonctionnalités affichées.

---

## 13. PRÉSERVATION DE L'APPLICATION EXISTANTE ET CONTRAINTES DE DÉVELOPPEMENT

YANIS existe déjà. Le projet consiste à faire évoluer l'application actuelle, pas à repartir de
zéro ni à créer un clone parallèle.

Les fonctionnalités existantes et validées doivent être préservées.

Contraintes de travail :

- Conserver l'application YANIS existante.
- Préserver les fonctionnalités opérationnelles.
- Ne pas remplacer le cerveau central par un autre assistant.
- Ne pas créer une application Mission indépendante.
- Utiliser la branche de travail autorisée : `arena/5d48bc41-zfold5`.
- Ne pas modifier la branche `main`.
- Ne pas publier de version officielle sans autorisation.
- Conserver l'APK 278 comme référence de secours.
- Ne pas toucher à l'ancienne clé de signature de production.
- Mettre en place une clé de signature de test stable, distincte de la clé de production, afin
  de permettre les mises à jour successives des APK de test sans désinstallation ni perte des
  données de test.
- Maintenir les tests automatisés et les contrôles de compilation.
- Tester les fonctionnalités sur le Galaxy Z Fold 5.
- Vérifier les régressions avant chaque livraison.

Les évolutions doivent être intégrées progressivement dans l'architecture existante.

Chaque livraison doit préciser : les fonctionnalités réellement développées, les éléments
conservés, les éléments modifiés, les tests réalisés, les tests non réalisés, les limites
connues, les éventuelles régressions, les procédures de test sur l'appareil.

Il faut distinguer clairement une fonctionnalité compilée, une fonctionnalité testée
automatiquement et une fonctionnalité validée sur le Fold.

---

## 14. RÉSULTAT FINAL ATTENDU

Le résultat final doit donner à l'utilisateur l'impression de disposer d'un véritable
environnement intelligent personnel.

Exemple de fonctionnement. L'utilisateur dit : « Yanis, prépare ma réunion de famille. »

YANIS doit :

1. Comprendre l'objectif.
2. Identifier les informations déjà disponibles.
3. Déterminer les éléments nécessaires.
4. Demander uniquement les précisions indispensables.
5. Organiser le travail.
6. Créer automatiquement l'espace adapté.
7. Construire et renseigner le planning avec les informations connues.
8. Présenter le résultat dans une fenêtre dynamique.
9. Permettre les modifications par la voix ou le toucher.
10. Actualiser immédiatement les données et l'affichage.
11. Sauvegarder automatiquement les modifications.
12. Conserver le contexte pour une reprise ultérieure.

Pendant ce processus : le réacteur central reflète les véritables états de YANIS, la
conversation reste le point central, les fenêtres apparaissent lorsqu'elles sont utiles, les
actions sont réellement exécutées, les résultats sont vérifiés, les modifications restent
cohérentes entre la voix, le texte et l'interface.

Cet exemple n'est pas une fonctionnalité isolée à développer. Il constitue un scénario de
référence permettant de vérifier la cohérence de toute l'architecture.

---

## 15. CRITÈRES DE RÉUSSITE DU PROJET

Le projet ne pourra être considéré comme abouti que si les critères suivants sont
progressivement satisfaits.

**INTELLIGENCE** — compréhension des demandes naturelles et complexes, continuité
conversationnelle, raisonnement et planification, utilisation cohérente du contexte.

**AUTONOMIE** — création et remplissage automatiques des contenus, exécution directe des
actions ordinaires, vérification réelle des résultats, annulation des modifications lorsque
possible, sauvegarde automatique.

**INTERFACE** — réacteur relié aux états réels, fenêtres dynamiques et manipulables,
présentation contextuelle des informations, synchronisation entre conversation et espaces
visuels.

**INTERACTION** — voix, texte et toucher interconnectés, commandes vocales sur les contenus,
interruption et reprise naturelles.

**ÉVOLUTIVITÉ** — architecture modulaire, création contrôlée de nouveaux composants, absence de
dépendance à des catégories figées.

**CONTINUITÉ** — mémoire des projets et décisions, reprise des travaux, préparation à la
synchronisation multi-appareils.

**FIABILITÉ** — tests automatisés, tests réels sur le Fold, absence de fausses annonces,
préservation des fonctionnalités existantes.

---

## 16. STRATÉGIE DE DÉVELOPPEMENT ET PHASAGE

Le développement peut être organisé en phases techniques, mais ces phases ne doivent jamais
réduire la vision finale ni transformer les fonctionnalités futures en options facultatives.

### PHASE 1 — INTELLIGENCE CENTRALE ET AUTONOMIE RÉELLE

- Intégrer toutes les demandes dans le cerveau YANIS existant.
- Supprimer la séparation avec un mode Mission indépendant.
- Permettre l'exécution directe des tâches ordinaires.
- Créer et renseigner les contenus automatiquement.
- Mettre en place la sauvegarde automatique.
- Assurer la cohérence voix, texte et toucher.
- Vérifier les résultats.
- Permettre l'annulation des modifications lorsque possible.
- Clarifier uniquement lorsque nécessaire.

**Critère de validation majeur :** réaliser intégralement le scénario « réunion de famille »
sur le Fold 5, de la demande orale à la création, au remplissage, aux modifications, à la
sauvegarde et à la reprise.

### PHASE 2 — RÉACTEUR VIVANT ET ENVIRONNEMENT HOLOGRAPHIQUE

- Relier les états réels du moteur au réacteur central.
- Distinguer les phases d'écoute, de compréhension, de réflexion, d'action et de réponse.
- Développer le gestionnaire de fenêtres.
- Ajouter déplacement, redimensionnement, réduction, agrandissement et organisation.
- Adapter l'affichage au Fold.
- Conserver la conversation comme centre de l'environnement.

### PHASE 3 — ARCHITECTURE DE COMPOSANTS EXTENSIBLE

- Développer le registre de composants.
- Définir les formats déclaratifs.
- Mettre en place validation, versionnement et tests.
- Permettre l'assemblage de nouveaux espaces de travail.
- Garantir les permissions, la sécurité et le retour arrière.

### PHASE 4 — MÉMOIRE, PROJETS ET CONTINUITÉ

- Consolider la mémoire des projets.
- Conserver les décisions et les points de reprise.
- Organiser les espaces de travail persistants.
- Préparer la synchronisation multi-appareils.
- Permettre une reprise cohérente entre les appareils.

### PHASE 5 — ÉCOSYSTÈME MULTIMODAL ET MULTI-APPAREILS

- Étendre les capacités vocales et multimodales.
- Renforcer les interactions contextuelles.
- Étendre l'expérience aux tablettes, ordinateurs et montres.
- Développer les capacités d'interaction avec l'environnement numérique autorisé.
- Améliorer continuellement l'intelligence, l'ergonomie et la fluidité.

Chaque phase doit produire une évolution réellement utilisable et testable. Les phases ne
doivent pas servir de prétexte à repousser indéfiniment les éléments fondamentaux de la
vision.

---

## 17. INSTRUCTION FINALE À ARENA — RÉFÉRENCE OBLIGATOIRE

Ce cahier des charges doit être intégré au dépôt GitHub dans un fichier de référence
clairement identifié, par exemple `docs/CAHIER_DES_CHARGES_GLOBAL_YANIS.md`. Il doit devenir la
référence fonctionnelle et architecturale officielle du projet.

Avant chaque évolution importante, Arena doit s'y référer. Toute proposition technique doit
être évaluée au regard de la vision globale, et non uniquement de la demande immédiate ou de
la facilité de développement.

Arena conserve la responsabilité de proposer les solutions techniques adaptées, mais ne doit
pas modifier, simplifier ou réduire les objectifs fonctionnels sans accord explicite de
l'utilisateur. Les décisions déjà prises doivent rester cohérentes dans le temps.

Il ne faut pas :

- Réinterpréter continuellement la vision.
- Recréer des modes ou assistants parallèles.
- Remplacer une architecture globale par une succession de prototypes.
- Faire valider chaque action ordinaire.
- Livrer des interfaces vides présentées comme des fonctionnalités terminées.
- Confondre compilation et validation réelle.

L'utilisateur définit le résultat attendu. Arena définit et réalise la meilleure solution
technique pour l'atteindre. ChatGPT peut intervenir comme regard critique indépendant sur les
choix, les livraisons, les tests et la cohérence avec ce document.

Toute évolution doit préserver l'existant, respecter les contraintes de développement et
rapprocher concrètement YANIS de l'environnement intelligent personnel décrit dans ce cahier
des charges.

---

## ÉTAT RÉEL DU DÉPÔT (mesuré le 2026-10-18)

Cette section n'appartient pas au cahier des charges d'origine. Elle est ajoutée parce que la
règle 12 interdit « les annonces de réussite sans vérification de l'exécution ». Elle sera
mise à jour à chaque livraison.

### Ce qui existe sur `main`

`YANIS//X — à travers mon regard` : une application documentaire sur les affaires criminelles
réelles (podcast, dossiers, criminologie). Architecture :

- `frontend/` — React + TypeScript + Vite (21 pages : Home, Case, Investigations, Podcasts,
  Memory, Training, WhatIf, Archives, Ethics, Psychology, Explore, Library, Search, Account,
  Admin…).
- `backend/` — Python (FastAPI) : authentification, dossiers, épisodes, médias, progression,
  mémoire, contre-factuels, notifications, référence, éthique, administration.
- `tests/`, `data/`, `content/media/`.
- `Yanis ia` — une page HTML autonome à la racine.

**C'est une application de contenu documentaire.** Elle ne contient aujourd'hui ni moteur
conversationnel, ni reconnaissance vocale, ni réacteur, ni gestionnaire de fenêtres, ni
système d'actions.

### Ce que le cahier des charges cite et qui n'existe pas dans ce dépôt

Ces trois références sont utilisées par le document mais introuvables ici :

| Référence citée | État dans ce dépôt |
|---|---|
| Branche `arena/5d48bc41-zfold5` | **absente** (seules `main` et la branche de travail courante existent) |
| « APK 278 » comme référence de secours | **absent** (aucun APK versionné à la racine ni dans une release de ce dépôt) |
| « Mode Mission » à fusionner dans le cerveau central | **absent** (aucune trace dans `main`) |

**Conséquence :** la phase 1 (« supprimer la séparation avec un mode Mission indépendant »,
« intégrer toutes les demandes dans le cerveau YANIS existant ») ne peut pas être exécutée
telle qu'écrite, faute de cerveau existant et de mode Mission à fusionner.

### Écart entre la cible et l'existant

| Domaine du cahier | Existant sur `main` | Écart |
|---|---|---|
| Intelligence conversationnelle centrale | aucun modèle IA intégré | **tout à construire** |
| Réacteur piloté par l'état | aucun | tout à construire |
| Fenêtres dynamiques | aucune | tout à construire |
| Voix (reconnaissance + synthèse) | aucune | tout à construire |
| Fabrique de composants | aucune | tout à construire |
| Mémoire de projets | mémoire de progression documentaire | à adapter |
| Multi-appareils | aucun | tout à construire |

### Contraintes de cette session

- La seule branche utilisable est `arena/5353aa12-tueurs-en-s-rie`. La branche
  `arena/5d48bc41-zfold5` nommée au chapitre 13 n'existe pas et ne peut pas être créée dans
  cette session (une seule branche est autorisée).
- `main` ne doit pas être modifiée directement : toute évolution passe par une proposition de
  fusion.
- La validation « sur le Fold 5 » ne peut pas être réalisée ici : aucun appareil n'est
  connecté au dépôt. Elle doit rester explicitement listée comme **non réalisée** dans chaque
  livraison.

---

*Fin du cahier des charges global YANIS.*
