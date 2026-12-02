---
type: fonctionnalité
tags: [modes, idées, recherche, ranked-bedwars, minemen, hypixel]
maj: 2026-12-01
---
# Idées de nouveaux modes (recherche du 1/12)

Demande d'Abel, 1/12 au soir : « Réfléchis à de nouveaux modes practice, duel, arena, ou modes à 3 qu'on pourrait rajouter pour faire venir les joueurs. Analyse les modes populaires de Minemen et Hypixel. Il faut cibler les bons joueurs : la commu qui nous intéresse, c'est les joueurs Bedwars, Ranked Bedwars surtout, et les joueurs Minemen qui veulent block placement et combo. » Rien n'est codé : ce sont des propositions, **en attente de l'avis d'Abel**. Les modes déjà faits : [[Catalogue des modes]].

## Ce qui reste avant la sortie (Abel, 1/12)
« Une fois les maps finies et intégrées en modes, il ne manquera plus que : fireball, hébergement serveur, IP, site. C'est tout. »

Maps qu'Abel construit lui-même (liste du 29/11 ; aucune nouvelle map dans son dossier depuis le 29/11) :
- Block Pattern Practice : maps, niveaux et son explication des patterns.
- CTF, Parkour Duel, Fireball Fight, Chase Bedwars, Juggernaut.
- Aussi en attente : la map de Top BedFight 2v2 (prévue par Sofiene), la version d'Attack and Defense voulue par Sofiene, et l'explication d'Abel sur les « mouvements précis » de RagoBot dans Block Method 1v1.

## Ce que la recherche a trouvé
Recherche web du 1/12. Le site de Minemen refuse les robots (erreur 403) : **aucun chiffre de joueurs par mode chez Minemen**. Reddit et les wikis Fandom étaient bloqués aussi. « Vérifié » : lu sur la page citée ; « extrait » : vu seulement dans un résultat de recherche.

| Mode | Où | Signe de popularité | Source |
|---|---|---|---|
| Bed Fight, Bridge, Fireball Fight, Pearl Fight, NoDebuff, Boxing, Sumo, Build UHC | Minemen | environ 2 000 joueurs en ligne, pic 5 223 ; pas de chiffre par mode (vérifié) | minecraft.page/server/minemen.club |
| Bed Fight | Minemen | une « Minemen Bedfight World Cup » à 500 $ en vidéo ; des joueurs Hypixel demandent que Bed Rush ressemble au Bedfight de Minemen (vérifié) | youtube.com/watch?v=wtpaCaSNNpA ; hypixel.net/threads/how-do-yall-feel-bout-the-duels-update-8-13-2025.5971176 |
| Battle Rush, Pearl Fight | Minemen, Lunar, Voxyl | vidéos dédiées (vérifié) ; Pearl Fight né sur Voxyl (extrait) | youtube.com/watch?v=WeYlo6mhsDc ; youtube.com/watch?v=N_-QKuBduwM |
| Duels Hypixel, une seule photo des joueurs (heure inconnue) | Hypixel | Bridge 59 (+24 en double), SkyWars 33, Bed Wars Duel 29, Parkour 26, UHC 20, Classic 15, Bed Rush 11, Sumo 5, Combo 4, Boxing 0 (vérifié, une seule mesure) | hytrack.me/everything |
| Bed Wars Duels (Normal et Bed Rush) ajoutés le 13/08/2025 | Hypixel | des modes Bridge retirés pour leur faire de la place (vérifié) | hypixel.net/threads/duels-v1-5-war-spleef-update.5853809 |
| Practice Bedwars (bridging, MLG, sauts fireball et TNT, pearl clutch) | Hypixel | 15 joueurs dans la photo, contre 818 en 4v4v4v4 (vérifié) | hypixel.minecraft.wiki/w/Bed_Wars |
| Demandes de joueurs : block-in, clutch, PvP contre des bots, double saut fireball, pearl clutch avec blocs, clutch avec flèches et niveaux de KB, chrono de défense du lit | forum Hypixel, 2021 et 12/2025 (vérifié) | | hypixel.net/threads/much-better-practice-modes.6024527 ; hypixel.net/threads/bedwars-practice-mode-suggestions.3980806 |
| Ranked Bedwars | communauté RBW | 4v4 sur maps à 4 équipes, rôles (bridger, rushers, défenseur), combats sur pont dans le ciel ; règles qui changent à chaque saison : pas de KB stick ni d'eau, pas d'obsidienne, pas de tours pop-up, pas d'arc punch, pas de fireball sur les générateurs de diamant ; perles et œufs de pont seulement après un lit cassé (vérifié, à revérifier par saison) | hypixel.net/threads/ranked-bedwars.5820976 ; compmc.net |
| MLG Rush, Stick Fight, Bridge | GommeHD (extrait, page en 403) | revenus comme « modes 1.8 classiques » | www-legacy.gommehd.net/news/161 |
| Bed Fight, Battle Rush, Top Bridge Fight, Obstacles, Stick Fight, Bow Sumo, TNT Jump, Fireball Launch, Block Sumo, Hot Potato | Lunar Network (vérifié, sans chiffres) | | lunarclient.com/news/practice-worldwide |
| Top Fight | Pika, avril 2026 (vérifié) | ajouté après une demande de joueur pour s'entraîner à l'épée « Ranked BedWars » | pika-network.net/threads/topfight-gamemode-in-practice.538365 |

Ce qui en ressort :
- Les modes que les autres serveurs ont tous et que Rago n'a pas : **Battle Rush, Pearl Fight, Stick Fight, MLG Rush**.
- Le Bed Wars Duel attire plus que Sumo, Boxing ou Combo chez Hypixel (une seule mesure).
- Le block-in est l'entraînement le plus demandé ; Rago l'a déjà (Block in practice, Bed Break Simulator).

## Propositions, de la plus attirante à la moins attirante
Chaque mode : la catégorie, les règles en bref, l'effort pour le coder et ce qu'il réutilise. Les règles exactes restent à décider avec Abel.

1. **MLG Rush** (Duel 1v1 et 2v2, Ranked possible) : pont étroit d'une trentaine de blocs entre deux petites plateformes avec lit, vide en dessous ; KB stick, pioche en bois, 64 laines ; casser le lit adverse = 1 point et la map revient ; mourir ne donne pas de point ; premier à 5 (GommeHD : 10). Variante « règles RBW » avec épée en pierre (le RBW interdit le KB stick). Effort faible : lit, remise de la map, KB stick existent déjà.
2. **Fireball Lab** (Practice) : (a) sauts fireball et TNT, simples et doubles, vers des plateformes placées aux endroits des maps RBW, notés à la distance et à l'atterrissage ; (b) défense : sur un pont dans le ciel, des fireballs arrivent (tourelles ou RagoBot), les renvoyer ou se rattraper, noté au temps tenu. Effort faible. Dépend des fireballs de Hypixel, encore à régler ([[Boules de feu et TNT]]).
3. **Battle Rush** (Duel 1v1 et 2v2) : map en miroir, un portail de chaque côté d'un vide d'environ 20 blocs ; coups sans dégâts, seulement du recul ; laine et pioche ; traverser, bloquer l'autre, sauter dans son portail = 1 point ; premier à 5. Effort faible à moyen : le portail qui marque existe déjà dans CTF The Bridge.
4. **Bridge Under Fire** (Practice) : faire un pont de 40 à 60 blocs à la hauteur du ciel des maps RBW pendant que des flèches, des fireballs ou des coups arrivent de côtés au hasard, recul réglable ; tombé, il faut se rattraper en clutch. Noté en distance et en temps, avec records. Effort faible à moyen.
5. **Bed Fight à trois** (1v1v1, partie à 3) : map en triangle, trois lits déjà défendus, petit milieu ; kit du Bed Fight ; le dernier en vie gagne ; après 6 minutes les lits cassent tout seuls. Aucun serveur trouvé avec ce mode exact. Effort faible (une map ; Fireball Fight 1v1v1 gère déjà trois équipes).
6. **Pearl Fight** (Duel) : petite arène reliée par des ponts au-dessus du vide ; KB stick, laine, perles avec temps de recharge ; 3 à 5 vies. Surtout pour les joueurs Minemen (le RBW ne permet les perles qu'après un lit cassé). Effort faible.
7. **Défense contre le block-in** (Practice contre RagoBot) : défendre son lit pendant que le bot fonce, s'enferme et casse ; le sortir avant la chute du lit ; vitesse du bot réglable. Effort élevé : le bot doit se déplacer et s'enfermer (étapes encore ouvertes de [[RagoBot]]).
8. **Block Sumo** (Arène, ou partie à 3 ou 4) : plateforme, laine, 5 vies ; toutes les 20 s un objet au hasard (fireball, TNT, perle, KB stick) ; tenir le bloc d'or du centre 15 s gagne aussi. Repris de Lunar et Voxyl. Effort moyen.
9. **Pearl Clutch+** (Practice) : envoyé en l'air par une fireball ou un coup, il faut lancer une perle vers une plateforme puis se rattraper en clutch ; la perle change de case au hasard. Effort faible.
10. **Lucky Bed Fight** (partie à 3 ou 4, mode tournant) : petites îles avec lits, toutes les 10 s chacun reçoit un objet au hasard de la boutique Bedwars. Lucky Blocks était le Dream mode préféré d'un sondage du forum Hypixel (cité de seconde main). Effort moyen.
11. **Stick Fight** (Duel et FFA) : pont d'un bloc, KB stick et 5 blocs qui reviennent ; premier à 10 chutes. Peu utile au RBW (KB stick interdit). Effort faible (comme le Sumo).
12. **Build Boxing** (Duel, pour Minemen) : premier à 100 coups comme le Boxing, mais avec 64 laines sur une arène à étages. Preuves faibles (Boxing à 0 joueur sur Hypixel dans la photo ; Pika a ajouté Top Fight). Effort faible.

Conseil : commencer par **1, 2, 3, 5 et 6** : peu de travail sur ce qui existe déjà, et ils couvrent les compétences RBW, les parties à 3 et les modes Minemen qui manquent.

## Item corrigé le même soir
Practice, Block clutch, « Block clutch: top fight » : de nouveau une **laine rouge** (Abel : « remet la laine rouge ») ; Block clutch garde son grès. PR #84 (`claude/clutch-top-fight-red-wool`, au-dessus de la PR #83), CI verte (`e9aa9ec`). Le test « un jeu, un seul objet » ne lie plus Block clutch et son Top fight ; les données du site sont régénérées. Installé sur le serveur de test le 1/12 à 23h36, personne connecté : seule la ligne `icone:` de `clutch-top-fight` change dans `plugins/RagoLobby/config.yml` (le jar n'est pas remplacé : son code est le même) ; sauvegarde `sauvegarde-avant-maj-e9aa9ec` ; redémarrage normal. **À VÉRIFIER** en jeu par Abel.

## Réponse d'Abel et modes inventés (2/12)
Abel, 2/12 : « Aucun. Ça sert à rien de refaire des modes déjà existants, go en créer : des modes axés sur le bedwars, le ranked bedwars, le game sense, le block placement, le PvP. Ce qui marche le plus : BedFight, Block Placement et les modes practice RBW. » Les 12 propositions plus haut sont donc **écartées**.

Modes inventés pour Rago (proposés à Abel le 2/12, rien n'est codé). Trois recherches web le 2/12 (manches avec achats en Bed Fight, vide qui monte en PvP, duel « construire puis casser la défense ») n'ont rien trouvé d'identique sur un serveur ; ça ne prouve pas qu'aucun serveur ne les a.
1. **Bed Fight Economy** (duel 1v1, 2v2) : chaque manche commence par 15 s d'achats avec des pièces (prix de la boutique Bedwars) puis 10 s pour construire sa défense, puis Bed Fight ; le perdant de la manche reçoit plus de pièces que le gagnant ; premier à 5 manches. Entraîne les choix de boutique et de défense du RBW.
2. **Build & Break** (duel 1v1) : 30 s pour défendre son lit avec un budget de blocs RBW (laine, end stone, bois, verre) sur deux îles identiques, puis on échange d'île : le plus rapide à casser le lit de l'autre gagne la manche ; au meilleur des 3.
3. **Rising Void** (duel 1v1, 2v2, kit du Block placement) : le vide monte d'un bloc toutes les 10 s et détruit ce qu'il touche ; il faut monter en posant des blocs tout en se battant ; le dernier debout gagne.
4. **Bed Fight Handicap** (duel 1v1) : chaque manche gagnée affaiblit son propre stuff (armure, épée, blocs) ; pour gagner le match, il faut gagner une manche avec le stuff le plus faible.
5. **Rush Defense** (practice RBW contre RagoBot) : défendre son lit sur une île RBW pendant que des RagoBots arrivent par vagues de 2 ou 3 côtés (certains invisibles, certains avec fireballs) ; score = vagues tenues. Dépend de RagoBot (pont, blocs).
6. **Mid Control** (duel 2v2) : deux îles avec lit et une île du milieu ; tenir le milieu donne des émeraudes toutes les 10 s, qui achètent des améliorations rapides ; les lits cassent seuls à 4 min. Entraîne la décision « aller au milieu ou rester défendre ».

Conseil : commencer par 1, 2 et 3 (cartes et kits déjà là). Choix d'Abel : **À VÉRIFIER**.
