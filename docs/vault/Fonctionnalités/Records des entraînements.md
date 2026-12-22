---
type: fonctionnalité
tags: [records, entraînements]
maj: 2026-12-22
code: bukkit/rago-practice (Records, RecordBook, RecordCatalog, RecordsMenu, DailyChallenge, Challenges), bukkit/rago-bedwars (FastShopRecords)
---
# Records des entraînements

Retour à [[Entraînements]]. Détail : `bukkit/rago-practice/README.md` (« Les entraînements »).

- Chaque **variante** d'entraînement a son record : le meilleur score du joueur et celui du serveur, dans `plugins/RagoPractice/records.yml` (Fast Shop : `plugins/RagoBedwars/fastshop.yml`).
- **Lifetime** (jamais vidés sauf remise à zéro demandée : Block in le 21/11, toutes les stats le 23/11) et **Weekly** (du lundi au dimanche, heure de Paris, clé `weekly.2026w47.clutch.island`, gardés cinq semaines). Pas de records Daily (le défi du jour a son top du jour).
- **`/records [joueur]`** : tous les entraînements, meilleur score et place du joueur sur chaque record, résumé (records, premières places, top 10). Un entraînement ouvre ses records : top 10 Lifetime, place du joueur et parmi ses amis, top 3 de la semaine, meilleur des cinq semaines d'avant. Un clic sur un record le joue.
- **Mur des records** au lobby (point `records`, `mur-des-records`) : top 10 Lifetime d'un record après l'autre toutes les 8 s, meilleur de la semaine, place du joueur, défi du jour ; clic gauche = suivant, clic droit = `/records`.
- Scoreboard d'un entraînement : top 3 du serveur, meilleur score du joueur et son rang, dernier score.
- Dans la boussole, un entraînement montre le top 3 Lifetime de sa première variante ([[Boussole et menus]]).
- **Défi du jour** (`/challenge`, `defi-du-jour:`) : un entraînement pour tout le serveur chaque jour, à tour de rôle (Block-In côté bois, island clutch, aim trainer, fast defense, ladder, extend…) ; le top 3 gagne de l'XP.
- **Nouveaux records du 28/11** (`RecordCatalog`) : **Hypixel Bow Practice** (`bow-practice`, PR #56), un record par niveau (pont droit, en diagonale, en hauteur), le score est la série de victoires d'affilée (« wins in a row ») ; **Block in** a un 4e record, « RBW defense » (PR #57), comme ses trois autres niveaux ([[Entraînements]]). Installés le 28/11, aucun score encore fait en jeu.
- **Block extend** (28/11 au soir, PR #62) : un seul tableau, « Double block ladder », le score est la série de saves d'affilée ; depuis la PR #63, **5 tableaux**, un par niveau (`very-easy`, `easy`, `medium`, `hard`, `impossible`), et celui de « Double block ladder » (`double`) n'est plus montré ; depuis la PR #64 (niveaux de knockback au lieu de hauteurs de save), 5 nouveaux tableaux (`level-1` à `level-5`, « Level 1: Very Easy » … « Level 5: Impossible »), ceux de la #63 restent dans les fichiers mais ne sont plus montrés ; les records des anciens niveaux (Gold, Diamond, Emerald) restent dans les fichiers mais ne sont plus montrés. **Bow training** et **Block aim** sortent de `/records` et du mur (modes retirés, records gardés).
- **Block Pattern Practice** (`block-pattern-practice`, PR #58, installé le 28/11) : un record par technique (le temps), 34 techniques (#11 à #34 depuis le 22/12) ; avec lui, 18 entraînements ont des records (`RecordCatalog`).
- **Course Maker** (`course-maker`, PR #111, 6/12) : pas de record dans `records.yml` (les parcours vont et viennent) : chaque parcours garde le meilleur temps de chaque joueur dans `courses.yml`, le top 3 sur la sidebar et dans le menu des parcours ; hors de `/records` et du mur ([[Entraînements]]).
- **RBW Scenarios** (`rbw-scenarios`, PR #112, 6/12) : pas dans `records.yml` : le meilleur temps de chaque joueur dans chaque situation (Stop the Rush, Beat the Respawn, Save Your Bed) est dans `rbw-scenarios.yml` de RagoBedwars (écrit hors du fil principal ; un fichier illisible ou avec des lignes écartées est d'abord copié tel quel, `rbw-scenarios.yml.kept-…`) ; le livre du mode montre son meilleur temps et le record du serveur de chaque situation ; les menus du lobby montrent le top 3 de Stop the Rush (comme la première liste de Fast Shop) ; avec un outil Owner, pas de record ([[Entraînements]]).
- **Bed Rush** (`bridge-chrono-bed-rush`, PR #114, 6/12) : un record par map, le temps (18 tableaux, `bridge-chrono-bed-rush.<map>`, de `aquarium` à `treenan`), sur sa page de `/records` en trois rangées de six ; pas dans le défi du jour (choix de Claude) ; un tableau d'une autre map cliqué pendant l'entraînement lance cette map.
- **Ascent** (`ascent`, `ascent-duo`, PR #149, 22/12) : meilleur score (`ascent.score`, `ascent.duo-score`) et sommet le plus rapide (`ascent.summit`, `ascent.duo-summit`), dernière entrée du menu des records ; les classements du jour `ascent-day.<date>.solo|duo` sont gardés pour toujours ; les graines d'entraînement n'y vont jamais ([[Entraînements]]).
- **Ghost Ranked** (`ghost-ranked`, PR #149, 22/12) : un tableau par parcours (`ghost-ranked.sakura`, `.frost`, `.ember`, `.jade`), un temps légal seulement ; en party, le record compte aussi ([[Modes et objets du 16-12]]).
- Block clutch : tableau des plus grands clutchs sur chaque île et distances de clutch de la semaine (classement de la semaine récompensé, [[Statistiques et classements]]). Aim trainer : `/aimtop`.
- Les entraînements retirés des menus (KB displace, Pearl practice, Fireball practice, Combo bot, Find Your Sensitivity et, depuis le 6/12, Fireball Lab, PR #113) gardent leurs records dans les données (`RecordCatalog` garde ses 21 entrées), hors de `/records` et du mur.
- Une partie avec un outil Owner actif ne compte pour aucun record ([[Outils Owner]]).
