---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v9)

Neuvième version du décor du monde `lobby` (thème ange et vide). Abel l'a demandée le 30/11 au soir après avoir vu la v8, avec 4 images. Elle reprend la v8 (voir [[Décor du lobby (v8)]]) et la remplace. Seuls les blocs du monde changent : aucun plugin, aucun jar, `points.yml` inchangé. Retour à [[Lobby]].

## Ce qu'Abel a demandé après la v8 (30/11)
1. Le shop et la récompense du jour (image 2) : moins gros, moins imposant, mais toujours impressionnant et dans la DA.
2. Il a arrangé lui-même le sol vers le spawn et cassé un coffre inutile sur le serveur : ne pas y toucher.
3. Enlever les contours en quartz avec les piliers autour du centre (image 1).
4. Le parkour : ne pas passer devant le drapeau ; il était buggé ; pas de piliers mais des petites îles de 3 sur 3 ; il doit passer derrière les drapeaux et faire le tour du monde : départ à droite du spawn, grand tour derrière le drapeau, retour par la droite.
5. Plus de rouge : le toit des châteaux, un habit ou une écharpe rouge sur l'ange.
6. Enlever tous les nuages (certains étaient coupés en deux, image 3).
7. Le centre n'était pas centré (image 4) : le recentrer.
8. Moins d'or, plus de rouge.
9. Enlever les mini anges et les mini nuages.

## Ce qui change
- **Shop et récompense du jour** : plus de colonnes, de toit, de dômes ni de braseros. Derrière les deux PNJ, un fond bas en quartz (x 16, jusqu'à y 72) :
  - 3 pilastres ;
  - un panneau avec un losange d'émeraude sur argile verte derrière le shop ;
  - un panneau avec un cadeau rouge noué de quartz derrière la récompense du jour ;
  - un petit fronton au-dessus de chaque panneau (clé émeraude ou rouge), des lampes dans le cadre.
  - Le sol de la v8 reste : quartz, émeraude sous le shop, rouge (avant : or) sous la récompense.
- **Cour** : plus de bordure en quartz, plus de poteaux à lanterne, plus d'anneau de dalles. Le dessin du sol (rose octogonale) reste.
- **Sol du spawn** (image 4) : la rose est maintenant centrée sur la lanterne du spawn (x 0, z -13) ; avant, elle était 2 blocs plus au nord.
- **Parkour** (remplace celui de la v8) :
  - départ et arrivée : une terrasse de quartz avec une ligne de laine rouge, à droite du spawn (ouest, x -31 à -26, z -15 à -9, au niveau du spawn) ;
  - 161 petites îles de 3 sur 3 (pas de colonne dessous : 2 ou 3 blocs taillés), en 5 styles (briques de pierre, quartz, herbe, rouge, mousse), une île « palier » (centre rouge) toutes les 16 ;
  - le tour : ouest, puis un grand tour derrière le drapeau Rago (autour du château du sud, jusqu'à z 212), côté est, derrière le drapeau français (nord), retour à la terrasse par la droite. Jamais entre les deux arches ;
  - hauteur y 69 à 91 ; chaque saut vérifié sur le monde construit : 1 à 3 blocs à plat, 2 en montant d'un bloc, 3,2 en descendant d'un bloc, de l'air au-dessus de chaque île et sur le chemin de chaque saut (`pk_verify.py` : 0 erreur) ;
  - toujours des blocs seulement : pas de chrono, pas de retour au dernier palier ; une chute renvoie au spawn (sous y 40).
- **Rouge** :
  - toits des châteaux en argile rouge avec des bandes de laine rouge ;
  - une écharpe rouge en diagonale sur chaque ange géant (épaule vers la hanche), laine rouge, argile rouge dans la demi-ombre, brique du Nether dans les plis ; plus d'or sur leurs ailes ;
  - tout l'or posé par le décor devient de la laine rouge (le rouge du drapeau), sauf les auréoles (anges géants et tours) ; le minerai d'or dans la roche devient du minerai de redstone. Or : environ 5 750 blocs en v8, environ 420 en v9.
- **Enlevé** : tous les nuages, les morceaux de verre flottants au-dessus de la mer de brume, les petits anges (sur les îles, dans les airs, sur l'arche nord).
- **Gardé** : la mer de brume, les ailes de l'arche du drapeau Rago, les anges géants et les tours, les piliers de pierre et les lianes géantes de la v8.

## Ce qui n'est pas touché
- Les modifications d'Abel faites à la main sur le serveur après la v8 restent exactement comme il les a laissées (434 blocs) :
  - le sol en y 68 de la salle des remerciements et juste devant, côté spawn (x -25 à 25, z -49 à -24) ;
  - le coffre cassé en (0, 65, 18) et (1, 65, 18).
- Elles sont relevées par `abel_diff.py` (le monde du serveur comparé aux fichiers posés par l'installation de la v8, sans ce que le jeu change tout seul : eau, herbe devenue terre).
- Comme en v8 : les PNJ et leur bloc, le spawn et ses tremplins, le podium, les deux panneaux d'images, la salle des remerciements.
- Vérification bloc par bloc contre le lobby d'origine et les modifications d'Abel (`v9_check.py`, `prot6.py`) : **0 erreur**.

## Installation sur le serveur de test
- 30/11 vers 19h13, personne connecté : le serveur de test a été arrêté proprement (`stop`).
- La v9 a été installée (`install_v9.sh`) :
  - modifications d'Abel relevées juste avant (434 blocs, les mêmes que vus à 18h38) ;
  - construite et vérifiée sur une copie : `v9_check.py` 0 erreur, `pk_verify.py` 0 erreur ;
  - panneaux de crédit posés, puis copie remise en place (« INSTALL OK »).
- Le serveur a redémarré à 19h15 : « Done » en 5,4 s, seulement les avertissements connus.
- Sauvegarde dans le dossier du serveur de test : `sauvegarde-avant-lobby-v9-2026-11-30`. Elle contient :
  - le monde `lobby` avec la v8 et les modifications d'Abel ;
  - `plugins/` ;
  - les scripts dans `outils/`.
- **Revenir en arrière** : arrêter le serveur, puis remettre `lobby/region/*.mca` d'une sauvegarde dans `Rago/mondes/lobby/`.
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde :
  - `lobby_v9.py` (construit par `splice_v9.py` à partir de `lobby_v8.py` et de `v9parts/`) ;
  - `world9.py`, `prot6.py`, `abel_diff.py`, `v9_check.py`, `credit_sign.py`, `install_v9.sh` ;
  - `abel.txt` : la liste des blocs modifiés par Abel ;
  - les anges en blocs (`angels/angel_*.bin`) et les scripts des versions d'avant qu'ils utilisent.
- `pk_verify.py` (vérification du parkour) et les autres scripts de travail ont été perdus : le dossier temporaire a été vidé au redémarrage du PC le 30/11 à 22h43. Les scripts du décor restent dans `sauvegarde-avant-lobby-v9-2026-11-30/outils`. Le serveur de test a été relancé à 22h46 (démarrage normal).

## Après l'installation : Abel a nettoyé le lobby (30/11, soir)
- Abel a retouché le lobby à la main sur le serveur de test après la v9, puis a demandé de l'enregistrer.
- 30/11 à 20h03, personne connecté : le monde a été enregistré par le serveur (`save-off`, `save-all`), copié, puis l'enregistrement automatique a été remis (`save-on`). Pas d'arrêt du serveur.
- Copie : `sauvegarde-lobby-nettoye-par-abel-2026-11-30` dans le dossier du serveur de test (le monde `lobby` tel qu'Abel l'a laissé).
- Ses changements par rapport à la v9 installée : 1 291 blocs (sans l'eau et l'herbe que le jeu change tout seul) :
  - environ 1 000 dans la cour ;
  - 82 sur la plateforme du spawn ;
  - 11 sur la terrasse de départ du parkour ;
  - 6 dans la salle des remerciements ;
  - 189 ailleurs (x -53 à 69, y 63 à 79, z -11 à 89).
- La liste est dans la copie (`modifs-abel-apres-v9.txt`, une ligne par bloc : x y z, nouveau bloc, ancien bloc). Une prochaine version du décor doit la reprendre (comme `abel.txt` en v9) pour ne rien défaire.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, parkour faisable de bout en bout. **À VÉRIFIER**.
- Les feux (braseros) ont maintenant de la laine rouge à côté. Le lobby a `doFireTick` à false (relevé en v4) : le feu ne doit pas se propager. **À VÉRIFIER** en jeu.

## Deuxième retouche d'Abel, puis sol du Shop et du Daily Reward (30/11, nuit)
- Abel a de nouveau construit à la main, puis enregistré, vers 22h50. Copie du monde : `sauvegarde-lobby-abel-2-2026-11-30-2300` (dossier du serveur de test). Changements par rapport à 20h03 : 268 blocs (surtout des blocs retirés en hauteur, y 116 à 135, et quelques blocs du sol).
- Sa demande suivante :
  - « Améliorer le sol de Daily Reward et Shop, il faut que ce soit plus beau et que ça respecte les patterns du sol » ;
  - déplacer le PNJ des quêtes (point `newquest`) et le texte RagoBot (point `ragobot`) aux endroits montrés sur deux images (reçues le 1/12 au matin, avec les coordonnées F3 d'Abel).
- Le sol (installé le 30/11 à 23h06, personne connecté, serveur arrêté puis relancé, démarrage normal à 23h06) :
  - avant : un rectangle de quartz blanc (x 10 à 16, z 16 à 26, y 64) qui coupait le motif du sol ;
  - le motif du sol autour : des dalles de pierre taillée séparées par des lignes d'andésite polie, et des lignes de diorite polie qui relient les grandes parties de la cour ;
  - après : un cadre de diorite polie (x 10 et 16, z 16 et 26 ; déplacé le 1/12, voir plus bas) relié aux lignes de diorite qui arrivaient déjà sur le Shop, une ligne de diorite entre le Shop et le Daily Reward (z 21), du quartz ciselé aux 4 coins du cadre et aux 2 bouts de la ligne du milieu, de la pierre taillée entre le cadre et les deux dalles ;
  - les deux dalles sous les PNJ ne changent pas : quartz ciselé autour de l'émeraude sous le Shop, socle du coffre du Daily Reward. Rien ne change au-dessus de y 64 ;
  - autour du cadre (x 9 et 17, z 15 et 27) : la pierre taillée et les lignes d'andésite continuent celles de la cour ; les blocs de diorite qu'Abel avait posés restent ;
  - 70 blocs changés, tous à y 64, entre x 9 et 17 et z 16 et 27.
- Sauvegarde avant : `sauvegarde-avant-lobby-v10-sol-2026-11-30` (le monde `lobby` et `plugins/`).
- Les outils sont désormais dans `C:\Users\rgabe\rago-outils` (dossier durable, hors du dossier temporaire) :
  - `serveur.ps1` pour lancer le serveur sans fenêtre, `commandes.txt` pour lui envoyer des commandes ;
  - dans `lobby/` : les scripts du décor, plus `shop_floor_v10.py` (le sol), `apply_cells.py` (écrit une liste de blocs dans les fichiers du monde), `topview.py` (vue de dessus en image) et `install_v10_sol.sh`.
- **À VÉRIFIER** : l'avis d'Abel sur le nouveau sol en jeu.

## PNJ des quêtes et texte RagoBot déplacés (1/12)
- Image 2 d'Abel : il se tient en 5,0 65 20,6 (face au sud, vers la rangée des PNJ) : le PNJ des quêtes va là.
- Image 3 : il se tient en -3,6 65 20,7 : le texte RagoBot va là.
- Les deux points sont mis de part et d'autre de la ligne du milieu de la cour (x 0,5, la ligne de symétrie de la rangée des PNJ), à 4,5 blocs chacun :
  - `newquest` : de 7,54 65 10,64 à **5,0 65 20,6** ;
  - `ragobot` : de -2,5 65 10,5 à **-4,0 65 20,6** (0,4 bloc à côté de l'endroit d'Abel, pour la symétrie).
- Seul `points.yml` du monde `lobby` change (`move_points.py` dans `rago-outils/lobby`, les autres points restent à l'identique). Le PNJ des quêtes regardait encore le spawn (corrigé le 1/12, voir plus bas).
- Installé le 1/12 à 9h36 : personne connecté ; sauvegarde `sauvegarde-avant-lobby-v10-pnj-2026-12-01` (le monde `lobby` et `plugins/`) ; serveur relancé, démarrage normal à 9h36 (seulement les avertissements connus).
- Le PC a été éteint le 1/12 à 0h33 et rallumé à 9h15 : le serveur de test s'est arrêté avec lui. Il ne redémarre pas tout seul quand le PC s'allume.
- Pour déplacer à nouveau un des deux en jeu, sans redémarrer : se placer à l'endroit voulu puis `/lobby point newquest` ou `/lobby point ragobot`.
- **À VÉRIFIER** : l'avis d'Abel sur les nouveaux emplacements en jeu.

## Shop et Daily Reward déplacés, PNJ des quêtes tourné (1/12)
- Demande d'Abel (1/12) :
  - « PNJ QUEST n'a pas le bon facing » : sur son image, F3 « South 28,6 1,0 » ;
  - « déplace Daily Reward et le SHOP de 3 blocks vers la droite sur mon image pour qu'il soit plus centré, et éloigne-les légèrement du spawn central » ;
  - puis fermer le serveur : il ne veut plus qu'il soit lancé sur son PC pour l'instant.
- PNJ des quêtes : le plugin le tournait toujours vers le spawn. Désormais, sur son point, il regarde dans la direction de ce point (PR #82, `QuestsNpc`) ; sans son point (à côté du coffre), il regarde toujours le spawn. Le point `newquest` a la direction d'Abel : yaw 28,6, pitch 1,0.
- Shop et Daily Reward : 3 blocs vers la droite de l'image d'Abel (+3 en z, l'image regarde vers l'est) et 2 blocs plus loin du spawn (+2 en x) :
  - l'image dont parlait Abel est arrivée après l'installation (« screen de où déplacer shop et daily ») : une vue prise vers 2 66 26, face à l'est (le Shop à gauche du coffre, ses dalles x 11 devant à droite) ; sa droite est bien +z, le déplacement fait lui correspond ;
  - le cadre de diorite passe de x 10 à 16, z 16 à 26 à **x 12 à 18, z 19 à 29** : il est maintenant posé sur la ligne de diorite x 18 et sur la bande z 29 de la cour ; quartz ciselé aux 4 coins et aux 2 bouts de la ligne du milieu (z 24) ;
  - les deux dalles, l'émeraude sous le Shop (13 65 19 → 15 65 22) et le socle d'Abel sous le coffre (3 × 3 autour du bloc de diamant, 13 65 23 → 15 65 26) bougent avec lui ;
  - le coffre est retiré de l'ancienne place ; le plugin le pose sur le point déplacé au démarrage ;
  - points : `newshop` 13,70 66 19,50 → **15,70 66 22,50** ; `newdailychest` 13,47 66 23,51 → **15,47 66 26,51** ;
  - l'ancienne place reprend le quadrillage de la cour (dalles de pierre taillée, lignes d'andésite x 10, x 14, z 16, z 20, z 24, z 28) ; la diagonale de diorite qui arrivait sur l'ancien cadre est prolongée jusqu'au haut du nouveau ; celle du sud-ouest continue par la ligne x 10 jusqu'à la bande z 29 ; les dalles posées par Abel (x 11, z 27 à 34, et ses repères) restent ;
  - 99 blocs changés, tous entre x 9 et 18, z 15 et 29 (`shop_move_v10.py`, `apply_cells.py`, `move_points.py` dans `rago-outils/lobby`).
- Installé le 1/12 vers 10h, serveur déjà arrêté (arrêté à 9h54, personne connecté). Le monde n'avait pas bougé depuis la sauvegarde de 9h36. Sauvegarde avant : `sauvegarde-avant-lobby-v10-deplacement-2026-12-01` (le monde `lobby` et `plugins/`).
- Le jar `rago-lobby` de la PR #82 (commit `0217d98`, CI verte, 14 vérifications) est copié dans `plugins/` vers 10h10, serveur arrêté. Le PNJ garde un pitch de 0 (tête droite) : seul le yaw du point compte.
- Le serveur n'a pas été relancé tout de suite (Abel ne voulait plus qu'il tourne sur son PC) ; relancé à 15h43 à sa demande, démarrage normal (seulement les avertissements connus).
- **À VÉRIFIER** en jeu : le coffre posé sur son nouveau point, le Shop debout sur son émeraude, la direction du PNJ des quêtes, l'avis d'Abel.

## Retour au lobby, ancien nom du Shop, coffre, Shop et Daily encore décalés (1/12, après-midi)
- Serveur relancé à 15h43 à la demande d'Abel. Abel, en jeu, a ensuite demandé :
  - « Sans faire exprès j'ai cassé le coffre daily reward, remets-le » ;
  - « tu as oublié d'enlever le name tag de l'ancien PNJ shop » (son image 1, la même vue qu'avant) ;
  - le spawn : à la connexion, celui d'avant ; après une partie (gagnée ou perdue), `/l` et `/spawn`, ses nouvelles coordonnées (image 2 : 0,377 66 25,435, face au sud -0,8 / -0,3) ;
  - « Shop et Daily reward décale les 3 blocks vers la droite encore ».
- Cause du nom resté : les deux lignes du nom d'un PNJ (SHOP, Starter Pack · VIP) sont de vrais porte-armures enregistrés dans le monde. Le plugin ne retirait les anciens qu'autour du point actuel ; ceux de l'ancien point (13,7 19,5), déplacé serveur arrêté, sont restés.
- PR #83 (empilée sur la PR #82, CI verte, 14 vérifications) :
  - point de retour `retour` (`point-retour:`) pour la fin de partie, `/spawn` et `/l` ; la connexion garde le spawn ;
  - les noms de PNJ laissés par une autre exécution sont retirés au démarrage et quand leur chunk se charge ;
  - le coffre du Daily Reward ne se casse plus, même en mode build.
- Shop et Daily : encore 3 blocs vers la droite de l'image d'Abel (+3 en z) :
  - cadre de x 12 à 18, z 22 à 32 (avant z 19 à 29) ; il coupe maintenant la bande z 29 à 31 de la cour, qui s'arrête sur ses côtés ;
  - émeraude 15 65 25, socle du coffre autour du bloc de diamant 15 65 29 ;
  - points : `newshop` **15,70 66 25,50**, `newdailychest` **15,47 66 29,51** ; nouveau point `retour` 0,377 66 25,435 (yaw -0,8, pitch -0,3) ;
  - la place laissée (z 19 à 21) reprend le quadrillage de la cour (lignes d'andésite x 14, x 18, z 20) ; la diagonale du nord-est va jusqu'au coin haut droit du cadre (18 22) ;
  - 95 blocs changés (`shop_move_v10b.py`, `apply_cells.py`, `move_points.py`, qui sait maintenant ajouter un point ; script `install_v10_retour.sh`).
- Abel avait retiré à la main ses dalles x 11, z 27 à 33 avant l'installation (il en reste en 11 65 34, 11 65 35 et 10 65 36) : non touché.
- Installé le 1/12 à 16h12, personne connecté : serveur arrêté, sauvegarde `sauvegarde-avant-lobby-v10-retour-2026-12-01` (le monde `lobby` et `plugins/`), monde, points et jar `rago-lobby` (commit `527773c`), redémarrage normal à 16h13 (seulement les avertissements connus). Vérifié après la sauvegarde automatique de 16h15 : le coffre est sur son nouveau point (15 66 29), seules les deux lignes du nouveau nom du Shop restent (15,7 25,5) ; celles des anciens points ont disparu.
- Serveur arrêté à 16h28 à la demande d'Abel, qui testera le soir.
- **À VÉRIFIER** en jeu : le retour après une partie, `/l` et `/spawn` ; l'avis d'Abel sur la nouvelle place du Shop et du Daily.

## Bloc cassé par Abel, Shop et Daily encore décalés, bâtiment des leaderboards déplacé (1/12, soir)
- Serveur relancé à 18h16 à la demande d'Abel (« Install et lance le serveur » : rien de neuf à installer). Abel, en jeu, a ensuite demandé :
  - « J'ai cassé un block, enregistre » ;
  - « Déplace encore SHOP et DAILY de 3 blocks à droite » ;
  - « Déplace le Leaderboard (tout le build, les 3 leaderboards et le PNJ selector) de 5 blocks à droite et 6 blocks derrière » (son image : vue vers l'ouest, face au bâtiment, donc à droite = -z, derrière = -x).
- Ses changements depuis l'installation de 16h12 (`abel_diff.py` contre la sauvegarde de 16h12 plus les blocs de cette installation), gardés tels quels :
  - le bloc cassé : le quartz sculpté 0 65 25, celui où il se tenait pour le point `retour` ; le point `retour` descend donc sur le sol (**0,377 65 25,435**, même regard) ;
  - 4 nouvelles dalles de pierre (9 65 23, 10 65 24, 11 65 25, 11 65 26), à côté du cadre du Shop.
- Shop et Daily : encore +3 en z, comme avant :
  - cadre de x 12 à 18, z 25 à 35 ; émeraude 15 65 28, socle du coffre autour du bloc de diamant 15 65 32 ;
  - points : `newshop` **15,70 66 28,50**, `newdailychest` **15,47 66 32,51** ;
  - la place laissée (z 22 à 24) reprend le quadrillage (lignes d'andésite x 14, x 18, z 24) ; la diagonale du nord-est rejoint la ligne x 18, qui mène au coin haut droit du cadre ;
  - 90 blocs changés (`shop_move_v10c.py`).
- Bâtiment des leaderboards (les trois murs Daily, Weekly, Lifetime et le PNJ sélecteur) : déplacé de (-6, 0, -5) :
  - le bâtiment (1 032 blocs, x -18 à -13, y 65 à 81, z 6 à 28) va en x -24 à -19, z 1 à 23, avec la bande de verre gris clair devant lui (x -19, y 64) et les lanternes de mer dessous ;
  - points : `leaderboards` (Daily) **-18,41 65 19,43**, `joueurs` (Weekly) **-18,68 65 14,54**, `semaine` (Lifetime) **-18,32 65 9,34**, `newleaderboardselector` **-18,70 65,64 5,55** (même regard) ;
  - à l'ancienne place, le sol qui était sous le bâtiment se voit : l'étoile de diorite de la cour, entière ; le verre devient son axe en diorite (x -13), les lanternes de la pierre, et les lignes d'andésite x -15, z 9 et z 15 du quadrillage ouest vont jusqu'à elle ;
  - 2 152 blocs changés (`lb_move_v10.py`).
- Installé le 1/12 à 18h44, personne connecté : serveur arrêté (`save-all` puis `stop`), sauvegarde `sauvegarde-avant-lobby-v10-leaderboard-2026-12-01` (le monde `lobby` et `plugins/`), monde et points (script `install_v10_leaderboard.sh`), pas de nouveau jar ; redémarrage normal à 18h45 (seulement les avertissements connus).
- **À VÉRIFIER** en jeu : l'avis d'Abel sur la nouvelle place du bâtiment des leaderboards, du Shop et du Daily, et sur le sol laissé (étoile) ; le retour après une partie, `/l` et `/spawn`.
- Ensuite, Abel a modifié le lobby à la main (« J'ai modifié le server, enregistre ») : **976 blocs** changés depuis l'installation de 18h44, surtout des blocs retirés (178 pierres moussues, 64 blocs de quartz, 58 andésites, 39 + 39 marches…) et des blocs de quartz sculpté posés à la place de briques de pierre (56), de x -113 à 75, y 41 à 100, z -120 à 189. Enregistrés par `save-all` puis l'arrêt de 20h09 ; liste dans `rago-outils/lobby/abel_2026-12-01_soir.txt` (à garder par tout nouveau script du décor), copie du monde ainsi modifié dans `sauvegarde-lobby-abel-3-2026-12-01-2009`. `points.yml` et les réglages des plugins n'ont pas changé.

## Travées du bâtiment des leaderboards (1/12, nuit)
- Abel, en jeu après la relance de 21h36, avec une image (vue vers l'ouest, face au bâtiment) : « Le leaderboard n'est pas bien centré : entre chaque colonne, 5 blocs, quartz, andésite, andésite, andésite, quartz, comme la première section avec le leaderboard Daily ; donc 3 colonnes avec 5 blocs entre pour les 3 leaderboards, puis une colonne avec 3, quartz, andésite, quartz pour le PNJ selector tout à droite ».
- Avant : piliers en z 22, 16, 12, 7, 2 ; travées de 5 (Daily, z 17 à 21), 3 (Weekly), 4 (Lifetime) et 4 (sélecteur).
- Après (`lb_bays_v10.py`, 622 blocs) : bâtiment refait colonne par colonne sur z 0 à 24 (un bloc de plus de chaque côté) :
  - piliers en z 23, 17, 11, 5, 1 ; Daily z 18 à 22, Weekly z 12 à 16, Lifetime z 6 à 10 (chacune une copie de la travée Daily) ; sélecteur z 2 à 4 (quartz, andésite, quartz) ;
  - jusqu'à y 75 (travées, piliers, entablement) les colonnes suivent cet ordre ; le toit (y 76 et plus, et l'avant-toit x -19 dès y 74) est étiré d'une colonne simple de chaque côté : tours d'angle sur les piliers des bouts, partie haute et fronton toujours centrés sur z 12 ;
  - la bande de verre (x -19, y 64) et ses lanternes vont de z 2 à 22 ; l'ancien socle du sélecteur (z 5) est retiré.
- Points centrés dans leur travée (x inchangé) : `leaderboards` (Daily) z **20,5**, `joueurs` (Weekly) z **14,5**, `semaine` (Lifetime) z **8,5**, `newleaderboardselector` z **3,5** (son socle : -19 65 3).
- Abel était connecté : tout préparé, installé dès que personne ne l'était plus (attente automatique), le 1/12 à 21h54 : arrêt après `save-all`, sauvegarde `sauvegarde-avant-lobby-v10-travees-2026-12-01` (le monde `lobby` et `plugins/`), monde et points (script `install_v10_bays.sh`), pas de nouveau jar ; redémarrage normal à 21h54 (seulement les avertissements connus).
- Changements d'Abel depuis l'arrêt de 20h09, gardés (aucun dans le bâtiment) : 1 000 cases (liste `rago-outils/travail/abel_v10_travees.txt`) : des marches de briques de pierre posées vers x -1, y 72, z 106 ; des blocs de roche retirés sur les îles du sud (x -77 à -26, y 57 à 65, z 150 à 162) ; et surtout de l'eau qui coule jusqu'en bas du monde en une dizaine de colonnes (vers x -2 à 1, z 210 ; x 27 à 28, z 178 à 181 ; x 23 à 28, z 187 ; x -80, z 168). Voulue ou non : **À VÉRIFIER** (question posée à Abel).
- **À VÉRIFIER** en jeu : l'avis d'Abel sur les travées et le centrage des textes.

## R de Rago plus petit sur le drapeau devant le spawn (1/12, nuit)
- Abel : « Tu penses pouvoir honnêtement diminuer le gros R de Rago, sur le drapeau rouge au spawn devant, sans dégrader sa qualité ? ». Réponse : oui, jusqu'à la taille d'origine du dessin ; en dessous, les courbes deviennent en escalier. Abel a choisi **28 × 37**.
- Avant : R de 37 × 45 blocs avec son contour (x -16 à 20, y 75 à 119), sur un drapeau de 86 × 65 (laine, z 124, x -40 à 45, y 68 à 132). C'était le R de l'ancien drapeau nord (22 × 29 blocs de neige, lu dans `sauvegarde-avant-lobby-v4-2026-11-30`) agrandi 1,5 fois et lissé (`lobby_v9.py`).
- Après (`r_logo_v10.py`, échelle 1,2, 1 471 blocs) : même dessin, même centre (x 1,5, y 97), R de 26 × 35 en neige, **28 × 37** avec le contour en blocs de charbon ; mêmes couches qu'avant : z 122 neige et contour, z 123 quartz, contour et ombre en briques du Nether. Les blocs libérés deviennent de l'air : le drapeau rouge se voit derrière.
- Avant l'installation, l'ancien R était intact (2 625 blocs comme dessinés), et Abel n'avait rien changé autour.
- Installé le 1/12 à 22h13, personne connecté : arrêt après `save-all`, sauvegarde `sauvegarde-avant-lobby-v10-logo-2026-12-01` (le monde `lobby` et `plugins/`), monde (script `install_v10_logo.sh`), pas de nouveau jar ; redémarrage normal à 22h14 (seulement les avertissements connus). Vérification après l'installation : plus aucun bloc à changer.
- Changements d'Abel depuis 21h54, gardés : 318 cases, surtout de l'eau qui a disparu ou coulé (liste `rago-outils/travail/abel_v10_logo.txt`).
- **À VÉRIFIER** en jeu : l'avis d'Abel sur la nouvelle taille du R.
