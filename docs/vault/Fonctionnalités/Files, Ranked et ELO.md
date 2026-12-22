---
type: fonctionnalité
tags: [files, matchmaking, ranked, elo, saisons]
maj: 2026-12-22
code: game/rago-game-model (Matchmaker, ModeQueue, RatingWindow), bukkit/rago-lobby (QueueController, EloLadder, StatsBook, Season, RankedBans)
---
# Files, Ranked et ELO

Retour à [[Catalogue des modes]]. Code : [[Code de rago-game-model]], [[Code de rago-lobby]].

## Les files (matchmaking)
- Le matchmaking de `rago-game-model` (Java pur, sans Bukkit) tourne **une fois par seconde** dans le lobby (`QueueController`).
- **Non classé** : premier arrivé, premier servi ; équipes distribuées à tour de rôle. Priorité par rang (`priorite-file` : PREMIUM+ 2, VIP 1, autres 0) **jamais en classé** ; après une minute d'attente tout le monde passe devant ([[Rangs, boutique et cosmétiques]]).
- Un joueur seul attend dans **3 files au plus** (`MAX_QUEUES`) ; la première partie trouvée le sort des autres ; « Leave the queue » (colorant rouge) ou `/queue leave` les quitte toutes. Les entraînements ne comptent pas dans les trois : on garde sa place en s'entraînant, et la partie trouvée sort de l'entraînement directement. Une party n'attend que dans une file.
- Choix de map : un mode à plusieurs maps prêtes ouvre « Random map » ou une map précise (`/queue <mode> <map>`) ; on ne joue qu'avec ceux qui ont choisi la même map ou n'importe laquelle.
- Partie impossible (aucune arène ou copie libre) : les joueurs gardent leur place.
- **`/forcestart [mode]`** (PR #123, 12/12 ; Abel : « Pour pouvoir tester les mods, créé une commande admin /forcestart qui permet de lancer de force le mod de jeu meme si il n'y a pas tout les jouers, ca me permet de tester les mod de jeu de 2+ avec mon pote ou de tester les maps tout seuls. ») : pour les admins (`rago.admin` : owner, admin, dev ou op ; les autres lisent « Unknown command »). Depuis le lobby, la file où l'admin attend part tout de suite avec les joueurs qui y sont, l'admin seul aussi ; avec un mode, l'admin entre d'abord dans sa file. La party de l'admin reste ensemble ; chaque autre joueur (ou party) prend l'équipe la moins remplie qui a de la place : deux joueurs seuls dans une file 2v2 jouent 1 contre 1 (`Matchmaker.force`, `MatchProposal.forced`). Seuls les joueurs dans le lobby sont pris. Partie privée : ni stats, ni ELO, ni série de victoires ; en Ranked, ni vote de map ni draft. Seulement les modes dont la partie continue avec moins de joueurs (`BedwarsHost.FORCIBLE`, choix de Claude) : Bedwars Normal, Ranked Bedwars, SkyRise, First Rush, 2012 Bedwars, Fast Bed Wars, Tower Fast, Fireball Royale, Battle Royale, Bed Hunt (PR #124), Bridge Race (PR #125) et Rail Rush (PR #126) ; les autres répondent « needs all its players » (les tours, les rôles, l'attaque contre la défense… demandent tous les joueurs). Sur la plateforme du Battle Royale, `/forcestart` fait partir la descente 5 s après avec les joueurs présents, même seul ([[Duels]]).

## Le Ranked
- **Catégorie Ranked** (`classe`, `/ranked`, PNJ Ranked sur le point `prive` depuis le 23/11) : Ranked Bedwars 1v1 à 4v4 (`ranked-1v1` à `ranked-4v4`, un seul ELO, RBW) et cinq duels classés en 1v1 (`ranked-bed-fight-1v1`, `ranked-top-bridge-1v1`, `ranked-block-fight-1v1`, `ranked-sumo`, `ranked-boxing` ; `ranked-bridge-fight-1v1` retiré le 29/11, PR #66, Abel : « Oui enleve le aussi », son ELO gardé dans les stats sans être montré), chacun le même jeu que son mode non classé (même map, `kit-de:`), avec sa file et son ELO.
- **Ghost Ranked** (`ghost-ranked`, 22/12, PR #149, en dernier dans Ranked) : un ranked joué seul contre le fantôme d'un joueur de son ELO (nouvelle clé `asynchrone: true` du config du lobby) ; seul l'ELO du joueur bouge, chaque fantôme a sa propre cote ; son propre ELO sous la clé `ghost-ranked`. Installé le 22/12, pas encore joué. Détail : [[Modes et objets du 16-12]] (section Ghost Ranked).
- Appariement : le joueur qui attend depuis le plus longtemps contre les ELO les plus proches ; écart accepté **100 points**, +50 toutes les 10 s, jusqu'à 500 (`file.ecart-elo-*`) ; équipes équilibrées par ELO (1-2-2-1). Une party file avec la moyenne de ses ELO. Le joueur voit cet écart : « ELO 1100-1300 » au-dessus de la barre d'objets et « Waiting: 0:42 (1100-1300) » dans le sidebar (son ELO plus ou moins l'écart du moment ; 5/12, PR #101).
- **Seule une partie trouvée par la file compte** : un `/duel`, une partie privée, un duel entre parties ou une partie avec RagoBot ne bougent ni l'ELO ni les séries.
- **Abandon** (quitter une partie classée en cours : `/spawn`, Play again, déconnexion ; dans les parties classiques de [[Bed Wars]], seulement si l'on n'y revient pas à temps) : files classées fermées **5 minutes** (`file.abandon-classe-minutes`), aussi pour sa party ; un redémarrage les rouvre (`RankedBans`). `RankedBans` garde aussi la partie classée quittée qui attend le joueur : avant `01f9883` (5/12, PR #101), ne pas y revenir à temps ne fermait pas les files, le lobby ayant oublié la partie.
- **Avant la partie** (5/12, PR #103, `PreGame`, `classe.vote-maps` et `classe.draft` du config du lobby) : une partie de Ranked Bedwars trouvée par la file attend un moment dans le lobby (un joueur en entraînement en sort). **Vote de la map** : 5 maps du mode tirées au hasard, dans un menu (la carte « Map vote » en 7e case du hotbar le rouvre), 10 s, moins si tout le monde a voté ; la plus votée est jouée, tirage entre les ex aequo ; pas de vote si les joueurs ont choisi une map en file. **Draft** (2v2 à 4v4, joueurs venus seuls, sans party) : les deux meilleurs ELO sont capitaines et choisissent leurs coéquipiers dans le même menu, le moins bien classé d'abord, puis 1-2-2-1 ; 10 s par choix, sinon le meilleur ELO restant rejoint l'équipe ; le dernier complète l'équipe ; le vote finit avec le draft. La partie part quand tout est fini et que la map est prête, classée comme avant. Quitter avant (déconnexion, `/duel`…) compte comme un abandon (ci-dessus) ; les autres gardent leur place dans la file. Choix de Claude ([[Questions ouvertes]]).
- **ELO rendu après un ban pour triche** (5/12, PR #103, `EloRefunds`, `classe.remboursement`) : chaque profil garde ses dernières parties classées (`profil.classees`, 100 au plus) ; un ban dont la raison contient `cheat`, `hack` ou `triche` (la raison « Cheating » du menu du staff) rend à chaque joueur l'ELO des parties classées perdues contre le banni dans les 7 derniers jours de la saison en cours, une fois par partie, dans tous les modes qui partagent l'ELO ; dit tout de suite, ou à la prochaine arrivée (`profil.elo-rendu`) ; le banni n'est pas nommé aux joueurs, le staff lit une ligne de bilan ; la défaite reste comptée, un déban ne reprend rien.
- **Une file sans bouger** (5/12, PR #101, `QueueIdle`) : 5 minutes sans bouger ni rien faire dans une file, et le joueur en sort (« You left the queue: you have not moved for 5 minutes. »), avec un bouton par mode pour y revenir.
- En partie classée, l'ELO du mode remplace le niveau à côté du nom (`R Sofiene Gold 245`), sauf sous `/nick` ; en Bed Wars, la barre d'XP montre l'ELO.

## L'ELO (`elo:` du config du lobby, valeurs « à nous », les chiffres de RBW ne sont pas publics)
Commence à 0 par mode. **ELO partagé** (Abel, 3/12, PR #98, `elo.partage`) : **Ranked Bedwars 1v1, 2v2, 3v3 et 4v4 partagent un ELO**, nommé **RBW** (`elo.noms-partage`, Abel : « Renomme 1v1/2v2/3v3/4v4 RBW ELO en just RBW ELO »). Le 1v1 RBW (un second 1v1 avec son propre ELO et une forge lente) est parti le même jour, Abel : « Supprime le RBW 1v1, supprime la stats et le mods, il ne sert a rien » (personne n'avait de stats dedans) ; le seul Ranked Bedwars 1v1 (`ranked-1v1`) a la forge des 2v2 à 4v4 (moyenne). Une partie de l'un des quatre fait bouger l'ELO des quatre. Affiché une fois : « RBW Elo: Coal 0 » (hologramme du PNJ de stats, « Your stats », profil, `/season`) et « RBW » (tableaux, sélecteurs, `/top elo`). Sans nom, un ELO partagé montre les tailles de ses modes (« 1v1/2v2/3v3/4v4 Elo »). Un ELO d'avant le partage compte pour le plus haut des quatre. Les duels classés gardent chacun le leur. Onze divisions ; une victoire rapporte plus et une défaite coûte moins en bas ; le MVP (le plus de kills) gagne `bonus-mvp` 5 de plus (`EloLadder`). Gardé dans les fichiers de stats du lobby (`StatsBook`).

| Division | ELO | Victoire | Défaite |
|---|---|---|---|
| Coal | 0 | +35 | −5 |
| Iron | 100 | +30 | −10 |
| Gold | 200 | +30 | −15 |
| Diamond | 300 | +25 | −15 |
| Emerald | 400 | +25 | −20 |
| Sapphire | 500 | +20 | −20 |
| Ruby | 600 | +20 | −25 |
| Crystal | 700 | +15 | −25 |
| Opal | 800 | +15 | −30 |
| Amethyst | 900 | +10 | −30 |
| Obsidian | 1000 | +10 | −35 |

## Les saisons (`/season`, `saison:`)
Saison en cours : **numéro 2, « Season 2 »** (celle des divisions), `fin: ""` (pas de date : à demander à Abel, point 12 de l'[[Analyse face à Minemen et Hypixel]]). Nouvelle saison = numéro suivant + redémarrage : l'ELO repart de 0, le meilleur ELO de la saison finie reste au profil (« Season 2: Diamond 310 ») et rapporte des Rago Points une fois (Iron 250, Gold 500, Diamond 1000, Emerald 1500, Sapphire 2000, Ruby 3000, Crystal 4000, Opal 5000, Amethyst 7500, Obsidian 10 000) et un badge de saison (`S2 Diamond`). Depuis la PR #102 (5/12), la fin d'une saison garde aussi la meilleure ELO de chaque mode (`profil.saisons.N.modes`) pour le **Hall of Fame** (`/halloffame`, `/hof`, `/fame`, et au milieu de la rangée du haut du menu Leaderboards) : les 10 meilleurs de chaque ELO classée (le RBW une fois), classés par la meilleure ELO de la saison (celle de la récompense ; choix de Claude), la saison en cours en direct et les saisons finies (celles d'avant la PR #102 n'y sont pas). Les 7 derniers jours d'une saison qui a une date de fin sont rappelés à chaque arrivée ; `/season`, `/help` et le message de fin de saison montrent le Hall of Fame. La fin de saison reste manuelle (numéro suivant + redémarrage : jamais d'ELO perdue si le numéro est en retard).

## À savoir
- Le README de `rago-game-model` dit encore que « tous les joueurs ont le même ELO » tant que `rago-data` n'existe pas : **c'est dépassé**, l'ELO est gardé par joueur dans les stats du lobby ([[Bugs et problèmes connus]]).
- Sur le futur réseau, les files passeront dans le proxy (`rago-proxy`, pas écrit) : [[Architecture]].
