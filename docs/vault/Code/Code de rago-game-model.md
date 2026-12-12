---
type: code
tags: [code, rago-game-model]
maj: 2026-12-12
code: game/rago-game-model
---
# Code de rago-game-model

Java pur, sans Bukkit : les modes, les files, le matchmaking (ELO en classé), les parties forcées de `/forcestart`, la grille d'arènes, la défense de lit, la rotation du Red Rover, les manches du 3 Players. Embarqué dans RagoLobby ; RagoPractice et RagoBedwars prennent ses classes par RagoLobby. Prévu pour être repris par le futur proxy. Fonction : [[Files, Ranked et ELO]]. README : `game/rago-game-model/README.md` (passage sur l'ELO dépassé, voir [[Bugs et problèmes connus]]).

Packages : `gg.rago.game`. **13 classes, 2186 lignes** le 12/12 (branche `claude/forcestart`, PR #123, `7e5b756`) ; 10 classes et 1639 lignes à `ce8edc5` (branche de la PR #47, 25/11). Retour à [[Architecture]].

## Les classes
Description = la première phrase de la javadoc de la classe, **en anglais comme le code** (le code et ses commentaires sont en anglais ; les README sont en français).

| Classe | Lignes | Ce qu'elle fait |
|---|---|---|
| `ArenaGrid` | 75 | The arena slots of a game server: zones on a line in an empty world, usually far enough apart that players of two games never see each other (the 1.8 tracking range of a player is 48 blocks); closer for a mode whose play |
| `BedDefense` | 120 | The bed defenses the owner built, as templates that the games and the trainings build around a bed. |
| `GameMode` | 105 | One game mode players can queue for: its id (used in configs, commands and the database), its name shown to players, how many teams of how many players a match has, and whether it is ranked. |
| `LoneRotation` | 248 | A 1v2 in turn (Abel, 29/11: « des mods 2v2 a 3 »): rounds where one player plays alone against the others, as in a 2v2 when the teammate has just died. |
| `Matchmaker` | 463 | Every queue of the network. (PR #123 : `force`, la partie de `/forcestart`.) |
| `MatchProposal` | 122 | A match the matchmaker found: the mode, and the players of each team, as queue entries so that a match that cannot start (no free arena) goes back to the queue with its original waiting times. |
| `ModeCatalog` | 36 | The game modes of the network, in the order they are shown to players. |
| `ModeQueue` | 468 | The queue of one game mode. |
| `PairRotation` | 128 | The 2v2 where each plays with each (Abel, 29/11: « des mods 2v2 a 3 », the Rotation 2v2 of a party of three with RagoBot): four players, the teams change at each round so that each one plays with each of the three others in turn. |
| `QueueEntry` | 89 | A player waiting in a queue: who, with which rating, since when (milliseconds), the map they chose (null: any map), and the party they queue with (null: alone). |
| `RatingWindow` | 35 | How far apart two ratings may be for a ranked match, as a function of how long a player has waited: narrow at first for fair games, wider with time so that a quiet queue still finds a game. |
| `RedRoverRotation` | 256 | Who fights whom in a Red Rover (plan 6.5, solution 1): the players in 1v1, in turn, the others waiting. |
| `TeamRounds` | 41 | Rounds where the teams change (Abel, 29/11: « des mods 2v2 a 3 »): the 1v2 in turn (`LoneRotation`) and the 2v2 where each plays with each (`PairRotation`). |

## Les tests (10 fichiers)
`ArenaGridTest`, `BedDefenseTest`, `ForceStartTest` (PR #123), `GameModeTest`, `LoneRotationTest`, `MatchProposalTest`, `MatchmakerTest`, `ModeQueueTest`, `PairRotationTest`, `RedRoverRotationTest`

Lancer : `./gradlew :rago-game-model:test` ([[Construire et tester]]).
