---
type: technique
tags: [installation, serveur-de-test, procédure]
maj: 2026-12-05
---
# Installer une version sur le serveur de test

La procédure suivie par les Claude du projet pour mettre une nouvelle version sur le serveur de test, qui tourne sur le **PC d'Abel « FULL PC GAMER »** (reconstituée depuis le journal de `docs/suivi-sortie-publique.md`). Retour à [[Serveur de test]].

## Règle
**Jamais sans l'accord explicite de Sofiene ou d'Abel** pour cette installation (l'accord d'Abel suffit depuis le 26/11 ; ex. « Tu peux installer oui », 25/11 14h47 ; « Install tout sur mon [serveur] », 22/11 9h49). Un accord vaut pour l'installation demandée, pas pour les suivantes. Le serveur de test n'est pas la production, mais ses données (stats, mondes, points) sont à garder ([[Règles de travail]]).

## Où
La dernière version en service est dans **`C:\Users\rgabe\Downloads\rago-serveur-de-test (19)`** (Abel, 26/11) ; les mondes sont à part, dans `C:\Users\rgabe\Rago\mondes`.

## Étapes
1. La version est **un commit poussé et vert en CI** ; récupérer l'artefact **`rago-serveur-de-test`** de ce commit (ou les jars construits), vérifier l'empreinte du zip.
2. **Arrêter le serveur** proprement (`stop` dans sa console ; jamais en tuant java), de préférence quand personne n'est connecté.
3. **Sauvegarde** dans le dossier du serveur : `sauvegarde-avant-maj-<sha>` (au moins `plugins\` : les jars et les `config.yml` ; `points.yml` du lobby si on le touche ; le 28/11 aussi `mondes-arenes\`). Jamais de suppression des données listées dans [[Serveur de test]].
4. Remplacer les jars qui changent (RagoCombatEngine, RagoBuildTools, RagoLobby, RagoPractice, RagoBedwars) ; noter lesquels sont identiques.
5. **Fusionner les `config.yml`** (lobby, practice, bedwars) : un nouveau jar ne réécrit pas le `config.yml` en place ; garder chaque réglage déjà fait sur le serveur, **ajouter à la main** les nouvelles sections ou clés du jar ; noter les lignes ajoutées et retirées et tout conflit (ex. 22/11 : conflit dans `classements:`, murs déjà posés gardés ; 28/11 : `bow-practice:` et `block-in.rbw:` dans RagoPractice, le mode `bow-practice` dans RagoLobby). Des scripts de fusion ponctuels ont servi (`serveur-de-test/install-*/appliquer-config.py`, hors dépôt).
6. Ne toucher **ni** à `server.properties`, **ni** à l'icône, **ni** aux mondes déjà en place (on peut lire `online-mode` et `bungeecord` sans rien changer) ; seulement **ajouter** dans `C:\Users\rgabe\Rago\mondes` la map d'un nouveau mode (28/11 : BowPractice et « Block In Practice RBW »).
7. **Vérifier le démarrage** si on le lance : lire le log (pas d'erreur nouvelle, les lignes « Copied for … » des nouvelles maps, le nombre de modes du lobby), puis l'arrêter proprement s'il n'était pas en marche avant.
8. Écrire dans le journal du suivi : date et heure (de Paris), commit, ce qui change, la sauvegarde, et **« rien n'est encore joué en jeu »** quand c'est le cas.
9. Mettre à jour [[État actuel]] et [[Journal]] de ce vault.

## Dernière installation (5/12, 12h41, serveur éteint)
Commit `01f9883` (PR #101) : serveur éteint depuis le 4/12 à 19h54 (demande d'Abel), personne connecté ; sauvegarde `sauvegarde-avant-ux-2026-12-05\plugins\` ; jars rago-lobby et rago-bedwars (les deux seuls modules changés par la PR) ; `config.yml` de RagoLobby : `annonces:` remplacées par les 15 lignes de la PR (script) ; `config.yml` de RagoBedwars : `retour-secondes: 180` et son commentaire ajoutés après `reapparition-secondes` (script `bw_retour.py`). Serveur **laissé éteint**. Les installations du 29/11 au soir au 4/12 sont dans le [[Journal]] et le [[Serveur de test]].

Commit `d0665fc` (PR #102), le 5/12 à 16h59 : serveur éteint depuis le 4/12 à 19h54 (demande d'Abel), personne connecté ; sauvegarde `sauvegarde-avant-retention-2026-12-05\plugins\` ; jar rago-lobby seul (le seul module changé par la PR) ; aucune config touchée (`series:` absente = les valeurs du fichier fourni) ; classes nouvelles (`Clans`, `HallOfFame`) vérifiées dans le jar en place.

Commit `692ca83` (PR #103), le 5/12 à 17h45 : serveur éteint depuis le 4/12 à 19h54 (demande d'Abel), personne connecté ; sauvegarde `sauvegarde-avant-rbw-ranked-2026-12-05\plugins\` ; jars rago-lobby et rago-bedwars ensemble (rago-bedwars demande `LobbyService.season()` du nouveau rago-lobby) ; aucune config touchée (`classe:` et `objets-interdits-classe:` absentes = les valeurs du fichier fourni) ; classes nouvelles (`PreGame`, `SeasonBans`) vérifiées dans les jars en place.

Commit `fd9e81a` (PR #104), le 5/12 à 18h34 : serveur éteint depuis le 4/12 à 19h54 (demande d'Abel), personne connecté ; sauvegarde `sauvegarde-avant-battle-rush-2026-12-05\plugins\` ; jars rago-practice et rago-lobby ; **configs en place modifiées**, car un nouveau jar ne remplace pas un `config.yml` déjà créé : `install_battle_rush.py` (outil de Claude, essayé d'abord sur une copie, garde les fins de ligne du fichier) ajoute à celle de RagoLobby le groupe `battle-rush`, les modes `battle-rush-1v1` et `battle-rush-2v2`, `battle-rush` à la fin de l'`ordre:` des Duels et `battle-rush-2v2` à la fin de l'`aussi:` du Double, et à celle de RagoPractice la section `battle-rush:` ; classes nouvelles (`BattleRush`, `BattleRushCourse`) vérifiées dans le jar en place.

Commit `b35ae2c` (PR #105), le 5/12 à 18h54 : serveur toujours éteint, personne connecté ; sauvegarde `sauvegarde-avant-mlg-rush-2026-12-05\plugins\` ; jars rago-practice et rago-lobby ; **configs en place modifiées** par `install_mlg_rush.py` (outil de Claude, après `install_battle_rush.py` ; essayé d'abord sur une copie, les deux configs relues avec SnakeYAML ; garde les fins de ligne du fichier ; s'arrête si `mlg-rush` y est déjà) : à celle de RagoLobby le groupe `mlg-rush`, les modes `mlg-rush-1v1` et `mlg-rush-2v2`, `mlg-rush` à la fin de l'`ordre:` des Duels et `mlg-rush-2v2` à la fin de l'`aussi:` du Double, et à celle de RagoPractice la section `mlg-rush:` ; classes nouvelles (`MlgRush`, `MlgRushCourse`) vérifiées dans le jar en place.

Commit `8ee3dd6` (PR #106), le 5/12 à 19h42 : serveur toujours éteint, personne connecté ; sauvegarde `sauvegarde-avant-fireball-lab-2026-12-05\plugins\` ; jars rago-practice et rago-lobby ; **configs en place modifiées** par `install_fireball_lab.py` (outil de Claude, après `install_mlg_rush.py` ; essayé d'abord sur une copie, les deux configs relues avec SnakeYAML ; garde les fins de ligne du fichier ; s'arrête si `fireball-lab` y est déjà) : à celle de RagoLobby le mode `fireball-lab` et sa place à la fin de l'`ordre:` de la Practice, et à celle de RagoPractice la section `fireball-lab:` ; classe nouvelle (`FireballLab`) vérifiée dans le jar en place.

## Installation de 16h24 (29/11, serveur arrêté proprement puis redémarré)
Commit `37913e4` (PR #79, My profile) : personne en ligne (ping : 0 joueur ; personne depuis 15h52), arrêt propre à 16h24 (`stop` dans `commandes.txt`). Sauvegarde `sauvegarde-avant-maj-37913e4\plugins\`, identique à l'original. Aucune map ne change. Seul le jar rago-lobby change (le `config.yml` du lobby ne change pas). **Redémarré à 16h24** : démarrage sans erreur.

## Installation de 16h07 (29/11, serveur arrêté proprement puis redémarré)
Commit `e6d3d2d` (PR #78, PNJ Shop) : personne en ligne (ping : 0 joueur ; le dernier, qAbel, parti à 15h52), arrêt propre à 16h07 (`stop` dans `commandes.txt`). Sauvegarde `sauvegarde-avant-maj-e6d3d2d\plugins\`, identique à l'original. Aucune map ne change. Seul le jar rago-lobby change ; le `config.yml` du lobby reçoit le diff `dde8a64..e6d3d2d` (`patch`, des commentaires seulement), vérifié sur une copie avant : il garde exactement ses différences propres. **Redémarré à 16h07** : démarrage sans erreur.

## Installation de 15h45 (29/11, serveur arrêté proprement puis redémarré)
Commit `dde8a64` (PR #77, menus, 2e tour) : personne en ligne (ping : 0 joueur ; le dernier, qAbel, parti à 15h30), arrêt propre à 15h45 (`stop` dans `commandes.txt`). Sauvegarde `sauvegarde-avant-maj-dde8a64\plugins\`, identique à l'original. Aucune map ne change. Seul le jar rago-lobby change ; le `config.yml` du lobby reçoit le diff `4f93352..dde8a64` (`patch`), vérifié sur une copie avant : il garde exactement ses différences propres. **Redémarré à 15h47** : démarrage sans erreur.

## Installation de 15h19 (29/11, serveur arrêté proprement puis redémarré)
Commit `4f93352` (PR #76, menus d'Abel) : personne en ligne (ping : 0 joueur ; le dernier, qAbel, venu 5 s à 15h14), arrêt propre à 15h19 (`stop` dans `commandes.txt`). Sauvegarde `sauvegarde-avant-maj-4f93352\plugins\`, identique à l'original. Aucune map ne change. Seul le jar rago-lobby change (construit depuis `d86b7de`, dont `bukkit/` est identique à `4f93352` : la PR n'a ensuite changé que les robots de la CI) ; le `config.yml` du lobby reçoit le diff `c89a450..4f93352` (`patch`), vérifié sur une copie avant : il garde exactement ses différences propres. **Redémarré à 15h20** (Abel veut le serveur allumé) : démarrage sans erreur.

## Installation de 13h00 (29/11, serveur arrêté)
Commit `c89a450` (PR #75, Juggernaut) : le serveur est toujours arrêté (demande d'Abel, 10h26), le ping est refusé et aucun java du serveur ne tourne. Sauvegarde `sauvegarde-avant-maj-c89a450\plugins\`, identique à l'original. Aucune map ne change (Juggernaut joue sur les maps du Block placement). Les jars rago-lobby et rago-practice sont construits depuis `c89a450` ; celui de rago-bedwars ne change pas depuis `de429d0`. Les `config.yml` du lobby et de RagoPractice reçoivent le diff `de429d0..c89a450` (`patch`) ; celui de RagoBedwars ne change pas. Vérifié sur une copie avant de toucher au serveur : il garde exactement ses différences propres. **Démarré le 29/11 à 13h01** à la demande d'Abel (« Lance le server une fois que tu as installé ») : prêt en 5 s, aucune erreur ; le lobby a 103 modes, `juggernaut` est servi par RagoPractice et `chase-1v2` par RagoBedwars.

## Installation de 12h34 (29/11, serveur arrêté)
Commit `de429d0` (PR #74, Chase) : le serveur est toujours arrêté (demande d'Abel, 10h26), le ping est refusé et aucun java du serveur ne tourne. Sauvegarde `sauvegarde-avant-maj-de429d0\plugins\`, identique à l'original. Aucune map ne change (Chase joue sur les maps de First Rush). Les jars rago-bedwars et rago-lobby sont construits depuis `de429d0` ; rago-practice n'a pas changé depuis `01225a5` (le même jar est remis). Les `config.yml` du lobby et de RagoBedwars reçoivent le diff `01225a5..de429d0` (`patch`) ; celui de RagoPractice ne change pas. Vérifié sur une copie avant de toucher au serveur : il garde exactement ses différences propres. **Pas démarré** : à démarrer quand Abel le demande, puis vérifier le démarrage.

## Installation de 11h50 (29/11, serveur arrêté)
Commit `01225a5` (PR #72 et #73, modes à 3 joueurs) : le serveur était arrêté depuis 10h26 (demande d'Abel), le ping est refusé et aucun java du serveur ne tourne. Sauvegarde `sauvegarde-avant-maj-01225a5\plugins\`, identique à l'original. Aucune map ne change. Les jars rago-bedwars, rago-lobby et rago-practice sont construits depuis `01225a5`. Le `config.yml` de RagoPractice était identique à celui de `f79dbc1` : il est remplacé par celui de `01225a5`. Ceux du lobby et de RagoBedwars sont mis à jour en appliquant le diff `f79dbc1..01225a5` (`patch`). Un bloc a été placé à la main dans chacun : le mode `top-bed-fight-1v2` (lobby) et un commentaire (RagoBedwars). Vérifié sur une copie avant de toucher au serveur : il garde exactement ses différences propres. **Pas démarré** : à démarrer quand Abel le demande, puis vérifier le démarrage.

## Installation de 9h54 (29/11, personne connecté)
Commit `f79dbc1` (PR #71) : 0 joueur au ping ; arrêt propre ; sauvegarde `sauvegarde-avant-maj-f79dbc1\plugins\` et des deux `bedwars.yml` ; jars rago-bedwars et rago-lobby (arbre identique à celui de la tête `40be116`) ; `ffa_maps_patch.py` sur `C:\Users\rgabe\Rago\mondes` (spawns, plus d'`iles:`) et `ffa_lobby_texts.py` sur le `config.yml` du lobby, tous deux à relancer sans risque. Démarrage vérifié, aucune erreur. Laissé allumé.

## Installation de 2h19 (29/11, personne connecté)
Commit `339416a` (PR #69) : 0 joueur au ping ; arrêt propre ; sauvegarde `sauvegarde-avant-maj-339416a\plugins\` ; jar rago-lobby (arbre identique à celui de la tête `0500b89`) ; `config.yml` du lobby par script (`icons_patch.py`, à relancer sans risque) : les 8 icônes, `icone-brillante: true` à Block in, « Fight now » en épée en diamant. Démarrage vérifié, aucune erreur. Laissé allumé.

## Installation de 1h41 (29/11, personne connecté)
Commit `f2f8fd4` (PR #68, pas encore fusionnée) : 0 joueur ; arrêt propre ; sauvegarde `sauvegarde-avant-maj-f2f8fd4\plugins\` ; jar rago-bedwars seul ; aucun `config.yml` changé. Démarrage vérifié : 92 modes, aucune erreur. Laissé allumé. Son jar rago-bedwars a été remplacé à 9h54 par celui de `f79dbc1` (PR #71), sans `PracticeModsChannel` : depuis, l'alerte de la PR #68 n'est plus sur le serveur.

**Deux sessions en même temps (29/11)** : la PR #68 avait d'abord été installée à 1h32 (`274dfed`, sur `61d1f99`) ; à 1h37, une autre session a installé la PR #67 (`a9d9816`) et son jar rago-bedwars a remplacé celui de la #68 sans le savoir. Avant d'installer : regarder les `sauvegarde-avant-maj-*` et `C:\Users\rgabe\Rago\sauvegardes` des dernières minutes, et l'heure du dernier démarrage dans `logs/` ; après : vérifier que les jars en place sont bien les siens (par exemple une classe nouvelle dans le jar).

## Installation de 1h37 (29/11, personne connecté)
Commit `a9d9816` (PR #67) : 0 joueur au ping ; arrêt propre ; sauvegarde `sauvegarde-avant-maj-a9d9816\plugins\` ; jars rago-lobby et rago-bedwars (arbre identique à celui de la tête `e835e4f`) ; configs par script (`install_configs_29c.py`, à relancer sans risque) : mode `ffa-low-mid-artemis` dans le lobby (Arenas) et dans RagoBedwars (map `LowMidArtemisFFA`, sorte `ffa`), texte des Arenas ; nouveau monde `Rago\mondes\LowMidArtemisFFA` (level.dat, region, `bedwars.yml` vérifié par `BedwarsMap.fromYaml`). Démarrage vérifié, aucune erreur. Laissé allumé.

## Installation de 0h56 (29/11, personne connecté)
Commit `61d1f99` (PR #66) : 0 joueur au ping ; arrêt propre ; sauvegarde `sauvegarde-avant-maj-61d1f99\plugins\` ; jars rago-lobby et rago-practice (arbre identique à celui de la tête `7490b07`) ; `config.yml` du lobby par script (`ranked_bf_patch.py`, à relancer sans risque) : `ranked-bridge-fight-1v1` enlevé, description et commentaires de Ranked. Démarrage vérifié, aucune erreur. Laissé allumé.

## Installation de 0h29 (29/11, personne connecté)
Commit `e67d1e0` (PR #65) : qAbel déconnecté à 0h17, 0 joueur au ping ; arrêt propre à 0h28 ; sauvegarde `sauvegarde-avant-maj-e67d1e0\plugins\` ; jar rago-lobby (arbre identique à celui de la tête `1d1e2ea`, jar reconstruit et comparé) ; `config.yml` du lobby par script (`install_configs_29a.py`, à relancer sans risque) : `cache: true` à `bridge-fight-1v1` et `bridge-fight-2v2`, texte des Duels. Démarrage vérifié : 96 modes, aucune erreur. Laissé allumé.

## Installation de 0h03 (29/11, personne connecté)
Commit `98f8f6f` (PR #64) : qAbel déconnecté à 23h48, 0 joueur au ping ; arrêt propre (`stop` dans `scripts\commandes.txt`) à 0h02 ; sauvegarde `sauvegarde-avant-maj-98f8f6f\plugins\` ; jars rago-lobby et rago-practice (arbre identique à celui de la tête `d2287f2`) ; `config.yml` par script (`install_configs_28e.py`, à relancer sans risque, essai à blanc sur une copie avant) : RagoLobby (texte de Block extend, commentaire du Fireball Fight), RagoPractice remplacé par celui du jar. Démarrage vérifié : 96 modes, Double Block Ladder copiée (773 blocs), aucune erreur. Laissé allumé.

## Installation de 23h00 (28/11, personne connecté)
Commit `98bb341` (PR #63) : serveur arrêté par Abel et qRago à 22h36 ; sauvegarde `sauvegarde-avant-maj-98bb341\plugins\` ; jars rago-lobby et rago-practice ; `config.yml` par script (`install_configs_28d.py` : modes Fireball Fight et texte de Block extend dans celui du lobby, celui de RagoPractice remplacé par le nouveau) ; démarrage vérifié (96 modes) ; relancé à 23h06 à la demande d'Abel.

## Installation de 21h26 (28/11, personne connecté)
Commit `7fb3fbe` (PR #62) : serveur arrêté depuis 17h42 (`/stop` de qRago), personne connecté ; sauvegarde `sauvegarde-avant-maj-7fb3fbe\plugins\` ; jars rago-lobby, rago-practice et rago-bedwars de `7fb3fbe` ; `config.yml` changés par script (`install_configs_28c.py`, à relancer sans risque) : RagoLobby (Block aim et Bow training enlevés, Block Method 1v1 dans Practice, 2012 Bedwars 1v1 et 2v2, textes), RagoBedwars (jeux 2012 1v1 et 2v2), et celui de RagoPractice remplacé par le fichier fourni (il était identique à celui de `3316b1f`) ; monde **Double Block Ladder** copié dans `C:\Users\rgabe\Rago\mondes` (sans `uid.dat` ni `session.lock`). Démarrage vérifié : 92 modes, « Mode block-extend hosted by RagoPractice », aucune erreur nouvelle. Rien n'est encore joué en jeu.

## Installation de 16h30 (28/11, personne connecté)
Commit `3316b1f` (PR #61) : serveur arrêté par Abel à 15h46 ; sauvegarde `sauvegarde-avant-maj-3316b1f\plugins\` ; jars rago-lobby et rago-bedwars de `3316b1f` ; ajoutés par script (`install_configs_28b.py`, à relancer sans risque) : le mode `block-method-1v1` (avant `block-fight-1v1`) et la section `ragobot.seul` au `config.yml` de RagoLobby, `block-method-1v1:` (maps et sorte) au `config.yml` de RagoBedwars ; mondes GodMethod1, GodMethod2, MapV2 et MinemenBedFight copiés dans `C:\Users\rgabe\Rago\mondes`. Démarrage vérifié : 92 modes, « Mode block-method-1v1 hosted by RagoBedwars », les 4 maps prêtes, aucune erreur (seulement les avertissements déjà connus). Abel y a joué Block Method 1v1 de 16h54 à 16h58 (aucune erreur dans le log), puis a arrêté le serveur (`/stop`, 16h59).

## Installation de 11h29 (28/11, personne connecté)
Commit `d050af8` (PR #58) : sauvegarde `sauvegarde-avant-maj-d050af8\plugins\` ; jars rago-practice et rago-lobby de `d050af8` ; mode `block-pattern-practice` ajouté par script au `config.yml` de RagoLobby du serveur. Démarrage vérifié : 91 modes dans le lobby, « Mode block-pattern-practice hosted by RagoPractice », zones d'arène de nouveau dans l'ordre d'avant la #56 (`bow-practice` puis `block-pattern-practice` à la fin) ; puis arrêt propre. Pas encore joué en jeu.

## Installation de 10h33 (28/11, personne connecté)
Commit `03beb92` (PR #55 à #57, fusionnées le matin) : sauvegarde `sauvegarde-avant-maj-03beb92\` (`plugins\` et `mondes-arenes\`) ; jars rago-practice et rago-lobby de `03beb92` copiés (les trois autres inchangés) ; sections ajoutées à la main (RagoPractice : `bow-practice:`, `block-in.rbw:` ; RagoLobby : mode `bow-practice`) ; mondes BowPractice et « Block In Practice RBW » copiés dans `C:\Users\rgabe\Rago\mondes`. Démarrage vérifié : pas d'erreur nouvelle, « Copied for Hypixel Bow Practice … 5923 blocks », « Copied for the RBW level … 1374 blocks », « Game world bw_Bedwars2012_1 ready (map Bedwars2012) », lobby à 90 modes ; puis arrêt propre. Avertissements déjà connus : `titres.familles.clutch-scenario` sans modes 2v2, 3v3, 4v4 ; mode `bridge-fight` fermé (voulu) ([[Bugs et problèmes connus]]). Pas encore joué en jeu.

## Accès au PC
Le PC est celui d'**Abel**, « FULL PC GAMER », profil Windows `rgabe` (réponse du 26/11 à q123). Depuis le 27/11 (OBSERVÉ), les installations sont faites par une **session Claude Code qui tourne sur ce PC** : clone de travail `C:\Users\rgabe\rago-serveur-code`, `git push` par Git Credential Manager. Les installations d'avant le 27/11 ont été faites depuis d'autres sessions (accès au dossier ou Remote Control ; moyen exact non noté). Sans accès, préparer le zip et le mode d'emploi pour qu'Abel l'installe sur son PC.

## Revenir en arrière
Arrêter le serveur, remettre les jars et configs de `sauvegarde-avant-maj-<sha>`. Les mondes : sauvegardes automatiques zip du lanceur dans `C:\Users\rgabe\Rago\sauvegardes`.
