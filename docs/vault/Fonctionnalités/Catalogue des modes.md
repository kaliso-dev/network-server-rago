---
type: référence
tags: [modes, catalogue]
maj: 2026-12-22
source: bukkit/rago-lobby/src/main/resources/config.yml (modes:, categories:) sur la branche de la PR #47
---
# Catalogue des modes

Tous les modes du jeu au 28/11/2026, lus dans la section `modes:` du `config.yml` fourni avec RagoLobby (branche de la PR #47, commit `3316b1f`) : **94 modes**, dont 10 cachés (`cache: true` : ils ne se lancent pas seuls ou ne sont plus dans les menus : le parent d'un groupe dont seuls les formats se jouent (`invis-practice`, `bed-break-simulator`), les tailles cachées de Bedwars Normal, le jeu interne du FFA Archway, les trois events lancés par `/host`, et 2017 Bedwars 1v1 et 2v2 gardés pour les bots de la CI). Sur le [[Serveur de test]], dont le `config.yml` est tenu à la main, le lobby annonce **92 modes** au démarrage du 28/11 à 16h30 : les mêmes, sans les deux 2017 Bedwars (OBSERVÉ, log du 28/11). Dans chaque tableau, les modes sont dans l'ordre du `config.yml`, qui est celui des menus (Practice et Duels dans l'ordre d'Abel du 27/11, Block clutch en premier). Chaque mode a un id (utilisé dans les commandes, les stats et les configs), un nom en jeu, une catégorie, un nombre d'équipes et de joueurs par équipe, et un plugin qui le joue. Retour à [[Projet]] ; la boussole qui les montre : [[Boussole et menus]].

**Depuis le 28/11** (ces tableaux ne sont pas encore repris) : au 29/11, commit `c89a450`, le `config.yml` du lobby a **105 modes** (test `LobbySettingsTest`). Les modes à 3 joueurs ajoutés le 29/11 sont décrits dans [[Red Rover et 3 Players]] : `top-bed-fight-1v2` et `red-rover-top-bed-fight` (PR #72), `block-fight-1v2`, `block-fight-rotation-2v2` et `top-bridge-rotation-2v2` (PR #73), **`chase-1v2`** (Chase, PR #74, dans les Bedwars Modes et dans 3 Players), **`juggernaut`** (Juggernaut, PR #75, dans le groupe Block Placement des Duels et dans 3 Players). Au 22/12 (`fc223d9`, branche de la PR #47), le `config.yml` du lobby a **173 modes** (`LobbySettingsTest`), dont 34 cachés ; les derniers ajoutés sont dans [[Modes et objets du 16-12]] (16/12 et 22/12), [[Entraînements]] (Ascent) et [[Events host]] (les sept modes cachés `cup-*` de la Rago Cup).

**Catégories** (`categories:`) : Practice (`entrainement`, bleu clair), Bedwars Modes (`ranked`, or ; s'appelait « RBW Modes » jusqu'au 23/11), Duels (`duels`, vert), Arenas (`arenes`, rouge ; une couleur par mode depuis le 8/12, PR #116), Fun Practice (`fun`, rose), 3 Players (`trois-joueurs`, jaune, qui reprend des modes d'autres catégories par `aussi:`), 1v3 (`un-contre-trois`, cyan foncé, depuis le 8/12 : Swap Bed fight 1v3 et, par `aussi:`, les 1v3 de Clutch Scenario, Invis Practice et Bed Break Simulator), Double (`double`, bleu, tous les 2v2 par `aussi:` sauf ceux de Fun Practice, depuis le 29/11 à la place de Party), Ranked (`classe`, or). Fun Practice est hors des stats (`stats: false`, 29/11). Un **groupe** (`groupes:`) montre plusieurs tailles d'un même jeu comme un seul objet du menu (ex. `bed-fight` : 1v1, 2v2, 1v2).

**Retirés des menus** (code et records gardés, plus jouables) : Bridge fight FFA (`bridge-fight`, retiré des Arenas le 27/11 et du `config.yml` du lobby : RagoPractice le laisse fermé au démarrage) ; **Bridge fight 1v1 et 2v2** (`bridge-fight-1v1`, `bridge-fight-2v2`, 29/11, PR #65, Abel : « Supprimer LE MOD BRIDGE FIGHT dans Duel » : cachés, stats gardées ; le **Ranked Bridge Fight 1v1** (`ranked-bridge-fight-1v1`) retiré aussi du `config.yml` du lobby, PR #66, son ELO gardé dans les stats) ; 2017 Bedwars (`fast-bedwars-1v1`, `fast-bedwars-2v2`, 27/11 : remplacé par 2012 Bedwars, gardé caché pour les bots de la CI) ; `kb-displace` et KB displace contre un bot, Pearl practice, Fireball practice (23/11) ; Combo bot, Find Your Sensitivity (22/11) ; Bow training (`bow-training`) et Block aim (`block-aim`) (28/11 au soir, liste d'Abel : Block Method 1v1 a pris la place de Block aim dans Practice) ; Rush Defense (4/12, Abel : « pour l'instant ») ; **Fireball Lab** (`fireball-lab`, PR #106 ; retiré le 6/12 par la PR #113, Abel : « Fireball lab : enleve le mod » : enlevé du `config.yml` du lobby et du site ; code et records gardés, branché nulle part) ; **le 8/12** (PR #115, cachés, code, records et stats gardés) : Bed fight Handicap (1v1, 2v2, Draft 1v1), Eco Rounds (1v1, 2v2, Fixed Budget 1v1), Battle Rush+ (1v1, 2v2), MLG Rush+ (1v1, 2v2), Pillar Race 1v1, Bed Wars Challenges (1v1, 2v2) et RBW Scenarios. Voir [[Décisions]].

Le détail de chaque jeu : [[Entraînements]], [[Duels]], [[Arènes ouvertes]], [[Bed Wars]], [[Fun Practice]], [[Red Rover et 3 Players]], [[Parties privées]], [[Events host]]. Les modes classés et l'ELO : [[Files, Ranked et ELO]].

## Ranked (`classe`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `ranked-1v1` | Ranked Bedwars 1v1 | 1v1 ; groupe `ranked`, classé (ELO RBW partagé avec 2v2, 3v3, 4v4 depuis le 3/12) | RagoBedwars | Ranked Bedwars in 1v1, on the RBW maps: one ELO with the 2v2, 3v3 and 4v4. |
| `ranked-2v2` | Ranked Bedwars 2v2 | 2v2 ; groupe `ranked`, classé (ELO) | RagoBedwars | Ranked Bedwars, two against two, on the RBW maps. |
| `ranked-3v3` | Ranked Bedwars 3v3 | 3v3 ; groupe `ranked`, classé (ELO) | RagoBedwars | Ranked Bedwars, three against three, on the RBW maps. |
| `ranked-4v4` | Ranked Bedwars 4v4 | 4v4 ; groupe `ranked`, classé (ELO) | RagoBedwars | Ranked Bedwars, four against four, on the RBW maps. |
| `ranked-bed-fight-1v1` | Ranked Bed Fight 1v1 | 1v1 ; classé (ELO) | RagoBedwars | Bed fight in 1v1, ranked: your ELO goes up or down after every game. |
| `ranked-top-bridge-1v1` | Ranked Top Bridge 1v1 | 1v1 ; classé (ELO) | RagoBedwars | Top Bridge in 1v1, ranked: the first to 5 points wins, your ELO follows. |
| ~~`ranked-bridge-fight-1v1`~~ | Ranked Bridge Fight 1v1 | **retiré le 29/11** (PR #66, Abel : « Oui enleve le aussi ») | — | plus dans le `config.yml` du lobby |
| `ranked-block-fight-1v1` | Ranked Block Placement 1v1 | 1v1 ; classé (ELO) | RagoPractice | Block placement in 1v1, ranked: first to 100, your ELO follows. |
| `ranked-sumo` | Ranked Sumo | 1v1 ; classé (ELO) | RagoPractice | The sumo duel, ranked: knock them off, your ELO follows. |
| `ranked-boxing` | Ranked Boxing | 1v1 ; classé (ELO) | RagoPractice | Boxing, ranked: first to 100 hits, your ELO follows. |

## Practice (`entrainement`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `clutch` | Block clutch | solo / ouvert ; groupe `clutch` | RagoPractice | Solo, on a small island next to the islands of the others: a hit throws you off, place your wool to save yourself. Set the knockback, the hits, a KB stick in the hotbar. |
| `clutch-top-fight` | Block clutch: top fight | solo / ouvert ; groupe `clutch` | RagoPractice | The block clutch on a top fight platform, at the build limit: no block above it. |
| `fast-defense` | Fast defense | solo / ouvert | RagoPractice | Build a bed defense as fast as you can: Ranked (end stone, glass) or duo (end stone, wool). |
| `rush-defense-solo` | Rush Defense | seul contre RagoBot (`ragobot.seul`) ; PR #91 ; **caché depuis le 4/12** (`cache: true`, Abel : « pour l'instant ») | RagoBedwars | Defend your bed on a Ranked Bed Wars island: RagoBot rushes it in waves, a trick more each wave. Score: the waves held. |
| `block-edit` | Block edit | solo / ouvert | RagoPractice | Break a block of the wall, hit the bot behind it, put the block back before it hits you. |
| `shop-practice` | Fast Shop | solo / ouvert | RagoBedwars | Buy lists of items as fast as you can, with your own Hypixel quick buy (copy it in one click: the book). |
| `extend-practice` | Extend practice | solo / ouvert | RagoPractice | Double and triple extends: jump a gap too long, extend your wool in the air (5+1, 6+0, 6+1, 7+0, 7-1, 7-2). Chain: 10 pads in a row, no stop. Ladders included. |
| `block-extend` | Block extend | solo / ouvert | RagoPractice | RagoBot hits you over a pit with Knockback II: double extend, wool and ladders, and stand on your blocks. |
| `ladder-practice` | Ladder practice | solo / ouvert | RagoPractice | Block-ladder clutch: jump from 4 to 24 blocks, wool and a ladder before the ground. |
| `block-in` | Block in practice | solo / ouvert | RagoPractice | Drop on a bed defense, block yourself in and dig to the bed: the time of each layer. |
| `block-pattern-practice` | Block Pattern Practice | solo / ouvert | RagoPractice | RagoBot runs at you: place the blocks of the technique, then hit it first. 34 techniques of Block Method, the dyes. |
| `bridge-chrono` | Timed bridge | solo / ouvert ; groupe `timed-bridge` (4/12) | RagoPractice | Bridge 16, 32 or 64 blocks against the clock, with any technique: straight or diagonal, flat or uphill, or with a turn. A record for each course. |
| `bridge-chrono-bed-fight` | Timed bridge: Bed Fight | solo, sur sa copie de la map ; groupe `timed-bridge` ; PR #100 | RagoPractice | From your base of Bed Fight, build up to the build limit and over the middle, as fast as in a real game. |
| `bridge-chrono-rbw` | Timed bridge: RBW | solo, sur sa copie de la map ; groupe `timed-bridge` ; PR #100 | RagoPractice | From your base of Archway, up to the build limit and over the middle: stairs one block up every two, as fast as you can. |
| `bridge-chrono-bed-rush` | Timed bridge: Bed Rush | solo, sur sa copie de la map ; groupe `timed-bridge` ; PR #114 (6/12) ; depuis le 8/12 (PR #115, Abel : « Timed Bridhe Bed Rush : Uniquement la map DreamGroove et aquarium. Diut casser le lit de la team opposé en face ») : jusqu'au lit de la base d'en face, sur Aquarium seulement (DreamGroove quand le serveur l'aura) | RagoPractice | On a Bed Wars map of four teams: bridge from your base to the one across the middle and break its bed, as fast as you can. |
| `block-method-1v1` | Block Method 1v1 | seul contre RagoBot ; kit de `bed-fight-1v1` | RagoBedwars | Alone against RagoBot on a Bed Fight map: it bridges at you as a player. Block it, box it, kill it: the map starts again. |
| `aim-trainer` | Aim trainer | solo / ouvert | RagoPractice | Aim training, solo, moving targets. XP for each second on the target, and a top of the best. |
| `bow-practice` | Hypixel Bow Practice | solo / ouvert | RagoPractice | A zombie comes along a bridge: knock it off with your bow, then hit it twice in the air. Three levels, the dyes. |
| `course-maker` | Course Maker | solo, sur une arène vide du plugin (PR #111) ; depuis le 6/12 **son propre objet en bas à droite de la boussole**, hors du menu de la Practice, sa catégorie gardée pour ses stats (PR #113) | RagoPractice | Build your own bridge or clutch course, play the others' and vote: the most liked go into the rotation of the week. |
| `rbw-scenarios` | RBW Scenarios | seul contre RagoBot (`ragobot.seul`), sur les maps de Ranked Bed Wars (PR #112) ; **caché depuis le 8/12** (`cache: true`, Abel : « RBW Scenario : Enlever pour le moment » ; PR #115) | RagoBedwars | Situations of a real Ranked Bed Wars game against RagoBot: stop a rush, beat a respawn, save your bed. A record each. |

## Bedwars Modes (`ranked`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `skyrise-1v1` | RBW Sky Rise 1v1 | 1v1 ; groupe `skyrise` | RagoBedwars | A solo Bedwars, RBW style, on Sky Rise. |
| `skyrise-2v2` | RBW Sky Rise 2v2 | 2v2 ; groupe `skyrise` | RagoBedwars | A duo Bedwars, RBW style, on Sky Rise. |
| `skyrise-resources-1v1` | RBW Sky Rise Resources 1v1 | 1v1 ; groupe `skyrise` | RagoBedwars | Sky Rise 1v1 with the forge and the item shop of every island: go and take their iron and gold. Slow forges. |
| `skyrise-resources-2v2` | RBW Sky Rise Resources 2v2 | 2v2 ; groupe `skyrise` | RagoBedwars | Sky Rise 2v2 with the forge and the item shop of every island: go and take their iron and gold. Slow forges. |
| `first-rush` | First rush solo | 1v1 ; groupe `first-rush` | RagoBedwars | A real Bedwars 1v1, RBW style, on two islands side by side: the first rush decides it. Choose the map. |
| `first-rush-duo` | First rush duo | 2v2 ; groupe `first-rush` | RagoBedwars | A real Bedwars 2v2, RBW style, on two islands side by side: the first rush decides it. Choose the map. |
| `first-rush-full` | First rush full map solo | 1v1 ; groupe `first-rush` | RagoBedwars | First rush 1v1 with the whole map: diamonds, emeralds and the forges of the empty islands. Choose the map. |
| `first-rush-full-duo` | First rush full map duo | 2v2 ; groupe `first-rush` | RagoBedwars | First rush 2v2 with the whole map: diamonds, emeralds and the forges of the empty islands. Choose the map. |
| `invis-practice` | Invis practice | solo / ouvert ; caché | RagoBedwars | The 20 RBW maps, 3-minute rounds: an attacker with an invis potion, from mid, against the defenders of the bed, each player in turn: a hit shows them. |
| `invis-practice-1v1` | Invis practice 1v1 | 1v1 ; groupe `invis` | RagoBedwars | An invisible attacker against one defender: 2 players, each attacks twice, in turn. |
| `invis-practice-1v2` | Invis practice 1v2 | 1v2 ; groupe `invis` | RagoBedwars | An invisible attacker against two defenders: 3 players, each attacks twice, in turn. |
| `invis-practice-1v3` | Invis practice 1v3 | 1v3 ; groupe `invis` | RagoBedwars | An invisible attacker against three defenders: 4 players, each attacks once, in turn. |
| `invis-practice-1v4` | Invis practice 1v4 | 1v4 ; groupe `invis` | RagoBedwars | An invisible attacker against four defenders: 5 players, each attacks once, in turn. |
| `clutch-scenario-1v1` | Clutch scenario 1v1 | 1v1 ; groupe `clutch-scenario` | RagoBedwars | A real RBW game: one of you has no bed and must clutch, the other's bed is defended. |
| `clutch-scenario-1v2` | Clutch scenario 1v2 | 1v2 ; groupe `clutch-scenario` | RagoBedwars | A real RBW game: the player alone has no bed and must clutch, the bed of the 2 others is defended. |
| `clutch-scenario-1v3` | Clutch scenario 1v3 | 1v3 ; groupe `clutch-scenario` | RagoBedwars | A real RBW game: the player alone has no bed and must clutch, the bed of the 3 others is defended. |
| `clutch-scenario-1v4` | Clutch scenario 1v4 | 1v4 ; groupe `clutch-scenario` | RagoBedwars | A real RBW game: the player alone has no bed and must clutch, the bed of the 4 others is defended. |
| `attack-defense-1v1` | Attack and defense 1v1 | 1v1 ; groupe `attack-defense` | RagoBedwars | Bio Hazard: the attacker on the pink bridge, one life; the defender with forge and shop. First to 3 rounds, the roles swap at each round; 3 kits to attack, 3 to defend. |
| `attack-defense-2v2` | Attack and defense 2v2 | 2v2 ; groupe `attack-defense` | RagoBedwars | Bio Hazard: one team attacks from the pink bridge, the other defends with forge and shop. First to 3 rounds, the roles swap at each round; 3 kits to attack, 3 to defend. |
| `bed-break-simulator` | Bed Break Simulator | solo / ouvert ; caché | RagoBedwars | Archway or Invasion: attack from the top with one of 3 kits and break the bed; the defenders have their forge full. 3-minute rounds, each in turn. |
| `bed-break-simulator-1v1` | Bed Break Simulator 1v1 | 1v1 ; groupe `bed-break` | RagoBedwars | One attacker against one defender: 2 players, each attacks twice, in turn. |
| `bed-break-simulator-1v2` | Bed Break Simulator 1v2 | 1v2 ; groupe `bed-break` | RagoBedwars | One attacker against two defenders: 3 players, each attacks twice, in turn. |
| `bed-break-simulator-1v3` | Bed Break Simulator 1v3 | 1v3 ; groupe `bed-break` | RagoBedwars | One attacker against three defenders: 4 players, each attacks once, in turn. |
| `bed-break-simulator-1v4` | Bed Break Simulator 1v4 | 1v4 ; groupe `bed-break` | RagoBedwars | One attacker against four defenders: 5 players, each attacks once, in turn. |
| `chase-1v2` | Chase | 1v2 (une équipe de 3) ; seul | RagoBedwars | One runs alone, two chase: one life each, no bed. Kill both or survive 3 minutes. Each runs alone in turn, the most points win. |
| `juggernaut` | Juggernaut | 1v2 (une équipe de 3) ; seul | RagoPractice | One is the Juggernaut, the two others fight him. Only he scores: a hit +1, void +10. Knock him off: you are the Juggernaut. First to 100. |
| `bedwars-normal` | Bedwars Normal | 2 to 16 ; groupe `prive` | RagoBedwars | A Bed Wars game with your party, as on Hypixel: choose a map of 4s or 2s, then everyone their team. 2 to 16 players. |
| `bedwars-normal-4s` | Bedwars Normal | 4s ; caché | RagoBedwars |  |
| `bedwars-normal-2s` | Bedwars Normal | 2s ; caché | RagoBedwars |  |
| `ffa-archway` | FFA Archway | 2 to 16 ; groupe `prive` | RagoBedwars | The FFA of Archway with your party alone, each for themselves: 30 minutes, then the kills leaderboard. 2 to 16 players. |
| `ffa-archway-partie` | FFA Archway | 2 to 16 ; caché | RagoBedwars |  |
| `bedwars-challenges-1v1` | Bed Wars Challenges 1v1 | 1v1 ; groupe `bedwars-challenges` (PR #108) ; **caché depuis le 8/12** (`cache: true`, Abel : « Ranked Bedwars Challenge : Enlever » ; PR #115) | RagoBedwars | Ranked Bedwars, one against one, with a challenge: win with it kept for its title. |
| `bedwars-challenges-2v2` | Bed Wars Challenges 2v2 | 2v2 ; groupe `bedwars-challenges` (PR #108) ; **caché depuis le 8/12** (`cache: true`, Abel : « Ranked Bedwars Challenge : Enlever » ; PR #115) | RagoBedwars | Ranked Bedwars, two against two, each with a challenge of their own, or none. |
| `protect-our-base-1v1` | Protect Our Base 1v1 | 1v1 ; groupe `protect-our-base` (icône bloc de fer) ; PR #150 (22/12) | RagoBedwars | Protect Our Base, one against one: fortify, then break their Core point by point. |
| `protect-our-base-2v2` | Protect Our Base 2v2 | 2v2 ; groupe `protect-our-base`, aussi dans Double ; PR #150 | RagoBedwars | Protect Our Base, two against two: one builds the walls, one raids their Core. |
| `protect-our-base-3v3` | Protect Our Base 3v3 | 3v3 ; groupe `protect-our-base` ; PR #150 | RagoBedwars | Protect Our Base, three against three: hold your Bastion, storm theirs. |
| `protect-our-base-4v4` | Protect Our Base 4v4 | 4v4 ; groupe `protect-our-base` ; PR #150 | RagoBedwars | Protect Our Base, four against four: plate your Core, guard the gates, break theirs. |

## Duels (`duels`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `bed-fight-1v1` | Bed fight 1v1 | 1v1 ; groupe `bed-fight` ; maps `BedFight` et, depuis la PR #157, `RagoSakura`, `RagoMesa`, `RagoTundra`, `RagoJungle`, `RagoInferno` (aussi pour les autres modes de Bed Fight) | RagoBedwars | Two islands face to face, a bed on each: bridge over, break their bed and kill them. You come back while yours stands. |
| `bed-fight-2v2` | Bed fight 2v2 | 2v2 ; groupe `bed-fight` | RagoBedwars | Bed fight, two against two: break their bed, then the last team standing wins. |
| `bed-fight-1v2` | Bed fight 1v2 | 1v2 ; groupe `bed-fight` | RagoBedwars | Bed fight, one against two: the player alone, drawn at random, has a better stuff than the two others. |
| `swap-bed-fight-1v3` | Swap Bed fight 1v3 | 1v3 ; seul mode du Swap (Abel, 2/12 ; PR #86 et #92) ; dans la catégorie **1v3** (`un-contre-trois`) depuis le 8/12, hors des Duels (Abel : « Swap Bedfight 1v3 : Décaler dans la catégorie 1v3 ») | RagoBedwars | One alone against three who take turns on the map: every 20 seconds the next one takes over where the other stood. |
| `handicap-bed-fight-1v1` | Bed fight Handicap 1v1 | 1v1 ; groupe `handicap-bed-fight` (PR #87) ; **caché depuis le 8/12** (`cache: true`, Abel : « BedFight Handicap : Enlever » ; PR #115) | RagoBedwars | Bed fight in rounds: each round you win, you take a handicap (no pickaxe, half the wool...). Win one with 3 handicaps. |
| `handicap-bed-fight-2v2` | Bed fight Handicap 2v2 | 2v2 ; groupe `handicap-bed-fight` (PR #87) ; **caché depuis le 8/12** (`cache: true`, Abel : « BedFight Handicap : Enlever » ; PR #115) | RagoBedwars | Bed fight Handicap, two against two: each round won costs your team a handicap. |
| `handicap-draft-bed-fight-1v1` | Bed fight Handicap Draft 1v1 | 1v1 ; groupe `handicap-bed-fight` (PR #87) ; **caché depuis le 8/12** (`cache: true`, Abel : « BedFight Handicap : Enlever » ; PR #115) | RagoBedwars | Bed fight Handicap, but the loser of each round chooses the handicap of the winner. |
| `eco-rounds-1v1` | Eco Rounds 1v1 | 1v1 ; groupe `eco-rounds` (PR #88) ; **caché depuis le 8/12** (`cache: true`, Abel : « Eco Round : Enlever » ; PR #115) | RagoBedwars | Bed fight in rounds: before each one, buy with your bank. Survive and keep what you did not use. First to 4 rounds. |
| `eco-rounds-2v2` | Eco Rounds 2v2 | 2v2 ; groupe `eco-rounds` (PR #88) ; **caché depuis le 8/12** (`cache: true`, Abel : « Eco Round : Enlever » ; PR #115) | RagoBedwars | Eco Rounds, two against two: buy for the rush or save for the next round. |
| `eco-fixed-budget-1v1` | Eco Rounds Fixed Budget 1v1 | 1v1 ; groupe `eco-rounds` (PR #88) ; **caché depuis le 8/12** (`cache: true`, Abel : « Eco Round : Enlever » ; PR #115) | RagoBedwars | Eco Rounds with the same budget for both at each round: only what you buy counts. |
| `rising-void-1v1` | Rising Void 1v1 | 1v1 ; groupe `rising-void` (PR #89 ; v2 PR #131, 13/12 ; perle et Wind Boosts PR #137, 14/12 ; 2e map `RagoGrove` PR #157) | RagoBedwars | Nobody gets hurt: hits only push. The void rises, your wool never runs out. Knock your foe in: last one wins. |
| `rising-void-2v2` | Rising Void 2v2 | 2v2 ; groupe `rising-void` (PR #89 ; v2 PR #131, 13/12 ; perle et Wind Boosts PR #137, 14/12 ; 2e map `RagoGrove` PR #157) | RagoBedwars | Rising Void, two against two: endless wool, hits that only push; the last team above the void wins. |
| `rising-void-1v1v1v1` | Rising Void 1v1v1v1 | 1v1v1v1 ; groupe `rising-void` (PR #89 ; v2 PR #131, 13/12 ; perle et Wind Boosts PR #137, 14/12 ; 2e map `RagoGrove` PR #157) | RagoBedwars | Rising Void, four players, each for themselves: endless wool, hits that only push. Last one above the void wins. |
| `emerald-rush-1v1` | Emerald Rush+ 1v1 | 1v1 ; groupe `emerald-rush` (PR #90) ; maps `RagoQuarry` (PR #128, 13/12 ; v2 PR #129) et `RagoSkyport` (PR #157) | RagoBedwars | Bring emeralds back to your base for lives; lives pay the shop. Defend your emerald block as a bed. |
| `emerald-rush-2v2` | Emerald Rush+ 2v2 | 2v2 ; groupe `emerald-rush` (PR #90) ; maps `RagoQuarry` (PR #128, 13/12 ; v2 PR #129) et `RagoSkyport` (PR #157) | RagoBedwars | Emerald Rush+, two against two: the lives are the team's. |
| `emerald-rush-3v3` | Emerald Rush+ 3v3 | 3v3 ; groupe `emerald-rush` (PR #90) ; maps `RagoQuarry` (PR #128, 13/12 ; v2 PR #129) et `RagoSkyport` (PR #157) | RagoBedwars | Emerald Rush+, three against three: rotate, defend, rush. |
| `battle-rush-1v1` | Battle Rush+ 1v1 | 1v1 ; groupe `battle-rush` (PR #104) ; **caché depuis le 8/12** (`cache: true`, Abel : « Battle Rush : Enlever » ; PR #115) | RagoPractice | Bridge across, knock them off, step on their goal: a point. Hits only push. Your blocks go sooner each point. First to 5. |
| `battle-rush-2v2` | Battle Rush+ 2v2 | 2v2 ; groupe `battle-rush` (PR #104) ; **caché depuis le 8/12** (`cache: true`, Abel : « Battle Rush : Enlever » ; PR #115) | RagoPractice | Battle Rush+, two against two: one rushes, one guards the goal. |
| `mlg-rush-1v1` | MLG Rush+ 1v1 | 1v1 ; groupe `mlg-rush` (PR #105) ; **caché depuis le 8/12** (`cache: true`, Abel : « MLG rush : enlever » ; PR #115) | RagoPractice | Break their bed: a point. A stone sword, 32 wool a point. The height limit drops; your bed gets a layer when you score. First to 5. |
| `mlg-rush-2v2` | MLG Rush+ 2v2 | 2v2 ; groupe `mlg-rush` (PR #105) ; **caché depuis le 8/12** (`cache: true`, Abel : « MLG rush : enlever » ; PR #115) | RagoPractice | MLG Rush+, two against two: one rushes, one guards the bed. |
| `rbw-roles-2v2` | RBW Roles 2v2 | 2v2 ; groupe `rbw-roles` (PR #107) | RagoBedwars | Bed fight, two against two, each in a role of RBW: pick two of bridger, rusher, defender and support. |
| `rbw-roles-4v4` | RBW Roles 4v4 | 4v4 ; groupe `rbw-roles` (PR #107) | RagoBedwars | Bed fight, four against four: a bridger, a rusher, a defender and a support in each team. |
| `rush-to-mid-1v1` | Rush to Mid 1v1 | 1v1 ; groupe `rush-to-mid` (PR #109) ; map Aquarium (PR #134, 13/12) | RagoBedwars | Rush to Mid, one against one: hold the mid, first to 3. |
| `rush-to-mid-2v2` | Rush to Mid 2v2 | 2v2 ; groupe `rush-to-mid` (PR #109) ; map Aquarium (PR #134, 13/12) | RagoBedwars | Rush to Mid, two against two: one holds the mid, one fights. |
| `tower-fast-1v1` | Tower Fast 1v1 | 1v1 ; groupe `tower-fast` (PR #120, 12/12 ; nouvelle map PR #133, 13/12 ; 2e map `RagoAtlantis` PR #157) | RagoBedwars | Tower Fast, one against one: first to 5 points. |
| `tower-fast-2v2` | Tower Fast 2v2 | 2v2 ; groupe `tower-fast` (PR #120, 12/12 ; nouvelle map PR #133, 13/12 ; 2e map `RagoAtlantis` PR #157) | RagoBedwars | Tower Fast, two against two: one attacks, one defends. |
| `fireball-royale-1v1` | Fireball Royale 1v1 | 1v1 ; groupe `fireball-royale` ; maps `RagoBlaze` et `RagoOlympus` (PR #157), kit de `bed-fight-1v1` (PR #121, 12/12 ; sa map PR #136, 14/12) | RagoBedwars | Fireball Royale, one against one: loot, fireballs, beds, then the zone closes. |
| `fireball-royale-2v2` | Fireball Royale 2v2 | 2v2 ; groupe `fireball-royale` ; maps `RagoBlaze` et `RagoOlympus` (PR #157), kit de `bed-fight-1v1` (PR #121, 12/12 ; sa map PR #136, 14/12) | RagoBedwars | Fireball Royale, two against two: the last team in wins. |
| `fireball-royale-1v1v1v1` | Fireball Royale 1v1v1v1 | 1v1v1v1 ; groupe `fireball-royale` ; maps `RagoBlaze` et `RagoOlympus` (PR #157), kit de `bed-fight-1v1` (PR #121, 12/12 ; sa map PR #136, 14/12) | RagoBedwars | Fireball Royale, four players, each for themselves. |
| `fireball-royale-8` | Fireball Royale 8 Players | 8 équipes de 1, format « 8 players » ; groupe `fireball-royale` ; maps `RagoBlaze` et `RagoOlympus` (PR #157), kit de `bed-fight-1v1` (PR #121, 12/12 ; sa map PR #136, 14/12) | RagoBedwars | Fireball Royale, eight players each for themselves: every island of Rago Blaze. |
| `battle-royale-solo` | Battle Royale Solo | 1 joueur par équipe, 4 à 16 joueurs (16 équipes au plus), format « Solo » ; groupe `battle-royale` ; map `RagoAtlas` (PR #122, 12/12 ; v3 PR #138, 14/12) | RagoBedwars | Battle Royale, each for themselves: 4 to 16 players, the last one standing wins. |
| `battle-royale-duo` | Battle Royale Duo | 2 joueurs par équipe, 4 à 16 joueurs (8 équipes au plus), format « Duo » ; groupe `battle-royale` ; map `RagoAtlas` (PR #122, 12/12 ; v3 PR #138, 14/12) | RagoBedwars | Battle Royale, two by two: up to eight teams, the last team standing wins. |
| `bed-hunt-1v1` | Bed Hunt 1v1 | 1v1 ; groupe `bed-hunt` ; map `RagoWilds` (PR #124, 12/12 ; survie PR #135, 14/12) | RagoBedwars | Bed Hunt, one against one: hide your bed, find theirs. |
| `bed-hunt-2v2` | Bed Hunt 2v2 | 2v2 ; groupe `bed-hunt` ; map `RagoWilds` (PR #124, 12/12 ; survie PR #135, 14/12) | RagoBedwars | Bed Hunt, two against two: one guards, one hunts. |
| `bridge-race` | Bridge Race | 1 joueur par équipe, 2 à 8 joueurs, format « Solo » ; map `RagoSkyway` (PR #125, 12/12 ; v2 PR #132, 13/12 ; sans ponts brisés PR #139, 15/12) | RagoBedwars | 2 to 8 players bridge from island to island and knock each other off, the Storm behind them. Limited lives: first on the Summit wins. |
| `rail-rush-2v2` | Rail Rush 2v2 | 2v2 ; groupe `rail-rush` ; map `RagoRailway` (PR #126, 13/12 ; checkpoints PR #130) | RagoBedwars | Rail Rush, two against two: escort your cart, halt to halt. |
| `rail-rush-4v4` | Rail Rush 4v4 | 4v4 ; groupe `rail-rush`, kit de `rail-rush-2v2` ; map `RagoRailway` (PR #126, 13/12 ; checkpoints PR #130) | RagoBedwars | Rail Rush, four against four: lay, break, hold the halts. |
| `pillar-race-1v1` | Pillar Race 1v1 | 1v1 (PR #110) ; **caché depuis le 8/12** (`cache: true`, Abel : « Pillar Race : Enlever » ; PR #115) | RagoPractice | Pillar up side by side to the height limit, then bridge to the island: first on it scores. Hits only push. First to 5. |
| `top-bed-fight-1v1` | Top BedFight 1v1 | 1v1 | RagoBedwars | On the bridge at the top of Bed fight: kill them or knock them off, rounds of one life, the first to 5 points wins. |
| `block-fight-1v1` | Block placement 1v1 | 1v1 ; groupe `block-placement` | RagoPractice | On the block placement maps, as on Minemen: each hit is a point, the void costs 10. Build, clutch, knock them off: first to 100. |
| `block-fight-2v2` | Block placement 2v2 | 2v2 ; groupe `block-placement` | RagoPractice | Block placement, two against two: each hit is a point, the void costs 10. First to 100. |
| `bridge-fight-1v1` | Bridge fight 1v1 | 1v1 ; groupe `bridge-fight` ; **caché depuis le 29/11** (PR #65) | RagoPractice | A real 1v1 on a platform of its own, no blocks: a kill or a fall is a point. First to 5. |
| `bridge-fight-2v2` | Bridge fight 2v2 | 2v2 ; groupe `bridge-fight` ; **caché depuis le 29/11** (PR #65) | RagoPractice | The bridge fight, two against two on one platform: when a whole team is out, the other scores. First to 5. |
| `top-bridge-1v1` | Top Bridge 1v1 | 1v1 ; groupe `top-bridge` ; 10 laines depuis le 12/12 (PR #119) | RagoBedwars | On top of the top bridge of Antenna, on the 20 RBW maps: no bed, rounds of one life, 10 wool to clutch. The first to 5 points wins. |
| `top-bridge-2v2` | Top Bridge 2v2 | 2v2 ; groupe `top-bridge` ; 10 laines depuis le 12/12 (PR #119) | RagoBedwars | Top Bridge, two against two, 10 wool to clutch: the first team to 5 points. |
| `block-edit-duel` | Block edit 1v1 | 1v1 | RagoPractice | A wall of wool between you: open, hit, close before they hit you back. First to 5. |
| `lobby-fight-1v1` | Lobby Fight 1v1 | 1v1 | RagoBedwars | In the waiting lobby of Archway FFA, with the kit of Lobby Fight: rounds of one life, knock them out; the first to 3 points wins. |
| `red-rover-sumo` | Red Rover Sumo | 1v1v1 ; groupe `red-rover` | RagoPractice | Three players, 1v1 in turn on the sumo platform: who waits watches the 1v1. |
| `red-rover-block-edit` | Red Rover Block Edit | 1v1v1 ; groupe `red-rover` | RagoPractice | Three players, 1v1 in turn at the wall of wool: a clean edit wins the 1v1. |
| `red-rover-block-placement` | Red Rover Block Placement | 1v1v1 ; groupe `red-rover` | RagoPractice | Three players, 1v1 in turn on the block placement maps: a hit +1, the void +10, first to 10 wins the 1v1. |
| `red-rover-top-bridge` | Red Rover Top Bridge | 1v1v1 ; groupe `red-rover` | RagoBedwars | Three players, 1v1 in turn on the top bridge: a round of one life wins the 1v1. |
| `boxing` | Boxing | 1v1 | RagoPractice | First to 100 hits, to work on your combos. /speed: Speed II off or on. |
| `sumo` | Sumo duel | 1v1 | RagoPractice | Knock the other player off the platform: great for working on knockback. |
| `fireball` | Fireball fight | 1v1 | RagoPractice | Fireballs and TNT: break their bed, the last one standing wins. Blasts and falls do no damage. |
| `bow-duel` | Bow duel | 1v1 | RagoPractice | Bow 1v1 on Archway, the base against the middle: each arrow that hits is a point. First to 10. |
| `event-sumo` | Sumo event | solo / ouvert ; caché | RagoPractice | Hosted with /host: one 1v1 at a time, the last one in wins. |
| `event-brackets` | Brackets event | solo / ouvert ; caché | RagoPractice | Hosted with /host: a 1v1 tournament with a Bed Wars kit. |
| `event-lms` | Last Man Standing event | solo / ouvert ; caché | RagoPractice | Hosted with /host: everyone at once, the last one standing wins. |

## Arenas (`arenes`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `top-bridge-ffa` | Top Bridge FFA | solo / ouvert ; 10 laines depuis le 12/12 (PR #119) | RagoBedwars | Everyone on the top bridge of Invasion, in diamond armour, 10 wool to clutch: knock them off; back on top at each death. |
| `ffa` | Bedwars FFA: Archway | solo / ouvert ; avant le 8/12 : FFA Ranked Bedwars (PR #116) | RagoBedwars | Everyone against everyone on Archway, in diamond armour, with fireballs, a pearl and wool. Spawn on the top bridge, the emeralds, the diamonds, a base or at random. A kill heals you and gives your kit back. |
| `ffa-low-mid-artemis` | Bedwars FFA: Artemis | solo / ouvert ; avant le 8/12 : Low Mid FFA Artemis (PR #116) | RagoBedwars | The Bedwars FFA on Artemis, a low mid, no top bridge: spawn on the emeralds, the diamonds, a base or at random. A kill heals you and gives your kit back. (29/11, PR #67) |
| `lobby-fight-ffa` | Lobby Fight FFA | solo / ouvert | RagoBedwars | Fight in the waiting lobby of Archway: a sword, 5 golden apples (back to 5 at each kill), 3 fireballs, blocks, a pickaxe, a pearl and shears. Fall out of it and you die. |
| `free-ffa` | Warm-up Arena: Classic | solo / ouvert ; avant le 8/12 : Arena Free (PR #116) | RagoPractice | Warm up with everyone, a sword only: the hits never kill, only the void sends you back. The same arena with blocks: Warm-up Arena: Blocks. |
| `block-fight-arena` | Warm-up Arena: Blocks | solo / ouvert ; avant le 8/12 : Block placement arena (PR #116) | RagoPractice | The Warm-up Arena with blocks: wool and shears, the hits only push: knock them off into the void. Your blocks break after 15 seconds. |

## Fun Practice (`fun`)

| Id | Nom en jeu | Format | Plugin | Ce que c'est (texte du jeu) |
|---|---|---|---|---|
| `fireball-knockback` | Fireball Fight | 1v1v1 | RagoPractice | Three players on a big platform over the void: knock them off with fireballs. Double jump, and wool that goes fast. No hits, no damage. |
| `snowball-spleef` | Snowball Spleef | 1v1 | RagoPractice | Break the snow under them: each block gives a snowball that breaks the snow too, or pushes them. Two floors, no hand hits: don't fall! |
| `parkour-duel` | Parkour Duel | 1v1 | RagoPractice | Race them on your own lane: five sections, four checkpoints. A fall takes you back to the last one. First to the finish wins! |
| `ctf-bridge-1v1` | CTF The Bridge 1v1 | 1v1 ; groupe `ctf-bridge` ; maps `CtfBridge` et `RagoMoonbase` (PR #157) | RagoBedwars | The Bridge with a flag: take theirs at the back of their base and bring it home over the bridge to capture it. |
| `ctf-bridge-2v2` | CTF The Bridge 2v2 | 2v2 ; groupe `ctf-bridge` ; maps `CtfBridge` et `RagoMoonbase` (PR #157) | RagoBedwars | CTF The Bridge, two against two: one takes their flag, the other guards yours. |
| `ctf-castle-2v2` | CTF Castle 2v2 | 2v2 ; groupe `ctf-castle` | RagoBedwars | Castle against castle, a mid between: Bed Wars with a flag in each keep in place of the bed. Bring theirs to yours. |
| `ctf-castle-4v4` | CTF Castle 4v4 | 4v4 ; groupe `ctf-castle` | RagoBedwars | CTF Castle, four against four: defend your keep, raid theirs. |
| `bedwars-2012-1v1` | 2012 Bedwars 1v1 | 1v1 ; groupe `bedwars-2012` | RagoBedwars | A rush of 2012, one against one: hide your bed in the first minute. Clay, diamonds and emeralds, no upgrades. |
| `bedwars-2012-2v2` | 2012 Bedwars 2v2 | 2v2 ; groupe `bedwars-2012` | RagoBedwars | A rush of 2012, two against two: hide your bed in the first minute. Clay, diamonds and emeralds, no upgrades. |
| `bedwars-2012` | 2012 Bedwars 4v4 | 4v4 ; groupe `bedwars-2012` | RagoBedwars | A rush of 2012, four against four: hide your bed in the first minute. Clay, diamonds and emeralds, no upgrades. |
| `bedwars-2012-classique` | 2012 Bedwars Classic | 4v4 ; groupe `bedwars-2012` | RagoBedwars | The same rush without the diamonds and the emeralds: the forges of the bases only. |
| `fast-bedwars-1v1` | 2017 Bedwars 1v1 | 1v1 ; caché | RagoBedwars | Bed Wars made fast: faster forges, earlier events, the beds gone at 15 minutes, a smaller shop, no upgrades. |
| `fast-bedwars-2v2` | 2017 Bedwars 2v2 | 2v2 ; caché | RagoBedwars | 2017 Bedwars, two against two: rush fast, defend fast. |
