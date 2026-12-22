---
type: technique
tags: [maps, mondes, bedwars.yml]
maj: 2026-12-22
code: bukkit/rago-bedwars (MapCommands, BedwarsMap, MapStore, Instances), bukkit/rago-practice (MapFinder, MapCopy, MapParts), tools/bedwars-maps, tools/build-tools
---
# Maps et mondes

**Les maps d'Abel ne sont pas dans le dépôt** : elles sont dans le dossier des mondes du [[Serveur de test]] (`C:\Users\rgabe\Rago\mondes`, sur le PC d'Abel) : maps d'Hypixel, maps construites ou reçues. Les réglages de maps en jeu (`/bw…`) sont faits par Abel. **Les maps générées** (partie plus bas) sont écrites par le code de RagoBedwars. Retour à [[Reprendre le développement]].

## Les mondes du serveur
- `lobby` (le lobby, avec `spawn.yml` et `points.yml`), `world` (monde plat du test de knockback), `arenes` (les plateformes du practice, refait à chaque démarrage : `rago-arenas.txt`), `rago_replays` (replays de duels, effacé à chaque démarrage : `rago-replays.txt`), `bw-demo` (map de démo créée par RagoBedwars si elle manque, puis gardée), `bw_<map>_<n>` (copies des parties de Bed Wars, supprimées à l'arrêt, ou au démarrage suivant après un arrêt brutal : `rago-bedwars-copy.txt`), mondes de build de RagoBuildTools, et un dossier par map. Les trois mondes refaits sont reconnus au fichier que leur plugin pose dans leur dossier ; la PR #118 (10/12, pas encore installée) les laisse hors des sauvegardes du lanceur ([[Serveur de test]]).
- Une map doit venir de Minecraft 1.8 à 1.12 (`/monde import` refuse 1.13+). Les `.schem` (WorldEdit 7) ne se chargent pas.

## Les maps attendues par les modes
| Usage | Maps |
|---|---|
| Ranked Bedwars, Invis practice, Top Bridge, 2017 Bedwars caché (20 maps RBW) | Antenna, Aquarium, Archway, Artemis, Boletum, Carapace, Catalyst, Chained, Eastwood, Extinction, Invasion, Katsu, Lectus, Obelisk, Paladin, Planet98, Rise, Stonekeep, Swashbuckle, Treenan (chacune avec sa `hauteur-max` de la file) |
| RBW Sky Rise, Clutch Scenario | SkyRise (`hauteur-min: 63`) ; Clutch Scenario aussi Archway |
| First Rush | Acropolis, Ambush, Aqil, Cascade, Crogorm, Frosted, Gelato, Lighthouse, Lotus, Nebuc (spawns corrigés sur Nebuc et Gelato le 21/11 ; sur les autres, pas encore posés : à faire par Abel, 26/11) |
| Bed Break Simulator | Archway, Invasion (escalier et plateforme `bed-break:`) |
| Attack and Defense | BioHazard (`attaquants:`) |
| FFA, Lobby Fight, FFA Archway, salle d'attente privée | ArchwayFFA (`salle-attente: {centre: {x: 0.5, z: 0.5}, y: 117, rayon: 11.5}`) ; c'est la seule map qui a une `salle-attente:` (26/11) : à poser par Abel sur chaque map de Bedwars Normal ([[Parties privées]]) |
| Low Mid FFA Artemis (29/11) | **LowMidArtemisFFA** : la map d'Abel « Low Mid FFA Artemis » (son dossier `Artemis`, copié sous un autre nom : la map RBW `Artemis` existe déjà) ; le même monde qu'Artemis, plus 111 laines vertes et 108 rouges (ponts), 24 end stone et 28 verres (défenses des lits nord et sud) ; son `bedwars.yml` écrit à la main : équipes rouge (nord) et verte (sud) reprises d'Artemis, 4 diamants, `apparitions:` Mid (les 2 générateurs à émeraude du milieu, en diagonale), Diamond (2), Base (rouge, verte) (Abel, 29/11, PR #71) ; plus d'`iles:` (blocs partout) |
| Top Bridge FFA | le top bridge d'Invasion |
| 2012 Bedwars (27/11) | **Bedwars2012** : la map « Rush » de Dono9999, adaptée (2 bases gardées, mid à émeraudes, 2 îles à diamants ; le lobby en redstone retiré), dans `C:\Users\rgabe\Rago\mondes\Bedwars2012` ; prête au démarrage du 28/11 (« Game world bw_Bedwars2012_1 ready ») ([[Bed Wars]]) |
| Bed Fight, Top BedFight | map Bed Fight du propriétaire |
| Block Method 1v1 (28/11) | **GodMethod1**, **GodMethod2**, **MapV2**, **MinemenBedFight** : les 4 maps d'Abel (« Map 1 God method », « Map 2 god Method », « Map 3 v 2 », « eu_minemen_club », dossier « Server Map/Nouvelle Map/Block Method 1v1 » de CapCut), deux îles face à face, chaque spawn sur le bloc de laine seul de sa base, ni forge ni shop (`block-method-1v1:` du `config.yml` de RagoBedwars) |
| CTF | CtfBridge et CtfCastle (construites par RagoBedwars si leur monde manque, puis gardées telles quelles ; à valider) |
| Rising Void (PR #89, 2/12) | **RisingVoid** : construite par RagoBedwars si son monde manque, puis gardée telle quelle (code `0338d4f`) ; un thème par hauteur depuis la PR #164 (fusionnée dans `main` le 22/12 : jardin, pierre, Nether ; installée le 22/12 à 15h59, l'ancien monde dans `sauvegarde-avant-maps-refresh-2-2026-12-22`) ; **Rago Grove** en 2e map (PR #152, branchée par la #157) |
| Les modes des 12/12 au 16/12 | une map générée par mode (partie suivante) |
| Practice | BlockClutchNew, **Double Block Ladder** (Block extend depuis le 28/11 au soir : map d'Abel, « map made by: galexz » ; remplace BlockClutchExtend, plus utilisée), KbDisplace, Block Edit Practice, Bridge Fight Plateform (Bridge fight 1v1 et 2v2 ; le FFA est fermé depuis le 27/11), Arena (l'arène verte), arènes Boxing Minemen 2022 (Cobble, Shy Guy, Redstone, Cave, Fishtank, Goku, Lollipop, Pokemon), sumo (Ponsen, Fort Royale, White Crystal, Space Mine, Sumo), maps de block placement (`block-fight.cartes`), map du ladder de lavy, Ultimate Block-In Practice (Block in) |
| Hypixel Bow Practice (28/11) | **BowPractice**, la map d'Abel (section `bow-practice`), copiée une fois dans `arenes` : « Copied for Hypixel Bow Practice from the map "BowPractice": 5923 blocks » au démarrage du 28/11 ; les marqueurs de la map (blocs d'or, de diamant, d'émeraude des 3 niveaux) remplacés par laine, herbe, terre et andésite sur le PC d'Abel ([[Entraînements]]) |
| Block in, niveau RBW defense (28/11) | **Block In Practice RBW**, la map d'Abel (section `block-in.rbw`), copiée une fois à côté de l'île du Block in : « Copied for the RBW level of the block in from the map "Block In Practice RBW": 1374 blocks » au démarrage du 28/11 ([[Entraînements]]) |

Une map absente est sautée (la console le dit). Une map sert à un mode si elle a au moins autant d'équipes complètes (spawn, lit, générateur, shop).

## Les maps générées par le plugin
**Comment elles naissent.** Une classe `…Map` écrit le plan de la map (`CtfMaps.Plan`) et ses points (`layout`).
- Au démarrage, `RagoBedwars.ctfMap` construit le monde (vide, `VoidGenerator`) s'il n'existe pas encore, **seulement si un mode du `config.yml` joue cette map** (`settings.playsMap`). Puis il écrit son `bedwars.yml`.
- `MapStore.ownModesOnly` les garde à leurs propres modes : un mode sans liste de maps ne les prend jamais.

**Elles sont toutes dans la pile #145** (CONFIRMÉ, code lu le 21/12) :

| Map | Modes |
|---|---|
| CtfBridge, CtfCastle | CTF |
| RisingVoid | Rising Void |
| TowerFast | Tower Fast |
| RagoAtlas | Battle Royale |
| RagoWilds | Bed Hunt |
| RagoSkyway | Bridge Race |
| RagoRailway | Rail Rush |
| RagoQuarry | Emerald Rush+ |
| RagoBlaze | Fireball Royale |
| RagoKasbah | Breach |
| RagoArsenal, RagoReef | Pick & Ban Bed Fight |
| RagoClaim | Sky Claim |
| RagoHaven | Living Bed |
| RagoMoorings | Chained |
| RagoFrontier | Rail Rush (PR #174, ouverte le 22/12 ; ajouter `RagoFrontier` aux lignes `rail-rush-2v2` et `rail-rush-4v4` du `config.yml` du serveur) |
| RagoPalazzo | Breach (PR #173, ouverte le 22/12 ; ajouter `RagoPalazzo` aux lignes `breach-2v2`, `breach-3v3` et `breach-4v4` du `config.yml` du serveur) |
| RagoGalleons | Chained (PR #171, ouverte le 22/12 ; ajouter `RagoGalleons` aux lignes `chained-2v2` et `chained-3v3` du `config.yml` du serveur) |
| RagoBastion | Protect Our Base (PR #150) |

Le nombre de blocs et le constat de chaque map sont dans [[Refonte des maps et modes]].

**Rago Bastion** (`RagoBastion`, `BastionMap`, environ 35 500 blocs) est la map de [[Protect Our Base]] : deux Bastions à remparts et tours, un Sanctuaire avec la balise du Cœur, une Mine de diamants par équipe, une Ruine, le Forum des émeraudes au milieu (IMPLÉMENTÉ, PR #150, 22/12) ; construite au démarrage par `RagoBedwars.ctfMap`, gardée à ses modes par `MapStore.ownModesOnly`.

**Onze nouvelles maps générées** (IMPLÉMENTÉ, 21 et 22/12 ; dans la branche de la #47 depuis le 22/12), **branchées dans leurs modes par la PR #157** (fusionnée dans `main` le 22/12, `74174ab` ; installée sur le serveur de test le 22/12 à 15h05, les 11 maps faites par le plugin au démarrage) :
- 5 de Bed Fight, Rago Sakura, Rago Mesa, Rago Tundra, Rago Jungle et Rago Inferno (PR #146) ;
- Rago Olympus, 2e map de Fireball Royale (PR #151) ;
- Rago Grove, 2e map de Rising Void (PR #152) ;
- Rago Skyport, 2e map d'Emerald Rush+ (PR #153) ;
- Rago Foundry, 2e map de Living Bed (PR #154) ;
- Rago Atlantis, 2e map de Tower Fast (PR #155) ;
- Rago Moonbase, 2e map de CTF Bridge (PR #156).

Chaque mode garde sa map d'avant en premier ; avec deux maps ou plus, le joueur choisit dans la file (`/queue <mode> <map>` ou le menu), ou prend une map au hasard. Le plugin construit les onze mondes au premier démarrage qui les liste (une ligne `Map Rago… created by the plugin` chacune), puis les garde. `RedoMapsWiringTest` vérifie le branchement. Rago Olympus a les points de Rago Blaze, Rago Grove le cadre de `RisingVoidMap`, Rago Skyport les points de Rago Quarry, Rago Foundry ceux d'une map de Bed Wars à 2 équipes (les mesures de Rago Haven), Rago Atlantis les piscines et les murs de toiles de la map TowerFast (`TowerFastMap.overPool`, `inPool` et `wallWeb`), Rago Moonbase les mesures de CtfBridge sans autre argile que le pont (l'argile de la map casse en CTF Bridge) : les jeux actuels les jouent tels quels.

**Les règles des mondes de jeu** (`Instances`) coupent le cycle du jour, les monstres, le feu et le grief. Les ticks aléatoires (`randomTickSpeed`) restent, mais `BedwarsHost` annule dans les mondes de jeu ce qu'ils changent aux maps : l'herbe qui devient de la terre et la glace qui fond (`onFade`), les lianes et les champignons qui s'étendent (`onSpread`), les feuilles qui tombent (`onLeavesDecay`), la neige et la glace qui se forment (`onForm`). Seule la pousse (cactus, canne à sucre, cultures) n'est pas annulée ; aucune nouvelle map n'en a (CONFIRMÉ, code lu le 22/12).

**`MapKit`** (PR #146) sert à faire des maps façon Hypixel : îles avec un dessous de terre et de roche, sols mélangés, décor hors des voies. **`QuarterTurn`** (PR #151) pose chaque bloc sur les 4 côtés d'une map tournés d'un quart de tour (lits, échelles, escaliers, bûches et piliers tournés avec), comme `HalfTurn` pour 2 côtés.

**Les voir sans serveur** : `tools/map-render` fait une vue de dessus et une vue isométrique de chaque map générée, à partir du test `MapDumpTest` ([[Code des outils]]).

## Régler une map de Bed Wars
`/bw` (`rago.bedwars.admin`) écrit le `bedwars.yml` du dossier de la map : `/monde import <map>`, `/bw edit <map>`, puis par équipe `spawn`, `bed`, `generator`, `shop`, `upgrades` ; `diamond`, `emerald`, `spectators`, `height`, `void`, `floor`, `lobbyfight`, `info`, `enable`. Clés en plus à la main : `retirer:` (blocs enlevés de chaque copie, ex. la plateforme de laine d'Antenna), `attaquants:`, `bed-break:`, `iles:`, `apparitions:`, `classement:`, `hauteur-max`, `hauteur-min`.
**`tools/bedwars-maps`** (Python, numpy/scipy/pillow) trouve tout seul ces points sur une map d'Hypixel et écrit le `bedwars.yml` (`bwsetup.py`, `runall.py`) ; essayé sur 54 maps solo/doubles et 4 équipes. Reste à vérifier en jeu.

## Décor du lobby
Le 29/11, un décor (127 971 blocs) a été posé autour du lobby, dans l'air seulement ; sauvegarde d'avant et outil de retour en arrière : `sauvegarde-avant-decor-lobby-2026-11-29` ([[Lobby]]). Le 29/11 à 19h59, il est remplacé par le **lobby v2** (seulement l'île, tours de y 1 à 252, anges, nuages, brouillard ; 1 055 804 blocs posés, 184 042 enlevés) ; sauvegarde `sauvegarde-avant-lobby-v2-2026-11-29`. Monde `lobby` : distance de vue 10 (`spigot.yml`), `hauteur-vide` 40.

## Copies
`parties-max: 8` copies en même temps ; une copie libre d'une autre map est retirée pour faire de la place ; la première copie se fait quelques secondes après le démarrage. Les practice copient des morceaux de maps dans `arenes` (`MapCopy`, `MapParts`).
