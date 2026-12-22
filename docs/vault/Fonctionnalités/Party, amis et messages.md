---
type: fonctionnalité
tags: [party, amis, messages, duel, clans]
maj: 2026-12-05
code: bukkit/rago-lobby (Parties, PartyBook, PartyDuels, DuelRequests, Social, Clans, ClanBook)
---
# Party, amis et messages

Le côté social du lobby, comme sur Hypixel. Détail : `bukkit/rago-lobby/README.md`. Retour à [[Lobby]].

## La party
- `/p <joueur>` ou `/party invite` : invitation d'une minute avec « Click here to join! » ; la party naît à la première invitation. **16 joueurs au plus** depuis le 22/11 (limite choisie pour Bedwars Normal ; 8 avant, comme Hypixel sans grade).
- `/party accept`, `leave`, `list`, `kick`, `transfer`, `warp` (les membres du lobby viennent au chef ; aussi dans un replay), `disband` ; chat de party `/pc <message>` ou `/chat party` (`/chat all` pour revenir). Messages entre deux lignes bleues.
- **Déconnexion** (demande du 25/11) : un joueur qui quitte le serveur reste dans sa party **60 secondes** (point rouge dans `/party list`, le chef peut le kick) ; revenu à temps, il est toujours dedans ; sinon il sort (si c'était le chef, le suivant présent mène). RagoBot sort tout de suite.
- **Les files en party** : seul le chef lance une file. Une party qui remplit toute la partie joue une partie privée entre ses joueurs (sans stats) ; une party qui tient dans une équipe file comme une équipe (en classé, avec la moyenne de ses ELO) ; plus grande qu'une équipe sans remplir la partie : refusée. Un joueur qui quitte la file, la party ou le serveur fait sortir toute la party de la file.
- Voir [[Parties privées]] et [[RagoBot]].

## Les défis : /duel
- `/duel <joueur> [mode]` : défi d'un joueur du lobby, [Accept] / [Deny], une minute (`DuelRequests`). Un duel **n'est jamais classé** (« A duel never changes the ranked ELO. »).
- **Duels entre parties** (`PartyDuels`, demande du 25/11) : le chef d'une party de 2+ tape `/duel` sans nom, (le bouton **Party Duels** de la catégorie Party a disparu avec elle le 29/11, PR #76) : les autres parties (tête du chef, joueurs ; pas celles dont le chef est déconnecté). Un clic montre les modes des Duels à la taille des deux parties (deux parties de deux : les 2v2 ; tailles différentes ou 3+ : aucun tant qu'il n'y a pas de 3v3/4v4 dans Duels). Le chef d'en face a une minute (`/duel accept <chef>`, `/duel deny <chef>`). Ni ELO ni série ; victoires et XP comptent. Tous au lobby, aucun gelé, sans RagoBot. Proposition : artifact « Proposition 25/11 duels entre parties » (https://claude.ai/artifact/KkzxkuPALJ5WkmDx915nif).
- Après un 1v1 non classé : **[REMATCH]** au retour au lobby.

## Amis et messages privés
`/friend add|accept|deny|remove|list|requests|toggle` (ou `/f`) : 100 amis au plus, demandes cliquables qui expirent après 5 minutes, « Friend > X joined. ». `/msg` (`/tell`, `/w`) et `/r`. Chaque type (messages, invitations de party, demandes d'ami, défis) se coupe dans `/settings`. Le clic droit sur un joueur ouvre son menu (duel, stats, party, ami, offrir un rang, Staff pour le staff) : [[Boussole et menus]].

## Les clans (`/clan`, PR #102, 5/12)
Comme les guildes d'Hypixel (point 11 de l'[[Analyse face à Minemen et Hypixel]] ; règles : choix de Claude) :
- `/clan create <nom> <tag>` (`/guild`, `/g`) : nom de 3 à 16 lettres et chiffres (espaces simples), tag de 2 à 4 ; un clan par joueur, **20 membres** au plus ; un chef, des officiers, des membres.
- `/clan invite <joueur>` (chef et officiers) : invitation de **5 minutes**, [ACCEPT] / [DENY] à cliquer ; le réglage des invitations de party décide qui peut inviter (tout le monde, ou les amis seulement ; le staff toujours) ; `/clan accept|deny [clan]`.
- `/clan kick` (le chef : officiers et membres ; un officier : les membres), `promote`, `demote`, `transfer` (l'ancien chef devient officier), `rename`, `tag`, `disband` (à confirmer), `leave` (le chef donne d'abord le clan ; le dernier qui part le dissout).
- `/clan info [clan|joueur]` : chef, officiers, membres (en vert ceux en ligne), taille, victoires de tous les membres, date de création ; `/clan list` : les 10 clans avec le plus de victoires (clic = info).
- Chat : `/gc <message>`, `/clan chat <message>`, ou `/chat clan` (aussi `c`, `guild`, `g`) ; `/chat party` ou `/chat all` en sortent ; « Clan > X joined. » et « left. » aux membres en ligne.
- Le **tag gris `[TAG]`** après le pseudo dans le chat et le Tab, jamais sous un nick.
- `/clan forcedisband <clan>` : le staff (`rago.staff`) dissout un clan.
- Données : `plugins/RagoLobby/clans.yml`, écrit à chaque changement ; s'il ne peut pas être lu, même en partie, il est d'abord copié en `clans-unreadable-<heure>.yml` (rien n'est perdu) ; les invitations ne sont pas gardées après un redémarrage.
