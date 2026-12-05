---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v8)

Huitième version du décor du monde `lobby` (thème ange et vide). Abel l'a demandée le 30/11 après avoir vu la v7 (« C'est incroyable voici les améliorations »), avec 3 images. Elle reprend la v7 (voir [[Décor du lobby (v7)]]) et remplace les décors v1 à v7. Seuls les blocs du monde changent : aucun plugin, aucun jar, `points.yml` inchangé. Retour à [[Lobby]].

**Remplacée** sur le serveur de test par la v9 le 30/11 à 19h15 : voir [[Décor du lobby (v9)]].

## Ce qu'Abel a demandé après la v7 (30/11)
1. Rapprocher les 2 gros piliers à côté de l'ange pour qu'il soit visible.
2. Agrandir le texte RAGO PRACTICE.
3. Les arches au-dessus des drapeaux : blanches, en quartz, avec des étages et des détails.
4. Mettre en avant le shop et la récompense du jour, dans la même DA que le mur des classements mais pas pareil ; enlever le bois sous eux.
5. Plein de piliers de pierre qui sortent du vide, au premier plan, plus petits que les 4 gros et de tailles différentes.
6. Des zones sous l'arche n'avaient pas été modifiées (image 2) : ça casse la DA.
7. Pas de bloc de liane : de grosses lianes en feuilles et blocs verts, qui vont entre les piliers et les îles comme des ponts.
8. Un parkour très stylé dans la DA du lobby, qui fait le tour du monde.
9. Le relief du centre (image 3) : améliorer la texture et le relief.

## Ce qu'il y a
- **Tours** (point 1, compris comme les 4 grosses tours) : elles sont maintenant à côté des anges géants, 64 blocs au nord et au sud de chacun (x ±124, z -28 et 100), un peu plus fines (rayon 15). Deux petites îles de la ville ont bougé et quatre colonnes ont été retirées pour leur laisser la place. **À VÉRIFIER** avec Abel : est-ce bien ces « 2 gros piliers » ?
- **Titre** « RAGO PRACTICE » plus grand : RAGO taille 6 (avant 4), PRACTICE taille 3 (avant 2).
- **Arches** (sud et nord) :
  - toute la maçonnerie passe en blanc : quartz, quartz sculpté, colonnes de quartz, diorite polie ; escaliers et dalles en quartz ; plus de feuilles ni de lianes dessus ;
  - des étages : 4 corniches sur chaque arche (sud y 84, 102, 120, 138 ; nord y 86, 106, 126, 146), des balcons sur les grands murs, 3 lustres sous chaque ouverture ;
  - les côtés de l'arche nord près de la salle des remerciements (image 2) sont maintenant traités aussi : la zone protégée de la salle se limite à la salle elle-même (x -25 à 25, avant -50 à 50).
- **Shop et récompense du jour** : un pavillon de quartz (x 10 à 16, z 16 à 26) :
  - colonnes de quartz aux coins et au milieu ;
  - au fond, deux panneaux : un losange d'émeraude pour le shop, un cadeau d'or pour la récompense ;
  - linteaux émeraude et or, deux petits dômes avec braseros, lanternes de mer ;
  - les planches sous eux deviennent quartz, émeraude et or, jamais le bloc juste sous un PNJ.
- **Sol de la cour** (image 3), en lignes droites :
  - une rose octogonale : étoile de quartz au centre, bandes de diorite et de briques sculptées, rayons d'andésite, joints réguliers ;
  - une bordure de quartz (avec marches et dalles) et 8 poteaux de quartz avec une lanterne aux coins de l'octogone ;
  - plus d'anneaux creusés ni de rebord (v7).
- **Piliers de pierre** : 25 piliers octogonaux de briques de pierre qui montent du fond du vide (y 4) jusqu'à y 58 à 117, de rayon 3 à 7. Ils ont des bandeaux, des consoles, des panneaux d'andésite, et un sommet au choix : chapiteau, jardin, brasero ou pilier cassé.
- **Lianes géantes** : 49 lianes faites de deux brins torsadés de feuilles, d'argile verte, de laine verte et lime et de pierre moussue, qui pendent entre les piliers et les îles. Plus aucun bloc de liane (`vine`) dans le décor.
- **Parkour autour du monde** :
  - départ : une plateforme sur le bord est de la cour (près de x 30, z 50), avec un bloc d'or ;
  - 206 sauts tout autour du monde, entre y 65 et 89, en 5 styles (quartz, briques de pierre, feuilles, or, dalles de quartz) ;
  - 8 paliers de quartz et d'or en route ; l'arrivée est un palier avec deux braseros, dans le vide un peu avant le départ ;
  - des blocs seulement : pas de chrono, pas de retour au dernier palier. Une chute renvoie au spawn (sous y 40).
- **Comme en v7** : les étages sous la cour, les côtés des îles, les ponts, les châteaux, les anges, le podium, le logo R, les nuages, la brume.

## Ce qui n'est pas touché
- Rien ne change à ces endroits :
  - les PNJ et leur bloc (chaque point de `points.yml`) ;
  - le spawn et ses tremplins ;
  - le podium ;
  - les deux panneaux d'images ;
  - la salle des remerciements (maintenant limitée à x -25 à 25).
- Exceptions voulues :
  - comme en v7 : la couleur du sol autour des points (jamais sous un point ni sous le spawn), le mur derrière les hologrammes des classements, la terre sous le sol autour d'un point ;
  - nouveau : les planches sous le shop et la récompense du jour (22 blocs).
- Vérification bloc par bloc contre le lobby d'origine (`v8_check.py`, `prot5.py`) : **0 erreur**.

## Crédit du modèle des anges
Inchangé depuis la v7 : 3 panneaux dans la salle des remerciements, remis par `credit_sign.py` après le décor. Voir [[Décor du lobby (v7)]].

## Installation sur le serveur de test
- 30/11 vers 18h20, personne connecté : le serveur de test a été arrêté proprement (`stop`).
- La v8 a été installée (`install_v8.sh`) : construite et vérifiée sur une copie (0 erreur), panneaux de crédit posés, puis copie remise en place (« INSTALL OK »).
- Le serveur a redémarré à 18h22 : « Done » en 5,4 s, seulement les avertissements connus.
- Sauvegarde dans le dossier du serveur de test : `sauvegarde-avant-lobby-v8-2026-11-30`. Elle contient :
  - le monde `lobby` avec la v7 ;
  - `plugins/` ;
  - les scripts dans `outils/`.
- **Revenir en arrière** : arrêter le serveur, puis remettre `lobby/region/*.mca` d'une sauvegarde dans `Rago/mondes/lobby/`.
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde :
  - `lobby_v8.py` (construit par `splice_v8.py` à partir de `lobby_v7.py` et de `v8parts/`) ;
  - `world8.py`, `prot5.py`, `v8_check.py`, `credit_sign.py`, `install_v8.sh` ;
  - les anges en blocs (`angels/angel_*.bin`) et les scripts des versions d'avant qu'ils utilisent.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, fluidité, parkour faisable de bout en bout. **À VÉRIFIER**.
- Les « 2 gros piliers à côté de l'ange » : compris comme les tours. **À VÉRIFIER**.
