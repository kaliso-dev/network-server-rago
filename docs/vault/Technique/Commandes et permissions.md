---
type: technique
tags: [commandes, permissions]
maj: 2026-12-12
---
# Commandes et permissions

Tout est en anglais en jeu ; les anciens mots français (`quitter`, `accepter`, `refuser`, `retirer`, `/file`, `/monde creer`…) marchent encore. Source : les `plugin.yml` et le tableau « Commandes » de `bukkit/rago-lobby/README.md`. Retour à [[Reprendre le développement]].

## Permissions
- `rago.admin` > `rago.mod` > `rago.staff` > avantages `rago.perk.*` (`chat`, `fly`, `join`, `nick`, `message`, `speed`, `spectate` (plus utilisé), `host`, `gift`, `gadgets`, `booster`), cosmétiques `rago.cosmetic.<id>`.
- `rago.lobby.admin` (lobby : spawn, points, build), `rago.combat.admin` (`/kb`), `rago.bedwars.admin` (`/bw`), `rago.build.admin` et `rago.build.construire` (outils de build).
- `rago.practice.mods` (op par défaut ; PR #68, pas encore fusionnée, installée sur le serveur de test) : le joueur reçoit, sur le canal `rago:practice`, les achats d'obsidienne de ses ennemis pour les mods de test d'Abel ([[Bed Wars]]).
- `/owner` : seulement le compte de `outils-owner.compte` avec `rago.admin` ([[Outils Owner]]).
- `/forcestart` : `rago.admin` ; les autres lisent « Unknown command » (PR #123, [[Files, Ranked et ELO]]).

## RagoLobby
| Commande (alias) | Effet | Qui |
|---|---|---|
| `/spawn` (`/hub`, `/l`) | retour au spawn ; en duel (même en 2v2) ou dans un autre mode = abandon ; dans une partie classique de Bed Wars, lit debout, la partie attend le joueur | tous |
| `/rejoin` (`/rej`) | revenir dans sa partie de Bed Wars quittée avec `/spawn` ou une déconnexion, tant qu'elle l'attend (5/12) | tous |
| `/help` (`/?`, `/aide`), `/help 2` | l'essentiel à cliquer, puis les commandes par thème ; pris avant le `/help` de Bukkit (`HelpMenu`, 5/12) | tous |
| `/playagain` (`/again`) | rejouer le même mode | tous |
| `/queue <mode> [map]`, `/queue leave [mode]` (`/file`, `/q`) | files | tous |
| `/play [catégorie]` (`/modes`, `/games`, `/jouer`), `/ranked` | la boussole, une catégorie, le menu Ranked | tous |
| `/duel <joueur> [mode]`, `/duel` (chef de party), `/duel accept|deny <joueur>` | défis, duels entre parties | tous |
| `/party …` (`/p`), `/pc`, `/chat party|clan|all` | party, chat du clan | tous |
| `/clan …` (`/guild`, `/g`), `/gc` (`/clanchat`) | clans (PR #102) : `create`, `invite`, `accept`, `deny`, `leave`, `kick`, `promote`, `demote`, `transfer`, `rename`, `tag`, `disband`, `info`, `list`, `chat` ([[Party, amis et messages]]) ; `/clan forcedisband <clan>` : `rago.staff` | tous |
| `/privategame` (`/pg`) `team`, `settings` | parties privées | chef de party |
| `/hypixel import [pseudo]`, `/hypixel shop` | [[Import Hypixel]] | tous |
| `/replay [code|leave]`, `/spectate <joueur>` (`/spec`) | [[Replays et spectateurs]] | tous |
| `/lobby modes`, `/lobby setspawn`, `/lobby point <nom>|remove|tp`, `/lobby points`, `/lobby build` | réglage du lobby | `rago.lobby.admin` (sauf `modes`) |
| `/shop`, `/profile` (`/me`), `/daily`, `/settings`, `/season`, `/level`, `/quests`, `/titles`, `/challenges` (`/defis`, 5/12, PR #108 : les titres de Bed Wars Challenges), `/achievements` (`/ach`, `/succes`), `/halloffame` (`/hof`, `/fame`), `/display`, `/style` (`/badge`), `/booster`, `/pack`, `/stats`, `/top`, `/ping` | profil et progression | tous |
| `/gift <joueur>` | offrir un rang | PREMIUM+ |
| `/friend` (`/f`), `/msg` (`/tell`, `/w`), `/reply` (`/r`) | social | tous |
| `/fly`, `/nick`, `/display message` | avantages | VIP / PREMIUM |
| `/report [joueur] [raison]` (`/wdr`), `/discord`, `/rules`, `/site`, `/store` | signaler (seul : les adversaires de sa partie ou de la dernière, à cliquer, 5/12), liens | tous |
| `/staffchat` (`/sc`), `/vanish` (`/v`), `/freeze`, `/clearchat`, `/reports`, `/staff`, `/realname`, `/mute`, `/unmute`, `/kick`, `/warn`, `/history` | modération | `rago.staff` |
| `/ban`, `/unban`, `/mutechat` | modération | `rago.mod` |
| `/rank`, `/points`, `/booster give`, `/pack give`, `/style give|take` | administration (aussi console) | `rago.admin` |
| `/owner reach|scaffold|off` | [[Outils Owner]] | compte Owner |
| `/forcestart [mode]` | lancer tout de suite la file où l'on attend, avec les joueurs du lobby qui y sont, seul aussi (avec un mode : entrer d'abord dans sa file) ; sur la plateforme du Battle Royale, la descente part 5 s après ; partie privée (ni stats ni ELO) ; seulement les modes dont la partie continue avec moins de joueurs (PR #123, 12/12, [[Files, Ranked et ELO]]) | `rago.admin` |

## RagoPractice
`/challenge` (`/defi`, `/dc` : défi du jour), `/aimtop`, `/speed` (Boxing : couper ou rendre la Speed), `/center` (`/centre` : Warm-up Arena: Classic, Arena Free avant le 8/12), `/records [joueur]` (`/pb`), `/host [sumo|brackets|lms]` (`rago.perk.host`), `/event [leave|cancel]`, `/join`, `/matchinv <code>` (inventaire de fin d'un duel), `/course` (`/courses`, `/coursemaker` : Course Maker, le menu des parcours ; `name <nom>` nomme son parcours, `play <numéro>` en joue un, `vote <numéro> like|dislike`, `remove <numéro>` enlève un de ses parcours, ou n'importe lequel avec `rago.course.manage`, op par défaut ; une confirmation d'abord ; [[Entraînements]]).

Attention : `/speed` existe deux fois, dans RagoPractice et comme alias de `/vitesse` de RagoBuildTools ; sur le serveur de test, c'est l'ordre de chargement de Bukkit qui décide (À VÉRIFIER en jeu, `/ragopractice:speed` et `/ragobuildtools:vitesse` lèvent le doute).

## RagoBedwars
`/bw …` (`/bedwars`, `rago.bedwars.admin` : `edit`, `spawn`, `bed`, `generator`, `shop`, `upgrades`, `diamond`, `emerald`, `spectators`, `height`, `void`, `floor`, `lobbyfight`, `info`, `enable`, `disable`, `maps`, `remove`, `help`), `/ffaspawn` (choix d'apparition du FFA), `/kit` (kit d'attaque du Bed Break Simulator et d'Attack and Defense).

## RagoCombatEngine
`/kb [status|profiles|profile|world|mode|hitdelay|debug|sparring|reload]` (`rago.combat.admin`) : [[Knockback et combat]].

## RagoBuildTools
`/monde [create|tp|import|spawn|save]` (`/world`), `/vitesse` (`/speed`), `/nv` (`rago.build.admin`) : [[Serveur de test]].
