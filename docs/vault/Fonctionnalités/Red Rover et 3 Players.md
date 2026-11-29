---
type: fonctionnalité
tags: [red-rover, 3-players, 1v2]
maj: 2026-11-29
code: game/rago-game-model (RedRoverRotation), bukkit/rago-practice (RedRover, RedRoverTurns, Duel.asRedRover), bukkit/rago-bedwars (RedRoverTopBridgeGame)
---
# Red Rover et 3 Players

Deux choses pour jouer **à trois** (plan 6.5 et 6.6). Détail : `bukkit/rago-practice/README.md` (« Red Rover »). Retour à [[Catalogue des modes]].

## Red Rover (plan 6.5, « solution 1 »)
Trois joueurs (une party de 3 ou la file) en **1v1 chacun leur tour** ; celui qui attend regarde en spectateur. Chaque 1v1 est une manche du mode, une seconde de décompte entre deux, la map reste comme elle a été construite. Les quatre modes sont un seul objet **Red Rover** (un groupe) :

| Mode (id) | Plugin | Un 1v1 se gagne… |
|---|---|---|
| Red Rover Sumo (`red-rover-sumo`) | RagoPractice | le premier qui tombe perd (maps du sumo) |
| Red Rover Block Edit (`red-rover-block-edit`) | RagoPractice | un edit propre au mur de laine (cage en blocs barrière depuis le 28/11, comme le Block edit : PR #55) |
| Red Rover Block Placement (`red-rover-block-placement`) | RagoPractice | premier à `points-par-1v1-block-placement` (10) points (coup +1, vide +10) |
| Red Rover Top Bridge (`red-rover-top-bridge`) | RagoBedwars | premier à `points-par-1v1-top-bridge` manches d'une vie (1) |

Réglages communs dans `red-rover:` du `config.yml` de RagoPractice (RagoBedwars les lit là) : `variante` `points` (premier à `points-pour-gagner` 1v1 gagnés, 3) ou `elimination` ; `reste` `gagnant` ou `perdant` (qui reste pour le 1v1 suivant) ; `secondes-par-1v1` 90 (au bout, le plus de coups gagne). Celui qui quitte est éliminé. À la fin : **top 3** (« 1st - Alice - 3 1v1 won »), calculé par `RedRoverRotation.top`. Kits : ceux du block edit, du block placement 1v1 et du Top Bridge 1v1 rangés par le joueur (`kit-de:`). Valeurs **à régler avec Sofiene**. [[RagoBot]] peut être le 3e joueur.

## La catégorie 3 Players (plan 6.6)
`trois-joueurs`, **dans la boussole seulement, sans PNJ** (choix du 21/11), sur la ligne du haut. Elle n'a pas de modes à elle : par `aussi:` elle montre Red Rover, Bed Break Simulator 1v2, Invis practice 1v2, Clutch scenario 1v2 et Bed fight 1v2 ([[Bed Wars]], [[Duels]]). Ces modes restent dans leur catégorie et y gardent leurs stats. Son nom, son slogan et sa description sont **à confirmer** (README de RagoLobby).

## Proposition du 29/11 : des modes « 2v2 à 3 » (en attente d'Abel)
Abel, 29/11 : « Les party a 3 joueurs ils veulent avoir du Fun a 3 mais surtout s'entrainer et pouvoir jouer dans des mods 2v2 a 3 [...] soit en 1v2 soit en Red Rover et tu peux aussi inventer de nouveau mod. Mais focus toi sur les mods les plus aimés (block placement bedfight, pvp, top fight) ». **Rien n'est codé** ; l'ordre, l'équilibrage et toutes les valeurs sont **à décider avec Abel** (aucune valeur de recul inventée).

**Idée de base : la rotation.** Un 2v2 fait vivre deux situations : être à deux sur un adversaire, et rester seul contre deux quand le coéquipier meurt. Un 1v2 entraîne exactement les deux. Pour que ce soit juste, le joueur seul n'est plus tiré au hasard (ce que fait Bed fight 1v2 aujourd'hui) : **chacun est seul à son tour** (3 manches, ou 6), avec un classement individuel à la fin (top 3, comme Red Rover). Pour équilibrer le seul, trois leviers au choix d'Abel : un meilleur stuff (existe : `stuff-ameliore`), des points qui comptent double, ou un objectif plus court.

| # | Mode proposé | Base | Principe | Travail |
|---|---|---|---|---|
| 1 | **Rotation 2v2 avec RagoBot** | Block placement 2v2, Top Bridge 2v2 | La party de 3 invite [[RagoBot]] et joue un **vrai 2v2** ; les équipes changent à chaque manche : A + bot contre B + C, puis B + bot contre A + C, puis C + bot contre A + B. Chacun joue avec chacun ; score individuel = manches gagnées. | Rotation des équipes ; RagoBot joue déjà ces deux modes. Bed fight 2v2 : il faudrait apprendre le lit à RagoBot. |
| 2 | **Block Placement 1v2** | Block placement (Minemen) | Coup +1, vide 10 ; le duo partage un score, le seul a un objectif plus court ; chacun seul à son tour ; une manche gagnée en seul compte plus. | Nouveau mode RagoPractice, maps du block placement. |
| 3 | **Top BedFight 1v2 « en tenaille »** | Top BedFight | Sur le pont du haut de Bed fight, le seul part du milieu, le duo arrive des deux bouts ; manches d'une vie : le seul gagne en tuant les deux, le duo en le tuant. | Nouveau mode RagoBedwars, map existante. |
| 4 | **Bed Fight 1v2 en rotation** | Bed fight 1v2 | Le Bed fight 1v2 actuel, mais 3 parties, chacun seul une fois. | Peu de code. |
| 5 | **Red Rover Top BedFight** et **Red Rover Boxing** | Groupe Red Rover | Deux modes de plus dans Red Rover : 1v1 chacun son tour, manches d'une vie (Top BedFight) ou premier à N coups (Boxing). | Peu de code (comme Red Rover Top Bridge). |
| 6 | **Sumo 1v2** et **Boxing 1v2** | Sumo, Boxing | Sumo en manches d'une vie (rapide) ; Boxing : le duo partage le compteur, le seul vise moins de coups. | Nouveaux modes RagoPractice. |
| 7 | **Juggernaut** (nouveau) | Block placement ou Top Bridge, puis Boxing | Un seul contre deux, mais le rôle change en jeu : celui qui fait tomber ou tue le seul devient le seul ; on ne marque qu'en étant le seul (avec le meilleur stuff). Les deux autres s'allient contre lui, puis se battent pour la place. Premier à N points. | Nouveau jeu. |

Déjà couvert, pas reproposé : attaquer seul un lit défendu par deux (Bed Break Simulator 1v2, Invis practice 1v2), clutch sans lit contre deux (Clutch scenario 1v2).

Ordre proposé : 1, 2, 3, puis 4, 5, 7, 6. Questions posées à Abel le 29/11 : lesquels d'abord ; quel levier pour le seul ; 3 ou 6 manches ([[Questions ouvertes]]).

Voir aussi [[Boussole et menus]], [[Party, amis et messages]].
