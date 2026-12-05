---
type: fonctionnalité
tags: [duels, practice]
maj: 2026-12-05
code: bukkit/rago-practice (Duel, PracticeGame, SumoHost…), bukkit/rago-bedwars (Bed Fight, Top Bridge…)
---
# Duels

La catégorie **Duels** (`duels`) : des 1v1 et 2v2 par la file ou par `/duel <joueur> [mode]`. Une partie lancée sans la file (un `/duel`, une partie privée, un duel entre parties) n'est **pas classée** : ni ELO ni série, mais victoires et XP comptent. Quitter ou `/spawn` (`/l`) pendant un duel = défaite par abandon immédiat, même en 2v2 (Abel, 5/12 : « Pour le /l en duel c'est abandon instant meme en double. ») ; seules les parties classiques de [[Bed Wars]] attendent un joueur parti (`/rejoin`). Détail complet : `bukkit/rago-practice/README.md` (« Les duels ») et `bukkit/rago-bedwars/README.md`. Liste exacte : [[Catalogue des modes]]. Retour à [[Projet]].

## Commun à tous les duels
- Décompte 3, 2, 1 immobile, « Fight! » en titre ; nom en rouge ou bleu au-dessus de la tête et dans le Tab, vie en dessous, niveau à côté ; sidebar avec l'adversaire et le **ping** des deux.
- **Fin** : 3 secondes dans l'arène pour voir le gagnant et son effet de victoire, avec **Play again** et **Leave** qui marchent tout de suite (`fin-de-partie-secondes: 3`), puis retour au lobby avec [PLAY AGAIN], revanche après un 1v1 non classé, et [REPLAY] ([[Replays et spectateurs]]).
- **Récap du duel** (« match details ») : coups passés et meilleur combo de chacun, vie restante, pommes d'or, blocs posés, lits cassés ; **[View]** montre l'inventaire de fin (`/matchinv <code>`, gardé 10 minutes).
- **Le ding** (22/11) : chaque point, manche ou partie gagnés sonne (`ORB_PICKUP`).
- Trois duels de RagoPractice ont une **version classée** jouée par le même hôte sur les mêmes maps, avec sa file et son ELO : `ranked-sumo`, `ranked-boxing`, `ranked-block-fight-1v1` (`ranked-bridge-fight-1v1` retiré le 29/11, PR #66) ; RagoBedwars joue `ranked-bed-fight-1v1` et `ranked-top-bridge-1v1` ([[Files, Ranked et ELO]]).

## Les duels de RagoPractice
- **Sumo** (`sumo`) : maps Ponsen, Fort Royale, White Crystal, Space Mine, Sumo (dossier des mondes), au hasard ; coups sans dégâts, **une manche** (`sumo.points-pour-gagner`).
- **Boxing** (`boxing`) : arènes Minemen 2022 du propriétaire (Cobble, Shy Guy, Redstone, Cave, Fishtank, Goku, Lollipop, Pokemon), Speed II, épée sans dégâts, premier à **100 coups** ; `/speed` coupe ou rend la Speed.
- **Block placement 1v1 / 2v2** (`block-fight-1v1`, `block-fight-2v2`) : maps de block placement du propriétaire (`block-fight.cartes`), départ sur un bloc d'or ; épée en bois Sharpness I, pioche et hache Efficiency I, cisailles, 2 stacks de laine, 12 end stone, 16 échelles, fer Protection IV. Chaque coup = 1 point (recul sans dégâts), le vide = 10 points pour l'autre camp, premier à **100** ; la vie suit le score ; blocs cassés qui tombent par terre ; **anti full box** (impossible d'enfermer un joueur) ; les blocs du point de retour sont enlevés avant chaque retour (23/11).
- **Bridge fight 1v1 / 2v2** (`bridge-fight-1v1`, `bridge-fight-2v2`) : une plateforme du bridge fight, pas de blocs, un kill ou une chute = 1 point, premier à 5. **Retirés des Duels le 29/11** (PR #65, Abel : « Supprimer LE MOD BRIDGE FIGHT dans Duel ») : cachés (`cache: true`), plus dans la boussole, le PNJ Duels, `/duel` ni le site ; stats gardées ; le **Ranked Bridge Fight 1v1** est retiré aussi (PR #66, Abel : « Oui enleve le aussi ») ; plus aucun kit de Bridge fight dans l'éditeur de kits. IMPLÉMENTÉ (`LobbySettingsTest`), installée le 29/11 à 0h29.
- **Block edit 1v1** (`block-edit-duel`) : le mur de laine, une pièce de chaque côté ; casser, frapper par le trou, refermer avant d'être frappé = 1 point ; premier à 5. La cage autour est en **blocs barrière** (invisibles) depuis le 28/11, plus en verre (PR #55, demande d'Abel du 27/11 : « Oui » pour toute la cage ; installé le 28/11, pas encore vu en jeu).
- **Fireball fight** (`fireball`, avec lits, à ne pas confondre avec le Fireball Fight de [[Fun Practice]]) : île et lit sous une défense bois et laine ; épée en pierre, 6 boules de feu, laine, 8 end stone, 2 TNT… ; on revient tant que le lit tient ; explosions et chutes sans dégâts.
- **Bow duel** (`bow-duel`) : arc Infinity sur Archway, chaque flèche qui touche = 1 point, premier à 10.
- **Battle Rush+ 1v1 / 2v2** (`battle-rush-1v1`, `battle-rush-2v2`, 5/12, PR #104 ; le Battle Rush de Minemen en version Rago, [[Idées de nouveaux modes]]) : deux îles de quartz de part et d'autre d'un vide de 19 blocs, un but au fond de chacune (3x3 de verre de la couleur du camp sur des lanternes marines) ; marcher sur le but de l'autre camp = 1 point, premier à **5** ; coups sans dégâts (recul seul) ; une chute renvoie tout de suite sur son île (le kill compte pour le dernier qui a frappé, pas de point) ; kit épée en bois, cisailles, laine de la couleur du camp qui ne s'épuise pas, armure en cuir de sa couleur (éditeur de kits ; le 2v2 a le kit du 1v1) ; chaque bloc posé part après **10 s** en se fissurant (comme le Fireball Fight), **une seconde de moins à chaque point** marqué (4 s au moins) ; **le but change de place à chaque manche**, pareil pour les deux camps : tout droit, en diagonale (îles décalées de 8 blocs), en montée (but sur un pilier de 4 blocs), puis à nouveau ; aucun bloc au-dessus d'un but ni là où un joueur réapparaît ; seuls les blocs posés par les joueurs se cassent ; la sidebar montre le but de la manche et la durée des blocs. Réglages `battle-rush:` du config de RagoPractice ([[Configuration]]). Le 2v2 est joué par le même hôte, sur la dernière rangée de zones. Choix de Claude à confirmer ([[Questions ouvertes]]) ; installé le 5/12, pas encore joué (**À VÉRIFIER** en jeu).

## Les duels de RagoBedwars
- **Bed fight 1v1 / 2v2 / 1v2** (`bed-fight-*`) : deux îles face à face (map Bed Fight du propriétaire), un lit chacune sous sa défense (bois et end stone) ; on revient tant que son lit tient ; kit épée, pioche, hache en bois, cisailles, 64 laine ; pas de dégâts de chute ; **protection au respawn 1,5 s** coupée dès qu'on frappe (durée de Minemen, TESTÉ EN JEU) ; chaque mort fait sonner le ding pour toute la partie. **1v2** (22/11) : le joueur seul, tiré au sort, a un meilleur stuff (`stuff-ameliore:` : jambières et bottes en fer, épée en pierre, à confirmer).
- **Top BedFight 1v1** (`top-bed-fight-1v1`) : sur le pont en haut de la map Bed Fight, à la limite de hauteur ; manches d'une vie, premier à 5. Le 2v2 attend la map de Sofiene.
- **Top Bridge 1v1 / 2v2** (`top-bridge-*`) : la plateforme du top bridge d'Antenna (17 blocs de large) posée au-dessus du milieu des 20 maps RBW ; pas de lit, pas de forge, manches d'une vie, premier à 5 points ; kit épée en pierre et 64 pommes d'or.
- **Lobby Fight 1v1** (`lobby-fight-1v1`) : dans le lobby d'attente d'Archway FFA avec le kit du Lobby Fight, manches d'une vie, premier à 3 ([[Arènes ouvertes]]).
- Red Rover : [[Red Rover et 3 Players]].

Block Method 1v1 (`block-method-1v1`, PR #61) est dans **Practice** depuis le 28/11 au soir (PR #62, demande d'Abel) : [[Entraînements]].

## /duel
`/duel <joueur> [mode]` défie un joueur du lobby ([Accept] / [Deny], une minute, `DuelRequests`) ; le chef d'une party de 2+ qui tape `/duel` sans nom voit les autres parties ([[Party, amis et messages]]). `/duel RagoBot` renvoie vers la party ([[RagoBot]]).

## Réglages des parties non classées (PR #102, 5/12)
Point 13 de l'[[Analyse face à Minemen et Hypixel]] (règles : choix de Claude) :
- **Opponent ping** (`/settings`) : le ping le plus haut accepté chez les joueurs rencontrés dans les files non classées (Any, 50 à 300 ms), vérifié dans les deux sens pour chaque paire de joueurs d'une partie, coéquipiers compris ; jamais dans une file classée ; rappelé en entrant dans une file (`profil.reglages.ping-max`, `OpponentPing`).
- **Auto rematch** (`/settings`) : après un 1v1 non classé, deux joueurs qui l'ont tous les deux rejouent tout de suite ; le premier revenu attend l'autre 5 s, puis reçoit la ligne habituelle ([REMATCH]) (`profil.reglages.revanche`).
