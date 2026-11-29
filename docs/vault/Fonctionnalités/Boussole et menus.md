---
type: fonctionnalité
tags: [lobby, menus, boussole]
maj: 2026-11-29
code: bukkit/rago-lobby (ModeMenu, ModeCategory, ModeDisplay, FirstJoinMenu, ClickMenu)
---
# Boussole et menus

La boussole (1re case de la barre, ou `/play`) ouvre le **sélecteur des modes**, un menu coffre (`ModeMenu`, 1 071 lignes). Les PNJ du lobby ouvrent la même boussole sur leur catégorie. Voir [[Lobby]], [[Catalogue des modes]]. Retour à [[Projet]].

## Disposition actuelle (choix de Sofiene du 22/11, 17h54 ; 5 lignes depuis le 27/11)
- **5 lignes** (45 cases) depuis le 27/11 (liste d'Abel, PR #54 ; 6 lignes avant), une ligne vide entre chaque rangée d'objets : sur la ligne du haut, **une case entre chacune** (Abel, 29/11 : « ecarte les remet les comme avant », PR #77) : **Ranked**, **Double**, **Red Rover**, **3 Players** (colonnes 2, 4, 6, 8, `boussole.haut: [classe, double, red-rover, trois-joueurs]`) ; sur la ligne du milieu, **côte à côte au centre** (Abel, 29/11 : « centre et reunit les item au centre », PR #76) : Practice, Bedwars Modes, Duels, Arenas (colonnes 3 à 6) et **Fun Practice à part, tout à droite** (colonne 9, `boussole.a-droite: [fun]`, une colonne vide au moins entre) ; sur la ligne du bas, « Popular now », côte à côte au centre aussi.
- Un clic sur une catégorie ouvre ses modes, sept par ligne, sous une ligne vide ; un **groupe** (`groupes:`) montre les tailles d'un jeu (1v1, 2v2…) dans un sous-menu ; « Go back » revient à la boussole, ou à la catégorie d'où l'on vient.
- Historique : le 22/11 une boussole « comme sur Minemen » (catégories en haut, modes dessous dans le même menu) a été faite puis **retirée** à 16h22 (« remettre la boussole comme avant avec les différentes catégories »).

## Ce que montre un mode
- **Le nombre sous l'objet** (27/11, « comme sur Minemen ») : le nombre de joueurs **en partie** dans ce mode, de 1 (pas de chiffre) à 64, parties privées comprises (`QueueController.playingAll`). Sous une catégorie : le total de ses modes ; sous un groupe : le total de ses tailles.
- **Icônes** (`icone:`) : un objet ne change pas d'un mode à l'autre d'un même jeu. Depuis le 27/11, `icone:` accepte une couleur après deux-points, de 0 à 15 (`"WOOL:14"` laine rouge, `"WOOL:4"` laine jaune) : **Arenas** en laine rouge ; **Block Placement** en laine jaune dans tous ses modes (1v1, 2v2, classé, Red Rover, arena) ; **Sumo** une laisse (`LEASH`, aussi Ranked Sumo, Red Rover Sumo et l'event sumo) ; **Top BedFight** un bloc de fer ; **Block clutch** et son top fight du grès (`SANDSTONE`, aussi « Train a skill » du premier menu). Depuis le 29/11 (liste d'Abel, « Changer les item des menu pour les mods », PR #69) : **Block in practice** une pioche en or enchantée (`GOLD_PICKAXE` + `icone-brillante: true`, nouvelle clé : l'icône brille comme un objet enchanté), **Fast defense** du verre rouge teinté (`"STAINED_GLASS:14"`), **Extend practice** un piston (`PISTON_BASE`), **Block Pattern Practice** de la redstone, **Timed bridge** une horloge (`WATCH`), **Block Method 1v1** des briques (`BRICK`), **Aim trainer** une épée en diamant (il n'a plus l'arc de Bow duel et Bow Practice), **FFA Ranked Bedwars** une épée en diamant, comme « Fight now » du premier menu ; FFA Archway (privé) et Low Mid FFA Artemis gardent l'épée en pierre.
- **Ordre** : Practice et Duels dans l'ordre d'Abel (27/11), Block clutch en premier ([[Catalogue des modes]]).
- Son nom dans la couleur de sa catégorie, son format, sa description, le **nombre de joueurs en file** (« In queue: 0 », aussi sous le PNJ : « 1 in queue », plan 3.8), le **Daily Streak** ou, pour un entraînement, le **top 3 Lifetime** de son record (plan 3.4 ; Fast Shop : sa première liste). Un mode avec plusieurs maps prêtes propose de **choisir sa map** ou « Random map » ([[Maps et mondes]]).
- **« Popular now »** : la ligne du bas montre les modes les plus joués, avec le défi du jour ([[Progression et récompenses]]).
- **« Start here »** : le mode marqué `commencer-ici: true` (le Block clutch) brille.

## Les catégories spéciales
- **Ranked** (`classe`) : Ranked Bedwars 1v1 à 4v4 et cinq duels classés en 1v1 (Bed Fight, Top Bridge, Block Placement, Sumo, Boxing ; Bridge Fight retiré le 29/11, PR #66), chacun avec son ELO ; `/ranked` l'ouvre directement (23/11). [[Files, Ranked et ELO]].
- **Double** (`double`, sans PNJ, laisse ; depuis le 29/11, à la place de la catégorie **Party**, PR #76) : tous les jeux en 2v2 du sélecteur, par `aussi:` (ils restent dans leur catégorie) : Ranked Bedwars 2v2, Sky Rise 2v2 et Resources 2v2, First rush duo et full map duo, Attack and defense 2v2, Bed fight 2v2, Top Bridge 2v2, Block placement 2v2 (les Rotation 2v2 restent dans 3 Players). **Aucun mode de Fun Practice** (Abel, 29/11 : « Fun practice est une categorie a par du server », PR #77 : Fireball Fight, CTF et 2012 Bedwars 2v2 retirés). Raison d'Abel : en party, on fait la file depuis le menu principal, le nombre de joueurs est vu automatiquement (deux joueurs dans un 2v2 = une équipe contre une autre ; une party qui remplit la partie la joue entre elle, en privé). Le code d'une catégorie des parties (`party: true`) reste, inutilisé par la config livrée ; **Private games** reste dans Bedwars Modes ([[Parties privées]]) et **Party Duels** sur `/duel` en party ([[Party, amis et messages]]).
- **3 Players** (`trois-joueurs`, sans PNJ) : Red Rover, Bed Break Simulator 1v2, Invis practice 1v2, Clutch scenario 1v2, Bed fight 1v2 (par `aussi:` : ces modes restent dans leur catégorie, leurs stats aussi) ([[Red Rover et 3 Players]]).

## Les autres menus
- **Premier menu** « What do you want to do? » (`FirstJoinMenu`, `premiere-venue:`).
- **Profil** (tête, `/profile`) : niveau, rang, titre, points, divisions, stats, amis, réglages, titres, boutique ([[Progression et récompenses]]).
- **Réglages** (`/settings`) : messages, invitations, heure du ciel, Play again, vitesse du lobby.
- **Menu d'un joueur** (clic droit sur lui) : sa tête, son rang, son niveau, son ELO, puis duel, stats, invitation en party, demande d'ami, et Staff pour le staff (`PlayerMenu`).
- **Menu des stats** (PNJ de stats) : les catégories avec leurs totaux, puis leurs modes ([[Statistiques et classements]]).
- **Menus des entraînements** : un menu Settings (variantes, valeurs, Bot KB…) à la place des colorants, gardé d'une partie à l'autre ([[Entraînements]]).
- Les menus de jeu (shop Bed Wars, améliorations, kits) : [[Bed Wars]].
