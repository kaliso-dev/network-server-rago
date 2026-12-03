---
type: pilotage
tags: [journal]
maj: 2026-12-03
---
# Journal

Une ligne datée par événement marquant, la plus récente en haut. L'histoire racontée : [[Chronologie du projet]]. Les PR : [[Pull requests]]. Retour à [[Projet]].

| Date | Événement | Note |
|---|---|---|
| 3/12 | Abel : « 2 Mod, donc 2 Elo different » : Ranked Bedwars **1v1 garde son ELO, 2v2/3v3/4v4 en partagent un** (remplace le partage 1v1+2v2 / 3v3+4v4 de 06:03) ; affiché « 1v1 Elo » / « 2v2/3v3/4v4 Elo » ; PR #98 (commit b4988c3, CI 14/14 verte), installé à 06:23 (sauvegarde `sauvegarde-avant-elo-classique-2026-12-03`, plugins seulement ; `elo.partage` changé dans le config.yml du serveur). Abel a répondu « Fait » deux fois à la question A (1v1 seul + 2v2/3v3/4v4) ou B (un 2e mode 1v1 Classique) : A appliqué (rien à créer) ; un 2e mode 1v1 : À VÉRIFIER avec Abel | [[Files, Ranked et ELO]] |
| 3/12 | Abel : Ranked Bedwars, **1v1 et 2v2 partagent un ELO, 3v3 et 4v4 un autre** (`elo.partage`) ; affiché « 1v1/2v2 Elo » / « 3v3/4v4 Elo » ; un ELO d'avant le partage compte pour le plus haut des deux ; PR #98 (commit a1b7af8, CI 14/14 verte), installé à 06:03 (sauvegarde `sauvegarde-avant-elo-partage-2026-12-03`, plugins seulement ; `elo.partage` ajouté au config.yml du serveur) | [[Files, Ranked et ELO]] |
| 3/12 | Abel : menu « Settings », une ligne vide entre les réglages et « Go back » (5 lignes) ; PR #97 (commit 71296cd, CI 14/14 verte), installé à 05:41 (sauvegarde `sauvegarde-avant-menu-settings-2026-12-03`, plugins seulement) | [[Boussole et menus]] |
| 3/12 | Abel : menu « Titles », une ligne vide sous le name tag (titres à partir de la 3e ligne) ; PR #96 (commit 14689ba, CI 14/14 verte), installé à 05:25 (sauvegarde `sauvegarde-avant-menu-titres-2026-12-03`, plugins seulement) | [[Progression et récompenses]] |
| 3/12 | Abel : menu « Rago Shop », une ligne vide sous l'émeraude (5 lignes) ; PR #95 (commit ac20926, CI 14/14 verte après relance du test RagoBot qui tombe dans le vide), installé à 05:08 (sauvegarde `sauvegarde-avant-menu-shop-2026-12-03`, plugins seulement) | [[Rangs, boutique et cosmétiques]] |
| 3/12 | Abel : menu du PNJ de stats refait (tête, ligne vide, catégories sur une ligne centrée, ligne vide) ; PR #94 (commit 865d092, CI 14/14 verte), installé à 04:38 (sauvegarde `sauvegarde-avant-menu-stats-2026-12-03`, plugins seulement) | [[Statistiques et classements]] |
| 3/12 | Abel : sélecteur du podium déplacé (0.46 65 41.58) et mur « Top players » un bloc plus bas (y 64) ; points seulement, installé à 04:18 (sauvegarde `sauvegarde-avant-selecteur-podium-2-2026-12-03`) | [[Lobby]] |
| 3/12 | Abel : « installe » ; tout était déjà installé (20:12) ; ses 112 blocs posés en mode build de 20:17 à 21:47 listés dans `rago-outils/lobby/abel_2026-12-02_soir.txt`, monde copié dans `sauvegarde-lobby-abel-5-2026-12-03-0417` | [[Lobby]] |
| 2/12 | Abel : « enregistre aussi les blocs que j'ai cassés et posés » ; ses 1 082 blocs depuis le 1/12 22:13 listés dans `rago-outils/lobby/abel_2026-12-02.txt`, monde copié dans `sauvegarde-lobby-abel-4-2026-12-02-2017` (20:17) | [[Lobby]] |
| 2/12 | Abel : PNJ de modes **reculés de 2 blocs** ; mur « Top players » et PNJ de stats `profil2` à droite des PNJ de modes ; près du podium, un simple **sélecteur** « Change Top: ... » (`selecteur-podium:`), PR #93 (CI verte 14/14 sur `4f1a421`), installé sur le serveur de test à 20:11 ; socles de `duels` et `practice` corrigés à 20:12 | [[Lobby]] |
| 2/12 | Abel : mur des liens, textes des travées remontés au-dessus des noms des PNJ (y 68.9) ; **PNJ Stats** `profil3` dans la petite travée, PR #93 (CI verte 14/14 sur `491318f` après deux relances : jar vanilla non téléchargé, puis RagoBot tombé dans le vide au test des bots) ; installé à 18:26 | [[Lobby]] |
| 2/12 | Abel : **podium rapproché** « juste derrière les PNJ des modes de jeux » ; piliers, marches et tapis avancés de 11 blocs, PNJ de stats et mur « Top players » sur la ligne d'Abel (z 41.7), podium 5 blocs derrière ; installé sur le serveur de test à 17:04 (monde et points, pas de jar) | [[Lobby]] |
| 2/12 | Abel : un **mur des liens** au lobby, à gauche du spawn, image miroir du bâtiment du leaderboard, trois PNJ (Rago Optimizer, Rago Client, Rago Practice) ; PR #93 (CI verte 14/14 sur `840193f`), installé sur le serveur de test à 16:52 (sauvegarde `sauvegarde-avant-mur-liens-2026-12-02`) ; liens YouTube demandés à Abel | [[Lobby]] |
| 2/12 | Abel : Swap Bed Fight en **1v3 seulement** ; 2v2 et 3v3 retirés, PR #92 (CI verte 14/14 sur `f1beaab`), installé sur le serveur de test à 16:27 | [[Idées de nouveaux modes]] |
| 2/12 | Abel : « code tout » ; cinq modes codés, une PR chacun : **Bed Fight Handicap** #87, **Eco Rounds** #88, **Rising Void** #89, **Emerald Rush+** #90, **Rush Defense** (seul contre RagoBot) #91 ; CI verte, installés sur le serveur de test (11:13), pas encore joués | [[Idées de nouveaux modes]] |
| 2/12 | Abel choisit parmi les modes inventés (Build & Break refusé) ; **Swap Bed Fight** codé (1v3, 2v2, 3v3 ; swap toutes les 20 s), PR #86, installé sur le serveur de test ; Abel confirme le 1v3 et l'élimination d'équipe, donne les règles de l'Emerald Rush : idée « Emerald Rush+ » | [[Idées de nouveaux modes]] |
| 1/12 | Recherche sur les modes populaires (Minemen, Hypixel, Ranked Bedwars, autres serveurs practice) et 12 idées de nouveaux modes pour Abel ; Top fight du Block clutch de nouveau en laine rouge (PR #84) | [[Idées de nouveaux modes]] |
| 25/11 | Vault créé (`docs/vault/`) pour reprendre le projet sur un nouveau compte Claude ; 6 questions posées (q122 à q127) | [[Mettre à jour le vault]] |
| 25/11 | `2de1bca` installé sur le serveur de test (lobby et bedwars changent), serveur arrêté, pas joué | [[Installer une version sur le serveur de test]] |
| 25/11 | Liste de 9h19 : Private game refaite, party 60 s après déconnexion, duels entre parties 2v2 ; CI 14/14 | [[Parties privées]], [[Party, amis et messages]] |
| 24/11 | `ab689ad` installé (lobby d'attente des parties privées, remise à zéro des stats au démarrage) | [[Installer une version sur le serveur de test]] |
| 23/11 | Liste de 20h54 après le test en jeu : 20 points (déconnexion Bed Wars, anti full box, UTF-8 des config, 2017 Bedwars, Bedwars Modes, /ranked, reset des stats…) ; 4 propositions envoyées | [[Plan de sortie publique]] |
| 23/11 | FFA Archway et One Hit One Kill en partie privée ; RagoBot étape 3 (Block Edit) ; `dfae3b7` puis `50d79b6` installés | [[Parties privées]], [[RagoBot]] |
| 22/11 | Grosse journée : Solo / Party / Ranked, six duels classés, CTF, Fast Bedwars, Parkour Duel, Snowball Spleef 2 étages, Block Aim, Bed Fight 1v2, RagoBot (étapes 1 et 2), outils Owner, salle des remerciements, Daily Chest animé, moins de rouge, nouveaux skins de PNJ ; 5 installations | [[Plan de sortie publique]] |
| 21/11 | Plan de sortie publique de Sofiene ; audit ; bugs critiques corrigés (reset des arènes, spectateurs, joueurs invisibles, stats, kit Bed Fight, Block In) ; PR #47 ouverte | [[Plan de sortie publique]] |
| 21/11 | PR #48 (events) ouverte, dépassée le 22/11 par #47 | [[Branches et PR]] |
| 14/11 | PR #36 à #46 fusionnées : Bed Break Simulator, Pearl et Fireball practice, KB displace dans l'axe, Clutch Scenario sur Sky Rise et Archway, panneaux publicitaires, split de la forge, Lobby Fight FFA, test des panneaux avec un vrai client 1.8.9, Invis et Bed Break en 1v1 à 1v4 | [[Pull requests]] |
| 13/11 | Site officiel (Next.js) : système de design, première version, refonte « Master your skills », police de Minecraft (PR #30, #32, #35) ; Ranked sans priorité des rangs payants | [[Site]] |
| 12/11 | PR #12 à #29 : replays, menus Settings des entraînements, 3 files à la fois, catégories Arenas, premier menu, quêtes, records, titres, prestiges, /spectate, bans classés, bridge chronométré, couleurs du serveur, KB verrouillé | [[Pull requests]] |
| 11/11 | PR #1, #4, #9, #11 fusionnées dans `main` : labo du knockback, serveur de build, lobby, practice et Bed Wars | [[Pull requests]] |
| 10/11 | Les minutes GitHub Actions du compte sont épuisées par ce dépôt (privé) ; Sofiene décide de le rendre public | [[CI GitHub Actions]] |
| 08/11 | Lobby, files, duels, practice et RagoBedwars (Ranked Bedwars 1v1 à 4v4) | [[Chronologie du projet]] |
| 07/11 | Mesure du knockback d'Hypixel (Housing et Bed Wars) ; profil `hypixel-approx-v1` ; ping simulé essayé puis abandonné | [[Mesures Hypixel]] |
| 07/11 | Premier commit du dépôt (00:38 UTC) : build Gradle, `rago-combat-model`, RagoCombatEngine, test de contrôle | [[Chronologie du projet]] |
| 06/11 | Document « Rago Practice — Architecture technique v1 » | [[Plan d'architecture v1]] |
