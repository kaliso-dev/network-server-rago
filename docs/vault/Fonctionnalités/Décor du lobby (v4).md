---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-30
---
# Décor du lobby (v4)

Quatrième version du décor du monde `lobby` (thème ange et vide), demandée par Abel le 30/11 en 6 points après avoir testé la v3. Elle remplace les décors v1 à v3. Seuls les blocs du monde changent : aucun plugin, aucun jar. Retour à [[Lobby]].

## Ce qu'il y a
- **Drapeaux inversés** : au spawn, face au joueur, l'arche sud porte le drapeau Rago (rouge) avec le **R du logo en relief**, deux fois plus grand que l'ancien (44 × 58 blocs, bord noir, ombre). Quand le joueur se retourne, l'arche nord montre le drapeau français (avec la croix de Lorraine du drapeau d'origine).
- **Titre « RAGO PRACTICE » incurvé** : les lettres de la v3, courbées sur une sphère centrée au-dessus du spawn pour être lisibles d'en bas (11 705 blocs, x -47..47, y 138..185).
- **Île en relief, même sol partout** (cour y 64 et plateforme du spawn y 68) : dalles de briques de pierre avec un losange de diorite et d'andésite polies, joints d'andésite polie, une lanterne aquatique à chaque croisement. En plus : un anneau d'eau sous verre autour du centre, 4 fenêtres de verre sur le vide (puits bordé de quartz et de lumière), une balustrade de quartz sur tout le bord avec lampes et feux, 2 balcons sur le vide (est et ouest) avec une fontaine.
- **Mur des classements** reconstruit en monument (colonnes de quartz, cadres, or, feux), sans rien poser du côté des hologrammes.
- **Arches** : en plus de la v3, une frise sous la corniche, de grandes bannières rouges et des feux sur le dessus.
- **Anges géants** : 2 statues de **160 blocs** (scan 3D d'une vraie statue d'ange, voir plus bas), à l'est et à l'ouest, tournées vers l'île, chacune sur une colonne colossale qui sort du vide. Un pont de pierre mène de la cour à leurs pieds.
- **Ville du vide** : un palais céleste (sud-ouest : dôme doré, campaniles, portique), un château angélique (sud-est : donjon, rosace, flèche), 6 îles de maisons aux cheminées qui fument (nord-est et nord-ouest), 12 colonnes géantes qui sortent du vide (feu, ruine ou statue), des cascades qui tombent dans la brume, des colombes en vol, des braseros et des lampadaires. Tout est relié par des ponts. Les châteaux nord et sud de la v3, les 4 tours (les 2 du sud déplacées), les nuages et la brume restent.

## Ce qui n'est pas touché
Les PNJ et leur bloc (chaque point de `points.yml`), le spawn et ses tremplins, le podium, les deux panneaux d'images, la salle des remerciements. Deux exceptions voulues : la couleur du sol autour des points (jamais le bloc juste sous un point ni sous le spawn) et le mur derrière les hologrammes des classements. Vérification bloc par bloc contre le lobby d'origine : **0 erreur**.

## Modèle 3D des anges
« Cemetery Angel » (Thingiverse, thing:3153941) par Gerard Hyland (GSV_NFA), licence **Creative Commons BY** : usage commercial permis, **crédit obligatoire**. archive.org indique la version 4.0, le fichier de licence du zip renvoie au texte 3.0. Copie utilisée : archive.org (`thingiverse-3153941`). L'ange est l'un des 4 modèles trouvés (tous CC BY ou CC BY-SA) ; les 3 autres ne sont pas utilisés.

## Installation sur le serveur de test
- 30/11 vers 11h20, serveur arrêté proprement, personne connecté. Puis redémarré.
- Sauvegarde : `sauvegarde-avant-lobby-v4-2026-11-30` dans le dossier du serveur de test (monde `lobby` avec la v3, `plugins/`, et les scripts dans `outils/`).
- **Revenir en arrière** : serveur arrêté, remettre `lobby/region/*.mca` de la sauvegarde dans `Rago/mondes/lobby/region/` (cela remet la v3).
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde : `lobby_v4.py`, `world4.py`, `prot4.py`, `text4.py`, `v4_check.py`, `voxelize.py`, `install_v4.sh`, les anges en blocs (`angels/angel_*.bin`), et ceux de la v3 qu'ils utilisent.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, lisibilité du titre courbé, fluidité (le décor est très grand). **À VÉRIFIER**.
- Où afficher le crédit CC BY du modèle d'ange (site, page du serveur, commande). **À VÉRIFIER**.
- Le scan d'ange CC BY de la v2 n'est plus utilisé. Son crédit dans les sources pourra être retiré après la fusion de la PR #59. **À VÉRIFIER**.
