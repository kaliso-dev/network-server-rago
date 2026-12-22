---
type: plan
tags: [maps, modes, hypixel, minemen, bed-fight, plan]
maj: 2026-12-22
code: bukkit/rago-bedwars (MapKit, QuarterTurn, RagoSakuraMap, RagoMesaMap, RagoTundraMap, RagoJungleMap, RagoInfernoMap, RagoOlympusMap, RagoGroveMap, BedFightMapsTest, RagoOlympusMapTest, RagoGroveMapTest, MapDumpTest, RedoMapsWiringTest), tools/map-render
---
# Refonte des maps et des modes

Demande d'Abel, 21/12 (fil Rago Hub HUB-906f9a « Maps et modes ») : « Améliore toutes les maps, crée des maps de fou en t'inspirant de Minemen et Hypixel. Améliore les modes et les possibilités. » Il a laissé le fil libre, sans validation attendue. Retour à [[Projet]]. Voir aussi [[Maps et mondes]], [[Catalogue des modes]], [[Analyse face à Minemen et Hypixel]].

**Périmètre**
- **Concerné** : les maps **générées par le code** du plugin, et les modes.
- **Pas concerné** :
  - les maps construites à la main par Abel (mondes sur son PC), sauf s'il le demande ;
  - le mode « Protect Our Base », fait par un autre fil cloud (HUB-3bd07c).

**Deux phases**
- **Phase 1** (faite le 21/12) : inventaire, rendus, recherche, ce plan, et trois nouvelles maps de Bed Fight dans de nouveaux fichiers. Elles sont dans la **PR #146**, branchées sur aucun mode.
- **Phase 2** (signal du Chef reçu le 22/12) : brancher les nouvelles maps (fait : **PR #157**), puis améliorer les maps et les modes existants, une petite PR par sujet. Les scripts `install_configs_*.py` sont sur le PC d'Abel, pas dans le dépôt : chaque PR donne les lignes de `config.yml` à installer.

## 1. Inventaire (pile #145, 21/12)
### Les maps générées
Les rendus (vue de dessus et vue isométrique) ont été envoyés à Abel le 21/12. On les refait avec `tools/map-render` ([[Code des outils]]).

| Map (monde) | Modes | Blocs | Constat sur les rendus du 21/12 |
|---|---|---|---|
| CtfBridge | ctf-bridge-1v1, 2v2 (Fun) | 2 025 | très pauvre : deux bases de quartz et une ligne d'argile (refaite par la PR #162 : 4 777 blocs) |
| CtfCastle | ctf-castle-2v2, 4v4 (Fun) | 15 201 | châteaux gris unis |
| RisingVoid | rising-void-1v1, 2v2, 1v1v1v1 | 1 921 | blanche et géométrique, sans thème |
| TowerFast | tower-fast-1v1, 2v2 | 3 495 | grès plat |
| RagoAtlas | battle-royale-solo, duo | 176 412 | correcte ; îles plates en disques, peu de décor |
| RagoWilds | bed-hunt-1v1, 2v2 | 71 458 | grand anneau de falaises, correct |
| RagoSkyway | bridge-race | 13 198 | îles à thème, correct |
| RagoRailway | rail-rush-2v2, 4v4 | 7 321 | grise |
| RagoClaim | sky-claim-2v2, 4v4 | 4 215 | maigre (le vide doit rester ouvert) |
| RagoHaven | living-bed-3v3, 4v4 | 23 563 | la plus proche d'Hypixel (dessous rocheux) |
| RagoQuarry | emerald-rush-1v1, 2v2, 3v3 | 12 474 | correcte |
| RagoBlaze | fireball-royale-1v1, 2v2, 1v1v1v1, 8 | 8 233 | cadres d'îles fins et plats, petit milieu |
| RagoKasbah | breach-2v2, 3v3, 4v4 | 8 324 | cadre de grès, plat |
| RagoArsenal | pick-ban-bed-fight-1v1, 2v2 | 2 912 | gris uni, plat, dessous fins |
| RagoReef | pick-ban-bed-fight-1v1, 2v2 | 2 294 | plate, unie |
| RagoMoorings | chained-2v2, 3v3 | 4 745 | beau thème de port |
| **RagoSakura** (nouvelle) | aucun encore (PR #146) | 7 369 | jardin japonais, pagode |
| **RagoMesa** (nouvelle) | aucun encore (PR #146) | 7 223 | canyon, arche de roche |
| **RagoTundra** (nouvelle) | aucun encore (PR #146) | 6 853 | neige, flèche de glace |
| **RagoJungle** (nouvelle, 22/12) | aucun encore (PR #146) | 8 293 | jungle, temple à degrés |
| **RagoInferno** (nouvelle, 22/12) | aucun encore (PR #146) | 7 055 | Nether, tour de forteresse |
| **RagoOlympus** (nouvelle, 22/12) | aucun encore (PR #151), pour Fireball Royale | 16 278 | temple dans le ciel, 8 terrasses |
| **RagoGrove** (nouvelle, 22/12) | aucun encore (PR #152), pour Rising Void | 2 814 | arbre géant |
| **RagoSkyport** (nouvelle, 22/12) | aucun encore (PR #153), pour Emerald Rush+ | 7 339 | dirigeables, port volant |
| **RagoFoundry** (nouvelle, 22/12) | aucun encore (PR #154), pour Living Bed | 14 217 | usines de briques, machine |
| **RagoAtlantis** (nouvelle, 22/12) | aucun encore (PR #155), pour Tower Fast | 5 647 | cité de prismarine et de marbre |
| **RagoMoonbase** (nouvelle, 22/12) | aucun encore (PR #156), pour CTF Bridge | 7 053 | bases sur la Lune, la Terre sous le vide |

RagoPractice génère aussi des parcours et des plateformes, non rendus le 21/12 :
- les parcours de Battle Rush+ (`BattleRushCourse`), de MLG Rush+ (`MlgRushCourse`), de Pillar Race (`PillarRaceCourse`) et de Parkour Duel (`ParkourCourse`) ;
- l'arène de Snowball Spleef ;
- les plateformes de secours (sumo, block fight, block arena).

### Les modes
**159 modes dans le lobby**, dont 21 cachés :

| Catégorie | Modes |
|---|---|
| Classé | 9 |
| Ranked | 32 |
| Duels | 74 |
| 1 contre 3 | 1 |
| Arènes | 6 |
| Fun | 17 |
| Entraînement | 20 |

Les constats :
- **Les 13 modes de la famille Bed Fight jouent une seule map**, `BedFight` (la map d'Abel) : bed-fight-1v1, 2v2 et 1v2, swap-bed-fight-1v3, les 3 handicap, les 3 eco, rbw-roles-2v2 et 4v4, et ranked-bed-fight-1v1.
- Top Bed Fight et Red Rover Top Bed Fight jouent `TopBedFight` seule.
- Chaque mode à map générée n'a qu'une map. Seul Pick & Ban en a deux.

## 2. Ce qui fait une map d'Hypixel ou de Minemen (recherche du 21/12)
1. **Deux passes.** Une map grise d'abord, en pierre unie, pour tester les distances et les générateurs, puis le thème [BB]. Une même disposition peut recevoir plusieurs thèmes : Blitzen est Lighthouse en version Noël [NW].
2. **Les distances d'abord.** Chaque base est à la même distance du centre. En 2 équipes, la map est la même pour les deux côtés tournée d'un demi-tour.
3. **Des îles organiques.** Contour irrégulier, dessous fini et effilé, sol mélangé (2 ou 3 blocs et 1 ou 2 accents), plus foncé ou moussu en bas [TIPS].
4. **Un thème par map.** Il se voit par la palette, un monument au milieu et quelques objets répétés.
5. **Le milieu.** Un monument haut, sur deux niveaux, de taille petite à moyenne [OLD].
6. **Des voies dégagées.** Aucun décor sur les lignes entre une base et le milieu ; le décor va à l'arrière et sous les îles. Les gros décors qui cachent la vue sont détestés : dans un sondage de 2021 (49 réponses), 14 joueurs voulaient du petit décor qui ne gêne pas, 9 du décor, 4 aucun [POLL].
7. **Ni tapis, ni trous, ni hasard en jeu.** Hypixel a retiré les courants d'eau aléatoires de la map Atlantis de The Bridge [ATL].
8. **Les couleurs d'équipe seulement sur les bases.** Le terrain les évite.
9. **Les duels selon Minemen (saison 8).** Pas d'intérieurs, des plateformes plus grandes et mieux formées (de 5 à 16 blocs en Fireball Fight), moins de coins pour camper. Cette saison a ajouté 11 maps de Fireball Royale, 6 de Fireball Fight, 5 de NoDebuff et Boxing, 3 de Bed Fight, 2 de Bridges, 1 de Battle Rush et 1 de Pearl Fight [MS8].
10. **Les blocs de la 1.8 seulement.** Hypixel aussi : « limited 1.8 block palette » [OLD].
11. **Les distances du RBW.** Rushs de 32 à 48 blocs, milieu à environ 32, petit milieu [RBW].

Sources :
- **BB** : https://hypixel.net/threads/builder-blog-2-bed-wars-solo-doubles-level-design.3716125/
- **NW** : https://en.namu.wiki/w/%ED%95%98%EC%9D%B4%ED%94%BD%EC%85%80/Bed%20Wars/%EB%A7%B5
- **TIPS** : https://hypixel.net/threads/what-are-some-tips-to-make-a-bed-wars-map.2354528/
- **OLD** : https://hypixel.net/threads/old-vs-new-maps.4937120/
- **POLL** : https://hypixel.net/threads/bedwars-maps-layouts-verticality-decorations-communitys-opinion.3869156/
- **ATL** : https://hypixel.fandom.com/wiki/Atlantis_(The_Bridge)
- **MS8** : https://minemen.club/news/zy2
- **RBW** : https://hypixel.net/threads/bedwars-map-design-what-makes-a-good-map-for-sweating.3547800/

Le wiki d'Hypixel n'était pas joignable depuis le fil le 21/12 : ce qui en vient a été lu dans des extraits de recherche, à recouper.

## 3. Priorités
1. **Un pool de maps pour Bed Fight** (c'est ce qui change le plus pour les joueurs). Rago Sakura, Rago Mesa, Rago Tundra, Rago Jungle et Rago Inferno sont faites (PR #146). En phase 2, elles vont dans les 13 modes de la famille, à côté de `BedFight`.
   - Pour Ranked Bed Fight 1v1, la proposition est un pool fixe par saison. **À VÉRIFIER** avec Abel ([[Questions ouvertes]]).
2. **Refaire l'aspect des 5 maps les plus pauvres**, avec les mêmes mesures et les mêmes tests, donc sans changer le jeu : CtfBridge, RisingVoid, TowerFast, RagoArsenal, RagoReef. Puis CtfCastle.
3. **Une 2e map pour les modes qui n'en ont qu'une.** D'abord Fireball Royale (Minemen en a 11) et Rising Void : faites le 22/12, Rago Olympus (PR #151) et Rago Grove (PR #152). Puis Emerald Rush+ et Living Bed, dont les jeux ne lisent que les points de leur map : Rago Skyport (PR #153) et Rago Foundry (PR #154), le 22/12. Puis Tower Fast : Rago Atlantis (PR #155), qui garde les piscines et les murs de toiles là où `TowerFastGame` les cherche, et CTF Bridge (la map la plus pauvre des rendus) : Rago Moonbase (PR #156). Ensuite, selon ce qu'Abel voit jouer : Breach (ses noms de lieux, `BreachMap.callout`, ne marchent que sur Rago Kasbah : à rendre propres à chaque map en phase 2), Sky Claim et Rail Rush (leurs jeux lisent les mesures de leur map : il faut d'abord changer le jeu), Bed Hunt. **Chained** est du Bed Fight 2v2 et 3v3 : les 5 maps de Bed Fight de la PR #146 pourront lui servir (à vérifier au branchement).
4. **Une passe de finition** (dessous, sols mélangés, décor hors des voies) sur RagoAtlas, RagoBlaze, RagoKasbah, RagoRailway, RagoClaim, RagoQuarry, RagoSkyway, RagoWilds, RagoHaven et RagoMoorings.
5. **Les modes** (partie 6).

## 4. Map par map (phase 2)
Chaque refonte garde les points et les mesures de la map, et passe ses tests actuels. `MapKit` donne les dessous, les sols mélangés et le décor.

| Map | Ce qui change |
|---|---|
| CtfBridge | Refaite façon The Bridge : deux îles-buts à la même distance, un pont central d'un bloc, de petites îles de côté (autres chemins), deux entrées par but, un dessous. |
| CtfCastle | Pierre taillée moussue et fissurée, toits en escaliers de chêne noir, douves ; la même disposition. Fait en partie : de la roche sous les îles (PR #165) ; la pierre était déjà moussue et fissurée. |
| RisingVoid | Un thème par étage (le vide monte : herbe, puis pierre, puis nether) pour lire la hauteur (fait : PR #164) ; pas de dessous effilé : le vide part du bas de l'île, un dessous plus bas resterait suspendu. |
| TowerFast | Grès en couches et décor de désert ; les mesures de `TowerFastMapTest` gardées. |
| RagoAtlas | Îles plus organiques, un biome par région, plus de décor. Elle ne doit pas grossir : c'est déjà la plus grosse (176 412 blocs). |
| RagoWilds | Plus de décor dans l'anneau (arbres, rochers). |
| RagoSkyway | Dessous des îles ; un monument à chaque checkpoint. |
| RagoRailway | Thème de mine ou de gare : bois sombre, pierre, lanternes. |
| RagoClaim | Un cadre plus beau (piliers d'angle, bord texturé) ; le vide reste à couvrir ; aucune laine de couleur d'équipe dans le décor. |
| RagoHaven | Rien de gros. |
| RagoQuarry | Dessous et bords de carrière ; de la lumière. |
| RagoBlaze | Îles plus épaisses, plateformes plus grandes (Minemen : de 5 à 16 blocs), un monument au milieu, pas d'intérieur. Fait : îles plus épaisses (PR #166) ; les plateformes gardent leur taille (les sauts à la boule de feu sont testés) ; le milieu a déjà sa flèche. |
| RagoKasbah | De la hauteur (toits, terrasses), des étals, des palmiers ; les sites de bombe et `BreachMapTest` gardés. Fait en partie : de la roche sous les sols larges (PR #167) ; toits, étals et palmiers pas faits (ils changeraient les lignes de vue des sites). |
| RagoArsenal, RagoReef | Arsenal : briques moussues et fissurées, des accents. Reef : prismarine et lanternes de mer. Les deux reçoivent un dessous ; `PickBanMapsTest` reste le même. |
| RagoMoorings | Finitions. |

## 5. Nouvelles maps « de fou »
### Faites pour Bed Fight (PR #146, branchées par la #157)
Les cinq maps sont faites pour la famille Bed Fight : Bed Fight, Ranked Bed Fight, Swap 1v3, Handicap, Eco et RBW Roles. Elles ont les mesures de Rago Arsenal : les lits à 46 blocs l'un de l'autre, une voie de 10 blocs de vide jusqu'au milieu, aucun écart de moins de 5 blocs, une build limit 17 blocs au-dessus du sol, le void 24 blocs dessous.

| Map | Thème | Milieu | Autour |
|---|---|---|---|
| **Rago Sakura** | Jardin japonais : herbe, cerisiers, lanternes de pierre, un torii à l'avant de chaque base | Une pagode à deux toits, ouverte dessous | 4 îles de flanc avec leur cerisier |
| **Rago Mesa** | Canyon : terre et argile, strates sous les îles, acacias, hoodoos | Une arche de roche au-dessus de la voie | Une île de roche à chaque bout de la ligne du milieu |
| **Rago Tundra** | Neige : sapins enneigés, pics et stalactites de glace (la glace jamais là où on marche) | Une flèche de glace de 11 blocs, des lanternes de mer dans le sol | 4 îles de glace flottante |
| **Rago Jungle** (22/12) | Jungle : herbe et podzol, arbres et buissons de jungle, colonnes moussues, un portique à l'avant de chaque base | Un temple à degrés de pierre taillée moussue, un petit sanctuaire en haut | 2 ruines longues de chaque côté du milieu |
| **Rago Inferno** (22/12) | Nether : netherrack, briques du nether, quartz, colonnes de basalte (charbon et andésite), glowstone ; ni feu ni lave | Une tour de forteresse de 11 blocs, des piliers aux coins | 2 îles de basalte de flanc |

Les cinq maps respectent les mêmes règles :
- les mêmes blocs pour les deux côtés, tournés d'un demi-tour ;
- près des lits, la défense est le seul bloc que le jeu libère ;
- aucun bloc qui tombe, aucun décor sur une voie ;
- de 6 800 à 8 300 blocs chacune.

`BedFightMapsTest` vérifie toutes ces règles ([[Code de rago-bedwars]]).

### Faite pour Fireball Royale (PR #151, branchée par la #157)
**Rago Olympus** : un temple dans le ciel. 8 terrasses, deux de chaque côté d'un carré ; chaque côté est le suivant tourné d'un quart de tour (`QuarterTurn`), les deux terrasses d'un côté sont en miroir.
- Chaque terrasse : le spawn sous un portique de quartz, le coffre à côté, le lit dans la défense de Rago Blaze (22 end stone, 66 planches de bouleau), des oliviers.
- Aux 4 coins : un sanctuaire, le coffre de diamant à l'air libre sur une estrade à deux marches.
- Entre les deux terrasses d'un côté : un autel avec une statue. Vers le milieu : un jardin, puis une pierre de passage.
- Au milieu, l'Acropole : un temple à colonnade, les 4 coffres du milieu sous des tonnelles d'olivier, des colonnes brisées.
- Les points de Rago Blaze (mêmes 8 équipes et couleurs, coffres, diamants, émeraudes) : `FireballRoyaleGame` la joue telle quelle. Les écarts de Rago Blaze : 5 blocs de vide au moins entre deux morceaux, 9 au plus sur chaque chemin (un saut de boule de feu).
- 109 × 109 blocs, 16 278 blocs. `RagoOlympusMapTest` (9 tests).

### Faite pour Rising Void (PR #152, branchée par la #157)
**Rago Grove** : un arbre géant sur une île au-dessus du vide. Elle garde le cadre de la 1re map, que `RisingVoidGame` lit directement (sol à 64, couche du bas à 61, arène de 22 blocs, les 4 spawns sur les axes) : le jeu la joue tel quel. Les structures sont étagées et entrent en jeu l'une après l'autre quand le vide monte :
- l'île (herbe, fougères, racines sur les diagonales pour se battre d'une marche plus haut) ;
- à y 69, 4 branches maîtresses en zigzag de 2 blocs vers 4 cabanes dans les coins (plancher de sapin, rambarde, toit de feuilles) ;
- le tronc 3 × 3 avec des échelles (pas de lianes : elles poussent, et la copie de la map resert de partie en partie) ;
- à y 74, 4 branches sur les axes ; à y 80, la canopée, 4 dômes de feuilles avec des trous de 3 blocs au-dessus des axes ; à y 86, la couronne et ses 4 pommes d'or ;
- 12 champignons géants dans le vide, à trois hauteurs (pour poser un bloc quand on est poussé).
- 35 × 35 blocs, 2 814 blocs. `RagoGroveMapTest` (5 tests).

### Faite pour Emerald Rush+ (PR #153, branchée par la #157)
**Rago Skyport** : deux dirigeables face à face, un port volant au milieu. `EmeraldRushGame` ne lit que les points de la map : la map a ceux de Rago Quarry (2 équipes, le bloc d'émeraude à 30 blocs du milieu, 1 générateur rapide au milieu, 1 plus lent par équipe, build limit 10 blocs au-dessus du sol) ; le jeu la joue telle quelle.
- chaque dirigeable : une coque creuse de chêne noir avec une bande de l'argile de l'équipe, la proue vers le milieu ; le bloc d'émeraude sur une trappe de prismarine sombre, la place d'une défense de 3 couches autour ; le spawn sur la laine de l'équipe ; le shop à sa gauche sous un auvent de sa laine ; une cabine à la poupe ; une hélice ; un ballon de la couleur de l'équipe rayé de blanc, avec ses ailerons, tenu par 4 cordes, haut au-dessus de la build limit ;
- le port : une place ronde de pierre taillée sur sa roche (avec du minerai d'émeraude), le générateur rapide sur un socle de quartz à deux marches, un mât et sa lampe à chaque coin, des caisses ;
- une passerelle par voie, à gauche, 3 blocs plus haut (une échelle), qui s'arrête à 6 blocs d'air du dirigeable : un chemin plus haut pour attaquer, avec encore des blocs à poser ;
- la barge de chaque équipe, à sa droite : le générateur lent sous un petit ballon ; une bouée à côté de chaque voie, plus basse que les ponts.
- 49 × 99 blocs, 7 339 blocs. `RagoSkyportMapTest` (12 tests).

### Faite pour Living Bed (PR #154, branchée par la #157)
**Rago Foundry** : deux usines de briques face à face, une grande machine au milieu. Living Bed est du Bed Wars sans lit : il joue toute map à 2 équipes avec forge, shop, upgrades, diamants et émeraudes. Les mesures sont celles de Rago Haven (les maps connues de 3v3 et 4v4 : île de 25 × 24, 29 blocs de vide jusqu'au milieu, milieu de 14 blocs de rayon 2 blocs plus haut, build limit 20 blocs au-dessus du sol).
- chaque usine : une cour bordée de l'argile de l'équipe ; le spawn sur sa laine, la forge derrière sur du fer, le shop à gauche et les upgrades à droite sous des auvents de sa laine ; une tour de briques à chaque coin avant (échelle, cheminée) ; au fond la Chaufferie, avec le trône (le point du lit, où un Capitaine peut s'asseoir), une porte devant et derrière, une trappe vers le toit ;
- la Machine (le milieu) : la chaudière, un bras et une bielle vers chaque générateur d'émeraudes, des caisses ;
- pour chaque équipe : la Grue à gauche (tour en treillis, le point haut, sa flèche au-dessus du vide), sa Mine à droite (le générateur de diamants, une colline avec l'entrée d'une mine et ses rails), un Crassier ; un Gazomètre à chaque bout de la ligne du milieu.
- 71 × 135 blocs, 14 217 blocs. `RagoFoundryMapTest` (11 tests).

### Faite pour Tower Fast (PR #155, branchée par la #157)
**Rago Atlantis** : une cité engloutie de prismarine et de marbre blanc, montée dans le ciel. `TowerFastGame` lit trois choses de sa map, gardées comme sur la map TowerFast : chaque piscine (un trou de 3 × 3, profond de 3, sous le point du lit, rien dedans ni au-dessus), les toiles d'araignée seulement là où `TowerFastMap.wallWeb` le dit (elles repoussent), les pommes d'or du milieu à mi-chemin des piscines, sur l'or. Le jeu la joue telle quelle. Quatre chemins d'une base à l'autre :
- la chaussée, sous une arche de marbre et sous l'Anneau ;
- l'Anneau, une colonnade 3 blocs plus haut autour de l'Agora (le milieu), avec des escaliers de marbre au nord et au sud ;
- deux aqueducs de chaque côté, de l'Anneau aux remparts et le long des bases, avec un trou de 3 blocs par moitié ;
- une rampe de chaque côté de la chaussée.
Au-dessus du vide, un trident d'or sur un îlot au nord et au sud, et des ruines près des bases. Chaque base est bordée de l'argile de l'équipe, avec des vitres de son verre et un obélisque à chaque coin arrière.
- 81 × 47 blocs, 5 647 blocs. `RagoAtlantisMapTest` (9 tests, avec la marche de `TowerFastMapTest`).

### Faite pour CTF Bridge (PR #156, branchée par la #157)
**Rago Moonbase** : deux bases sur la Lune reliées par le pont d'argile, la Terre loin sous le vide. `CaptureTheFlagGame` lit les points de sa map et, sur le pont, casse l'argile de la map : la map garde donc les mesures de CtfBridge (le pont d'argile d'un bloc de large et 41 de long, les bases, les drapeaux et les spawns aux mêmes places, les 9 blocs de hauteur où l'on construit) et n'a pas d'autre argile. Le jeu la joue telle quelle.
- chaque base : roche grise bordée de la laine de l'équipe ; la piste d'atterrissage du pont au drapeau, éclairée ; d'un côté l'habitat et la fusée (16 blocs, rayée, ailerons et nez de la laine de l'équipe), de l'autre un cratère et l'antenne parabolique ;
- loin de la voie, des astéroïdes à trois hauteurs et un satellite au nord et au sud ;
- sous le vide, la Terre (une boule creuse de laine de 13 blocs de rayon) : personne n'y tombe vivant.
- 75 × 37 blocs, 7 053 blocs. `RagoMoonbaseMapTest` (7 tests).

### Proposées ensuite
- **Breach** : une 2e map, une fois les noms de lieux rendus propres à chaque map (phase 2).
- **Fireball Royale** : une 3e map, un volcan (netherrack, briques du nether, argile noire et grise, glowstone), ouverte, avec des plateformes de 5 à 16 blocs.
- **Bed Wars à 4 équipes** (bedwars-normal-4s, caché) : une map générée à 4 bases, la même tournée d'un quart de tour (`QuarterTurn` existe depuis la PR #151). Distances d'Hypixel : 48 à 64 blocs entre voisins, le milieu à 96 au plus.
- **Sumo, Boxing, Block Fight** : des arènes générées à thème à la place des plateformes de secours (Minemen a ajouté 5 maps de NoDebuff et de Boxing en une saison).

## 6. Les modes : améliorations et possibilités
| Famille | Proposition |
|---|---|
| Bed Fight (13 modes) | Le pool de maps (partie 5, fait : #157). Le nom de la map : pas de place dans le sidebar de Bed Fight, il s'affiche donc sous le compte à rebours, dans tous les modes (PR #170). |
| Ranked Bed Fight 1v1 | Un pool de 3 ou 4 maps par saison, une map bannie par joueur avant la partie (le Pick & Ban existe déjà : `PickBanDraft`), des statistiques par map. **À VÉRIFIER** avec Abel. |
| Top Bed Fight, Top Bridge | Ce sont les maps d'Abel. Plus tard, des maps générées « top » (milieu plus haut). |
| Fireball Royale, duel Fireball | 2 ou 3 maps qui tournent (Rago Olympus faite, PR #151). |
| Modes à map générée unique | Au moins 2 maps qui tournent pour chacun (partie 3). Fait pour Chained (Rago Galleons, PR #171) Breach (Rago Palazzo, PR #173 : le même plan que la Kasbah) et Rail Rush (Rago Frontier, PR #174 : le même plan que Rago Railway). Restent Sky Claim, Bed Hunt, Bridge Race et Battle Royale : leur jeu lit les mesures ou les noms de lieux de leur map. |
| Fun (CTF Bridge, CTF Castle) | Les maps refaites (partie 4). |
| Events (event-sumo, brackets, lms, cachés) | Des arènes générées à thème pour pouvoir les montrer dans les menus. |
| Entraînement | Bridge Chrono sur les voies des nouvelles maps (10 blocs), le Block in sur la défense de Bed Fight. |
| Party | Les modes à map générée jouables party contre party, comme les duels en 2v2 (`PartyDuelsTest`). Une party coupée en deux équipes : **À VÉRIFIER**, peut-être déjà possible ([[Party, amis et messages]], [[Parties privées]]). |

**Aucune valeur de knockback n'est touchée.** Le profil verrouillé hypixel-approx-v1 reste celui des joueurs ([[Knockback et combat]]).

## 7. Ce qui attend
- **Phase 2** : la consolidation est faite (22/12, PR #82 à #149 dans la branche de la #47). La PR #146 est passée sur cette branche (fusionnée dedans sans conflit, sans force-push), avec les #151 à #156 au-dessus ; toutes **fusionnées dans la branche de la #47 le 22/12 après-midi** (`2ada946`, CI 14/14 verte). Le branchement des maps est dans la **PR #157** (`claude/maps-wire-new`, ouverte le 22/12, **fusionnée dans `main` le 22/12** à 14h03 UTC, `74174ab`) :
  - `RagoBedwars` construit les onze mondes ; `MapStore.ownModesOnly` les garde à leurs modes ;
  - `config.yml` de RagoBedwars : les 5 maps de Bed Fight dans les 13 modes de Bed Fight, après `BedFight` ; la 2e map de Fireball Royale, Rising Void (et leurs modes de la coupe), Emerald Rush+, Living Bed, Tower Fast et CTF Bridge, après la 1re ;
  - le texte du menu Fireball Royale nomme Rago Olympus (`config.yml` du lobby, données du site) ;
  - la CI attend les onze lignes `Map … created by the plugin` ; les bots CTF demandent `CtfBridge` par son nom ;
  - `RedoMapsWiringTest` (3 tests).
  Le conflit avec la branche de la #47 est réglé le 22/12 (fusion de cette branche, les deux côtés gardés : `RagoBastion` et les onze maps) ; base de la PR : la branche de la #47, puis `main` après la fusion de la #47 (22/12, 13h37 UTC) ; 737 tests de rago-bedwars et 526 de rago-lobby verts.
- **Phase 2, la refonte des maps existantes** : **PR #159** (`claude/maps-refresh-pick-ban`, base la #157, 22/12 ; **fusionnée dans `main` le 22/12**, `66c9293`) : Rago Arsenal et Rago Reef (Pick & Ban) posées sur un vrai dessous rocheux en cône (Reef : un récif avec des lanternes de mer), le sol d'Arsenal usé (briques fissurées et moussues), le sable de Reef ridé ; dessus, points et mesures inchangés (`PickBanMapsTest` vert). 2 912 → 6 283 blocs et 2 294 → 5 838. `MapKit` gagne `footprint` et `Island.smooth`. **Installée sur le serveur de test le 22/12 à 15h35** : les anciens mondes `RagoArsenal` et `RagoReef` dans `sauvegarde-avant-maps-refresh-2026-12-22`, refaits par le plugin au démarrage.
- **PR #162**, fusionnée dans `main` le 22/12 (`1926576`) (`claude/maps-refresh-ctf-bridge`) : CtfBridge refaite sans changer le jeu. Sous chaque base, un cône de marbre (diorite, quartz, un peu de pierre et d'andésite, des lanternes de mer en pointe) à la place des 5 couches en escalier ; dans le sol, un anneau de verre de la couleur de l'équipe ; le mur du fond avec des bandeaux de quartz ciselé et des piliers ; des nuages de laine blanche loin sous la ligne du vide (sommet y 43, vide y 49 : un joueur qui tombe meurt avant). Pont, sol, drapeaux, apparitions et zone de construction inchangés ; seule la forme du dessous entre y 60 et 63 change un peu. 2 025 → 4 777 blocs. `MapKit.mirror` (les deux bases d'une map de CTF sont en miroir). Nouveau test : rien ne rattrape une chute. **Installée sur le serveur de test le 22/12 à 15h35** : l'ancien monde `CtfBridge` dans `sauvegarde-avant-maps-refresh-2026-12-22`, refait par le plugin au démarrage.
- **PR #163**, fusionnée dans `main` le 22/12 (`57f14be`) (`claude/maps-refresh-tower-fast`) : TowerFast refaite sans changer le jeu. Sous le disque du milieu et sous chaque base, les couches en escalier deviennent des cônes en couches de canyon (grès, argile durcie, argiles orange, jaune et blanche, pointes brunes), chaque couche à la même hauteur partout, jusqu'à y 53 (vide y 44). Tout ce qui est au-dessus de y 60 est inchangé (sols, ponts, passerelles et leurs piliers, rampes, terrasses, portes, remparts, murs de toiles, piscines). La roche reste sous les sols du milieu et des bases (sous une piscine : sous son fond) : nouveau test. 3 495 → 5 732 blocs. `MapKit.mirrors` (la map est la même de chaque côté de z 0 et tournée d'un demi-tour). **Installée sur le serveur de test le 22/12 à 15h59** : l'ancien monde `TowerFast` dans `sauvegarde-avant-maps-refresh-2-2026-12-22`, refait par le plugin au démarrage.
- **PR #164**, fusionnée dans `main` le 22/12 (`4d7f412`) (`claude/maps-refresh-rising-void`) : RisingVoid, un thème par hauteur, les mêmes blocs aux mêmes places (seules les matières changent) : en bas le jardin (herbe et taches de terre stérile, bord de pierre taillée moussue, plinthes moussues, poteaux de chêne dans le vide avec leur lanterne de mer, corniches de pierre moussue) ; au milieu la pierre (la colonne de la Flèche en pierre taillée, ciselée à chaque perchoir ; consoles et plateforme en andésite polie ; les avant-postes déjà en pierre taillée) ; en haut le Nether (l'Anneau et la Couronne en briques du Nether, bord de netherrack, glowstone à la place des lanternes de mer ; les pointes d'or gardées). Les taches sont les mêmes pour les quatre départs (`RisingVoidMap.orbit`). **Installée sur le serveur de test le 22/12 à 15h59** : l'ancien monde `RisingVoid` dans `sauvegarde-avant-maps-refresh-2-2026-12-22`, refait par le plugin au démarrage.
- **PR #165**, fusionnée dans `main` le 22/12 (`92b5bd1`) (`claude/maps-refresh-ctf-castle`) : CtfCastle, de la roche sous les deux châteaux et le milieu (cônes de pierre, pierre taillée et andésite, moussus en pointe, 14 blocs sous chaque château, 12 sous le milieu) à la place des six couches plates ; quelques taches de terre stérile dans l'herbe, pareilles des deux côtés ; murs, tours, donjon, porte, lumières, drapeaux, générateurs et points inchangés ; 15 201 → 21 204 blocs. Un test vérifie que la roche reste sous le sol de son île (elle ne rattrape aucune chute). **Installée sur le serveur de test le 22/12 à 15h59** : l'ancien monde `CtfCastle` dans `sauvegarde-avant-maps-refresh-2-2026-12-22`, refait par le plugin au démarrage.
- **PR #166**, fusionnée dans `main` le 22/12 (`33758ef`) (`claude/maps-refresh-blaze`) : RagoBlaze (Fireball Royale), de la roche du Nether sous les huit îles, les quatre tours de guet et le Creuset (netherrack veiné de minerai de quartz, sable des âmes et briques du Nether ; charbon et un peu de glowstone en pointe ; jusqu'à 10 blocs de profondeur, 8 sous les tours) à la place des couches en escalier ; sols, écarts, défenses, coffres et points inchangés ; 8 233 → 14 285 blocs. La roche est écrite pour les quatre côtés (la map doit rester la même tournée d'un quart de tour). `RagoBlazeMapTest` accepte deux blocs de plus (minerai de quartz, sable des âmes). **Installée sur le serveur de test le 22/12 à 15h59** : l'ancien monde `RagoBlaze` dans `sauvegarde-avant-maps-refresh-2-2026-12-22`, refait par le plugin au démarrage.
- **PR #167**, fusionnée dans `main` le 22/12 (`ecfc349`) (`claude/maps-refresh-kasbah`) : RagoKasbah (Breach), des cônes de roche de canyon sous les sols larges (donjon, milieu, porte, les deux sites, les deux mains : grès, grès rouge, argile durcie, argile orange, jaune et marron en bandes par hauteur, jusqu'à 10 blocs) à la place des pyramides en escalier ; les sols étroits gardent leur poutre et leurs arches ; sols, murs, sites, lit et défense, noms des zones et points inchangés ; 8 324 → 12 015 blocs. **Installée sur le serveur de test le 22/12 à 15h59** : l'ancien monde `RagoKasbah` dans `sauvegarde-avant-maps-refresh-2-2026-12-22`, refait par le plugin au démarrage.
- **Phase 2, les modes** (22/12, après le « push tout » d'Abel ; une PR par sujet, base `main`) :
  - **PR #170** (`claude/modes-map-name`, ouverte) : la map de la partie s'affiche sous le compte à rebours (`Map: Rago Sakura`) dans tous les comptes à rebours de RagoBedwars (11 endroits, avant chaque manche dans les modes en manches) ; le nom d'une map s'écrit avec ses mots séparés (`RagoSakura` → `Rago Sakura`, `ArchwayFFA` → `Archway FFA` ; un nom en minuscules ou avec des tirets reste tel quel, `bw-demo`) dans le compte à rebours, le message de début et les 9 lignes `Map:` des sidebars qui en avaient une. Pas de ligne `Map:` dans le sidebar de Bed Fight : il est plein (`SIDEBAR_ROOM` = 9). Ni config ni monde à changer.
  - **PR #171** (`claude/modes-chained-galleons`, ouverte) : une 2e map pour Chained, **Rago Galleons** (classe `RagoGalleonsMap`), deux galions proue contre proue : toutes les mesures de Rago Moorings (contour du pont, spawns, lit et défense, gaillard d'arrière et ses marches, pont des canons sous chaque proue avec ses deux passerelles et échelles, deux radeaux et une barque dans le vide, limite de construction, points de `ChainedMap.layout`), donc le même jeu ; coque de chêne noir avec une bande de laine de l'équipe, sabords de charbon, quille, mât principal avec sa voile aux couleurs de l'équipe et un drapeau, deux petits mâts, canons de charbon en couverture ; 4 861 blocs. `ChainedMapTest` tourne sur les deux maps (`RagoGalleonsMapTest` l'étend). Branchée : `chained-2v2` et `chained-3v3` dans `config.yml`, `MapStore`, `RagoBedwars`, la CI (32 maps prêtes). À l'installation, ajouter `RagoGalleons` aux deux lignes de Chained du `config.yml` du serveur.
  - **PR #173** (`claude/modes-breach-palazzo`, ouverte) : une 2e map pour Breach, **Rago Palazzo** (classe `RagoPalazzoMap`), un palais vénitien : le plan de Rago Kasbah bloc pour bloc (le Keep, le Gatehouse, les deux sites et leurs défenses, le Mid et sa fontaine, les Shorts, les Longs, les Mains, l'Arch et le Tunnel, les vides à combler, les hauteurs, les points de `BreachMap.layout`), donc le même jeu et les mêmes noms de lieux, sauf la tour du site A, **A Campanile** ; chaque bloc refait : murs de brique à bandes de pierre blanche, colonnes et bords de quartz, sols pavés d'andésite polie, pilotis de chêne noir, fondations de brique, pierre, mousse et prismarine ; 12 015 blocs. `BreachGame.callout(monde, x, y, z)` nomme les lieux des deux maps (avant : seulement le monde de la Kasbah). `BreachMapTest` tourne sur les deux maps (`RagoPalazzoMapTest` l'étend). Branchée : `breach-2v2`, `breach-3v3` et `breach-4v4` dans `config.yml`, `MapStore`, `RagoBedwars`, la CI. À l'installation, ajouter `RagoPalazzo` aux trois lignes de Breach du `config.yml` du serveur. La #171 et la #173 touchent la même ligne de la CI (les maps prêtes) : la deuxième fusionnée devra être reposée sur `main`.
  - **PR #174** (`claude/modes-railrush-frontier`, ouverte) : une 2e map pour Rail Rush, **Rago Frontier** (classe `RagoFrontierMap`), un chemin de fer du Far West : le plan de Rago Railway bloc pour bloc (le jeu lit les mesures de `RailRushMap` : les lignes, les haltes et leurs pads et signaux, la Junction, les dépôts, les vides, les piles, les points de `RailRushMap.layout`) ; gardés tels quels : les rails, les lits de voie en andésite (le jeu en pose sous les rails des joueurs), les dépôts d'or dans le charbon, la laine et l'argile des équipes, les lumières, les poteaux des signaux en chêne noir ; le reste refait : pavage de grès, sol de grès rouge usé, tours, haltes et remparts en grès rouge, toits et bûches d'acacia, passerelles de sapin, piles aux couleurs d'un canyon ; 7 321 blocs. `RailRushMapTest` tourne sur les deux maps (`RagoFrontierMapTest` l'étend). Branchée : `rail-rush-2v2` et `rail-rush-4v4` dans `config.yml`, `MapStore`, `RagoBedwars`, la CI. À l'installation, ajouter `RagoFrontier` aux deux lignes de Rail Rush du `config.yml` du serveur. Elle touche aussi la ligne des maps prêtes de la CI.
- **`randomTickSpeed` : rien à faire** (vérifié le 22/12). La proposition du 22/12 de mettre cette règle à 0 était une erreur : `BedwarsHost` annule déjà dans les mondes de jeu l'herbe qui devient de la terre, les lianes et champignons qui s'étendent, les feuilles qui tombent, la glace et la neige ([[Maps et mondes]]).
- **Abel, en jeu**, une fois les maps branchées : les hauteurs, le décor près des voies, la lumière des lanternes, l'aspect des monuments du milieu ; dans Rago Olympus, les sauts de boule de feu ; dans Rago Grove, les branches maîtresses et les cabanes quand le vide monte ; dans Rago Skyport, les passerelles ; dans Rago Foundry, la Grue ; dans Rago Atlantis, l'Anneau et les trous des aqueducs ; dans Rago Moonbase, la vue de la Terre depuis le pont.
- **Questions à Abel** ([[Questions ouvertes]]) :
  - Ranked Bed Fight 1v1 : la #157 lui donne les 5 nouvelles maps, selon la règle du 22/11 (les duels classés jouent les maps de leur mode Solo, vérifiée par `BedwarsSettingsTest`). Garder ce pool, ou `BedFight` seule (une ligne à changer) ? **À VÉRIFIER**.
  - Les noms des 11 nouvelles maps (Sakura, Mesa, Tundra, Jungle, Inferno, Olympus, Grove, Skyport, Foundry, Atlantis, Moonbase) lui vont-ils ?
  - Quels modes à map unique sont les plus joués, pour choisir les 2es maps ?
