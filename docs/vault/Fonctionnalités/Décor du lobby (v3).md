---
type: fonctionnalité
tags: [lobby, décor, serveur-de-test]
maj: 2026-11-29
---
# Décor du lobby (v3)

Troisième version du décor du monde `lobby` (thème ange et vide), demandée par Abel le 29/11 en 6 points. Elle remplace les décors v1 et v2. Seuls les blocs du monde changent : aucun plugin, aucun jar. Retour à [[Lobby]].

## Ce qu'il y a
- **Titre géant « RAGO PRACTICE »** au-dessus de l'arche du drapeau français, face au spawn : lettres en blocs avec bord noir et ombre en bas à droite (modèle : l'image « BRIDGE FIGHTING » d'Abel). RAGO en rouge, PRACTICE en blanc, 11 523 blocs, x -47..48, y 137..186.
- **Arches** : pierre retravaillée (briques de pierre, quartz sur les bords des ouvertures, bandes de pierre polie, briques fissurées ou moussues), corniche, pilastres, clé de voûte dorée, pinacles. Des ailes sur l'arche sud et deux anges en prière sur l'arche nord.
- **Île principale** : le sol est en motif (anneaux, médaillon et rayons autour du podium). Le dessous est en roche, avec une frise sur le bord. La **bordure rouge** a disparu. Un pont de pierre mène à l'arche sud.
- **Anges** : nouvelle forme dessinée par programme (plus de modèle 3D). Deux géants de 70 blocs avec une épée, à l'est et à l'ouest, chacun sur une île de roche. Un géant de 66 blocs en prière au nord. 5 petits anges en statue et 8 qui volent.
- **Monde autour** : îles d'herbe et de roche, trois châteaux (est, sud, nord) avec tours rondes et donjon, un temple à colonnes à l'ouest, des ruines, des arbres et des fleurs. Des ponts de pierre et de bois relient les îles. Les 4 tours de la v2 restent, plus des nuages et de la brume.

## Ce qui n'est pas touché
Le spawn et ses tremplins, le podium et les PNJ du classement, les deux panneaux d'images, la salle des remerciements de l'arche nord, et chaque point de `points.yml` (les PNJ et leur bloc). Le programme ne pose des blocs que dans l'air, hors de ces zones ; une vérification bloc par bloc a trouvé **0 erreur**.

## Installation sur le serveur de test
- 29/11 vers 20h50, serveur arrêté proprement, personne connecté. Puis redémarré.
- Sauvegarde : `sauvegarde-avant-lobby-v3-2026-11-29` dans le dossier du serveur de test (monde `lobby`, `plugins/`, et les scripts dans `outils/`).
- **Revenir en arrière** : serveur arrêté, remettre `lobby/region/*.mca` de la sauvegarde dans `Rago/mondes/lobby/region/`.
- Les scripts (Python, hors du dépôt) sont dans `outils/` de la sauvegarde : `lobby_v3.py`, `world3.py`, `angel.py`, `text3.py`, `prot3.py`, `v3_check.py`, `install_v3.sh`.

## À vérifier
- Pas encore vu en jeu par Abel : rendu réel, lisibilité du titre depuis le spawn, fluidité (le décor est grand). **À VÉRIFIER**.
- Le scan d'ange sous licence CC BY n'est plus utilisé dans le lobby. Son crédit dans les sources pourra être retiré après la fusion de la PR #59. **À VÉRIFIER**.
