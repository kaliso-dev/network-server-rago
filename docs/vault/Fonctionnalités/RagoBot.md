---
type: fonctionnalité
tags: [ragobot, bot, party]
maj: 2026-12-22
code: bukkit/rago-lobby (RagoBots, BotBrain, BotBody, BotSettings)
---
# RagoBot

Un **adversaire bot** qu'on invite dans sa party (`ragobot:` du `config.yml` du lobby, choix du propriétaire du 22/11). Détail : `bukkit/rago-lobby/README.md` (« RagoBot ») et `docs/suivi-sortie-publique.md`. Retour à [[Catalogue des modes]].

## Ce qu'il fait
- `/p invite RagoBot` (ou `/p RagoBot`) le fait entrer tout de suite dans la party, à côté du chef : un **vrai joueur du serveur** (faux client connecté), avec le skin du compte `skin:` (**qRago**) et le nom RagoBot ; un par party, `max:` à la fois (10, de 1 à 50).
- Il joue les parties de la party dans ses `modes:` comme un membre : party de 2 = 1v1 contre lui ; party avec lui = équipe dans la file du 2v2 ; party de 3 = Red Rover avec lui ([[Red Rover et 3 Players]]).
- **Ordre des modes validé le 22/11** : Top Bridge 1v1 et 2v2 et Sumo 1v1 d'abord ; étape 1 Boxing et Lobby Fight 1v1 ; étape 2 Block placement 1v1, 2v2 et Red Rover Block Placement ; étape 3 Block edit 1v1 et Red Rover Block Edit.
- En Block placement et Block edit, il **pose et casse des blocs par les paquets d'un client**, dans les règles : clutch au-dessus du vide, casse le bloc sous un adversaire hors de portée (laine aux cisailles, end stone à la pioche), saute les marches d'un bloc. Au mur du Block edit (proposition validée le 23/11) : casse le bloc à hauteur de tête, frappe par le trou après son temps de réaction, rebouche. Il ne frappe jamais à travers un bloc.
- **Ping simulé de 40 ms** (`skill.ping`, demande du 23/11 : sans ping il avait le premier coup à chaque fois) : ses coups visent l'endroit où l'autre était 40 ms plus tôt.
- Un seul niveau (`skill:`) : CPS 11, précision 0,88, portée 3,0, strafe 0,8, w-tap 0,75, jump reset 0,45, réaction 3 ticks, rotation 30, pomme d'or sous 10 de vie (`soin-a`), 6 blocs par seconde, ping 40. **Valeurs à confirmer en jeu.**
- **Dans les menus** : depuis le 6/12, les modes où il joue toujours sont à la fin de leur menu (Abel : « Tout les mods avec Rago Bot met les a la fin car c'est les moins bien car rago bot est pas encore assez intéliggent », PR #113) : Block extend, Block Method 1v1, Block Pattern et RBW Scenarios à la fin de la Practice, les deux Rotation 2v2 à la fin du 3 Players ([[Boussole et menus]]).
- **Seul contre lui** (`ragobot.seul.modes`) : Block Method 1v1, depuis le 2/12 **Rush Defense** (PR #91, [[Idées de nouveaux modes]] ; hors des menus depuis le 4/12, Abel : « pour l'instant ») et, depuis le 6/12, **RBW Scenarios** (PR #112, [[Entraînements]] : il rushe le lit du joueur depuis son pont, ou défend son lit après sa réapparition). Un jeu peut l'envoyer vers un point (`LobbyService.botGoal`) : en Rush Defense il va au lit (pont, puis il creuse la défense à la vitesse de ses outils) tant que le joueur est à plus de 6 blocs, sinon il le combat. **À VÉRIFIER** en jeu.

## Au lobby
Depuis le 27/11, un texte flottant présente RagoBot (« /p invite RagoBot · No friends online? RagoBot plays with you, any time. · Every mode, like a real player, 40 ms ping. · Warm up before Ranked, or learn with no pressure. », `textes.ragobot`, point `ragobot`) ([[Lobby]]).

## Block Method
Plan validé par Abel le 27/11 (« Oui je suis d'accord »), d'après sa vidéo « Block Method » (34 techniques numérotées contre un adversaire, [[Sources]]) :
- **Block Pattern Practice** (Practice) : un niveau par technique, du plus simple au plus dur, dans l'ordre de la vidéo (les techniques avec lit sont les #18 à #20 et la #30) ; le bot rejoue le trajet de l'adversaire de la vidéo ; réussi = niveau suivant, raté = le même ; un réglage coupe le passage automatique. **Les 34 techniques de la vidéo sont en place** : #1 à #10 par la PR #58 (28/11), #11 à #34 le 22/12 (PR #149, commit `b3fa805`, installées le 22/12) ; pas encore jouées en jeu ; là, « RagoBot » est un **bot d'entraînement** (zombie avec la tête de qRago, comme le Combo bot, mû par `PatternBot`), **pas ce vrai client RagoBot** ([[Entraînements]]).
- **Block Method 1v1** (PR #61, installé le 28/11 ; dans Practice depuis le 28/11 au soir, PR #62) : un joueur **seul** dans la file ; RagoBot (le vrai client) vient pour lui, niveau **`SOLO`** (`ragobot.seul` du `config.yml` du lobby : bien moins fort que celui des parties). Il avance comme un joueur : pont en marche arrière, accroupi au bord (touches d'un client accroupi), bloc posé contre le côté du dernier ; il suit l'axe où le joueur est le plus loin, saute les marches, casse un bloc à hauteur de tête, et sort d'une **full box** en creusant du côté opposé au joueur. Pas de victoire : chaque mort recommence la manche ([[Entraînements]]). Il quitte le serveur quand le joueur revient au lobby. Testé en CI (`block-method-bots.mjs`) et en local sur GodMethod1 et GodMethod2 (28/11).
- En attente d'Abel : les 4 « Pattern » solo de la fin de la vidéo ([[Questions ouvertes]]).

## Demande d'Abel du 29/11 : un vrai joueur
« Il faut qu'il soit le plus realiste possible, un vrai joueur, il peux bridge, monter en hauteur, bridhe fight, posé des blocks, blocker les enneme, casser le lit, block in, block placement les joueurs. Analyse des gameplay et reproduit les. Son plus gros probleme c'est sa reach trop élevé, son ping trop bas 0 ms mais surtout il avance la ou il regarde, et il ne fait que regarder le joueur resultat il se bloque dans des blocks, a un comportement pas normal. »
**PR #80**, fusionnée le 29/11 à 19h20 (`5105aaa`, CI 14/14), installée le 29/11 à 19h59 (serveur redémarré à 20h00) ; **pas encore essayée en jeu**. Les chiffres viennent des enregistrements kb-recorder du 7/11 (qRago contre godemy, Bed Wars Hypixel : 189 coups, 302 clics à moins de 6 blocs) :
- **Il avance sans regarder où il va** : il choisit un chemin (droit sur l'autre, en tournant autour, ou le sien) puis appuie sur les touches (8 directions) les plus proches de ce chemin pour là où il regarde, jamais vers un bord ni dans un mur. Son propre chemin autour des blocs (A*, 24 blocs au plus, refait toutes les 10 ticks). Il ne regarde l'autre qu'à moins de 8 blocs et s'il le voit ; sinon devant lui. La tête tourne en douceur (médiane enregistrée 1,4° par tick).
- **Coincé** (touches appuyées, immobile 8 ticks) : un saut, puis 14 ticks de côté, puis, dans les jeux de blocs, il casse le bloc devant lui. Il saute les marches d'un bloc dans tous les jeux.
- **Portée** : jamais plus de 3,0 blocs (vanilla), vérifiée là où il voit l'autre et là où le serveur l'a quand le clic arrive ; moins de coups qui touchent plus c'est loin (enregistré : 85 % à moins de 2,5, 10 % entre 2,9 et 3). Il ne clique qu'à moins de 4,5.
- **Ping** : dans le Tab, son ping de niveau (40 ms) qui bouge de quelques ms chaque seconde, plus 0 ms ; il voit l'autre avec la moitié de son ping + 2 ticks de retard et ses clics arrivent la moitié de son ping plus tard.
- Nouveau : il **monte en pilier** quand l'autre est 2 blocs plus haut à moins de 3,5 (jeux de blocs). Gardé : pont et sortie de full box de Block Method 1v1, clutch, casser le bloc sous l'autre, block edit. **Pas changé** : le recul (aucune valeur inventée), w-tap, CPS et précision des niveaux.
- Tests : `BotBrainWayTest` et `BotBrainTest` (rago-lobby : 421 tests, 0 échec). Java 8.

## Limites
Jamais en classé, jamais pour remplir une file, jamais chef de party (le chef qui part passe la main au joueur suivant ; sans autre joueur, la party est dissoute). Une partie avec lui compte dans les stats et l'XP des joueurs, **jamais dans l'ELO** ; lui n'a pas de stats. Il quitte le serveur une fois revenu au lobby sans party (`/p kick RagoBot`). `/duel RagoBot` renvoie vers la party. Il quitte une party tout de suite (pas les 60 s de grâce des joueurs).

## Tests
Le combat du bot est testé avec des bots mineflayer et des tests unitaires (`BotBrain`) ; voir [[Tests et bots]]. Il n'a pas été réglé contre des joueurs réels (À VÉRIFIER avec Sofiene).
