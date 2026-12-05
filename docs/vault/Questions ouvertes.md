---
type: pilotage
tags: [pilotage, à-décider, à-vérifier]
maj: 2026-12-05
---
# Questions ouvertes

Ce que le vault ne sait pas encore. **Retirer chaque question dès qu'elle a une réponse** (de Sofiene, ou d'Abel pour ce qui touche le jeu, ses comptes et son PC), et mettre à jour les notes concernées ([[Mettre à jour le vault]]). Voir [[Décisions]] et [[État actuel]].

**Où Sofiene répond** : la page « Questions du vault Rago » (https://claude.ai/artifact/1mqjZuFNVqGT5JhBmG6HPk), partagée avec le vault de Rago Optimizer. Les questions de ce projet ont le thème « Vault du serveur Minecraft (…) ». Règle du 01/11 : **dès qu'un Claude a une question, il l'ajoute lui-même sur cette page**, sans attendre ni demander dans le fil.

Mode d'emploi (outil ArtifactData, collection `questions`) :
- **Poser** : créer un document `qNN` (numéro suivant le plus grand `num` existant) avec `num`, `theme`, `titre`, `question`, `contexte`, `choix` (2 à 4 réponses courtes ; « Je ne sais pas » est ajouté par la page), `precision` (facultatif), `statut: "ouverte"`, `reponse: {choix: null, texte: ""}`.
- **Lire** : au début de chaque tâche, lister les questions `ouverte` qui ont une réponse.
- **Traiter** : mettre le vault à jour selon la réponse, puis passer la question en `statut: "traitée"` avec `traitement` (une phrase).

**Accès (26/11)** : un fil Rago Hub lancé par Abel n'a pas pu lire cette page (« no access » depuis son compte). Les changements à y faire sont donc préparés ci-dessous et restent à appliquer par un compte qui y a accès.

## Sur la page (posée le 25/11, toujours ouverte)
- **q127** : quel domaine pour le serveur (`rago.gg` est affiché en jeu), et est-il acheté ? → **reportée, pas tranchée** : domaine, Discord, site et hébergeur mis de côté jusqu'à ce que le serveur soit fini (Abel, 26/11). Reste « ouverte » ([[Hébergement et production]], [[Site]]).

## Répondues le 26/11 (par Abel, dans Rago Hub), vault mis à jour
À passer en `statut: "traitée"` sur la page (pas encore fait : pas d'accès) :
- **q124** (fermer la PR #48 ?) : **fermée sans fusion le 26/11**, dépassée par #47. Traitement : « PR #48 fermée sans fusion le 26/11 (dépassée par #47) : Branches et PR, Pull requests, État actuel mis à jour. » ([[Branches et PR]])
- **q125** (PR #10, CI sous Java 25) : **fermée sans fusion le 26/11**, à refaire si l'hébergeur de production tourne sous Java 25. Traitement : « PR #10 fermée sans fusion le 26/11 : CI GitHub Actions, Branches et PR, Pull requests mis à jour. » ([[CI GitHub Actions]])
- **q122** (compte qRago) : c'est le compte d'**Abel**. Traitement : « qRago (OWNER) est le compte d'Abel : Personnes et comptes, Outils Owner mis à jour (26/11). »
- **q123** (PC du serveur de test) : le PC d'**Abel**, « FULL PC GAMER », profil Windows `rgabe` ; dernière version dans `C:\Users\rgabe\Downloads\rago-serveur-de-test (19)`. Traitement : « Serveur de test sur le PC d'Abel FULL PC GAMER : Serveur de test, État actuel, Installer une version, Reprendre le développement mis à jour (26/11). »
- **q126** (projet à part ?) : **projet à part**, pas une partie de Rago Client. Traitement : « Rago Practice est un projet à part : Autres projets Rago et Projet mis à jour (26/11). »

## Questions pour Abel (28/11, Block Method)
Pas sur la page (les fils lancés par Abel n'y ont pas accès) : à poser à Abel directement.
- Les **4 « Pattern » solo** de la fin de la vidéo « Block Method » : Abel a répondu oui le 28/11 (« le joueur doit faire des pattern », dans la simulation de vraie partie contre RagoBot) ; mais les images de la vidéo sont trop rapides et floues pour les recopier bloc par bloc : **demander à Abel de les construire sur une map** (ou de les décrire) pour les recopier à l'identique ([[Duels]], [[Entraînements]])
- Block Method 1v1 : réponses d'Abel du 28/11 reçues (pas de victoire, la mort recommence, kit de Bed Fight 1v1, ses 4 maps, RagoBot sort d'une full box) ; fait (PR #61), dans Practice depuis la PR #62 ([[Entraînements]]). Reste : RagoBot « qui fait des movment et chemin bien precis » (28/11 au soir) : quels trajets, quelles positions ? Pas encore changé (**À VÉRIFIER** avec Abel).
- Block extend sur Double Block Ladder : réponse d'Abel (28/11 dans la nuit) : non, un niveau ne change que le knockback (« il faut que ca augmente juste le kb a chaque niveau »), et le premier est un kb stick ; fait (PR #64 : Knockback I à V). Reste (**À VÉRIFIER** avec Abel, en jeu) : un de plus par niveau jusqu'à V, choix de Claude, réglable dans `niveaux-knockback`.
- Fireball Fight en toutes tailles (PR #63) : réponses d'Abel (28/11 dans la nuit) : une party de 3 au 2v2 joue le 1v1v1 (fait, PR #64, aussi depuis le 3v3) ; 3v3 gardé ; 1v1v1 de party sans stats : oui. Reste (**À VÉRIFIER** avec Abel) : pas de 2v2v2 ; une party de 5 dans le 3v3 joue à 3 contre 2.
- Bridge fight retiré des Duels le 29/11 (PR #65) ; le Ranked Bridge Fight 1v1 aussi ? Réponse d'Abel : « Oui enleve le aussi » : fait (PR #66).
- Icônes du 29/11 (PR #69) : FFA Ranked Bedwars passe à l'épée en diamant ; **FFA Archway** (privé) et **Low Mid FFA Artemis**, le même jeu, gardent l'épée en pierre (pas dans la liste d'Abel) : les passer aussi en diamant ? **À VÉRIFIER** avec Abel.
- Block Method 1v1 : Abel expliquera les « mouvements précis » de RagoBot (28/11 dans la nuit : « ca ne va pas ») ; il construit les Pattern lui-même. Le 29/11 : RagoBot doit jouer comme un vrai joueur (détail dans [[RagoBot]]) ; **Pattern Method** : Abel reconstruit les maps et les niveaux et expliquera après.
- Lobby v2 (29/11) : où afficher le **crédit du modèle des anges** (CC BY, « by CosmoWenman », [[Sources]]) avant la sortie publique : site, `/credits`, panneau au lobby ? Depuis le 30/11, 3 panneaux près de la porte du lobby donnent le crédit du modèle des anges ([[Lobby]]) ; le site ou `/credits` : **À VÉRIFIER** avec Abel.
- Modes « 2v2 à 3 » ([[Red Rover et 3 Players]]) : Abel a choisi le 29/11 (« Integre les tous sauf Red Rover Boxing. Sumo 1v2 et Boxing 1v2 »). Six modes sont codés (PR #72, #73), avec des valeurs de départ **à régler en jeu avec Abel**. Chase est fusionné et installé (PR #74, réponses d'Abel du 29/11) : ses quantités sont **à régler en jeu avec Abel**. **Juggernaut** est fusionné et installé (PR #75), sur les maps du Block placement comme proposé : la map (Block placement ou Top Bridge), l'objectif et la durée restent **À VÉRIFIER** en jeu avec Abel ; et **À VÉRIFIER** : le milieu du pont de TopBedFight est-il un spawn sûr ?
- Block Pattern Practice (PR #58, installé le 28/11) : les formes des 10 techniques et le trajet du bot sont lus dans la vidéo, **à régler avec Abel en jeu**.

## Réglée sans passer par la page
- **q128** (préparée le 26/11, jamais posée) : le [[Serveur de test]] tourne sous **JDK 17.0.21** (OBSERVÉ le 28/11 : le lanceur prend `JAVA_HOME` ; `java` seul = Java 8). Rien à ajouter sur la page.
- Abel, 26/11 : l'essai en jeu de la version du 25/11 n'était **pas encore fait** (toujours pas au 28/11, avec celles du 27/11 et du 28/11) ; Top Bed Fight 2v2 et Attack and Defense sont **finis** de son côté, il les envoie ([[État actuel]]). Les plugins de fireball qu'il a proposés : avis du 28/11, ne pas les installer ([[Boules de feu et TNT]]).
## Dans les propositions envoyées à Sofiene (pas sur la page)
Ces questions sont dans des documents de proposition ; leurs réponses arrivent dans les fils de travail. Détail : [[Plan de sortie publique]].
- **Propositions du 23/11** (https://claude.ai/artifact/HbZBGpwTZadVRtzdcsCyPY) : 1. RagoBot qui se déplace sur la map (3 questions) ; 2. RagoBot qui pose des blocs devant l'adversaire puis le combo (3 questions) ; 3. construire le lobby d'après l'image de référence (4 questions) ; 4. fireballs comme sur Minemen, à mesurer (2 questions).
- **Proposition du 25/11, duels entre parties dans tous les modes** (https://claude.ai/artifact/KkzxkuPALJ5WkmDx915nif) : 8 questions.
- **Étape 8 (administration et benchmark)** : document Claude Docs « Étape 8 : administration et benchmark — propositions » du 22/11, 9 questions (rejoindre une partie en cours, anticheat Grim, FPS benchmark).
- **Étape 7** : document « Étape 7 : propositions des nouveaux modes » (21/11), 13 questions ; une partie a été tranchée le 22/11 ([[Décisions]]), le reste garde des « valeurs à confirmer » ([[Fun Practice]], [[Red Rover et 3 Players]]).

## Valeurs « à confirmer » en jeu
Beaucoup de réglages ont été choisis par Claude en attendant l'avis de Sofiene en jeu : rayon et étages du Snowball Spleef, valeurs du Fireball Fight, captures et durées des CTF, écart de stuff du Bed Fight 1v2, temps de RagoBot (`ragobot.skill`), skin du PNJ Ranked, noms des catégories Fun Practice et 3 Players. Chaque note de mode les liste.

## À vérifier (sans question posée)
- PR #101 (5/12), choix de Claude à confirmer par Abel : un joueur parti (`/l` ou déconnexion) sans lit et sans coéquipier qui joue est éliminé tout de suite ; `/l` sans lit reste un abandon ; `/playagain` en pleine partie de Bed Wars fait comme `/l` ; un joueur parti avec `/l` qui se reconnecte n'est pas remis dans la partie tout seul ([REJOIN] lui est proposé) ; sortie de la file après 5 minutes sans bouger ; le choix des 15 astuces des annonces ([[Bed Wars]], [[Lobby]]).
- PR #102 (5/12), choix de Claude à confirmer par Abel : clans comme les guildes d'Hypixel (`/g`, `/gc`, 20 membres, tag de 2 à 4 lettres, invitations selon le réglage des invitations de party) ; Hall of Fame classé par la meilleure ELO de la saison ; succès (seuils, noms, 10 Rago Points par point de succès, rien pour les paliers déjà atteints au premier passage) ; ping de l'adversaire seulement en non classé, vérifié dans les deux sens, coéquipiers compris ; rematch automatique : le premier revenu attend 5 s ; « Played recently » = 2 modes ; menu Settings en 6 lignes ; ratio du mois = parties d'une semaine ; thème d'aide « Friends » renommé « Social » ([[Analyse face à Minemen et Hypixel]]).
- PR #103 (5/12), choix de Claude à confirmer par Abel : ELO rendu pour les parties perdues dans les 7 derniers jours de la saison, sur un ban dont la raison contient cheat, hack ou triche, la défaite restant comptée et un déban ne reprenant rien ; objets interdits en classé : obsidienne, arc Punch, tour, bâton de recul et eau, puis perles, œufs-pont et bottes de diamant seulement lit cassé ; vote entre 5 maps (10 s, fini plus tôt si tout le monde a voté, pas de vote si les joueurs ont choisi une map en file) ; draft : les deux meilleurs ELO capitaines, le moins bien classé choisit en premier, puis 1-2-2-1, 10 s par choix, sinon le meilleur ELO restant ; pas de draft avec une party ; quitter une partie trouvée avant son début compte comme un abandon (files classées fermées) ([[Files, Ranked et ELO]], [[Bed Wars]]).
- Point 14 de l'analyse (PR C) : ce que le Ranked de Rago interdit déjà (objets) n'a pas été regardé ; à vérifier avant de coder les objets interdits par saison ([[Analyse face à Minemen et Hypixel]]).
- Saison 2 : la date de fin (`saison.fin` est vide) est à demander à Abel ; le Hall of Fame est codé (PR #102) ([[Files, Ranked et ELO]]).
- Vault : la PR #85 contient depuis le 5/12 toutes les autres PR de vault (#53, #59, #70 et #81, fusionnées dedans) : fusionner la #85 seule dans `main` suffit ; fermer ensuite les quatre autres ? (Abel ou Sofiene) ([[Branches et PR]])
- PR #68 (alerte d'achat d'obsidienne pour les mods de test d'Abel, ouverte le 29/11) : **pas dans la pile** #82 → #102 ; installée le 29/11 à 1h41, son jar a été remplacé à 9h54 (`f79dbc1`) et elle est absente de `01f9883` : l'ajouter à la pile ? (Abel) ([[Branches et PR]], [[Bed Wars]])
- Timed bridge RBW (4/12, PR #100) : « 2 block par 2 block » lu comme un escalier (un bloc plus haut tous les deux), pas imposé par le jeu ; et l'ordre « les plus populaire » des menus, choisi par Claude : à confirmer par Abel ([[Entraînements]], [[Boussole et menus]]).
- Nouveaux modes : les 12 idées du 1/12 sont écartées par Abel (2/12) ; ses choix parmi les modes inventés sont dans [[Idées de nouveaux modes]]. Sens de « 1v3 » et élimination de toute l'équipe confirmés par Abel ; règles de l'Emerald Rush données par Abel (2/12). Reste **À VÉRIFIER** : les 20 s du Swap Bed Fight en jeu. Les cinq « versions affinées » sont codées (2/12, PR #87 à #91) : tous leurs chiffres (handicaps, banque, vitesse du vide, vies, vagues et blocs de Rush Defense) et le jeu de RagoBot en Rush Defense sont **À VÉRIFIER** en jeu avec Abel ; pas faits : Rush Eco, la party de 8 du Rising Void, les améliorations d'équipe de l'Emerald Rush+, le duo et les deux RagoBot de Rush Defense.
- Le skin des PNJ lu chez Mojang (`skin-joueur:`) n'a pas été vu en jeu ([[Lobby]]).
- Mur des liens du lobby (Abel, 2/12) : la chaîne **YouTube** de Rago Optimizer, Rago Client et Rago Practice, et un site ou un Discord propre à chacun s'il y en a, sont **À VÉRIFIER** (demandés à Abel) ; pour l'instant les trois PNJ donnent `rago-optimizer.com` et `discord.gg/ragooptimizer` ([[Lobby]]).
- Le domaine `discord.gg/ragooptimizer` sert à Rago Practice et à Rago Optimizer (choix de Sofiene du 22/11 : ce sont les liens officiels) ; le site utilise par défaut une autre invitation (`discord.gg/FXcvN7mWX`) : laquelle garder au lancement ? **Mis de côté** avec le site jusqu'à ce que le serveur soit fini (Abel, 26/11) ([[Site]]).
- Les listes datées de retours (22/11 au 25/11) sont citées comme celles de Sofiene ; depuis le 26/11, on sait que les essais en jeu sont faits par Abel. Les citations historiques n'ont pas été changées.
- `/speed` est déclaré par RagoPractice (Boxing) et comme alias de `/vitesse` par RagoBuildTools : lequel répond sur le serveur de test ? ([[Commandes et permissions]])
- Restées ouvertes depuis le [[Plan d'architecture v1]] : un compte Hypixel MVP++ pour les parties privées de mesure ? accepter un jour les clients 1.9+ ?
