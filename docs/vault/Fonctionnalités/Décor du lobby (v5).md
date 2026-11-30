---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v5)

Cinquième version du décor du monde `lobby` (thème ange et vide), demandée par Abel le 30/11 en 7 points après avoir vu la v4. Elle remplace les décors v1 à v4. Seuls les blocs du monde et la hauteur des 3 marches du podium (`points.yml`) changent : aucun plugin, aucun jar. Retour à [[Lobby]].

## Ce qu'Abel a demandé (30/11)
1. Anges trop blancs : des détails, de la texture, des ombres, de l'or.
2. Revenir au sol de la v3, partout, avec plus de contraste, du relief (centre surélevé avec escaliers, dalles) ; plus de verre.
3. Mur des classements : ne pas toucher.
4. Podium : quelque chose de spectaculaire, jouer avec la hauteur, visible par les joueurs.
5. Titre « RAGO PRACTICE » : ne pas toucher ; le logo R en dessous trop gros.
6. Enlever les palais, remettre les châteaux de la v3.
7. Remettre les ponts de la v3, enlever les murailles, plus de détails, de texture et de profondeur (îles, sol, arches).

## Ce qu'il y a
- **Sol** : le dallage de la v3 (briques de pierre, anneaux de diorite polie bordés d'andésite polie, rayons, damier au centre, quartz ciselé aux croisements) sur toute la cour (y 64) et la plateforme du spawn (y 68). Plus de verre, d'eau sous verre, de balustrade ni de balcons.
- **Place surélevée** au milieu de la cour (x -9..10, z 14..24) : une marche de dalles de quartz puis des escaliers tout autour, 4 lampadaires ; le coffre au centre reste au niveau de la cour, dans un carré en creux avec des marches. Un anneau de dalles sur le grand cercle de la cour.
- **Podium** : 2 niveaux à marches puis 3 gradins, le 1er au milieu, le plus haut et un bloc en avant ; le bloc de chaque place sous le joueur (émeraude, diamant, or), un chiffre en or sur fond sombre sur les deux faces (nord, vers le spawn : on lit 3-1-2 ; sud, vers le grand pont : 2-1-3), un tapis rouge, 2 colonnes de feu, une couronne d'or au-dessus du 1er. Les pieds des joueurs passent à y 80 (top1), 77 (top2), 75 (top3) au lieu de 67, 66, 65 (`points.yml`) : ils sont au-dessus des hologrammes des tableaux posés devant (`leaderboardprincipal`, `top`). rago-lobby tourne toujours les joueurs du podium vers le spawn (`LobbyNpcs.steps`), quel que soit le yaw du point.
- **Logo R** : 1,5 fois l'ancien au lieu de 2 fois (34 × 43 blocs).
- **Arches** : maçonnerie plus variée (andésite polie, briques fissurées et moussues) ; contreforts, corniches qui font de l'ombre, niches avec une lumière.
- **Anges géants** : les statues de 160 blocs de la v4, déplacées de 14 blocs vers l'extérieur (x -118 et 118), avec des ombres (gris dans les plis, plus clair sur les faces éclairées), de l'or sur le bord des ailes, une auréole d'or derrière la tête, un socle à bande d'or.
- **Monde** : les îles, châteaux (sud, est, nord), temple (ouest) et ponts de la v3 sont revenus ; le palais céleste et le château angélique de la v4 sont retirés. Îles plus profondes (couches de roches et de minerais, terre, bord taillé), rochers, fleurs blanches et fougères. La ville du vide de la v4 (maisons, tours blanches) est plus loin, au nord-est et au nord-ouest ; colonnes géantes, cascades, petits anges, colombes, tours, nuages et brume restent.
- **Non touchés** : le titre « RAGO PRACTICE », le mur des classements de la v4, les drapeaux.

## Ce qui n'est pas touché
Les PNJ et leur bloc (chaque point de `points.yml`), le spawn et ses tremplins, les deux panneaux d'images, la salle des remerciements. Exceptions voulues : la couleur du sol autour des points (jamais le bloc juste sous un point ni sous le spawn), le mur derrière les hologrammes des classements, et le podium (Abel l'a permis : seule la place de chaque joueur reste libre). Vérification bloc par bloc contre le lobby d'origine : **0 erreur** ; chaque joueur du podium est sur son bloc avec de l'air au-dessus.

## Modèle 3D des anges
« Cemetery Angel » (Thingiverse, thing:3153941) par Gerard Hyland (GSV_NFA), licence **Creative Commons BY** : usage commercial permis, **crédit obligatoire**. archive.org indique la version 4.0, le fichier de licence du zip renvoie au texte 3.0. Copie utilisée : archive.org (`thingiverse-3153941`). L'ange est l'un des 4 modèles trouvés (tous CC BY ou CC BY-SA) ; les 3 autres ne sont pas utilisés.

## Installation sur le serveur de test
- 30/11 vers 13h05, serveur de test arrêté (il ne tournait plus depuis la déconnexion d'Abel à 12h32, sans ligne d'arrêt dans le journal : cause **À VÉRIFIER**), personne connecté. Puis démarré : « Done » en 5,4 s, seulement les avertissements connus.
- 30/11 vers 13h10, second passage pour le podium (chiffres aussi côté spawn, plus haut) : personne connecté, serveur arrêté proprement (`stop`), réinstallé, redémarré.
- Sauvegardes dans le dossier du serveur de test : `sauvegarde-avant-lobby-v5-2026-11-30` (monde `lobby` avec la v4 et l'ancien `points.yml`) et `sauvegarde-avant-lobby-v5b-2026-11-30` (le premier passage de la v5), chacune avec `plugins/` et les scripts dans `outils/`.
- **Revenir en arrière** : serveur arrêté, remettre `lobby/region/*.mca` et `lobby/points.yml` de `sauvegarde-avant-lobby-v5-2026-11-30` dans `Rago/mondes/lobby/` (cela remet la v4 et l'ancien podium).
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde : `lobby_v5.py`, `world5.py`, `prot5.py`, `v5_check.py`, `podium_yml.py`, `install_v5.sh`, `install_v5b.sh`, les anges en blocs (`angels/angel_*.bin`), et ceux de la v3 et de la v4 qu'ils utilisent.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, fluidité (le décor est très grand). **À VÉRIFIER**.
- Où afficher le crédit CC BY du modèle d'ange (site, page du serveur, commande). Question posée à Abel. **À VÉRIFIER**.
- Le scan d'ange CC BY de la v2 n'est plus utilisé. Son crédit dans les sources pourra être retiré après la fusion de la PR #59. **À VÉRIFIER**.
