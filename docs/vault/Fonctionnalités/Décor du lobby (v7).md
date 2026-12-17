---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v7)

Septième version du décor du monde `lobby` (thème ange et vide). Abel l'a demandée le 30/11 en 4 points, après avoir vu la v6. Elle reprend la v6 et remplace les décors v1 à v6. Seuls les blocs du monde changent : aucun plugin, aucun jar, `points.yml` inchangé. Retour à [[Lobby]].

## Ce qu'Abel a demandé après la v6 (30/11)
1. Enlever les oiseaux.
2. Sur le côté de toutes les îles, murs et arches : plus de relief et de profondeur, avec dalles, escaliers, couches, rochers qui tombent, lianes et feuilles.
3. Le centre du lobby : plus de relief et de couches avec dalles et escaliers. Surtout, mettre la cour en avant en creusant des étages en dessous, sans la monter.
4. Les arches sont trop plates : plus de détails, de relief, de feuilles, de lianes. Même chose pour les ponts, les châteaux, le palais et les anges.

## Ce qu'il y a
- **Plus d'oiseaux** : les colombes de la v4 à la v6 sont retirées.
- **Étages sous la cour** (la cour reste à y 64) :
  - Autour de ce qui reste du sol, 3 terrasses descendent en marches, avec des sols à y 57, 51 et 45. La cour se retrouve en haut d'une base à étages.
  - Les murs de chaque étage sont en maçonnerie :
    - socle de briques sculptées et d'andésite polie, bande de quartz, pilastres de quartz ;
    - fenêtres à barreaux avec une lumière derrière ;
    - corniche d'escaliers sur des consoles, rebord d'escaliers plus bas.
  - En haut de chaque mur, un parapet de dalles avec des poteaux et des lampes.
  - Jardins (feuilles, herbes hautes), lianes, feuilles qui débordent.
  - Les étages évitent les ponts, les îles basses et les colonnes.
  - Dessous, la roche descend plus bas (jusque vers y 8). 40 pointes pendent sous les étages et 40 rochers flottent autour.
  - Le plugin renvoie au spawn sous y 40 (`hauteur-vide: 40`). Les étages sont au-dessus.
- **Sol de la cour** :
  - l'anneau de dalles de la v6 devient une bordure de briques entre deux rangs d'escaliers ou de dalles ;
  - un anneau de dalles de quartz autour du centre ;
  - deux anneaux et des rayons creusés d'une demi-marche dans le sol ;
  - un rebord d'escaliers le long du bord de la cour.
- **Côtés de toutes les îles** :
  - des lignes d'escaliers tous les 4 blocs, des corniches de roche avec une dalle dessus ;
  - des feuilles qui pendent du bord avec des lianes ;
  - des rochers qui « tombent » sous chaque île.
- **Arches** :
  - des arcades aveugles sur les piliers (colonnes de quartz, arcs d'escaliers, dalle dessus, feuilles) : 22 sur l'arche sud, 20 sur chaque face de l'arche nord ;
  - un cadre de quartz et d'andésite autour des ouvertures ;
  - des feuilles sur les contreforts et des lianes sous les bandeaux.
- **Ponts** :
  - en pierre, une deuxième rangée d'escaliers plus bas et des feuilles avec des lianes sur la corniche ;
  - en bois, des lanternes sous les rambardes, des lianes et des feuilles ;
  - sous le milieu de chaque arche de pont, une lanterne de mer pendue à deux barrières.
- **Châteaux, temple, maisons de la ville** :
  - des socles d'escaliers au pied des murs ;
  - des bandeaux d'escaliers (quartz et brique en alternance) ;
  - des appuis et linteaux aux fenêtres, des consoles sous les toits, des feuilles et des lianes.
- **Colonnes des anges géants** :
  - deux galeries (sol, consoles, parapet, lampes, feuilles) à mi-hauteur et plus bas ;
  - des bandeaux, et des lampes en haut, hors des arrivées des ponts.
- **Petits anges** : un socle à marches de quartz, avec des dalles autour.
- **Comme en v6** :
  - le podium d'origine et les deux colonnes de quartz et d'or autour ;
  - le logo R, les anges géants, les tours, les cascades, les nuages, la brume.
- **Non touchés** : le titre « RAGO PRACTICE », le mur des classements, les drapeaux.

## Ce qui n'est pas touché
- Rien ne change à ces endroits :
  - les PNJ et leur bloc (chaque point de `points.yml`) ;
  - le spawn et ses tremplins ;
  - le podium ;
  - les deux panneaux d'images ;
  - la salle des remerciements.
- Exceptions voulues, comme en v6 :
  - la couleur du sol autour des points, jamais sous un point ni sous le spawn ;
  - le mur derrière les hologrammes des classements ;
  - la terre sous le sol autour d'un point.
- Vérification bloc par bloc contre le lobby d'origine (`v6_check.py`) : **0 erreur**.

## Modèle 3D des anges
Le modèle n'a pas changé depuis la v6.
- Modèle : « Cemetery Angel » (Thingiverse, thing:3153941) par Gerard Hyland (GSV_NFA).
- Licence : **Creative Commons BY**. L'usage commercial est permis, mais le **crédit est obligatoire**.
- Copie utilisée : archive.org (`thingiverse-3153941`).

## Crédit du modèle dans la salle des remerciements
Abel a choisi le 30/11 : « Affiche le crédit sur un panneau dans la salle de remerciement ».
- 3 panneaux muraux sur la face intérieure du mur sud, juste à droite de la porte quand on entre (x 4, 3, 2 ; y 70 ; z -26), tournés vers l'intérieur.
- Texte, de gauche à droite en regardant le mur :
  - « Angel statues / made from / Gerard Hyland's / 3D model » ;
  - « Cemetery Angel / (GSV_NFA on / Thingiverse, / thing:3153941) » ;
  - « License: / CC BY / Changes: / made of blocks ».
- Posés par `credit_sign.py`, lancé par `install_v7.sh` après la vérification. Les scripts du décor partent des blocs du lobby d'origine, où ces panneaux n'existent pas : il faudra relancer `credit_sign.py` après chaque nouvelle version.

## Installation sur le serveur de test
- 30/11 : un joueur est resté connecté de 13h42 à 17h08. Ensuite, Abel a écrit « Tu peux installer et redemarrer ».
- Vers 17h11, personne connecté :
  - le serveur de test a été arrêté proprement (`stop`) ;
  - la v7 a été installée (`install_v7.sh`) : construite et vérifiée sur une copie, panneaux de crédit posés, puis copie remise en place (« INSTALL OK ») ;
  - le serveur a redémarré à 17h13 : « Done » en 5,5 s, seulement les avertissements connus.
- Sauvegarde dans le dossier du serveur de test : `sauvegarde-avant-lobby-v7-2026-11-30`. Elle contient :
  - le monde `lobby` avec la v6 ;
  - `plugins/` ;
  - les scripts dans `outils/`.
- Les sauvegardes des versions d'avant restent à côté.
- **Revenir en arrière** : arrêter le serveur, puis remettre `lobby/region/*.mca` d'une sauvegarde dans `Rago/mondes/lobby/`.
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde :
  - `lobby_v7.py`, `world7.py`, `v6_check.py`, `credit_sign.py`, `install_v7.sh` ;
  - les anges en blocs (`angels/angel_*.bin`) ;
  - les scripts de la v3 à la v6 qu'ils utilisent.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, fluidité (le décor est très grand), panneaux lisibles. **À VÉRIFIER**.
- Version de la licence CC BY : 4.0 selon archive.org, 3.0 selon le fichier de licence du zip. Le panneau dit seulement « CC BY ». **À VÉRIFIER**.
- Le scan d'ange CC BY de la v2 n'est plus utilisé. Son crédit dans les sources pourra être retiré après la fusion de la PR #59. **À VÉRIFIER**.
- Pourquoi le serveur de test ne tournait plus après la déconnexion d'Abel à 12h32 (aucune ligne d'arrêt dans le journal). **À VÉRIFIER**.
