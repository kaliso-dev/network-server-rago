---
type: fonctionnalité
tags: [red-rover, 3-players, 1v2]
maj: 2026-12-12
code: game/rago-game-model (RedRoverRotation, LoneRotation, PairRotation, TeamRounds), bukkit/rago-practice (RedRover, RedRoverTurns, Duel.asRedRover, BlockFight, BlockFightTurns), bukkit/rago-bedwars (RedRoverTopBridgeGame, RedRoverTopBedFightGame, LoneTurns, PairTurns, TopBridgeRotationGame, TopBedFightLoneGame)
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

Réglages communs dans `red-rover:` du `config.yml` de RagoPractice (RagoBedwars les lit là) : `variante` `points` (premier à `points-pour-gagner` 1v1 gagnés, 3) ou `elimination` ; `reste` `gagnant` ou `perdant` (qui reste pour le 1v1 suivant) ; `secondes-par-1v1` 90 (au bout, le plus de coups gagne). Celui qui quitte est éliminé. À la fin : **top 3** (« 1st - Alice - 3 1v1 won »), calculé par `RedRoverRotation.top`. Kits : ceux du block edit, du block placement 1v1 et du Top Bridge 1v1 rangés par le joueur (`kit-de:`) ; celui du Top Bridge 1v1 a 10 laines depuis le 12/12 (PR #119). Valeurs **à régler avec Sofiene**. [[RagoBot]] peut être le 3e joueur.

## La catégorie 3 Players (plan 6.6)
`trois-joueurs`, **dans la boussole seulement, sans PNJ** (choix du 21/11), sur la ligne du haut. Elle n'a pas de modes à elle : par `aussi:` elle montre Red Rover, Bed fight 1v2, Top BedFight 1v2, Block Placement 1v2, Block placement Rotation 2v2, Top Bridge Rotation 2v2, Bed Break Simulator 1v2, Invis practice 1v2 et Clutch scenario 1v2 (PR #72 et #73 pour les nouveaux) ([[Bed Wars]], [[Duels]]). Ces modes restent dans leur catégorie et y gardent leurs stats. Son nom, son slogan et sa description sont **à confirmer** (README de RagoLobby).

## Modes « 2v2 à 3 » (29/11) : choix d'Abel, fusionnés et installés (pas encore essayés en jeu)
Abel, 29/11 : « Les party a 3 joueurs ils veulent avoir du Fun a 3 mais surtout s'entrainer et pouvoir jouer dans des mods 2v2 a 3 [...] focus toi sur les mods les plus aimés (block placement bedfight, pvp, top fight) ». Sept modes lui ont été proposés. Sa réponse : « Integre les tous sauf Red Rover Boxing. Sumo 1v2 et Boxing 1v2. On oublie c'est 3 mods ». Pour **Juggernaut**, il a demandé une explication ; elle lui a été donnée. Il n'a pas encore dit s'il le veut ([[Questions ouvertes]]).

**Idée commune : la rotation.** Dans un 1v2, le joueur seul n'est plus tiré au hasard : quand chacun des trois peut être seul (une party de 3, ou trois inconnus), **chacun est seul à son tour**, avec un classement individuel à la fin (top 3). Une party de 2 avec un inconnu fait une seule partie, et l'inconnu est seul. Le tirage est `LoneRotation.order` (game-model). Qui quitte une partie à manches la termine sur les points, et il perd.

**Toutes les valeurs ci-dessous sont des valeurs de départ, à régler en jeu avec Abel.** Elles sont dans les `config.yml`, sans valeur de recul.

| Mode | id | Plugin | Principe | Réglages (départ) | PR |
|---|---|---|---|---|---|
| **Bed Fight 1v2 en rotation** | `bed-fight-1v2` | RagoBedwars | Le Bed fight 1v2, en 3 parties, chacun seul une fois ; le seul a le meilleur stuff (`stuff-ameliore`). | `rotation-1v2` : `manches-bed-fight` 3, `points-seul` 2, `points-duo` 1 (points d'une manche gagnée) | #72 |
| **Top BedFight 1v2 « en tenaille »** | `top-bed-fight-1v2` | RagoBedwars | Sur le pont de TopBedFight, le seul part du **milieu**, les deux autres arrivent chacun d'un bout. Ce sont des manches d'une vie, chacun seul à son tour, avec le meilleur stuff. | `rotation-1v2.manches-top-bed-fight` 6 ; mêmes points | #72 |
| **Red Rover Top BedFight** | `red-rover-top-bed-fight` | RagoBedwars | Red Rover Top Bridge, chaque 1v1 joué en Top BedFight sur la map TopBedFight. | `red-rover.points-par-1v1-top-bed-fight` 1 (RagoPractice) | #72 |
| **Block Placement 1v2** | `block-fight-1v2` | RagoPractice (hôte du Block placement 2v2) | Le seul (rouge) vise un objectif plus court ; le duo (bleu) partage un score jusqu'à l'objectif habituel. Chacun est seul à son tour, et la map est remise pour chaque manche. | `block-fight-1v2` : `objectif-seul` 50 (le duo 100), `manches` 3, `points-seul` 2, `points-duo` 1 | #73 |
| **Block placement Rotation 2v2** | `block-fight-rotation-2v2` | RagoPractice | La party de 3 invite [[RagoBot]] : vrai 2v2, les équipes changent à chaque manche (chacun joue avec chacun des trois autres). Une manche gagnée vaut +1 à ses deux gagnants ; le plus de manches gagnées gagne. | `block-fight-rotation-2v2.manches` 3 | #73 |
| **Top Bridge Rotation 2v2** | `top-bridge-rotation-2v2` | RagoBedwars | La même rotation, sur les 20 maps de Top Bridge 2v2, en manches d'une vie. | `rotation-2v2.manches-top-bridge` 6 (chaque paire deux fois) | #73 |

Les six modes sont montrés par la catégorie **3 Players** (`aussi:`) et restent dans leur groupe. Block Placement : 1v1, 2v2, 1v2, Rotation. Top Bridge : 1v1, 2v2, Rotation. Pour les deux Rotation 2v2, une party de 3 sans RagoBot reçoit « /p invite RagoBot first ». À chaque manche, le lobby apprend les nouvelles équipes par `LobbyService.teamsChanged`, pour que RagoBot vise les bons adversaires.

**À VÉRIFIER en jeu :** le milieu du pont de TopBedFight est-il un spawn sûr pour le joueur seul ?

Abandonnés le 29/11 (Abel) : Red Rover Boxing, Sumo 1v2, Boxing 1v2 ([[Décisions]]). Déjà couverts, donc pas reproposés : attaquer seul un lit défendu par deux (Bed Break Simulator 1v2, Invis practice 1v2) et le clutch sans lit contre deux (Clutch scenario 1v2).

**Juggernaut** (proposé à Abel le 29/11 ; sa réponse : « Code Juggernaut a la toute fin ») : **fusionné (PR #75) et installé** (serveur arrêté), pas encore essayé en jeu. Codé comme la proposition qu'il a reçue : un joueur seul, le Juggernaut, affronte les deux autres ; seul lui marque ; celui qui le fait tomber prend sa place.
- **Mode** `juggernaut` (une équipe de 3 du lobby, format 1v2), dans le groupe Block Placement des Duels et dans 3 Players après Chase (icône laine rouge). Joué par l'hôte du Block placement 2v2, sur ses maps (BlockPlacement map 1, 2 et 4) : le Juggernaut part du départ rouge, les deux autres du bleu.
- **Stuff** : le kit du Block placement pour tous (arrangé par chacun dans l'éditeur de kit). Le Juggernaut, tiré au sort au départ, a son nom et son armure de cuir en rouge et une **épée en pierre** : le meilleur stuff du Bed Fight 1v2 (`stuff-ameliore` : armure 2, du fer, déjà dans le kit du Block placement, et épée en pierre). Comme au Block placement, un coup ne fait aucun dégât, seulement son recul : l'épée le distingue sans changer le combat. Le recul est celui du serveur, aucune valeur nouvelle.
- **Points** : seul le Juggernaut marque : +1 par coup, +10 quand un des deux tombe dans le vide. Celui qui l'a touché en dernier avant sa chute dans le vide prend sa place, là où il est, avec ses blocs ; si personne ne l'a touché, tirage entre les deux. L'ancien Juggernaut repart du départ bleu avec le kit.
- **Fin** : premier à `juggernaut.objectif` (100) ; sinon, au bout de `juggernaut.minutes` (10), le plus de points gagne ; tous à égalité, égalité ; celui qui part perd.
- Réglages `juggernaut:` du `config.yml` de RagoPractice (objectif de 10 à 500, minutes de 1 à 60) : **valeurs de départ, À VÉRIFIER en jeu avec Abel**, comme la map (Block placement ou Top Bridge, la question de la proposition).

**Chase** (idée d'Abel, 29/11) : **fusionné (PR #74) et installé** (serveur arrêté), pas encore essayé en jeu. Ses mots : « Ca ce passe dans une map double en bedwars [...] 2 joueur dans la meme équipe [...] contre 1 joueur tout seul [...] les 3 joueurs sont en final kill [...] le but tuer la team adverse. » Ses réponses : « 1. Oui limite de temps de 3 minutes, la personne solo gagne. 2. Cisaille pas de pioche ni de hache 3. Oui ».
- **Mode** `chase-1v2` (une équipe de 3 du lobby, format 1v2), dans les Bedwars Modes (icône plastron en diamant) et dans 3 Players après Block Placement 1v2.
- **Map** : les maps Bedwars à 8 équipes (« map double » : celles de First Rush, d'Acropolis à Nebuc). La partie garde sa map ; à chaque manche, la map est remise comme au départ et une base est tirée au sort : le duo part de son spawn, le seul **5 blocs devant** (vers où regarde le spawn ; sinon le premier bloc plus près où l'on tient debout).
- **Une vie** : tous les lits de la map sont enlevés ; ni forge, ni shop, ni amélioration. Le seul gagne la manche s'il tue les deux **ou s'il est encore en vie au bout de 3 minutes** ; le duo, s'il le tue.
- **Stuff** (le même pour tous) : épée en fer Sharpness I, cisailles, 2 × 64 laines, 3 fireballs, 2 gapples, une potion de jump, une ender pearl ; Protection IV ; armure en diamant pour le seul, en fer pour le duo.
- **Départ** : pendant le compte à rebours et la **première seconde**, personne ne lance, ne mange ni ne boit rien (les blocs, l'épée et les cisailles marchent).
- **Manches** : chacun est seul à son tour (3 manches) ; une manche gagnée seul vaut 2 points, gagnée à deux 1 chacun ; le plus de points gagne.
- Réglages `chase:` du `config.yml` de RagoBedwars (manches, points, secondes, avance, objets-bloques-secondes, armures, protection, tranchant, objets) : **valeurs de départ à régler en jeu avec Abel**, surtout les quantités (blocs, fireballs, gapples). Le recul est celui du serveur, aucune valeur nouvelle.

Voir aussi [[Boussole et menus]], [[Party, amis et messages]].
