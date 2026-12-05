---
type: code
tags: [code, rago-bedwars]
maj: 2026-11-25
code: bukkit/rago-bedwars
---
# Code de rago-bedwars

Le plugin **RagoBedwars** (59 classes, ~21 300 lignes) : tout ce qui se joue sur une map de Bed Wars. **Points d'entrée** : `RagoBedwars` (onEnable), `BedwarsHost` (le `MatchHost` de tous les modes, choix de la map et de la copie), `BedwarsGame` (la partie classique, 2 937 lignes), `BedwarsSettings` (`config.yml`), `BedwarsMap` et `MapCommands` (`bedwars.yml`, `/bw`), `Instances` / `Instance` (les copies `bw_<map>_<n>`). Chaque autre jeu a sa classe (`FfaGame`, `InvisGame`, `BedBreakGame`, `CaptureTheFlagGame`…). Fonction : [[Bed Wars]]. README : `bukkit/rago-bedwars/README.md` (808 lignes).

Packages : `gg.rago.bedwars`. **59 classes, 21264 lignes** (branche de la PR #47, `ce8edc5`, 25/11). Le 5/12 (branche `claude/ux-not-lost`, PR #101, `ac2ee57`) : **79 classes, 28 104 lignes** ; les lignes de chaque classe sont celles du 25/11, sauf pour les classes ajoutées depuis. Retour à [[Architecture]].

## Les classes
Description = la première phrase de la javadoc de la classe, **en anglais comme le code** (le code et ses commentaires sont en anglais ; les README sont en français).

| Classe | Lignes | Ce qu'elle fait |
|---|---|---|
| `ArmourHider` | 76 | The armour of an invisible player, hidden from the others as on Hypixel, where an invisibility potion makes a player wholly invisible. |
| `AttackDefenseGame` | 751 | Attack and Defense, on the owner's maps of it (Bio Hazard first): one base and its bed, the defenders' (gray on Bio Hazard), and the bridge the attackers come by (pink), nothing else. |
| `BedBreakGame` | 969 | Bed Break Simulator, a situation of Ranked Bedwars: 2 to 5 players on the map chosen (Archway or Invasion), in rounds of three minutes, on two opposite islands. |
| `BedFightGame` | 355 | Bed Fight, 1v1 or 2v2, as on Minemen: two islands face to face, each with its bed under the defense the map has on it (wood and end stone on the owner's Bed Fight map), which the players break as in a game. |
| `Bedwars2012Game` | 325 | 2012 Bedwars (the owner's ask of 27/11), as a rush of 2012: two great bases far apart, the emeralds in the middle and the diamonds on an island on each side (the version with them), or the forges of the bases only (the classic version). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `BedwarsGame` | 2937 | One Bed Wars game in one game world: the teams on their islands, their beds, generators and shops, the deaths, the beds broken and the final kills, the timed events (the diamond and emerald generators going up a tier, th |
| `BedwarsHost` | 1853 | Plays the Bed Wars modes of the lobby: takes a free copy of a map for each match (or has one made, and the match waits in the queue for a second), starts the game, and applies the Bed Wars rules in the game worlds: block |
| `BedwarsMap` | 1049 | A Bed Wars map: a world of the server's world folder, with the points of the game kept in #FILE_NAME inside the world's own folder, placed in game with /bw. |
| `BedwarsSettings` | 1003 | The settings of config.yml, checked. |
| `BlockDecay` | 59 | The blocks placed in an open game go after a while, oldest first, so that the map never fills up: what the map had there comes back. |
| `BlockMethodGame` | 354 | Block Method 1v1 (the owner's ask of 28/11): Bed Fight as a practice, the player alone against a RagoBot much weaker than the one of the parties, which came for them (ragobot.seul in the lobby's config.yml). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `BlockMethodMenu` | 76 | The menu of the maps of Block Method 1v1, from the map of the player's hotbar: one item per map of the mode, the one they play on lit; a click on another goes on there. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `Bridges` | 402 | The bridges a Clutch Scenario game starts with, as a real game has them at 18 minutes: from the base of each team, one to its diamond island and one to mid, and the one it rushed the enemy base by, from mid; one block wi |
| `CaptureFlags` | 193 | The flags of a Capture the Flag game and its score, without Bukkit: each team has its flag, at its base, carried by an enemy, or dropped where its carrier died (back at its base when one of its team touches it, or after  |
| `CaptureTheFlagGame` | 591 | Capture the Flag (plan 6.2), in its two kinds, the owner's two of 22/11: « 1. |
| `ChaseGame` | 366 | Chase (Abel's mode of 29/11 for three players): on a Bed Wars map of 8 teams, two players together against one alone, all three with one life (final kill, no bed): the two win the round by killing the one alone; the one alone, by killing both, or by staying alive until the end of the round (chase.secondes, 3 minutes). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `ChoiceMenu` | 112 | A menu of a few choices of a mode (the handicap of Bed Fight Handicap, the shop of Emerald Rush+): the options in rows of up to ROW under an empty top row, each row centred; a click on one tells the mode which. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `ClutchScenarioGame` | 274 | Clutch Scenario: a real Ranked Bedwars game (1v1, 1v2, 1v3, 1v4, as Invis Practice and the Bed Break Simulator: the owner's choice, 22/11) on Sky Rise or Archway (the maps of the mode in config.yml), the two teams on opp |
| `CtfMaps` | 452 | The maps of Capture the Flag, made by the plugin the first time a mode plays them (as the demo map), red in the west and blue in the east, over the void:     CtfBridge, for the CTF of The Bridge: two bases of quartz face |
| `Defense` | 274 | A bed defense built by the game, as players build theirs: layer after layer around the bed, the first layer touching it (the 8 blocks around and on top), each next one around the last (26 blocks for two layers, 58 for th |
| `DemoMap` | 100 | A small map of our own, made by the plugin the first time it starts, so that a game can be played before any real map is set up: two islands facing each other (red in the west, blue in the east), each with its spawn, bed |
| `Disk` | 94 | Files of the plugin and of the game worlds. |
| `EcoRoundsGame` | 459 | Eco Rounds (Abel, 2/12: Bed Fight Economy, « pas mal mais faudrait revoir », reworked), 1v1 or 2v2: Bed Fight in rounds (RoundsBedFightGame) with the kit of Bed Wars (a wooden sword, leather armour, nothing else). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `EmeraldRushGame` | 370 | Emerald Rush+ (Abel, 2/12: the Emerald Rush of Minemen, « plus Bedwars »), 1v1, 2v2 or 3v3 on a map of Ranked Bed Wars. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `FastBedwarsGame` | 59 | Fast Bedwars (plan 6.1: « un Bedwars simplifié, inspiré du Bedwars de 2018, rapide, simple et amusant »), as proposed on 21/11: a game of Bed Wars on the maps of Bed Wars, made fast by its forges (forge.modes in config.y |
| `FastShopGame` | 503 | Fast Shop: buying in the item shop as fast as possible, with the player's own quick buy (copied from Hypixel in the lobby: the emerald of the kit editor, or /hypixel import name). |
| `FastShopRecords` | 219 | The best times of Fast Shop, list by list: each player's best, and the name they had then, kept in fastshop.yml of the plugin's folder, written away from the main thread. |
| `FfaGame` | 979 | A free for all on a Bed Wars map, open to everyone: players join and leave when they like, each for themselves, and come back at once after a death (in the arena, three seconds after it), on the island farthest from the  |
| `FfaSpawnMenu` | 84 | The menu of the FFA where a player chooses where they spawn: each spawn of the map (apparitions: in its bedwars.yml: "Top bridge", "Low", "Mid"...), then Random, among all of them, the bases and the diamonds. |
| `FireballBlast` | 66 | The blast of a fireball that breaks blocks. |
| `Generator` | 179 | Drops an item on its spot every so many ticks, unless enough of them lie there already. |
| `Handicap` | 75 | A handicap of Bed Fight Handicap (Abel, 2/12): what a team that won a round plays without from then on, at each life. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `HandicapBedFightGame` | 297 | Bed Fight Handicap (Abel, 2/12: « vraiment bien, la thématique est bonne »), 1v1 or 2v2: Bed Fight in rounds (RoundsBedFightGame) where each round won costs its winner a handicap (Handicap: no pickaxe, half the wool, a thinner defense...), kept until the end; to win the game, a team must win a round while it has handicap-bed-fight.handicaps-pour-gagner of them (3: four rounds won at least). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `Instance` | 228 | A copy of a map, loaded as a world of its own, where one game is played at a time. |
| `Instances` | 337 | The game worlds: copies of the maps, named bw_&lt;map&gt;_&lt;n&gt;, each playing one game at a time and made ready again after it (see Instance). |
| `InvisGame` | 825 | Invis practice: from 1v1 to 1v4, 2 to 5 players on a Bed Wars map (the 20 maps of the RBW queue), in rounds of three minutes. |
| `KillBoard` | 84 | The board of the players with the most kills ever in a mode, floating in the air of an FFA beside the fight, where everyone sees it: a title, then the ten first, each with their rank and their kills. |
| `KillLines` | 40 | The lines of a final kill and of a bed broken that show the author's own count, every game together: "vaggww78 was qAbel's final #41,000. |
| `KitMenu` | 108 | The menu of the kits of a game of rounds (Attack and Defense, the Bed Break Simulator), before a round: the kits of the player's side this round (attack or defense) on the middle row, each with what it gives; the one cho |
| `Lineup` | 104 | How many players a game in rounds is for (the invis practice, the Bed Break Simulator), one of them attacking the others in turn. |
| `LobbyFight` | 285 | Lobby Fight, the fight in the waiting lobby of a Bed Wars map (salle-attente: in its bedwars.yml, see BedwarsMap.WaitingLobby): in rounds of one life (LobbyFightGame, 1v1), or for everyone (FfaGame, the FFA). |
| `LobbyFightGame` | 146 | Lobby Fight 1v1: the rounds of Top Bridge in the waiting lobby of the map (salle-attente: in its bedwars.yml; Archway FFA has one, its glass floor high over the middle), with the kit of Lobby Fight (lobby-fight-ffa: in t |
| `LoneTurns` | 210 | The 1v2 in turn of a Bed Wars game (Abel, 29/11: « des mods 2v2 a 3 »): Bed Fight 1v2 and Top BedFight 1v2. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `MapCommands` | 514 | /bw: sets up the Bed Wars maps, in the map's own world. |
| `MapDraw` | 59 | The map of the next "any map" game of each mode, drawn at random among the mode's maps. |
| `MapLeftovers` | 41 | What a map captured on a server kept of the game played there when it was saved: the iron, gold and emeralds lying on its forges and generators, the invisible armour stands of its holograms (ITEM SHOP, Tier I Diamond, Sp |
| `MapPoint` | 144 | A place in a map: a position and where it looks. |
| `MapStore` | 175 | The Bed Wars maps of the server: every folder of the world folder that holds a BedwarsMap#FILE_NAME, read when the plugin starts. |
| `NpcSpot` | 141 | Where a shop or upgrades villager really stands. |
| `PairTurns` | 176 | The rounds of a Rotation 2v2 (Abel, 29/11: « des mods 2v2 a 3 », a party of three with RagoBot): four players, the teams change at each round so that each plays with each of the three others in turn (PairRotation); a round won is a point for each of its two winners, the most rounds won win the game. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `PrivateRules` | 276 | The settings the party leader chose for a private game of Bedwars Normal (reglages-prives in config.yml); each is as in a normal game until set. |
| `PrivateWaitingLobby` | 82 | The waiting lobby of a private game of Bedwars Normal (the owner's ask of 23/11: « ça doit directement TP tous les joueurs au lobby d'attente bedwars de base et c'est là-bas que le host doit faire les settings de la map  |
| `RagoBedwars` | 350 | RagoBedwars: the Bed Wars modes played from the lobby (Ranked Bedwars 1v1 to 4v4, RBW on Sky Rise, First Rush), each on its own maps, set up with /bw or the map tool, each game in a copy of its map. |
| `RedRoverTopBedFightGame` | 73 | Red Rover Top BedFight (Abel, 29/11: « des mods 2v2 a 3 »): the Red Rover of Top Bridge (RedRoverTopBridgeGame: three players in 1v1 in turn, who waits watches), each 1v1 played as Top Bed Fight on the bridge of the owner's map (TopBedFightGame): the spawns of the map at its ends, the bridge that breaks, nobody behind the block at either end, the mode's kit in leather armour; rounds of one life, the first to red-rover.points-par-1v1-top-bed-fight rounds won (RagoPractice's config.yml) wins the 1v1. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `RedRoverTopBridgeGame` | 404 | Red Rover Top Bridge (plan 6.5, solution 1), as the Red Rovers of RagoPractice: three players or more (one team of the lobby's queue) on the top bridge, in 1v1, in turn; who waits watches above the bridge. |
| `ReplayWorlds` | 69 | The worlds of the replays of the Bed Wars games (/replay of the lobby): a free copy of the game's map, taken as a game takes one, and given back to the games when the replay is over. |
| `RisingVoidGame` | 403 | Rising Void (Abel, 2/12: « bien, à peaufiner »), 1v1, 2v2 or 1v1v1v1, on the island of RisingVoidMap: one life each. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `RisingVoidMap` | 118 | The map of Rising Void (Abel, 2/12), made by the plugin the first time a mode plays it (as the maps of Capture the Flag, CtfMaps): one round island over the void, a disc of RADIUS blocks, thinner at each layer down, with four spawns on it, red in the west, blue in the east, green in the north, yellow in the south, each on a square of its colour, and a few pillars of quartz in the middle to climb from. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `RoundKit` | 176 | A kit a player chooses before a round of Attack and Defense or of the Bed Break Simulator: its name, its icon, a few words, and its items, those of the item shop by their id, with their amount ("wool 64", "fireball 3", g |
| `RoundsBedFightGame` | 328 | Bed Fight in rounds, in the same copy of the map (Bed Fight Handicap, Eco Rounds): each round is a short Bed Fight, won by the last team standing; its beds go at bedsGoneSeconds() (sudden death), and nobody wins it at #roundEndSeconds(). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `RushDefenseGame` | 887 | Rush Defense (Abel, 2/12: « si c'est bien fait c'est excellent »): a practice alone on an island of Ranked Bed Wars. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `ShopCatalog` | 291 | What the item shop sells, by category, at the usual Bed Wars prices of a solo or doubles game. |
| `ShopItem` | 305 | Something the item shop sells: what it gives, for how much, in which category, and how it is given (a block in the team's colour, a sword that replaces the wooden one, armour kept until the end, a tool with tiers...). |
| `ShopMenu` | 167 | The item shop, laid out as on Hypixel: the Quick Buy and the categories along the top row, a row of glass under them (green under the one open), then three rows of seven items. |
| `SpawnProtection` | 27 | The protection of a player who has just respawned (Bed Fight, as on Minemen): for a moment, no enemy can hurt them; it ends at once when they hit an enemy themselves (they engaged a fight). |
| `SwapBedFightGame` | 491 | Swap Bed Fight (Abel, 2/12: « Une partie de bedfight classique 1v1, sauf que ça swap de joueur toutes les 20 secondes : comme ça tous les joueurs de la party jouent »): a Bed Fight where each team has one player on the map at a time, the others watching through their eyes. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `SwapRelay` | 63 | The relay of one team of Swap Bed Fight (SwapBedFightGame): its players in the order of their turns, the one on the map now, and who takes over next: the next one in the order who may play, back to the first after the last. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `TeamColor` | 91 | The teams a map can have, in the order they are listed: their id in bedwars.yml and in the commands, their name, their chat colour, the data value of their wool, clay and glass, and the colour of their leather armour. |
| `TopBedFightGame` | 177 | Top Bed Fight, the owner's mode on his Bed Fight map: the two players face each other on the bridge he built on top, at the build height limit, each with a block of their colour at their back. |
| `TopBedFightLoneGame` | 190 | Top BedFight 1v2, « en tenaille » (Abel, 29/11: « des mods 2v2 a 3 »): three players on the bridge of Top Bed Fight, one alone in its middle, the two others at its two ends, one at each: the one alone is caught between them, as in a 2v2 when the teammate has just died. (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `TopBridge` | 326 | The top bridge of a Top Bridge game, as the owner built it on Antenna: high above the middle of the map, a platform of wool 17 blocks wide, each half in the colour of the team on its side and a white block in the middle; |
| `TopBridgeGame` | 474 | Top Bridge, as the owner plays it: no bed, no forge, no shop, only the fight on the platform of the top bridge (the one he built on Antenna, on any map). |
| `TopBridgeRotationGame` | 158 | Top Bridge Rotation 2v2 (Abel, 29/11: « des mods 2v2 a 3 »): a party of three with RagoBot (or four players) on the top bridge of Top Bridge 2v2, the teams changing at each round so that each plays with each of the three others in turn (PairTurns, rotation-2v2.manches-top-bridge rounds of one life). (Ajoutée après le 25/11 ; lignes comptées le 5/12.) |
| `Unbreakable` | 65 | Nothing wears out in the games: every sword, tool, bow and piece of armour of a player carries the Unbreakable tag (its line hidden). |
| `UpgradeMenu` | 212 | The menu of the upgrades NPC, laid out as on Hypixel: the team upgrades on the left, the traps on the right, a row of glass, then the three places of the trap queue. |
| `Upgrades` | 207 | The team upgrades and traps of a team, bought with diamonds at the upgrades NPC, as on Hypixel: Sharpened Swords (Sharpness I on the swords and axes), Reinforced Armor (Protection I to IV), Maniac Miner (Haste I and II), |
| `Utf8Config` | 69 | A YAML file of the plugin read as UTF-8, whatever the charset of the system. |
| `Utilities` | 427 | The special items of the shop, as on Hypixel. |
| `Watchers` | 317 | Those who watch a game without playing it (the lobby's /spectate): in the spectator mode, which the players do not see, flying in the game's world and touching nothing, not even a chest. |

## Les tests (47 fichiers)
`AttackDefenseGameTest`, `BedBreakGameTest`, `BedFightGameTest`, `Bedwars2012GameTest`, `BedwarsMapTest`, `BedwarsModesTest`, `BedwarsSettingsTest`, `BlockMethodGameTest`, `BridgesTest`, `CaptureFlagsTest`, `CaptureTheFlagGameTest`, `ChaseGameTest`, `ClutchScenarioGameTest`, `CtfMapsTest`, `DemoMapTest`, `EcoRoundsGameTest`, `EmeraldRushGameTest`, `FastBedwarsGameTest`, `FfaSpawnMenuTest`, `FfaSpawnsTest`, `HandicapBedFightGameTest`, `InstanceTest`, `InvisGameTest`, `KillLinesTest`, `LineupTest`, `LobbyFightTest`, `LoneTurnsTest`, `MapDrawTest`, `MapLeftoversTest`, `MapStoreTest`, `NpcSpotTest`, `PrivateRulesTest`, `QuickDepositTest`, `RedRoverTopBridgeTest`, `RisingVoidGameTest`, `RushDefenseGameTest`, `ShopCatalogTest`, `SidebarModeTest`, `SpawnProtectionTest`, `SwapBedFightGameTest`, `TopBedFightGameTest`, `TopBridgeRotationTest`, `TopBridgeTest`, `UpgradesTest`, `Utf8ConfigTest`, `UtilitiesTest`, `WatchersTest`

Lancer : `./gradlew :rago-bedwars:test` ([[Construire et tester]]).
