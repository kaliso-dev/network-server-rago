---
type: historique
tags: [historique, pr, github]
maj: 2026-12-21
---
# Pull requests

Toutes les PR du dépôt `kaliso-dev/network-server-rago` au 05/12/2026, puis les suivantes jusqu'à la #147 (21/12 : 72 PR ouvertes). État actuel des branches : [[Branches et PR]]. Retour à [[Chronologie du projet]].

## Ouvertes
| PR | Titre | Branche | Note |
|---|---|---|---|
| **#47** | Reset des arènes, spectateurs, kit Bed Fight, stats fiables, et checklist de la sortie publique | `claude/project-thread-wi9w0x` | ouverte le 21/11 ; **tout le travail sur le jeu depuis le 21/11** (215 commits au 29/11, dont les PR #54 à #58, #60 à #67, #69 et #71) ; sans conflit avec `main` ; la fusion attend Sofiene ou Abel |
| #53 | Vault : réponses d'Abel du 26/11, PR #48 et #10 fermées, accord d'Abel | `claude/vault-abel-26-11` | ouverte le 26/11 ; `docs/vault/` et `CLAUDE.md` seulement ; la fusion attend Abel ou Sofiene |
| #68 | Bed Wars: tell the Rago Practice mods when an enemy buys obsidian | `claude/practice-mods-obby-alert` | ouverte le 29/11, base `claude/project-thread-wi9w0x` ; alerte d'achat d'obsidienne pour les mods de test d'Abel (canal `rago:practice`, permission `rago.practice.mods`) ; CI 14/14 verte sur `f2f8fd4` ; installée sur le serveur de test le 29/11 à 1h41 ; la fusion attend Abel ou Sofiene |
| #59 | Vault : PR #54 à #57, installation du 28/11, Block Method | `claude/vault-28-11` | ouverte le 28/11, base `claude/vault-abel-26-11` : à fusionner après la #53 ; `docs/vault/` seulement |
| #70 | Vault : PR #68 (alerte d'achat d'obsidienne des mods de test d'Abel), installée à 1h41 | `claude/vault-29-11-obby-alert` | vault (la PR #68), base `claude/vault-28-11` ; ouverte le 29/11 |
| #81 | Vault: lobby decor v9 installed on the test server | `claude/vault-lobby-v3-29-11` | vault (décor du lobby, serveur de test des 1 et 2/12), base `main` ; ouverte le 29/11 |
| #85 | Vault: research on popular modes and 12 new mode ideas (1/12) | `claude/vault-modes-1-12` | vault du 1/12 au 5/12, base `main` ; **contient depuis le 5/12 les PR de vault #53, #59, #70 et #81** ; ouverte le 1/12 |
| #147 | Vault: plan to redo the maps and modes (21/12), PR #146 | `claude/rago-maps-modes-refonte-2dri9h` | vault du 21/12 (fil cloud « Maps et modes »), base `claude/vault-modes-1-12` (la #85) : à fusionner après la #85 ; ouverte le 21/12 |
| #82 | Lobby: quests NPC looks the way its point was placed | `claude/lobby-quests-npc-facing` | pile du 1/12 au 5/12, base `claude/project-thread-wi9w0x` ; ouverte le 1/12 |
| #83 | Lobby: return point after games, /spawn and /l; stray NPC names; daily chest kept | `claude/lobby-return-spawn` | pile du 1/12 au 5/12, base `claude/lobby-quests-npc-facing` ; ouverte le 1/12 |
| #84 | Lobby menus: Block clutch top fight shows a red wool again | `claude/clutch-top-fight-red-wool` | pile du 1/12 au 5/12, base `claude/lobby-return-spawn` ; ouverte le 1/12 |
| #86 | Swap Bed Fight: one player of each team on the map, swapping every 20 s | `claude/swap-bed-fight` | pile du 1/12 au 5/12, base `claude/clutch-top-fight-red-wool` ; ouverte le 2/12 |
| #87 | Add Bed Fight Handicap (Abel, 2/12) | `claude/handicap-bed-fight` | pile du 1/12 au 5/12, base `claude/swap-bed-fight` ; ouverte le 2/12 |
| #88 | Add Eco Rounds (Abel, 2/12) | `claude/eco-rounds` | pile du 1/12 au 5/12, base `claude/handicap-bed-fight` ; ouverte le 2/12 |
| #89 | Add Rising Void (Abel, 2/12) | `claude/rising-void` | pile du 1/12 au 5/12, base `claude/eco-rounds` ; ouverte le 2/12 |
| #90 | Add Emerald Rush+ (Abel, 2/12) | `claude/emerald-rush` | pile du 1/12 au 5/12, base `claude/rising-void` ; ouverte le 2/12 |
| #91 | Add Rush Defense (Abel, 2/12) | `claude/rush-defense` | pile du 1/12 au 5/12, base `claude/emerald-rush` ; ouverte le 2/12 |
| #92 | Swap Bed Fight in 1v3 only (Abel, 2/12) | `claude/swap-1v3-only` | pile du 1/12 au 5/12, base `claude/rush-defense` ; ouverte le 2/12 |
| #93 | Lobby: the links wall (Rago Optimizer, Rago Client, Rago Practice) | `claude/links-wall` | pile du 1/12 au 5/12, base `claude/swap-1v3-only` ; ouverte le 2/12 |
| #94 | Lobby: stats menu, categories centred with a row of space at the end | `claude/stats-menu-rows` | pile du 1/12 au 5/12, base `claude/links-wall` ; ouverte le 3/12 |
| #95 | Lobby: Rago Shop, a row of space under the points | `claude/shop-menu-rows` | pile du 1/12 au 5/12, base `claude/stats-menu-rows` ; ouverte le 3/12 |
| #96 | Lobby: Titles menu, a row of space under the name tag | `claude/titles-menu-row` | pile du 1/12 au 5/12, base `claude/shop-menu-rows` ; ouverte le 3/12 |
| #97 | Lobby: Settings menu, a row of space above Go back | `claude/settings-menu-row` | pile du 1/12 au 5/12, base `claude/titles-menu-row` ; ouverte le 3/12 |
| #98 | Lobby: Ranked Bedwars 1v1/2v2 and 3v3/4v4 share their ELO | `claude/rbw-shared-elo` | pile du 1/12 au 5/12, base `claude/settings-menu-row` ; ouverte le 3/12 |
| #99 | Lobby: recolour, a clean base as on Hypixel with red for the touch of Rago | `claude/recolor` | pile du 1/12 au 5/12, base `claude/rbw-shared-elo` ; ouverte le 4/12 |
| #100 | Timed bridge on Bed Fight and Archway, alone; menus: most played first | `claude/timed-bridge-maps` | pile du 1/12 au 5/12, base `claude/recolor` ; ouverte le 4/12 |
| #101 | Never lost: /help, /rejoin in Bed Wars, queue line, idle queues, /report alone | `claude/ux-not-lost` | pile du 1/12 au 5/12, base `claude/timed-bridge-maps` ; ouverte le 5/12 |
| #102 | Retention: monthly boards, live win streaks, unranked settings, achievements, Hall of Fame, clans | `claude/retention` | pile du 1/12 au 5/12, base `claude/ux-not-lost` ; ouverte le 5/12 |
| #103 | Ranked Bed Wars: ELO given back after a cheating ban, season item bans, map vote and captains' draft | `claude/rbw-ranked` | pile du 1/12 au 5/12, base `claude/retention` ; ouverte le 5/12 |
| #104 | Battle Rush+: step on the other side's goal, which moves at each point | `claude/battle-rush` | pile du 1/12 au 5/12, base `claude/rbw-ranked` ; ouverte le 5/12 |
| #105 | MLG Rush+: MLG Rush with the rules of Ranked Bed Wars | `claude/mlg-rush` | pile du 1/12 au 5/12, base `claude/battle-rush` ; ouverte le 5/12 |
| #106 | Add Fireball Lab: fireball and TNT jumps on the Bed Wars maps, scored | `claude/fireball-lab` | pile du 1/12 au 5/12, base `claude/mlg-rush` ; ouverte le 5/12 |
| #107 | Add RBW Roles: Bed Fight in 2v2 or 4v4 with the roles of Ranked Bed Wars | `claude/rbw-roles` | pile du 1/12 au 5/12, base `claude/fireball-lab` ; ouverte le 5/12 |
| #108 | Add Bed Wars Challenges: Ranked Bedwars with a challenge that earns a title | `claude/bedwars-challenges` | pile du 1/12 au 5/12, base `claude/rbw-roles` ; ouverte le 5/12 |
| #109 | Add Rush to Mid: hold the diamond, the mid, then the other base | `claude/rush-to-mid` | pile du 1/12 au 5/12, base `claude/bedwars-challenges` ; ouverte le 5/12 |
| #110 | Add Pillar Race: pillar up side by side, first on the island scores | `claude/pillar-race` | pile du 1/12 au 5/12, base `claude/rush-to-mid` ; ouverte le 5/12 |
| #111 | Add Course Maker: players build bridge and clutch courses, vote, weekly rotation | `claude/course-maker` | pile du 1/12 au 6/12, base `claude/pillar-race` ; ouverte le 6/12 |
| #112 | Add RBW Scenarios: situations of a real game against RagoBot, a record each | `claude/rbw-scenarios` | pile du 1/12 au 6/12, base `claude/course-maker` ; ouverte le 6/12 |
| #113 | Abel's feedback of 6/12: one start in Course Maker, its own corner, no Fireball Lab, RagoBot last | `claude/abel-feedback-6-12` | pile du 1/12 au 6/12, base `claude/rbw-scenarios` ; ouverte le 6/12 |
| #121 | Fireball Royale: Bed Wars with fireballs, loot and a closing zone | `claude/fireball-royale` | pile du 1/12 au 12/12, base `claude/tower-fast` ; ouverte le 12/12 |
| #122 | Battle Royale: a new mode in Solo and Duo, 4 to 16 players on its own map, the Rago Isles | `claude/battle-royale` | pile du 1/12 au 12/12, base `claude/fireball-royale` ; ouverte le 12/12 |
| #123 | /forcestart: admins start a queue now with the players there | `claude/forcestart` | pile du 1/12 au 12/12, base `claude/battle-royale` ; ouverte le 12/12 |
| #124 | Bed Hunt: hide your bed in a wild valley, then hunt the enemy bed | `claude/bed-hunt` | pile du 1/12 au 12/12, base `claude/forcestart` ; ouverte le 12/12 |
| #125 | Bridge Race: bridge from island to island to the Summit, with limited lives | `claude/bridge-race` | pile du 1/12 au 12/12, base `claude/bed-hunt` ; ouverte le 12/12 |
| #126 | Rail Rush: lay rails for a cart of TNT to the other depot, on a map of its own | `claude/rail-rush` | pile du 1/12 au 13/12, base `claude/bridge-race` ; ouverte le 13/12 |
| #127 | Games wait for every player's client before the countdown | `claude/party-load-wait` | pile du 1/12 au 13/12, base `claude/rail-rush` ; ouverte le 13/12 |
| #128 | Emerald Rush+: its own map, the Rago Quarry | `claude/emerald-rush-map` | pile du 1/12 au 13/12, base `claude/party-load-wait` ; ouverte le 13/12 |
| #129 | Emerald Rush+ v2: a Geode by each camp, gameplay structures, the kit of each life | `claude/emerald-rush-v2` | pile du 1/12 au 13/12, base `claude/emerald-rush-map` ; ouverte le 13/12 |
| #130 | Rail Rush: checkpoints, a locked track and a bigger map with ways across | `claude/rail-rush-checkpoints` | pile du 1/12 au 13/12, base `claude/emerald-rush-v2` ; ouverte le 13/12 |
| #131 | Rising Void v2: no damage, endless wool, map structures, supply items | `claude/rising-void-sumo` | pile du 1/12 au 13/12, base `claude/rail-rush-checkpoints` ; ouverte le 13/12 |
| #132 | Bridge Race v2: a fair start, the Storm, bigger islands with high roads, spans and perches | `claude/bridge-race-v2` | pile du 1/12 au 13/12, base `claude/rising-void-sumo` ; ouverte le 13/12 |
| #133 | Tower Fast: a new map with three ways and a wall of cobwebs before each pool | `claude/tower-fast-map-v2` | pile du 1/12 au 13/12, base `claude/bridge-race-v2` ; ouverte le 13/12 |
| #134 | Rush to Mid v2: Aquarium only, every round at the mid, longer holds, a shop | `claude/rush-to-mid-v2` | pile du 1/12 au 13/12, base `claude/tower-fast-map-v2` ; ouverte le 13/12 |
| #135 | Bed Hunt: survival loot, break the map, mine, craft, buried chests | `claude/bed-hunt-survival` | pile du 1/12 au 15/12, base `claude/rush-to-mid-v2` ; ouverte le 14/12 |
| #136 | Fireball Royale: its own map Rago Blaze and the Bed Fight kit | `claude/fireball-royale-map` | pile du 1/12 au 15/12, base `claude/bed-hunt-survival` ; ouverte le 14/12 |
| #137 | Rising Void: a pearl and Wind Boosts; the Wind Boost, the lobby's leap as an item | `claude/wind-boost-rising-void` | pile du 1/12 au 15/12, base `claude/fireball-royale-map` ; ouverte le 14/12 |
| #138 | Battle Royale v3: the Rago Atlas in nine regions, pearls and Wind Boosts, a map that breaks | `claude/battle-royale-v3` | pile du 1/12 au 15/12, base `claude/wind-boost-rising-void` ; ouverte le 14/12 |
| #139 | Bridge Race: no more broken spans, the only way over the void is your wool | `claude/bridge-race-no-jumps` | pile du 1/12 au 15/12, base `claude/battle-royale-v3` ; ouverte le 15/12 |
| #140 | New items: Wind Charge, Launch Pad, Grapple Rod, Decoy, Recall, Smoke Bomb, Bed Lock, Sonar | `claude/new-items` | pile du 1/12 au 16/12, base `claude/bridge-race-no-jumps` ; ouverte le 16/12 ([[Modes et objets du 16-12]]) |
| #141 | Add Breach: a round-based plant and defuse mode on its own map, RagoKasbah | `claude/breach` | pile du 1/12 au 16/12, base `claude/new-items` ; ouverte le 16/12 |
| #142 | Pick & Ban Bed Fight 1v1 and 2v2 on two new maps, Rago Arsenal and Rago Reef | `claude/pick-ban-bed-fight` | pile du 1/12 au 16/12, base `claude/breach` ; ouverte le 16/12 |
| #143 | Add Sky Claim: cover the void with your wool, on its own map RagoClaim | `claude/sky-claim` | pile du 1/12 au 16/12, base `claude/pick-ban-bed-fight` ; ouverte le 16/12 |
| #144 | Living Bed: Bed Wars with no bed, the team respawns at its Captain's side, on the new Rago Haven map | `claude/living-bed` | pile du 1/12 au 16/12, base `claude/sky-claim` ; ouverte le 16/12 |
| #145 | Chained: Bed Fight 2v2 and 3v3 with each team tied by a chain, on Rago Moorings | `claude/chained` | pile du 1/12 au 16/12, base `claude/living-bed` ; ouverte le 16/12 ; tête de la pile au 21/12 |
| #146 | Bed Fight maps in the style of Hypixel and Minemen: Rago Sakura, Mesa, Tundra (not wired yet) | `claude/maps-hypixel-style` | base `claude/chained` ; ouverte le 21/12 par le fil cloud « Maps et modes » ; trois maps générées branchées sur aucun mode ([[Refonte des maps et modes]]) |
| #120 | Tower Fast: a new mode in 1v1 and 2v2 on its own map | `claude/tower-fast` | pile du 1/12 au 12/12, base `claude/top-bridge-clutch-wool` ; ouverte le 12/12 |
| #119 | Top Bridge: 10 wool to clutch in every Top Bridge kit | `claude/top-bridge-clutch-wool` | pile du 1/12 au 12/12, base `claude/arenas-clearer` ; ouverte le 12/12 |
| #116 | Arenas: clearer names, a colour for each mode, the Warm-up Arena classic and with blocks | `claude/arenas-clearer` | pile du 1/12 au 8/12, base `claude/abel-feedback-8-12` ; ouverte le 8/12 |
| #115 | Abel's feedback of 8/12: modes out of the menus, a 1v3 category, Bed Rush across | `claude/abel-feedback-8-12` | pile du 1/12 au 8/12, base `claude/bed-rush` ; ouverte le 8/12 |
| #114 | Bed Rush: break the bed of the next base against the clock, on the Bed Wars maps of four teams | `claude/bed-rush` | pile du 1/12 au 6/12, base `claude/abel-feedback-6-12` ; ouverte le 6/12 |

## Fusionnées dans la branche de la PR #47 (`claude/project-thread-wi9w0x`)
| PR | Fusion | Titre | Branche | Contenu |
|---|---|---|---|---|
| #54 | 27/11, 21h33 (`1bf902d`) | Lobby (liste d'Abel du 27/11) et 2012 Bedwars | `claude/menus-lobby-2012-bedwars` | boussole de 5 lignes, joueurs en partie sous chaque objet, icônes en couleur, ordre d'Abel, Bridge fight FFA retiré des Arenas, `regard: point`, textes de la salle des remerciements et de RagoBot ; 2012 Bedwars à la place de 2017 Bedwars ; CI 14/14 ; installée le 27/11 au soir |
| #55 | 28/11, vers 10h32 (`fefff6e`) | Block edit: barrier blocks in the place of the glass case | `claude/block-edit-barrier` | la cage du Block edit en blocs barrière (entraînement, Block edit 1v1, Red Rover Block Edit) ; CI 14/14 ; installée le 28/11 |
| #56 | 28/11, vers 10h32 (`843c0d6`) | Hypixel Bow Practice (new training) | `claude/hypixel-bow-practice` | entraînement `bow-practice` sur la map BowPractice ; CI 14/14 ; installée le 28/11 |
| #57 | 28/11, vers 10h32 (`03beb92`) | Block in: the RBW level | `claude/block-in-rbw` | niveau « RBW defense » du Block in sur la map « Block In Practice RBW » ; CI 14/14 ; installée le 28/11 |
| #58 | 28/11, 11h28 (`d050af8`) | Block Pattern Practice: the first ten techniques of Block Method | `claude/block-pattern-practice` | entraînement `block-pattern-practice`, correction de l'ordre d'enregistrement des modes de RagoPractice, test des bots `pattern-bots.mjs` ; CI 14/14 (après le correctif `69c78ac` du script de test) ; installée le 28/11 vers 11h29 |
| #60 | 28/11, 15h30 (`10eaad8`) | READMEs: 2012 Bedwars, Hypixel Bow Practice, Block Pattern Practice | `claude/readme-27-11` | README de rago-practice (Hypixel Bow Practice, Block Pattern Practice, niveau RBW du Block in) et de rago-bedwars (2012 Bedwars) ; texte seulement, rien à installer |
| #61 | 28/11, 16h28 (`3316b1f`) | Block Method 1v1: Bed Fight as a practice against a weaker RagoBot | `claude/block-method-1v1` | mode `block-method-1v1` (Duels, RagoBedwars, `BlockMethodGame`, `BlockMethodMenu`), RagoBot `SOLO` (`ragobot.seul`, pont et full box dans `BotBrain`), 4 maps d'Abel, bot de CI `block-method-bots.mjs` ; 21 fichiers, +1 503 / −43 ; CI 14/14 ; installée le 28/11 vers 16h30 |
| #62 | 28/11, 21h24 (`7fb3fbe`) | Practice: the owner's list of 28/11, evening | `claude/practice-28-11-soir` | Block extend sur Double Block Ladder, 2012 Bedwars 1v1 et 2v2, Fun Practice en party, Hypixel Bow Practice (partout sauf les ponts, recul, vide), Bow training et Block aim retirés, Block Method 1v1 dans Practice, Fast defense RBW tournée, Block in RBW sans le verre du dessous ; 18 fichiers, +730 / −533 ; CI 14/14 sur sa tête `c8a8030` ; installée le 28/11 vers 21h26 |
| #63 | 28/11, 22h57 (`98bb341`) | Practice: block extend levels, bow practice zombie, Fireball Fight sizes (the owner, 28/11, night) | `claude/practice-28-11-nuit` | Block extend : coup normal, départ un bloc en arrière, 5 niveaux (bandes de couleur des murs) ; Bow Practice : zombie à 0,13 bloc par tick, plus jamais bloqué hors de son pont ; Fireball Fight en 1v1, 1v1v1, 1v1v1v1, 2v2, 3v3 (fait par un sous-agent sur `claude/fireball-fight-sizes`, fusionnée dans la branche) ; 18 fichiers, +734 / −113 ; CI 14/14 sur sa tête `1107c0b` (le 1er passage avait échoué sur la page du site, 3 étapes au lieu de 4) ; installée le 28/11 vers 23h00 |
| #64 | 29/11, 0h02 (`98f8f6f`) | Block extend: more knockback at each level; bow practice zombie; a party of 3 plays the 1v1v1 | `claude/practice-28-11-nuit-2` | réponses d'Abel de la nuit : Block extend, Knockback I au premier niveau puis un de plus à chaque niveau (I à V, `niveaux-knockback`) ; Bow Practice, recul 1,8 et 0,15 bloc par tick ; une party de 3 qui clique le Fireball Fight 2v2 ou 3v3 joue le 1v1v1 ; CI 14/14 sur `d2287f2` |
| #65 | 29/11, 0h28 (`e67d1e0`) | Duels: the Bridge fight 1v1 and 2v2 leave the Duels | `claude/duels-sans-bridge-fight` | Abel : « Supprimer LE MOD BRIDGE FIGHT dans Duel » ; Bridge fight 1v1 et 2v2 cachés (`cache: true`) : plus dans les Duels, ni dans `/duel`, ni sur le site ; stats gardées ; le **Ranked Bridge Fight 1v1** reste dans Ranked et joue toujours le kit du 1v1 (`kit-de`) ; éditeur de kits et site ; CI 14/14 sur `1d1e2ea` |
| #66 | 29/11, 0h55 (`61d1f99`) | Ranked: the Ranked Bridge Fight 1v1 leaves too | `claude/sans-ranked-bridge-fight` | Abel : « Oui enleve le aussi » ; **Ranked Bridge Fight 1v1** (`ranked-bridge-fight-1v1`) retiré du `config.yml` du lobby : plus dans Ranked, ni dans les classements ELO (sélecteur des stats, `/top elo`) ; son ELO reste dans les stats des joueurs, jamais montré ; RagoPractice ne l'héberge plus (`bridge-fight-1v1` reste enregistré, caché, pour que les zones d'arène des modes d'après ne bougent pas) ; plus aucun kit de Bridge fight dans l'éditeur de kits ; CI 14/14 sur `7490b07` |
| #67 | 29/11, 1h35 (`a9d9816`) | Arenas: Low Mid FFA Artemis, the FFA on Abel's Artemis without the top bridge | `claude/ffa-low-mid-artemis` | Abel : « Rajouter un nouveau mod FFA dans Arena : Low Mid Artemis […] C'est le meme mod que FFA Archway mais sur une differente map et sans top bridge » ; **Low Mid FFA Artemis** (`ffa-low-mid-artemis`) dans les Arenas, juste après le FFA : le même jeu (RagoBedwars, sorte `ffa`), le même kit (`kit-de: ffa`, rangé comme celui du FFA), la même armure, les mêmes dégâts et règles, sur la map d'Abel `LowMidArtemisFFA` (Artemis avec des ponts de laine entre la base nord, la base sud, les 4 îles à diamant et le milieu, une défense d'end stone et de verre sur les lits de ces deux bases) ; pas de top bridge : menu **Low / Mid / Random** (icône de chaque apparition d'après son nom) ; CI 14/14 sur `e835e4f` |
| #69 | 29/11, 2h17 (`339416a`) | Menus: the icons of Abel's list of 29/11 | `claude/icones-menus` | Abel : « Changer les item des menu pour les mods » ; icônes des menus : Block in practice une **pioche en or enchantée** (`GOLD_PICKAXE`, nouvelle clé `icone-brillante: true`), Fast defense du **verre rouge teinté** (`"STAINED_GLASS:14"`), Extend practice un **piston**, Block Pattern Practice de la **redstone**, Timed bridge une **horloge** (`WATCH`), Block Method 1v1 des **briques** (`BRICK`), Aim trainer une **épée en diamant** (il quitte l'arc des jeux à l'arc), FFA Ranked Bedwars une **épée en diamant** (et « Fight now » du premier menu, qui montre l'objet du FFA) ; l'éditeur de kits et les duels de party montrent aussi la couleur et la brillance des icônes ; textures des nouveaux objets sur le site ; CI 14/14 sur `0500b89` |
| #71 | 29/11, 9h52 (`f79dbc1`) | FFA: spawns on the generators and in the bases, blocks everywhere, 2 s spawn protection | `claude/ffa-spawns` | Abel : « aux endroits de spawn des joueurs on ne peux pas poser de block » ; **spawns des FFA** (FFA Ranked Bedwars et Low Mid FFA Artemis) : les joueurs apparaissent sur les générateurs et dans les bases, où personne ne peut poser de bloc ; Random tire seulement parmi les `apparitions:` de la map ; plus aucun bloc interdit autour des anciens spawns (rayon 3) : seulement sur le point d'apparition lui-même, comme à côté d'un générateur (rayon 2) ; plus d'`iles:` sur les deux maps : blocs partout comme en partie, sauf au-dessus de la limite, dans une base et à côté d'un générateur ; **2 s de protection** après chaque apparition (comme Bed Fight : perdue au premier coup donné ; Bed Fight garde 1,5 s) ; menu : Archway FFA **Top bridge / Low / Mid / Diamond / Base / Random** (Low et Mid sur les émeraudes du bas et du milieu, Diamond sur les 2 diamants reliés au milieu, nord-ouest et sud-est, Base dans les bases rouge et verte), Low Mid FFA Artemis **Mid / Diamond / Base / Random** (Mid sur les 4 places de générateur du milieu, dont 2 en prismarine sans émeraude : À VÉRIFIER) ; CI 14/14 sur `40be116` |
| #72 | 29/11, 11h30 (`95dcdef`) | Three players: Bed Fight 1v2 in turn, Top BedFight 1v2, Red Rover Top BedFight | `claude/three-players` | Abel : « Integre les tous sauf Red Rover Boxing. Sumo 1v2 et Boxing 1v2 » ; **Bed Fight 1v2 en rotation** (chacun seul à son tour), **Top BedFight 1v2 « en tenaille »** (`top-bed-fight-1v2`, le seul au milieu du pont) et **Red Rover Top BedFight** (`red-rover-top-bed-fight`) ; réglages `rotation-1v2` (3, 6, 2, 1) ; CI 14/14 sur `6bd69d0` |
| #73 | 29/11, 11h49 (`01225a5`) | Three players: Block Placement 1v2 and the Rotation 2v2 with RagoBot | `claude/three-players-b` | la même demande ; **Block Placement 1v2** (`block-fight-1v2`, objectif du seul 50) et la **Rotation 2v2 avec RagoBot** (`block-fight-rotation-2v2`, `top-bridge-rotation-2v2` : les équipes changent à chaque manche) ; pas de duel de party dans une Rotation 2v2 ; CI 14/14 sur `dcc2ebd` |
| #74 | 29/11, 12h33 (`de429d0`) | Chase: one runs alone from two, one life each, each alone in turn | `claude/chase` | Abel : son mode **Chase** (« 1. Oui limite de temps de 3 minutes, la personne solo gagne. 2. Cisaille pas de pioche ni de hache 3. Oui ») ; mode `chase-1v2`, réglages `chase:` de RagoBedwars ; CI 14/14 sur `151fe2a` |
| #75 | 29/11, 13h00 (`c89a450`) | Juggernaut: one of three scores, who knocks him off takes his place | `claude/juggernaut` | Abel : « Code Juggernaut a la toute fin » (après Chase), sur la proposition qui lui a été faite le 29/11 ; mode `juggernaut`, réglages `juggernaut:` de RagoPractice ; CI 14/14 sur `f479ae9` |
| #76 | 29/11, 15h19 (`4f93352`) | Menus: kit editor centred, FUN PRACTICE out of the stats, compass centred, Double in place of Party | `claude/menus-double` | Abel, 29/11 : « Le Menu Kit Editor est buggé, les item ne sont pas centré / Retire les stats de FUN PRACTICE donc retire FUN PRACTICE du pnj stats et leaderboard / Dans la boussole centre et reunit les item au centre, fun practice laise le écarté a droite / Au lieu de la catégorie party en haut, créé la catégorie Double et tu mes tout les mod de jeux mais en double car quand on est dans une party si on veut queue on queue juste dans le menu principal et ca detect automatiquement le nombre de joueurs » ; éditeur de kit centré, FUN PRACTICE hors des stats (`stats: false`), boussole centrée (`boussole.a-droite: [fun]`), catégorie `double` à la place de `party` ; les robots de la CI suivent (boussole, `/play double` puis `/duel`) ; CI 14/14 sur `c09320f` |
| #77 | 29/11, 15h45 (`dde8a64`) | Menus, second round: compass top row one slot apart, kit editor spaced, no Fun Practice in Double | `claude/menus-abel-2` | Abel, 29/11, après la PR #76 : « Dans la bousolle les mod tout en haut (RANKED PARTY 3 PLAYER etc) ne les centre pas, ecarte les remet les comme avant. C'est tout » ; « Dans kit editor (image 1) c'est trop sérré et pas assez espacé rajoute une ligne de vide entre les item du centre et les item du bas » ; « Enleve tout les mod Fun Practice du Mod doubles (Fun practice est une categorie a par du server) » ; ligne du haut de la boussole de nouveau une case entre chaque, première page de l'éditeur de kit en 4 lignes, Double sans les modes de Fun Practice (9 modes) ; CI 14/14 sur `311bc90` |
| #78 | 29/11, 16h07 (`e6d3d2d`) | The Shop NPC opens the Rago Shop, as the emerald does | `claude/shop-npc-opens-shop` | Abel, 29/11 : « Le PNJ shop doit afficher le Menu Shop comme dans L'emerald. Car la il affiche le menu starter pack c'est pas bon » ; un clic sur le PNJ Shop ouvre la **Rago Shop** (`/shop`, l'émeraude de la barre), plus le menu « Rago Store » du Starter Pack (toujours par le coffre de la Rago Shop et `/pack`) ; CI 14/14 sur `f80a660` |
| #79 | 29/11, 16h23 (`37913e4`) | My profile: an empty row above the titles and the daily reward | `claude/profile-menu-spaced` | Abel, 29/11, sur « My profile » (la tête de la barre) : « Tu penses que c'est possible de rajouter une ligne de vide entre la deuxieme ligne d'item et la derniere [...] Car je trouve que c'est trop serré et pas assez espacé et surtut qu'il faut séparé Tiitle / daily reward des autres items » ; le menu a **6 lignes** (5 avant) : la tête, une ligne vide, deux lignes de quatre, **une ligne vide**, puis Titles et Daily reward (cases 48 et 50) ; CI 14/14 sur `154485d` |
| #80 | 29/11, 19h20 (`5105aaa`) | RagoBot: walks apart from its look, its own way round blocks, reach 3 at most, a real ping | `claude/ragobot-realistic` | RagoBot « le plus realiste possible » (Abel) : avance sans regarder où il va, son propre chemin autour des blocs, portée 3 au plus, vrai ping dans le Tab ; installée à 19h59 avec le lobby v2 ([[RagoBot]]) |

## Fermées sans fusion
**#48** « Events: red dye to leave or cancel, clearer announcement every 20 s » (`claude/project-thread-5mjx75`, ouverte le 21/11) : fermée le 26/11, dépassée par #47 qui fait la même chose sur le code récent · **#10** « CI : vérifier aussi le serveur sous Java 25 » (`claude/ci-java-25`, ouverte le 11/11) : fermée le 26/11, pas utile pour l'instant, à refaire si la production tourne sous Java 25 · #3, #5, #6, #7 (leur contenu est arrivé dans `main` par la ligne principale, fusions directes du 11/11 : « Merge /kb sparring », « Merge the KB recorder mod and kb-analyzer », « Merge the measured hypixel-approx-v1 profile ») ; **#8** : ping simulé (abandonné, [[Knockback et combat]]).

## Fusionnées dans `main` (titres des commits de fusion)
| PR | Fusion | Titre | Branche |
|---|---|---|---|
| #2 | 07/11 | Serveur de test à lancer sur son PC | `claude/local-test-server` |
| #1 | 11/11 | M1 « Labo KB » : moteur de knockback et test de contrôle | `claude/m1-labo-kb` |
| #4 | 11/11 | Serveur de build : WorldEdit, mondes de build et sauvegardes | `claude/build-server` |
| #9 | 11/11 | Lobby principal, files d'attente, modes practice et Bed Wars | `claude/project-thread-nukjdk` |
| #11 | 12/11 | Fin de partie, réglages retenus, Bed Wars façon Hypixel | `claude/project-thread-nukjdk` |
| #12 | 12/11 | Replays : /replay pour revoir les duels et les parties de Bed Wars | `claude/project-thread-nukjdk` |
| #13 | 12/11 | Entraînements : menu Settings à la place des colorants, objets Trainings et Leave | `claude/project-thread-nukjdk` |
| #14 | 12/11 | Files : jusqu'à trois à la fois, et la place gardée pendant un entraînement | `claude/project-thread-nukjdk` |
| #15 | 12/11 | Menus : catégorie Arenas, « Popular now » avec le défi du jour, « Start here » | `claude/project-thread-nukjdk` |
| #16 | 12/11 | Premier menu « What do you want to do? » et quêtes « Getting started » | `claude/project-thread-nukjdk` |
| #17 | 12/11 | Quêtes de practice et 3 quêtes du jour tirées dans une liste | `claude/project-thread-nukjdk` |
| #18 | 12/11 | /records, mur des records practice et récompenses des classements de la semaine | `claude/project-thread-nukjdk` |
| #19 | 12/11 | Titres des modes, gagnés avec les victoires | `claude/project-thread-nukjdk` |
| #20 | 12/11 | Lire config.yml tel qu'il est écrit (une section absente = celle du plugin) | `claude/project-thread-nukjdk` |
| #21 | 12/11 | Prestiges après le niveau 100 et badges des saisons classées | `claude/project-thread-nukjdk` |
| #22 | 12/11 | /spectate, et le récap des duels avec [View] de l'inventaire | `claude/project-thread-nukjdk` |
| #23 | 12/11 | 5 minutes sans file classée après une partie classée abandonnée | `claude/project-thread-nukjdk` |
| #24 | 12/11 | Le bridge chronométré revient : 16, 32 ou 64 blocs, droit ou diagonale, à plat ou en montée | `claude/project-thread-nukjdk` |
| #25 | 12/11 | Les couleurs du serveur : le jaune pour Rago, le slogan, la nouvelle liste des serveurs | `claude/project-thread-nukjdk` |
| #26 | 12/11 | KB d'Hypixel entre joueurs, verrouillé, et podium de la semaine | `claude/project-thread-nukjdk` |
| #27 | 12/11 | DA rouge, blanc et gris, et le logo rouge | `claude/project-thread-nukjdk` |
| #28 | 12/11 | Trainings : pas de coups dans les menus, poudre verte, hotbar gardée, Block In honnête | `claude/project-thread-nukjdk` |
| #29 | 12/11 | Trainings : poudre rouge, plus de lit, restart seulement où il sert ; Play again sans changer de slot ; clutch plus lent après une chute | `claude/project-thread-nukjdk` |
| #31 | 13/11 | Lobby : un PNJ Private game et des noms clairs pour les points des PNJ | `claude/project-thread-nukjdk` |
| #30 | 13/11 | Ranked sans priorité de file pour les rangs payants ; le site officiel, refait autour du practice | `claude/project-thread-8ycg0x` |
| #32 | 13/11 | Site : la vraie police de Minecraft à la place des polices pixel | `claude/project-thread-8ycg0x` |
| #33 | 14/11 | Lobby : effacer à la connexion un titre resté d'un autre serveur | `claude/project-thread-nukjdk` |
| #34 | 14/11 | Lobby Fight 1v1 et FFA, /center, armure de combat, vie du Block Placement | `claude/project-thread-nukjdk` |
| #35 | 14/11 | Site : le block placement d'abord, les parties privées et la liste de tous les modes | `claude/project-thread-8ycg0x` |
| #36 | 14/11 | Bed Break Simulator : casser le lit depuis le top bridge avec un des 3 kits | `claude/project-thread-nukjdk` |
| #37 | 14/11 | Pearl Practice : boucle sur les maps de Bed Wars, avec le pearl block clutch contre un mur | `claude/project-thread-nukjdk` |
| #38 | 14/11 | Fireball practice : une boucle de vraies situations Bed Wars sur les maps | `claude/project-thread-nukjdk` |
| #39 | 14/11 | KB displace : le recul part toujours dans l'axe du pont, plus de frappe sur le côté | `claude/project-thread-nukjdk` |
| #40 | 14/11 | Clutch Scenario : Sky Rise et Archway, ponts déjà posés, défense du lit perdu cassée | `claude/project-thread-nukjdk` |
| #41 | 14/11 | Lobby : panneaux publicitaires, tes images sur des murs de cartes comme sur Hypixel | `claude/project-thread-nukjdk` |
| #42 | 14/11 | Bed Wars : le split de la forge, comme sur Hypixel, de tous les côtés de chaque forge d'île | `claude/project-thread-nukjdk` |
| #43 | 14/11 | Lobby Fight FFA : une épée et 3 fireballs, rien d'autre | `claude/project-thread-nukjdk` |
| #44 | 14/11 | Lobby Fight FFA : 5 pommes en or, remises à 5 à chaque kill | `claude/project-thread-nukjdk` |
| #45 | 14/11 | Panneaux publicitaires : test avec un vrai client Minecraft 1.8.9 | `claude/project-thread-nukjdk` |
| #46 | 14/11 | Invis practice et Bed Break Simulator en 1v1 à 1v4 | `claude/project-thread-nukjdk` |
| #49 | 25/11 | Vault Obsidian du projet (docs/vault) et CLAUDE.md | `claude/project-thread-c5qy7f` |
| #50 | 26/11 | Rago Hub : hook de retour des fils | `rago-hub-hook` |
| #51 | 26/11 | Rago Hub : hook v2 (activité en direct, images, tokens) | `rago-hub-hook` |
| #52 | 26/11 | Rago Hub : hook v3 (tâches en direct, texte en cours, outils hub.py) | `rago-hub-hook` |
