---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v6)

Sixième version du décor du monde `lobby` (thème ange et vide), demandée par Abel le 30/11 en 4 points après avoir vu la v5. Elle reprend la v5 et remplace les décors v1 à v5. Seuls les blocs du monde changent, et la hauteur des 3 marches du podium revient à celle d'origine dans `points.yml` : aucun plugin, aucun jar. Retour à [[Lobby]].

## Ce qu'Abel a demandé après la v5 (30/11, avec 3 captures)
1. Remettre le podium comme avant ; construire juste autour pour le mettre en avant, sans le toucher.
2. Enlever la place surélevée avec les escaliers autour du coffre, au centre.
3. Des ponts plus beaux, avec plus de détails et de couches.
4. Plus de détails sur les côtés des îles.

## Ce qu'il y a
- **Podium** : celui du lobby d'origine (émeraude, diamant, or, cercle de laine rouge), sans aucun changement. Les pieds des joueurs reviennent à y 67 (top1), 66 (top2), 65 (top3) dans `points.yml`, comme avant la v5. Le carré du podium (x -9..9, z 41..62) est de nouveau protégé.
- **Autour du podium**, hors de ce carré :
  - de chaque côté (x -11 et 11), une colonne de quartz et d'or (socle à marches, une lumière tournée vers le podium, bande d'or, chapiteau) avec un feu en haut ;
  - un cadre dans le sol autour de chaque colonne ;
  - une lampe à chaque coin du carré.
- **Sol** : le dallage de la v3 partout (cour y 64, plateforme du spawn y 68), avec un anneau de dalles sur le grand cercle de la cour. La place surélevée de la v5 est retirée : le coffre est de nouveau au niveau de la cour, sans marches.
- **Ponts** : mêmes tracés que la v3, en plus détaillé.
  - En pierre :
    - tablier de briques bordé d'andésite polie, avec une bande de diorite polie au milieu ;
    - parapet avec des poteaux de quartz, des panneaux d'andésite et des dalles de quartz, une lampe tous les 12 blocs ;
    - dehors, une corniche d'escaliers sur des consoles, puis une bande sombre et un mur de briques (fissurées, moussues) ;
    - un arc souligné de quartz avec une clé et une lumière dessous ; les ponts longs ont plusieurs arcs sur des piles en pointe.
  - En bois : tablier de sapin bordé de chêne noir, poutres dessous, rondins le long des bords, poteaux en rondins avec des torches, étais sous les poteaux.
- **Côtés des îles** :
  - sous la cour, la roche est en couches (pierre, andésite, diorite, argile, mousse, quelques minerais) au lieu d'un gris uni ;
  - sous la bande taillée du bord, une corniche d'escaliers de quartz sur des consoles, et des lianes ;
  - les nombreuses pointes fines sous les îles sont remplacées par des pointes plus larges en cône, souvent avec une lumière au bout ;
  - les îles flottantes ont des corniches de roche couvertes de mousse ou d'herbe, de la mousse et des lianes sur les côtés.
- **Terre sous un PNJ au bord** : la terre d'origine qui se voyait sur le côté de la cour, sous des PNJ placés au bord, devient de la pierre (30 blocs sous le sol, y 56..63). Le PNJ et les 2 blocs juste sous lui ne changent pas.
- **Comme en v5** :
  - le logo R à 1,5 fois l'ancien ;
  - les arches (maçonnerie variée, contreforts, corniches, niches) ;
  - les anges géants ombrés et dorés ;
  - les îles, châteaux, temple de la v3 et la ville du vide plus loin ;
  - colonnes, cascades, petits anges, colombes, tours, nuages, brume.
- **Non touchés** : le titre « RAGO PRACTICE », le mur des classements, les drapeaux.

## Ce qui n'est pas touché
- Rien ne change à ces endroits :
  - les PNJ et leur bloc (chaque point de `points.yml`) ;
  - le spawn et ses tremplins ;
  - le podium ;
  - les deux panneaux d'images ;
  - la salle des remerciements.
- Exceptions voulues : la couleur du sol autour des points (jamais le bloc juste sous un point ni sous le spawn), le mur derrière les hologrammes des classements, et la terre sous le sol autour d'un point (voir plus haut).
- Vérification bloc par bloc contre le lobby d'origine (`v6_check.py`) : **0 erreur**.

## Modèle 3D des anges
« Cemetery Angel » (Thingiverse, thing:3153941) par Gerard Hyland (GSV_NFA), licence **Creative Commons BY** : usage commercial permis, **crédit obligatoire**. archive.org indique la version 4.0 ; le fichier de licence du zip renvoie au texte 3.0. Copie utilisée : archive.org (`thingiverse-3153941`). L'ange est l'un des 4 modèles trouvés (tous CC BY ou CC BY-SA) ; les 3 autres ne sont pas utilisés.

## Installation sur le serveur de test
- 30/11 vers 13h40, personne connecté :
  - serveur de test arrêté proprement (`stop`) ;
  - v6 installée (`install_v6.sh`) : construite et vérifiée sur une copie, puis les 3 marches du podium remises à 67, 66 et 65 dans `points.yml`, puis la copie remise en place ;
  - serveur redémarré : « Done » en 6,3 s, seulement les avertissements connus.
- Sauvegarde dans le dossier du serveur de test : `sauvegarde-avant-lobby-v6-2026-11-30`. Elle contient le monde `lobby` avec la v5 et `points.yml` à 80/77/75, `plugins/`, et les scripts dans `outils/`. Les sauvegardes des versions d'avant restent à côté (`sauvegarde-avant-lobby-v5-2026-11-30` : v4 et l'ancien `points.yml`).
- **Revenir en arrière** : serveur arrêté, remettre `lobby/region/*.mca` et `lobby/points.yml` d'une de ces sauvegardes dans `Rago/mondes/lobby/`.
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde :
  - `lobby_v6.py`, `world6.py`, `prot4.py` (avec `ground_ok`), `v6_check.py`, `podium_yml.py` (hauteurs en arguments), `install_v6.sh` ;
  - les anges en blocs (`angels/angel_*.bin`) ;
  - les scripts de la v3 à la v5 qu'ils utilisent.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, fluidité (le décor est très grand). **À VÉRIFIER**.
- Où afficher le crédit CC BY du modèle d'ange (site, page du serveur, commande). Question posée à Abel. **À VÉRIFIER**.
- Le scan d'ange CC BY de la v2 n'est plus utilisé. Son crédit dans les sources pourra être retiré après la fusion de la PR #59. **À VÉRIFIER**.
- Pourquoi le serveur de test ne tournait plus après la déconnexion d'Abel à 12h32 (sans ligne d'arrêt dans le journal). **À VÉRIFIER**.
