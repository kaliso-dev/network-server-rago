---
type: recherche
tags: [analyse, minemen, hypixel, ux, rétention, ranked-bedwars]
maj: 2026-12-05
---
# Analyse face à Minemen et Hypixel

Demande d'Abel, 5/12 : « Avant que je t'envoie les maps : Fait une analyse complete du serveur, anaylse de minemen et hypixel et cherche des features qui nous manque pour faire rester le joeur plus ou des features pour l'experience utilisateur et pour etre comme les autres server pour que le joueur ne soit pas perdu. Ensuite améliore l'ensemble de l'experience utilisateur pour pas que le joueur soit perdu. Et pour finir réflechit apres tes analyse a des mods a absolument rajouter present susr hypixel ou minemen pour faire venir des joueurs mais surtout des amélioration de ces mods pour pas faire du plagia et pour avoir notre propre DA. On peu axer les mods plus sur le block placement et le bedwars. Pour finir réflechit a des mods axer Block placement surtout, mias aussi game sense et ranked bedwars »

L'analyse ci-dessous lui a été envoyée le 5/12. Sa réponse : « Code tout ce que tu m'as dis / Pour le /l en duel c'est abandon instant meme en double. Mais dans les partie bedwars le joueur peu rejoin. » ([[Décisions]]). Les modes proposés sont dans [[Idées de nouveaux modes]]. Retour à [[Projet]].

## Ce que Rago a déjà
Rago a déjà l'essentiel de ce que proposent ces serveurs : menu à la première connexion, boussole, éditeur de kit, Play again, Rematch, Replay, résumé de match, quêtes du jour et de la semaine, niveaux et prestiges, coffre du jour, titres, classements, saison, records, cosmétiques, events, party, amis, spectateur, `/report` ([[Lobby]], [[Progression et récompenses]], [[Replays et spectateurs]]).

## Les 14 manques et leur état
Les codes entre crochets renvoient aux sources, en bas.

| # | Manque relevé le 5/12 | Chez les autres | État à Rago |
|---|---|---|---|
| 1 | `/help` affichait la liste brute des commandes du serveur | Hypixel : `/play`, `/l <jeu>`, `/rejoin` [HCMD] | IMPLÉMENTÉ (PR #101) : `/help` en lignes à cliquer ([[Lobby]]) |
| 2 | `/l` en pleine partie : abandon immédiat, sans confirmation | Hypixel : `/rejoin` (`/rej`, `/back`) remet dans une partie quittée qui tourne encore [HCMD] ; Voxyl aussi [VBedwars_Practice] | IMPLÉMENTÉ (PR #101) selon la règle d'Abel : `/rejoin` dans les parties classiques de Bed Wars, abandon immédiat dans les duels, même en 2v2 ([[Bed Wars]], [[Duels]]) ; la confirmation proposée n'est pas faite |
| 3 | File : le temps d'attente s'affiche, pas l'ELO cherché ; la ligne au-dessus de la barre d'objets ne sert pas | Pika : l'écart d'ELO s'élargit de 30 de chaque côté toutes les 6 s [PIKAG] | IMPLÉMENTÉ (PR #101) : la file et l'écart d'ELO au-dessus de la barre d'objets et dans le sidebar ([[Files, Ranked et ELO]]) |
| 4 | Un joueur absent reste dans la file et gâche une partie | Hypixel : envoyé dans une zone à part, Limbo [HLI] | IMPLÉMENTÉ (PR #101) : sorti de la file après 5 minutes sans bouger (pas de zone à part) |
| 5 | Spectateur : rien ne dit comment sortir | Minemen : objets « Leave Spectator » et « Spectator Menu » [MS8] | IMPLÉMENTÉ (PR #101) : « Spectating \| /l to leave » au-dessus de la barre d'objets, pas d'objets ([[Replays et spectateurs]]) |
| 6 | `/report` demande un nom | Minemen : `/report` vise l'adversaire actuel [MS8] | IMPLÉMENTÉ (PR #101) : `/report` seul propose les adversaires de sa partie, ou de la dernière ([[Staff et modération]]) |
| 7 | Les annonces sont surtout des pubs | Hypixel : astuces dans le chat [HYT] | IMPLÉMENTÉ (PR #101) : 15 astuces ([[Lobby]]) |
| 8 | La série de victoires ne se voit pas | Minemen : hologrammes « Daily Winstreak » et « Monthly Wins » [MS8][M21] ; Hypixel : une série par mode [HDU] | IMPLÉMENTÉ (PR #102) : après une partie de file, la série du mode et la meilleure ; les paliers annoncés à tout le serveur (`series:`) ([[Statistiques et classements]]) |
| 9 | Pas de classement du mois | Minemen : « Monthly Wins » [MS8] | IMPLÉMENTÉ (PR #102) : période Monthly dans les classements et les stats, du 1er du mois ([[Statistiques et classements]]) |
| 10 | Pas de succès (achievements) | Hypixel : succès simples et à paliers, qui donnent des points [HACH] | IMPLÉMENTÉ (PR #102) : 13 succès à 5 paliers, points de succès et Rago Points, `/achievements` ([[Progression et récompenses]]) |
| 11 | Pas de clans | Hypixel : guildes jusqu'à 125 membres [HGU] ; Minemen : clubs jusqu'à 100 [MSTORE] | IMPLÉMENTÉ (PR #102) : `/clan` (20 membres au plus), chat de clan, tag après le pseudo ([[Party, amis et messages]]) |
| 12 | La saison n'a pas de date de fin (`saison.fin` est vide) | Minemen numérote ses saisons [MS8] ; Pika remet l'ELO à zéro à chaque saison, avec un Hall of Fame [PIKAU] | IMPLÉMENTÉ (PR #102) : Hall of Fame (`/halloffame`), la meilleure ELO de chaque mode gardée à la fin d'une saison, rappel des 7 derniers jours ; la date de fin reste **À VÉRIFIER** auprès d'Abel ([[Files, Ranked et ELO]]) |
| 13 | Réglages des duels d'Hypixel absents : ping maximum de l'adversaire, rematch automatique, derniers modes joués | Hypixel Duels [HDU] | IMPLÉMENTÉ (PR #102) : ping maximum de l'adversaire (files non classées), rematch automatique après un 1v1 non classé, « Played recently » dans la boussole ([[Duels]], [[Boussole et menus]]) |
| 14 | Ranked Bedwars façon communauté RBW : équipes choisies par deux capitaines, vote entre 5 maps, objets interdits selon la saison, ELO rendu si l'adversaire est banni pour triche | [HN19] [CMC] [HN22] [HN24] [RBWR] | IMPLÉMENTÉ (PR #103) : vote entre 5 maps et draft des capitaines avant la partie, objets interdits selon la saison (`objets-interdits-classe:` de RagoBedwars), ELO rendu après un ban pour triche ; avant la PR #103, le Ranked de Rago n'interdisait aucun objet (code lu le 5/12) ([[Files, Ranked et ELO]], [[Bed Wars]]) |

## Ranked Bedwars de la communauté (RBW)
- **Lieux** : rbw.gg (41 000 membres sur Discord, plus de 38 000 joueurs, plus de 490 000 parties, plus de 14 800 $ de prix ; son serveur Minecraft est annoncé « bientôt ») [RBW] ; compmc.net (ancien rankedbw.net), sur son propre serveur [CMC].
- **File** : un salon vocal Discord par tranche d'ELO ; à 8 joueurs, un 4v4 commence, et il faut être sur le serveur [CMC]. L'ancien format jouait sur des parties privées d'Hypixel [HN24].
- **Équipes** : deux capitaines choisissent les joueurs chacun leur tour [HN19] ; certaines saisons, file en party avec des équipes équilibrées par le bot [CMC].
- **Maps** : vote entre 5 maps, avec un « Super Vote » payant ou selon le niveau [CMC].
- **ELO** : compmc.net a 21 rangs de 100 ELO (Coal 0 à 99 : +35/−10 ; Emerald 400 à 499 : +25/−20 ; Obsidian 1000 et plus : +10/−35 ; Elite 2000 et plus : +5/−75) [CMCA] ; une autre communauté calcule avec la moyenne de chaque équipe et des bonus (séries de victoires, de lits, kills au-dessus de la moyenne) [HN19] ; un bot de la communauté montre le MVP et les casseurs de lits, et baisse l'ELO des inactifs [BOT].
- **Objets interdits** (ils changent à chaque saison [HN22]) : jamais l'obsidienne, les arcs Punch, les tours instantanées, le KB stick, l'eau ; seulement après la perte de son lit : pearls, œufs-ponts, équipement en diamant [HN24]. En 2019 : défense du lit en papillon, rôles fixes (bridger, second rusher) [HN19].
- **Sanctions (rbw.gg)** : interdit d'esquiver la file, de rester absent, de saboter, de booster, d'arranger des victoires ou de perdre exprès ; trois niveaux, durées automatiques ; refuser un screenshare donne un ban ; l'ELO perdu contre un joueur banni ensuite pour triche est rendu automatiquement [RBWR].
- **Pourquoi ça plaît** (selon ces serveurs eux-mêmes) : appels vocaux, ELO, prix en argent, tournois, « la meilleure façon d'apprendre le Bedwars » [CMC].

## Sources
Lues le 5/12. Le wiki d'Hypixel est écrit par la communauté et en partie périmé ; les anciennes nouvelles de Minemen ne sont plus sur son site et viennent de la Wayback Machine.
- Wiki d'Hypixel, H… = `https://hypixel.fandom.com/wiki/<Page>` : HBW Bed_Wars · HDR Bed_Wars/Dreams · HBWD Bed_Wars_Duels · HBR The_Bridge · HDU Duels · HCOS Bed_Wars/Cosmetics · HDCOS Duels/Cosmetics · HSH Bed_Wars/Slumber_Hotel · HCMD Commands · HGM Game_Menu · HPR Profile · HML Main_Lobby · HRC Reward_Cards · HQC Quests_%26_Challenges · HACH Achievements · HLV Hypixel_Leveling · HBO Boosters · HGU Guild_System · HTO Tournaments · HLI Limbo · HRS Replay_System · HRSW Ranked_SkyWars
- Wiki de Voxyl, V<Page> = `https://voxyl-network.fandom.com/wiki/<Page>`
- HYT https://github.com/Polyfrost/Hytils-Reborn
- MLB https://minemen.club/leaderboards/classic
- MS8 https://web.archive.org/web/20260405173523/https://minemen.club/news/zy2
- M21 https://web.archive.org/web/20240918162336/https://minemen.club/news/yDOn
- MSTORE https://store.minemen.club/package/4449357
- MRULES https://minemen.club/rules
- PROMB https://prombgaming.com/minecraft-minemen-server-ip-address/
- STEALTHY https://stealthygaming.com/best-pvp-practice-servers-minecraft/
- PIKAG https://pika-network.net/threads/practice-guide.120976
- PIKAU https://pika-network.net/posts/1430314
- BL https://bridger.land/ · BLL https://minecraft-servers-listing.com/servers/bridging-practice/
- MLG https://mcpedl.com/mlg-rush-pvp-clutch-map/
- RBW https://rbw.gg/ · RBWR https://rbw.gg/rules
- CMC https://compmc.net/ · CMCA https://compmc.net/about
- HN19 https://hypixel.net/threads/unofficial-ranked-bedwars.2458709/
- HN22 https://hypixel.net/threads/how-do-i-play-ranked-bedwars.5104904/
- HN24 https://hypixel.net/threads/ranked-bedwars.5820976/
- BOT https://github.com/deyoyk/RankedBedwarsV2
