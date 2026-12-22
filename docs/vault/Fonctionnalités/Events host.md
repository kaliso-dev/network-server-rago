---
type: fonctionnalité
tags: [events, host, premium]
maj: 2026-12-22
code: bukkit/rago-practice (Events, EventGame), bukkit/rago-lobby (RagoCup, CupSettings, CupPoints, CupGroups, CupStandings, CupHistory)
---
# Events host

Comme sur Minemen : un joueur **PREMIUM** (`rago.perk.host`) lance un event pour tout le serveur avec `/host` (menu) ou `/host sumo|brackets|lms`. Détail : `bukkit/rago-practice/README.md`, « Les events (/host) ». Retour à [[Catalogue des modes]].

## Les trois events
- **Sumo** : un 1v1 à la fois sur les maps du sumo pendant que les autres regardent, par manches (un joueur sans adversaire passe).
- **Brackets** : un tournoi en 1v1 avec épée et armure, même déroulé.
- **Last Man Standing** (LMS) : tout le monde en même temps, le dernier debout gagne.
Modes cachés du lobby : `event-sumo`, `event-brackets`, `event-lms`. 90 s au plus par combat (celui qui a le plus touché passe).

## Déroulé
- **Annonce dans le chat toutes les 20 s** jusqu'au lancement (demande du 21/11) : message centré entre deux lignes (« SUMO EVENT », « Hosted by … », l'event, « Starts in 40s • 3/40 players ») et un **[CLICK TO JOIN]** vert (tout le message lance `/join`) ; les inscrits lisent « You are in! ».
- S'inscrire **ne téléporte pas** : le joueur continue sa partie ou son entraînement. Au lobby, une **poudre rouge** prend le dernier slot de la barre : « Leave the event », ou « Cancel the event » pour l'hôte (`/event leave`, `/event cancel`).
- Après `attente-secondes`, l'event commence dès `joueurs-min` inscrits : les inscrits en partie la quittent comme avec `/spawn` (un abandon, avec ses suites : file classée fermée après une partie classée), puis tous y vont. 10 s d'attente au plus sur la plateforme.
- Gagnant annoncé à tout le serveur, `xp-gagnant` XP Network, les autres `xp-participation`. Un event à la fois, une pause entre deux, un délai par hôte (pas pour le staff). L'event tombe si son hôte part sans autre inscrit.
- `/event` dit où il en est. Réglages : `evenements:` du `config.yml` de RagoPractice.

## Events automatiques
Au nom de « Rago » : dès `joueurs-lobby` joueurs hors partie (6) et aucun event depuis `minutes` (20), le serveur annonce le suivant de `types` (sumo, brackets, lms à tour de rôle) de la même façon. Sans `joueurs-min` inscrits à la fin de l'attente, il tombe (sans un mot si personne ne s'était inscrit). Un PREMIUM peut lancer le sien à sa place tant que personne ne s'est inscrit. `evenements.automatiques.actif: false` les coupe.

## Rago Cup (/cup)
Liste d'Abel des nouveaux modes, item 6 : « **Rago Cup** (16 à 32 joueurs, une soirée pour créateurs) : 5 manches de nos modes (Bridge Race, Rising Void, Top Bridge FFA, Fireball Royale), des points et des éliminations, une finale en Top BedFight 1v1 regardée par tous ; les éliminés votent l'événement suivant ». Fait le 22/12 (commit `82d06cf` de la PR #149, aujourd'hui dans la branche de la PR #47, pas encore dans `main` ; installé sur le [[Serveur de test]] le 22/12, **pas encore joué**). Code dans le lobby (`RagoCup`, `CupSettings`, `CupPoints`, `CupGroups`, `CupStandings`, `CupHistory`), réglages `coupe-rago:` du `config.yml` de RagoLobby ([[Configuration]]).

- **Qui la lance** : le staff et le rang **MEDIA** (`rago.perk.cup`, ajouté au rang MEDIA) avec `/cup host`, ou `/host cup`, ou le dernier slot du menu `/host` (étoile du Nether « Rago Cup »). Une Rago Cup et un event de `/host` ne tournent jamais en même temps (chacun refuse pendant l'autre ; les events automatiques attendent la fin de la cup).
- **Inscription** (`inscription-secondes`, 180 s) : annonce à tout le serveur toutes les 30 s avec **[CLICK TO JOIN]** (`/cup join`). On continue à jouer : on est sorti de sa partie au début de chaque manche. Une **étoile du Nether** au dernier slot de la barre (au lobby) donne sa place et les boutons (classement, regarder, voter, quitter ; l'hôte : démarrer, finir la manche, arrêter). Sans `joueurs-min` (4) inscrits : 60 s de plus, 5 fois au plus, puis annulée. `joueurs-max` 32.
- **Arrivée tardive** : inscription encore possible jusqu'au début de la 2e manche (`arrivee-tardive-manches: 1`), avec les points du dernier encore en lice.
- **Manches** (`manches:`) : 1. Bridge Race, 2. Rising Void, 3. Top Bridge FFA (5 min, classement aux kills), 4. **dernière manche comptée double**, votée entre Fireball Royale, Battle Royale et Sky Claim par les **éliminés** du cut, puis 5. **la finale** : Top BedFight 1v1 entre les deux premiers. Tous les joueurs de la cup au lobby sont envoyés la regarder ; le reste du serveur reçoit un bouton **[WATCH THE FINAL]**.
- **Parties d'une manche** : le moins de parties possible, de tailles proches, réparties « en serpent » selon le classement (la 1re manche au hasard). Un mode de taille fixe (Rising Void à 4, les équipes de Sky Claim) laisse les joueurs en trop **exempts**, ceux qui l'ont été le moins d'abord. `parties-max` (6) parties à la fois au plus, les autres partent quand une se termine. Une partie encore en cours après `manche-minutes-max` (15) compte comme elle était. Une partie demandée 4 fois sans arène libre (2 min environ) : exemption pour ses joueurs.
- **Points** (même barème pour tous les modes) :
  - 15 au premier d'une partie, 3 au dernier, les autres places à intervalles réguliers (partie de 8 : 15 13 12 10 8 6 5 3) ;
  - ex æquo : la moyenne de leurs places ;
  - +1 par kill, 5 kills au plus par manche ;
  - exempt : 9 (le milieu du barème) ;
  - qui quitte sa partie : 0 ;
  - le tout × le facteur de la manche.
- **Égalités au classement**, dans l'ordre :
  1. manches gagnées (premier de sa partie) ;
  2. kills ;
  3. meilleure place à la dernière manche ;
  4. ordre d'inscription.
- **Le cut** : avant la dernière manche, seuls les `qualifies` (16) meilleurs restent en lice. Les autres sont éliminés : ils restent au classement, votent la dernière manche et regardent la finale.
- **Départs** :
  - déconnecté : garde ses points, 0 aux manches manquées ;
  - `/cup leave` : sort du classement (revenir pendant l'inscription rend ses points) ;
  - `/cup kick` : retiré pour de bon ;
  - finaliste absent : le suivant présent le remplace ;
  - finale impossible : le premier du classement gagne.
- **Entre deux manches** (`pause-secondes`, 45 s) : dans le chat, les meilleurs de la manche, le top 5 et sa place. Sidebar au lobby : manche, compte à rebours, top 5, « You ». À tout moment : `/cup top`, `/cup watch [joueur]`, `/cup stats [joueur]`, `/cup history`.
- **Fin** : podium = vainqueur de la finale, finaliste, puis le meilleur du classement. XP Network 1000 / 600 / 400 et 100 pour chaque joueur qui a joué (`xp-...`). Le fichier `plugins/RagoLobby/coupe-rago.yml` garde, par joueur : cups, victoires, podiums, manches gagnées, meilleur total ; il garde aussi les 20 dernières cups. Un fichier illisible n'est jamais réécrit. `/cup stop` arrête tout sans podium (les parties en cours continuent comme des parties normales).
- **Nos jeux, sans rien réécrire** : sept modes cachés `cup-bridge-race`, `cup-rising-void`, `cup-top-bridge-ffa`, `cup-fireball-royale`, `cup-battle-royale`, `cup-sky-claim`, `cup-top-bed-fight` :
  - chacun reprend le jeu, les maps et le kit du mode qu'il copie (`jeux:`/`modes:` de RagoBedwars, `kit-de:` du lobby) ;
  - taille fixe ;
  - stats sous ces nouveaux ids (aucune clé existante touchée) ;
  - hors des menus, refusés par les files ;
  - parties fermées : jamais mêlées à une autre partie.
  
  RagoBedwars donne les places de chaque partie à sa fin (`recordPlacing`). Aucun nouveau monde, aucune valeur de recul.

**Choix de Claude** (à confirmer, [[Questions ouvertes]]) :
- Solo uniquement : chaque joueur a ses propres points. Dans Sky Claim, les équipes sont tirées en serpent dans chaque partie.
- 4 manches + la finale = les « 5 manches » d'Abel. La 4e manche (Fireball Royale par défaut) devient la manche double votée par les éliminés (« les éliminés votent l'événement suivant »), avec Battle Royale et Sky Claim comme autres choix.
- Un seul barème de places pour tous les modes, plus un petit bonus de kills plafonné : une manche se gagne en finissant devant, pas en farmant les kills.
- Top Bridge FFA en version **chronométrée de 5 min** (comme la FFA d'une partie privée), classée aux kills : la FFA normale n'a pas de fin.
- Des copies cachées `cup-*` plutôt que les vrais modes : les stats et ELO des modes existants restent intacts, et les parties de la cup restent fermées.
- Cut à 16 avant la dernière manche (s'il y a plus de 16 joueurs). Les retardataires arrivent avec les points du dernier, pour n'être devant personne.
- Lancement réservé au staff et au rang MEDIA (pas au PREMIUM comme `/host`) : c'est une soirée longue, pour créateurs.
- Plafond de 6 parties à la fois, pour laisser des arènes aux autres joueurs du serveur.

**À VÉRIFIER en jeu** :
- Bridge Race et Battle Royale lancés par la cup avec moins de joueurs que leur taille (départ forcé) : départ normal, fin, places remontées au lobby.
- Top Bridge FFA de la cup sur Invasion avec 16 joueurs : fin à 5 min, classement aux kills, retour au lobby.
- Rising Void à 4 exactement : les exempts reçoivent bien 9 points.
- Vagues de parties (plus de 6 parties) : les suivantes partent dès qu'une se termine ; `parties-max` du lobby face à `parties-max` de RagoBedwars (8 au total sur le serveur).
- La finale : tout le monde est bien envoyé en spectateur, `[WATCH THE FINAL]` fonctionne, le podium s'affiche, l'XP est donnée.
- La sidebar de la cup au lobby, l'étoile du Nether au dernier slot avec la poudre d'un event (ne doivent jamais être en même temps).
- `coupe-rago.yml` écrit après une cup ; `/cup stats` et `/cup history`.

Voir aussi [[Rangs, boutique et cosmétiques]], [[Replays et spectateurs]] (les events se regardent).
