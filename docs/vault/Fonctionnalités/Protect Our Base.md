---
type: fonctionnalité
tags: [mode, bedwars, protect-our-base]
maj: 2026-12-22
---
# Protect Our Base

Nouveau mode demandé par Abel le 21/12 (fil Rago Hub HUB-3bd07c) : « Comme Bed Wars, mais le but est de protéger sa base, peut-être avec de meilleurs matériaux, en gardant le système fer / or / diamant / émeraude. À toi de l'imaginer complètement. » Tout ce qui suit est un **choix de Claude**, à confirmer en jeu avec Abel ([[Questions ouvertes]]). Voir aussi [[Bed Wars]], [[Maps et mondes]], [[Code de rago-bedwars]]. Retour à [[Projet]].

## Où en est le mode (22/12)
- **IMPLÉMENTÉ et branché, fusionné dans la branche de la PR #47** : la **PR #150** (`claude/protect-our-base-mode-ulf5u0`, 2 commits : le mode et sa map dans de nouveaux fichiers, puis leur branchement : les deux `config.yml`, `BedwarsSettings`, `BedwarsHost`, `MapStore`, la construction de la map au démarrage, les tests de settings, la CI, `lobby-check` et les données du site) a été **fusionnée le 22/12 dans `claude/project-thread-wi9w0x`** (commit `e086df0`, 12h54 UTC), avant les maps du fil « Maps et modes » (#146, #151 à #156). Il arrivera dans `main` avec la #47 (fusion validée par Abel le 22/12, faite par le fil du PC d'Abel après l'installation : message du Chef de Rago Hub).
- Tests : rago-bedwars 673 tests et rago-lobby 526, 0 échec ; site : `data:check`, lint, typecheck, vitest (34) OK ; **CI de la PR #150 verte (14/14)** le 22/12 (run 51034492429) : les serveurs de test de la CI (Linux et Windows, Java 8 et 21) construisent `RagoBastion` au démarrage.
- Installation sur le serveur de test : faite par le fil du PC d'Abel (notes d'installation dans la PR #150) ; **À VÉRIFIER** (pas encore confirmé dans ce fil). **Pas encore joué en jeu.**

## Le principe
Une partie de Bed Wars (forges, diamants, émeraudes, boutique, upgrades et pièges du plugin) où chaque équipe défend un **Cœur** au lieu d'un lit.
- **Le Cœur** : une balise (beacon) au fond de la base de l'équipe, avec des **points** : 2 + 1 par joueur (3 en 1v1, 4 en 2v2, 5 en 3v3, 6 en 4v4). Chaque fois qu'un ennemi finit de le casser (4,5 s pour une balise, avec n'importe quel outil ; plus vite avec Haste), il perd un point et reste en place. À 0, il est détruit : l'équipe ne réapparaît plus, comme sans lit. Le casseur le compte comme un lit cassé dans ses stats. Les explosions ne le touchent jamais. L'équipe attaquée reçoit un titre « CORE UNDER ATTACK! » (au plus toutes les 4 s) ; l'attaquant voit les points restants dans la barre d'action.
- **La fortification** (90 s) : au départ, un **Voile** de vitres bleues sépare chaque territoire du no man's land. Personne ne construit au-delà, pas de combat, pas de perle, boule de feu, TNT, œuf (Bridge Egg), boule de neige (Bedbug) ni œuf d'apparition (Dream Defender), pas de Wind Boost ; les forges vont deux fois plus vite ; les Cœurs ne peuvent pas être frappés. Puis **l'Assaut** : les Voiles tombent (titre « ASSAULT! »), le reste est du Bed Wars.
- **L'Architecte** : un PNJ de plus dans chaque base, qui vend les fortifications :

| Offre | Contenu | Prix |
|---|---|---|
| Rampart Bricks | 16 briques du Nether (une pioche est nécessaire) | 16 fer |
| Iron Plating | 4 blocs de fer (très durs, la TNT ne les casse pas) | 6 or |
| Arrow Slits | 8 barreaux de fer (on voit et on tire à travers) | 12 fer |
| Cobweb | 4 toiles d'araignée | 12 fer |
| Team Gate | 1 porte en fer que seule l'équipe ouvre (clic droit) ; les ennemis doivent la casser | 6 or |
| Core Plating I / II | +2 points au Cœur (maintenant et au maximum) | 2 puis 4 diamants |
| Core Mending | le Cœur regagne 1 point toutes les 45 s si personne ne l'a frappé depuis 20 s ; s'arrête à la Core Decay | 4 diamants |

- **Événements** : Diamond II à 7 min, Emerald II à 12, Diamond III à 17, Emerald III à 22 ; **Core Decay** à 30 min (chaque Cœur perd 1 point par minute, plus de réparation) ; **Cores Collapse** à 40 min (tous les Cœurs tombent, plus personne ne réapparaît) ; match nul à 50 min. Dans une partie privée, le réglage Event Times avance ou retarde aussi la Core Decay.
- **Tableau de bord** : le prochain événement (d'abord « Assault in 1:30 »), chaque équipe avec les points de son Cœur (vert, jaune puis rouge), Kills, Final Kills, Core Hits. En fin de partie : « Top Sieger » (le plus de points de Cœur pris).
- **Knockback** : celui de Bed Wars (profil verrouillé `hypixel-approx-v1`), boules de feu et TNT avec les valeurs existantes ([[Knockback et combat]], [[Boules de feu et TNT]]). Aucune valeur nouvelle.

## Formats et branchement
- Modes `protect-our-base-1v1`, `-2v2`, `-3v3`, `-4v4`, deux équipes (rouge, bleu), genre `PROTECT_OUR_BASE`, **pas classé** (pas de Ranked), dans la catégorie **Bedwars Modes** du lobby (id `ranked`, groupe `protect-our-base`, icône bloc de fer), le 2v2 aussi dans Double ; accepté par `/forcestart`. Pas dans les Duels : la catégorie est pleine (le lobby refuse plus de 28 éléments par catégorie, un groupe compte pour un). Pas d'objet spécial (`objets-speciaux`) : l'Architecte joue ce rôle.
- Stats sous l'id de chaque mode : kills, final kills, victoires, « lits » = Cœurs détruits.
- Section `protect-our-base:` du `config.yml` de RagoBedwars (lue par `ProtectOurBaseRules`, bornes vérifiées) : `fortification-secondes` (90), `forge-fortification` (2), `coeur-pv-base` (2), `coeur-pv-par-joueur` (1), `blindage-pv` (2), `reparation-secondes` (45), `reparation-calme-secondes` (20), `alerte-secondes` (4), `usure-minutes` (30), `usure-secondes` (60), `evenements:` (`diamant-2` 7, `emeraude-2` 12, `diamant-3` 17, `emeraude-3` 22, `fin-des-lits` 40, `fin-de-partie` 50, en minutes).

## La map : Rago Bastion (`RagoBastion`)
Faite par le plugin à la première partie (`BastionMap`), comme Rago Moorings ou Rago Haven ; environ **35 500 blocs**, symétrique par demi-tour (rouge à l'ouest, bleu à l'est). Rendus (vue de dessus et isométrique) envoyés à Abel le 21/12 ; ils ne sont pas dans le dépôt.
- **Deux Bastions** : une île entourée de **remparts** en briques de pierre (3 de haut, créneaux), quatre **tours** de 5 × 5 aux coins avec échelles et drapeaux de laine, des **portes** (2 de haut) devant, derrière et sur les côtés, des **meurtrières** en barreaux de fer. Dans la cour : le spawn sur la laine de l'équipe, la forge derrière, la boutique à gauche, les upgrades à droite, l'Architecte derrière la forge, des jardins.
- **Le Sanctuaire** au fond : la balise du Cœur sur une base 3 × 3 de fer, quatre piliers de quartz et un toit avec une vitre teintée de la couleur de l'équipe (le faisceau est rouge ou bleu).
- **La Mine** de chaque équipe (diamants, dans son territoire), une **Ruine** (tour en ruine avec échelle), et au milieu le **Forum**, plus haut, avec les deux générateurs d'émeraudes, un obélisque de quartz et des lanternes de prismarine.
- Limite de construction 22 blocs au-dessus du sol, vide 24 blocs en dessous.
