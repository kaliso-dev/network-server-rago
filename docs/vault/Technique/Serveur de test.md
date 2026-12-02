---
type: technique
tags: [serveur-de-test, local-server, build-tools]
maj: 2026-11-25
code: tools/local-server, tools/build-tools
---
# Serveur de test

**Le seul serveur qui existe** : il tourne sur un **PC Windows de Sofiene** (lequel exactement : question **q123**), pour Sofiene et quelques amis, **pas ouvert au public**. Mode d'emploi complet : `tools/local-server/README.md` (renommé `LISEZ-MOI.txt` dans le dossier assemblé). Retour à [[Projet]].

## Ce qui est connu (OBSERVÉ dans le suivi, 21-25/11)
- Dossier du serveur : **`rago-serveur-de-test (19)`** ; mondes dans **`C:\Users\rgabe\Rago\mondes`** (le dossier `Rago` du profil Windows `rgabe`). **Java 17** sur ce PC.
- Données à ne jamais supprimer : `plugins/RagoLobby/stats/`, `kits/`, `replays/`, `semaine.yml`, `skins.yml`, `sanctions.yml`, `panneaux/`, `mondes/lobby/points.yml`, les records de RagoPractice (`records.yml`, `reglages.yml`), les mondes du dossier `mondes`. Le monde `arenes` est refait à chaque démarrage (`rago-arenas.txt`) : rien à y garder.
- Points posés par Sofiene sur son lobby : `newshop`, `newdailychest` (sur un bloc de diamant), `newquest`, `newleaderboardselector`, `qrago`, `kalisodev`, `ragoclient`, `ragooptimizer`, `textremerciement`, `textremerciement2`, etc. (dans `points.yml`).
- Maps : celles que les modes attendent (les 20 maps RBW, SkyRise, les maps First Rush, ArchwayFFA, Bed Fight, BioHazard…, liste dans [[Maps et mondes]]) ; la liste exacte des dossiers présents sur le PC n'est pas dans le dépôt (À VÉRIFIER). CtfBridge et CtfCastle sont construites par le plugin au démarrage.
- 1/12 : arrêté à 9h54 (Abel ne voulait plus qu'il soit lancé sur son PC pour l'instant), relancé à 15h43 à sa demande (« Lance le server »), démarrage normal ; mise à jour de 16h12, puis arrêté à 16h28 à sa demande (« ferme le server une fois installé, je testerai ce soir »). Relancé à 18h16 à sa demande (« Install et lance le serveur ») : tout était déjà installé (rago-lobby 527773c, monde et points du lobby), démarrage normal (avertissements connus seulement) ; arrêté à 18h44 pour la mise à jour du lobby (bâtiment des leaderboards, Shop et Daily), relancé à 18h45, démarrage normal. Arrêté à 20h09 à la demande d'Abel (« J'ai modifié le server, enregistre, augmente la render distance et ferme le server »), personne connecté, après `save-all` : ses changements sont enregistrés. Relancé à 21h36 à sa demande (« Lance le server »), démarrage normal (avertissements connus seulement) ; le journal montre la nouvelle distance de vue (15 pour `lobby`, 10 ailleurs). Arrêté à 21h54 dès qu'Abel s'est déconnecté pour les travées du bâtiment des leaderboards, relancé à 21h54, démarrage normal. Arrêté à 22h13 (personne connecté) pour le R plus petit sur le drapeau Rago, relancé à 22h13, prêt à 22h14, démarrage normal. Arrêté à 23h36 (personne connecté) pour l'item du Top fight du Block clutch (laine rouge, PR #84, seulement `plugins/RagoLobby/config.yml`, sauvegarde `sauvegarde-avant-maj-e9aa9ec`), relancé à 23h36, démarrage normal.
- 2/12 : arrêté à 9h43 (personne connecté) pour **Swap Bed Fight** (PR #86, CI verte sur `2c6a773`) : jars rago-bedwars et rago-lobby construits depuis `a9ce673` (même code), modes ajoutés à `plugins/RagoBedwars/config.yml` et `plugins/RagoLobby/config.yml` (le reste gardé) ; sauvegarde `sauvegarde-avant-maj-a9ce673` (dossier `plugins/` entier) ; relancé à 9h43, prêt à 9h43 (« Done »), les trois modes Swap chargés, aucune erreur. Swap Bed Fight pas encore joué : **À VÉRIFIER** en jeu. Il ne démarre pas tout seul avec le PC.
- Distance de vue (view distance), augmentée le 1/12 à 20h10 à la demande d'Abel (« augmente la render distance ») : `server.properties` `view-distance` 6 → **10** ; `spigot.yml` `world-settings.default.view-distance` 6 → **10** (les mondes de jeu) et `world-settings.lobby.view-distance` 10 → **15** (le maximum de Minecraft 1.8). Copie d'avant dans `sauvegarde-lobby-abel-3-2026-12-01-2009`. Appliquée au lancement de 21h36 (journal : « View Distance: 15 » pour `lobby`, 10 pour les autres mondes). Effet sur la fluidité du PC d'Abel : **À VÉRIFIER** en jeu.
- Godemy se connectait par **Tailscale** pour les mesures du 07/11 ([[Mesures Hypixel]]).
- Dernière installation : **commit 2de1bca, le 25/11** (après « Tu peux installer oui » de 14h47) ; avant : ab689ad (24/11), dfae3b7 et 50d79b6 (23/11), plusieurs le 22/11 (aa724b7, 75050b8, e0dadff, 3ae7bb7…), build 346 le 21/11. Voir [[Installer une version sur le serveur de test]].

## Le dossier assemblé (artefact CI `rago-serveur-de-test`)
- `lancer-windows.bat` (+ `lancer.ps1`), `lancer-mac-linux.sh`, `server.properties`, `server-icon.png` (un R blanc sur un hexagone rouge), `plugins/` avec les 5 jars du dépôt.
- Au premier lancement, les scripts téléchargent **PandaSpigot 226, WorldEdit 6.1, PacketEvents 2.14.0** et vérifient leur SHA-256, puis le serveur 1.8.8 de Mojang. Demande d'accepter le CLUF.
- Mondes dans `RAGO_DONNEES/mondes` (`--world-container`), schematics, et **sauvegardes** (une copie zip des mondes à chaque lancement, 10 gardées). Mondes écrits toutes les 2 minutes, `/monde save` tout de suite.
- Réglages : `RAGO_JAVA`, `RAGO_ACCEPTE_CLUF=oui`, `RAGO_MEMOIRE` (2G), `RAGO_DONNEES` (`%USERPROFILE%\Rago`), `RAGO_SAUVEGARDES` (10).
- Mode en ligne (comptes vérifiés). Mettre à jour = décompresser la nouvelle version, elle retrouve les mondes ; redevenir op.

## RagoBuildTools (`tools/build-tools`, serveur de test seulement)
`/monde create|tp|import|spawn|save` (`rago.build.admin`), `/vitesse` (`/speed`, 1 à 10), `/nv` ; mondes de build : pas de pluie, toujours jour, pas de feu ni de monstres, seuls les opérateurs construisent (`rago.build.construire`). Une map doit venir de Minecraft 1.8 à 1.12 (1.13+ refusée). Bug corrigé : RagoBuildTools remettait en Survival ([[Bugs et problèmes connus]]). Code : [[Code de rago-build-tools]].

## Limites
Sur son propre PC le ping est nul : la sensation des combats n'est pas celle d'un vrai serveur. 2 Go de mémoire.
