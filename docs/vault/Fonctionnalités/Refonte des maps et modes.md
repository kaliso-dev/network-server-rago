---
type: plan
tags: [maps, modes, hypixel, minemen, bed-fight, plan]
maj: 2026-12-21
code: bukkit/rago-bedwars (MapKit, RagoSakuraMap, RagoMesaMap, RagoTundraMap, BedFightMapsTest, MapDumpTest), tools/map-render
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
- **Phase 2** : améliorer les maps et les modes existants, et brancher les nouvelles maps (`config.yml` de RagoBedwars et de RagoLobby, menus, `MapStore`, scripts `install_config_*.py`). Une petite PR par sujet. Elle commence quand le Chef annonce la fin de la consolidation des PR ouvertes par le fil du PC d'Abel (HUB-5043d9).

## 1. Inventaire (pile #145, 21/12)
### Les maps générées
Les rendus (vue de dessus et vue isométrique) ont été envoyés à Abel le 21/12. On les refait avec `tools/map-render` ([[Code des outils]]).

| Map (monde) | Modes | Blocs | Constat sur les rendus du 21/12 |
|---|---|---|---|
| CtfBridge | ctf-bridge-1v1, 2v2 (Fun) | 2 025 | très pauvre : deux bases de quartz et une ligne d'argile |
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
1. **Un pool de maps pour Bed Fight** (c'est ce qui change le plus pour les joueurs). Rago Sakura, Rago Mesa et Rago Tundra sont faites (PR #146). En phase 2, elles vont dans les 13 modes de la famille, à côté de `BedFight`.
   - Pour Ranked Bed Fight 1v1, la proposition est un pool fixe par saison. **À VÉRIFIER** avec Abel ([[Questions ouvertes]]).
2. **Refaire l'aspect des 5 maps les plus pauvres**, avec les mêmes mesures et les mêmes tests, donc sans changer le jeu : CtfBridge, RisingVoid, TowerFast, RagoArsenal, RagoReef. Puis CtfCastle.
3. **Une 2e map pour les modes qui n'en ont qu'une.** D'abord Fireball Royale (Minemen en a 11) et Rising Void. Ensuite, selon ce qu'Abel voit jouer : Emerald Rush, Breach, Chained, Living Bed, Sky Claim, Rail Rush, Bed Hunt.
4. **Une passe de finition** (dessous, sols mélangés, décor hors des voies) sur RagoAtlas, RagoBlaze, RagoKasbah, RagoRailway, RagoClaim, RagoQuarry, RagoSkyway, RagoWilds, RagoHaven et RagoMoorings.
5. **Les modes** (partie 6).

## 4. Map par map (phase 2)
Chaque refonte garde les points et les mesures de la map, et passe ses tests actuels. `MapKit` donne les dessous, les sols mélangés et le décor.

| Map | Ce qui change |
|---|---|
| CtfBridge | Refaite façon The Bridge : deux îles-buts à la même distance, un pont central d'un bloc, de petites îles de côté (autres chemins), deux entrées par but, un dessous. |
| CtfCastle | Pierre taillée moussue et fissurée, toits en escaliers de chêne noir, douves ; la même disposition. |
| RisingVoid | Un thème par étage (le vide monte : herbe, puis pierre, puis nether) pour lire la hauteur ; des dessous effilés. |
| TowerFast | Grès en couches et décor de désert ; les mesures de `TowerFastMapTest` gardées. |
| RagoAtlas | Îles plus organiques, un biome par région, plus de décor. Elle ne doit pas grossir : c'est déjà la plus grosse (176 412 blocs). |
| RagoWilds | Plus de décor dans l'anneau (arbres, rochers). |
| RagoSkyway | Dessous des îles ; un monument à chaque checkpoint. |
| RagoRailway | Thème de mine ou de gare : bois sombre, pierre, lanternes. |
| RagoClaim | Un cadre plus beau (piliers d'angle, bord texturé) ; le vide reste à couvrir ; aucune laine de couleur d'équipe dans le décor. |
| RagoHaven | Rien de gros. |
| RagoQuarry | Dessous et bords de carrière ; de la lumière. |
| RagoBlaze | Îles plus épaisses, plateformes plus grandes (Minemen : de 5 à 16 blocs), un monument au milieu, pas d'intérieur. |
| RagoKasbah | De la hauteur (toits, terrasses), des étals, des palmiers ; les sites de bombe et `BreachMapTest` gardés. |
| RagoArsenal, RagoReef | Arsenal : briques moussues et fissurées, des accents. Reef : prismarine et lanternes de mer. Les deux reçoivent un dessous ; `PickBanMapsTest` reste le même. |
| RagoMoorings | Finitions. |

## 5. Nouvelles maps « de fou »
### Faites (PR #146, pas encore branchées)
Les trois maps sont faites pour la famille Bed Fight : Bed Fight, Ranked Bed Fight, Swap 1v3, Handicap, Eco et RBW Roles. Elles ont les mesures de Rago Arsenal : les lits à 46 blocs l'un de l'autre, une voie de 10 blocs de vide jusqu'au milieu, aucun écart de moins de 5 blocs, une build limit 17 blocs au-dessus du sol, le void 24 blocs dessous.

| Map | Thème | Milieu | Autour |
|---|---|---|---|
| **Rago Sakura** | Jardin japonais : herbe, cerisiers, lanternes de pierre, un torii à l'avant de chaque base | Une pagode à deux toits, ouverte dessous | 4 îles de flanc avec leur cerisier |
| **Rago Mesa** | Canyon : terre et argile, strates sous les îles, acacias, hoodoos | Une arche de roche au-dessus de la voie | Une île de roche à chaque bout de la ligne du milieu |
| **Rago Tundra** | Neige : sapins enneigés, pics et stalactites de glace (la glace jamais là où on marche) | Une flèche de glace de 11 blocs, des lanternes de mer dans le sol | 4 îles de glace flottante |

Les trois maps respectent les mêmes règles :
- les mêmes blocs pour les deux côtés, tournés d'un demi-tour ;
- près des lits, la défense est le seul bloc que le jeu libère ;
- aucun bloc qui tombe, aucun décor sur une voie ;
- environ 7 000 blocs chacune.

`BedFightMapsTest` vérifie toutes ces règles ([[Code de rago-bedwars]]).

### Proposées ensuite
- **Fireball Royale et Fireball Fight** : deux maps ouvertes, sans intérieur, avec des plateformes de 5 à 16 blocs. Par exemple un volcan (netherrack, briques du nether, argile noire et grise, glowstone) et un temple dans le ciel.
- **Rising Void** : une 2e map à étages.
- **Bed Fight** : deux de plus (temple de jungle, forteresse du nether), pour un pool de 5 maps générées plus `BedFight`.
- **Bed Wars à 4 équipes** (bedwars-normal-4s, caché) : une map générée à 4 bases, la même tournée d'un quart de tour (un outil `QuarterTurn`, à écrire). Distances d'Hypixel : 48 à 64 blocs entre voisins, le milieu à 96 au plus.
- **Sumo, Boxing, Block Fight** : des arènes générées à thème à la place des plateformes de secours (Minemen a ajouté 5 maps de NoDebuff et de Boxing en une saison).

## 6. Les modes : améliorations et possibilités
| Famille | Proposition |
|---|---|
| Bed Fight (13 modes) | Le pool de maps (partie 5). Le nom de la map dans le sidebar (`Map: …`), comme dans Top Bridge Rotation : utile dès qu'il y a plusieurs maps. |
| Ranked Bed Fight 1v1 | Un pool de 3 ou 4 maps par saison, une map bannie par joueur avant la partie (le Pick & Ban existe déjà : `PickBanDraft`), des statistiques par map. **À VÉRIFIER** avec Abel. |
| Top Bed Fight, Top Bridge | Ce sont les maps d'Abel. Plus tard, des maps générées « top » (milieu plus haut). |
| Fireball Royale, duel Fireball | 2 ou 3 maps qui tournent. |
| Modes à map générée unique | Au moins 2 maps qui tournent pour chacun (partie 3). |
| Fun (CTF Bridge, CTF Castle) | Les maps refaites (partie 4). |
| Events (event-sumo, brackets, lms, cachés) | Des arènes générées à thème pour pouvoir les montrer dans les menus. |
| Entraînement | Bridge Chrono sur les voies des nouvelles maps (10 blocs), le Block in sur la défense de Bed Fight. |
| Party | Les modes à map générée jouables party contre party, comme les duels en 2v2 (`PartyDuelsTest`). Une party coupée en deux équipes : **À VÉRIFIER**, peut-être déjà possible ([[Party, amis et messages]], [[Parties privées]]). |

**Aucune valeur de knockback n'est touchée.** Le profil verrouillé hypixel-approx-v1 reste celui des joueurs ([[Knockback et combat]]).

## 7. Ce qui attend
- **Phase 2** : elle attend le signal du Chef (fin de la consolidation par HUB-5043d9). Après la consolidation, la PR #146 est à rebaser sur la branche consolidée.
- **Abel, en jeu**, une fois les maps branchées : les hauteurs, le décor près des voies, la lumière des lanternes, l'aspect de la pagode, de l'arche et de la flèche.
- **Questions à Abel** ([[Questions ouvertes]]) :
  - Ranked Bed Fight 1v1 : un pool de maps, ou `BedFight` seule ?
  - Les noms Rago Sakura, Rago Mesa et Rago Tundra lui vont-ils ?
  - Quels modes à map unique sont les plus joués, pour choisir les 2es maps ?
