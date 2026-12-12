---
type: pilotage
tags: [décisions]
maj: 2026-12-12
---
# Décisions

Les décisions sur Rago Practice, datées, avec les mots de leur auteur quand ils sont connus : celles de Sofiene (décideur) et, depuis le 26/11, les réponses d'Abel données dans Rago Hub. Source : les PR, les commits (« the owner, 23/11 »), `docs/suivi-sortie-publique.md` et Rago Hub. La plus récente prime ; les actions GitHub et les installations attendent l'accord de Sofiene ou, depuis le 26/11, celui d'Abel. Retour à [[Projet]], voir [[Règles de travail]].

## Fondations (06/11 au 12/11)
| Date | Décision | Note |
|---|---|---|
| 06/11 | Architecture v1 : réseau 1.8.8, budget **30 €/mois**, une machine en Europe ; commencer par le **labo du knockback** (M1) avant l'infrastructure | [[Plan d'architecture v1]] |
| 07/11 | Profil `hypixel-approx-v1` et **9 ticks** entre deux coups, issus de la mesure en Housing et en Bed Wars | [[Mesures Hypixel]] |
| 07/11 | **Pas de ping simulé** : jugé « horrible » et injouable en jeu (PR #8 fermée) | [[Knockback et combat]] |
| 08/11 | Tout le texte du jeu en **anglais** (console, menus, commandes) ; anciennes commandes françaises gardées en alias | [[Commandes et permissions]] |
| 08/11 | La liste des modes du lobby suit **la liste de Sofiene** | [[Catalogue des modes]] |
| 10/11 | Rendre le dépôt **public** pour les minutes GitHub Actions | [[CI GitHub Actions]] |
| 11/11 | Prix en **euros** | [[Rangs, boutique et cosmétiques]] |
| 12/11 | Le knockback d'Hypixel entre joueurs, **verrouillé** (`locked: true`) | [[Knockback et combat]] |
| 12/11 | Couleurs du logo : **rouge, blanc et gris** (le logo rouge revient) | [[Lobby]] |
| 12/11 | 5 minutes sans file classée après une partie classée abandonnée | [[Files, Ranked et ELO]] |
| 13/11 | Les files classées **ignorent la priorité** des rangs payants | [[Files, Ranked et ELO]] |
| 13/11 | Site : sombre aux couleurs du logo, puis refonte « Master your skills » qui parle Minecraft ; le practice d'abord | [[Site]] |
| 29/11 | Alerte d'achat d'obsidienne pour les mods de test privés d'Abel (« Obbydetector chaque fois qu'un ennemi achete de l'obby alerter le joueur ») : envoyée par RagoBedwars sur le canal `rago:practice`, seulement aux joueurs qui ont la permission `rago.practice.mods` (op par défaut), le dépôt étant public ; poussée et installée sur le serveur de test avec l'accord d'Abel (« Oui tu peux ») | [[Bed Wars]], PR #68 |

## Plan de sortie publique (21/11 au 25/11)
| Date | Décision | Note |
|---|---|---|
| 21/11 | **Plan complet** de la sortie publique (phases 0 à 9), suivi dans `docs/suivi-sortie-publique.md` | [[Plan de sortie publique]] |
| 21/11 | Stats : « toute game compte » (une égalité compte une partie jouée) ; kills Bed Wars : « reset, on repart de zéro » | [[Statistiques et classements]] |
| 21/11 | Lobby Fight : le même kit en 1v1 et FFA ; 1v1 gagné au premier à 3 (« Bo3, le premier à 3 win ») | [[Arènes ouvertes]] |
| 21/11 | Bed Break : bridge « droit, pas en diagonale » ; plateforme du Top Bridge comme départ | [[Bed Wars]] |
| 21/11 | Network Level par défaut au-dessus des joueurs, ELO en partie classée | [[Statistiques et classements]] |
| 21/11 | /spectate ouvert à tous, sauf un joueur sous nick | [[Replays et spectateurs]] |
| 21/11 | Events : les inscrits encore en partie la quittent au lancement (« Les sortir de leur partie ») | [[Events host]] |
| 21/11 | « commence par ces 3 mods » : Fireball Fight, Snowball Spleef, Red Rover | [[Fun Practice]] |
| 21/11 | Clutch Scenario : à partir du 1v2, le joueur seul part sans lit avec une vie | [[Bed Wars]] |
| 21/11 | Catégorie 3 Players dans la boussole seulement, sans PNJ | [[Red Rover et 3 Players]] |
| 22/11 | Liens officiels : « rago-optimizer.com et discord.gg/ragooptimizer » | [[Lobby]] |
| 22/11 | Organisation Solo / Party / Ranked : « Build », avec « les grands duels 1v1 » classés | [[Files, Ranked et ELO]] |
| 22/11 | RagoBot : un vrai joueur invité en party ; ordre en 6 étapes validé ; ping de 40 ms (23/11) | [[RagoBot]] |
| 22/11 | Outils Owner : « Enchaine » (qRago seul, Reach et Scaffold, coupés par défaut, jamais en Ranked) | [[Outils Owner]] |
| 22/11 | Texte de remerciement : « Le texte est parfait » ; puis (17h56) « supprime woryes et directement » (les PNJ modérateurs retirés) | [[Lobby]] |
| 22/11 | Boussole : d'abord comme Minemen, puis (16h22) « remettre la boussole comme avant avec les différentes catégories », puis (17h54) Red Rover, Party, 3 Players et Ranked en haut | [[Boussole et menus]] |
| 22/11 | Moins de rouge (18h22) : le rouge pour la signature, le jaune pour ce qu'on peut faire | [[Lobby]] |
| 22/11 | Daily Chest « impressionnant », probabilités au choix de Claude | [[Progression et récompenses]] |
| 22/11 | Snowball Spleef : « agrandi la map fait 2 étape » ; Parkour Duel « dans une map stylée » ; Find Your Sensitivity puis Block Aim d'abord ; Bed Fight 1v2 pour le stuff amélioré ; CTF en deux types | [[Fun Practice]] |
| 22/11 | « le combo bot on le supprime » (retiré des menus) ; Find Your Sensitivity retiré des menus (19h51) | [[Entraînements]] |
| 22/11 | Clutch Scenario, Invis et Bed Break en 1v1 à 1v4 (à la place des 2v2, 3v3, 4v4) ; une party reste ensemble | [[Bed Wars]] |
| 23/11 | Remise à zéro : « Les stats seulement » (20h55) ; puis plus aucune remise à zéro avant la sortie | [[Statistiques et classements]] |
| 23/11 | Retirer KB Displace, Pearl practice, Fireball Practice des menus | [[Entraînements]] |
| 23/11 | « Renomme le mod Fast bedwars en 2017 Bedwars » ; « RBW Mod » devient « Bedwars Modes » ; `/ranked` ; PNJ Ranked à la place du PNJ Fun Practice | [[Fun Practice]], [[Boussole et menus]] |
| 23/11 | Déconnexion en Bed Wars : la partie continue, 3 minutes pour revenir | [[Bed Wars]] |
| 23/11 | FFA Archway en partie privée : « 30 minutes, puis classement des kills », « Fait tout » ; One Hit One Kill : « le leader choisit les armes » | [[Parties privées]] |
| 25/11 | Private game : la map se choisit au lobby, puis la party va au lobby d'attente au-dessus de la map (remplace le chemin du 23/11) | [[Parties privées]] |
| 25/11 | Party : 60 secondes pour revenir après une déconnexion | [[Party, amis et messages]] |
| 25/11 | Duels entre parties : « Tous les modes, une équipe par party » (9h48) → proposition d'abord | [[Party, amis et messages]] |
| 25/11 | « Tu peux installer oui » (14h47) : installation de `2de1bca` | [[Installer une version sur le serveur de test]] |
| 25/11 | Créer ce vault pour passer sur un compte Claude Team | [[Mettre à jour le vault]] |
| 26/11 | **« l'accord d'abel suffira désormais »** : l'accord d'Abel suffit, au même titre que celui de Sofiene, pour GitHub (push, PR, fermeture, fusion) et pour le serveur de test (écrit dans la conversation principale de Rago Hub, relayé par le chef) | [[Règles de travail]] |

## Réponses d'Abel (26/11, Rago Hub)
| Date | Décision | Note |
|---|---|---|
| 26/11 | Domaine (`rago.gg`), invitation Discord, site et hébergeur **mis de côté jusqu'à ce que le serveur soit fini** (q127 reportée, pas tranchée) | [[Hébergement et production]], [[Site]] |
| 26/11 | **Fermer sans fusion** la PR #48 (events, teinture rouge : dépassée par #47) et la PR #10 (CI sous Java 25 : ne change pas le jeu) ; demande d'Abel (« Je valide »), conseil du Chef ; **fait le 26/11** | [[Branches et PR]] |
| 26/11 | Les mises à jour du vault passent par une **petite PR vers `main`** (option A, « Go A ») : le vault n'existe pas sur la branche de la PR #47 | [[Branches et PR]] |

## Liste et réponses d'Abel (27/11)
| Date | Décision | Note |
|---|---|---|
| 27/11 | **Liste d'Abel pour le lobby et les menus** (détail dans la PR #54) : boussole de 5 lignes, tout centré ; le nombre de joueurs en partie sous chaque objet, comme sur Minemen ; Arenas en laine rouge, Block Placement en laine jaune, Sumo une laisse, Top BedFight un bloc de fer ; Practice et Duels dans son ordre (Block clutch en premier) ; **Bridge fight FFA retiré des Arenas** ; le Shop, les Leaderboards et le coffre du jour tournés vers le centre du lobby ; nouveau texte à gauche de la salle des remerciements, texte de RagoBot | [[Boussole et menus]], [[Lobby]] |
| 27/11 | **2012 Bedwars à la place de 2017 Bedwars** : 4v4 sur sa propre map, lit caché dans la première minute, argile, pas d'améliorations, avec ou sans diamants et émeraudes | [[Bed Wars]], [[Fun Practice]] |
| 27/11 | Demandes d'Abel : la cage du Block edit en blocs barrière ; un nouvel entraînement Hypixel Bow Practice sur sa map BowPractice ; un niveau RBW dans Block in sur sa map « Block In Practice RBW » (PR #55, #56, #57) | [[Entraînements]] |
| 27/11 | Bow Practice : « 2 touche » (2 touches en l'air après la flèche qui fait tomber le zombie) ; niveaux : « Teinture oui comme les autres niveaux » | [[Entraînements]] |
| 27/11 | Block in RBW : « Niveau » (un niveau de Block in, pas un mode à part) | [[Entraînements]] |
| 27/11 | Block edit en barrière partout (entraînement, Block edit 1v1, Red Rover Block Edit) : « Oui » | [[Duels]], [[Red Rover et 3 Players]] |
| 27/11 | Block Method : « Oui je suis d'accord » : d'abord 10 techniques, **Block Pattern Practice** dans Practice, **Block Method 1v1** dans Duels | [[Entraînements]], [[RagoBot]] |
| 28/11 | Block Method 1v1 (Abel) : contre RagoBot « en beaucoup moins fort » qui avance « comme un vrai joueur » ; « On gagne pas, c'est du practice » : chaque kill recommence la manche, map remise comme au début, bâton de blaze pour recommencer ; 20 PV, dégâts et kit de Bed Fight 1v1 ; ses 4 maps, au choix ; « Bedfight Full Box oui mais rago bot doit pouvoir essayer de s'enfuir de la full box » ; les « Pattern » : oui | [[Duels]], [[RagoBot]] |
| 28/11 | Liste d'Abel du soir : Block extend refait sur sa map **Double Block Ladder** (RagoBot frappe en Knockback II, double extend, « SAVED! » puis retour ; le sol = retour tout de suite, coup une seconde après) ; **2012 Bedwars en 1v1 et 2v2** ; **tous les modes Fun Practice en party** ; Hypixel Bow Practice : partout sauf sur les ponts, plus de recul, plus de temps dans le vide ; **Bow training retiré** ; **Block aim remplacé par Block Method 1v1**, déplacé de Duels dans Practice ; Fast defense RBW tournée de 90° ; Block in RBW : une seule couche de verre | [[Entraînements]], [[Fun Practice]], [[Bed Wars]] |
| 29/11 | Modes « 2v2 à 3 » (Abel : « Integre les tous sauf Red Rover Boxing. Sumo 1v2 et Boxing 1v2 ») : Bed Fight 1v2 en rotation, Top BedFight 1v2 « en tenaille », Red Rover Top BedFight (PR #72), Block Placement 1v2, Block placement et Top Bridge Rotation 2v2 avec RagoBot (PR #73). Chacun est seul à son tour ; les valeurs sont des valeurs de départ, à régler en jeu ; Juggernaut attend sa réponse | [[Red Rover et 3 Players]] |

## Décembre (1/12 au 5/12)
| Date | Décision | Note |
|---|---|---|
| 04/12 | Recolor : « toujours le rouge pour la touche rago mais on garde une base clean comme hypixel » : RAGO rouge, PRACTICE jaune, texte gris, valeurs aqua, party et amis en jaune, MOTD centré (PR #99) | [[Lobby]] |
| 04/12 | Timed bridge sur une vraie map : « met une base bedfight comme spawn avec la bonne height limit [...] le joueur doit build jusqu'au top et centre de la map le plus rapide comme si il était en vrai game » ; RBW : « le joueur est sur archway et la meme chose il doit build au top 2 block par 2 block » ; « Le timed birdhe ca ne doit pas etre partager » (zones à 400 blocs) ; menus : « en premier tu mes les plus populaire [...] top bridhe top bedfght », les nouveaux modes à la fin (`ordre:`) (PR #100) | [[Entraînements]], [[Boussole et menus]] |
| 05/12 | Après l'analyse face à Minemen et Hypixel : « Code tout ce que tu m'as dis » : les points 1 à 7 (PR #101), 8 à 13 (PR B), 14 (PR C) et les 10 modes proposés, une PR par mode | [[Analyse face à Minemen et Hypixel]], [[Idées de nouveaux modes]] |
| 05/12 | « Pour le /l en duel c'est abandon instant meme en double. Mais dans les partie bedwars le joueur peu rejoin. » : `/rejoin` dans les parties classiques de Bed Wars, abandon immédiat dans les duels même en 2v2 (PR #101) | [[Bed Wars]], [[Duels]] |
| 06/12 | Après avoir essayé Course Maker (« Bonne idée, un peu comme housing ») : « Il y a juste un bug avec les block d'emrald qui deplace le spawn. et sinon deplace le mod en bas a droite, car c'est pas un mod practice mais un mod a par » ; « Fireball lab : enleve le mod » ; « Tout les mods avec Rago Bot met les a la fin car c'est les moins bien car rago bot est pas encore assez intéliggent » (PR #113) | [[Boussole et menus]], [[Entraînements]], [[RagoBot]] |
| 06/12 | « Nouveau Mod dans bridge Training : Sur des maps bedwars 4s, cassé le lit adverse le plus rapidement en bridgant. » (avec la capture d'un « BedWars Training » : un Top 10 par map, Best Time, Your Time, Blocks) : Bed Rush, un entraînement du groupe Timed bridge sur les 18 maps Bed Wars à 4 équipes du serveur, de la base rouge au lit de la base bleue, un record par map (PR #114) | [[Entraînements]], [[Records des entraînements]] |
| 08/12 | « Swap Bedfight 1v3 : Décaler dans la catégorie 1v3 » : une catégorie 1v3 (`un-contre-trois`) dans la boussole, après 3 Players, sans PNJ ; Swap Bed fight 1v3 y va, hors des Duels (PR #115 ; nom, icône, slogan et les 1v3 des modes RBW qu'elle montre : choix de Claude) | [[Boussole et menus]], [[Duels]] |
| 08/12 | « Timed Bridhe Bed Rush : Uniquement la map DreamGroove et aquarium. Diut casser le lit de la team opposé en face » : Bed Rush de la base rouge au lit de la base verte, en face, par le milieu ; Aquarium seulement tant que le serveur n'a pas DreamGroove ; les records des 17 autres maps gardés, hors de `/records` (PR #115) | [[Entraînements]], [[Records des entraînements]] |
| 08/12 | « arrange toi pour que le PNK Arena soit plus clair, de meilleur nom qui attire les joueur et plus clair, de meilleur couleur des mod. Arena Free et Arena Blockplacement c'est la meme arena mais classique sans block et avec block » : une couleur par mode des Arenas et des noms plus clairs ; Arena Free et Block placement arena deviennent la même **Warm-up Arena**, « Classic » et « Blocks », côte à côte ; les deux FFA Bed Wars s'appellent « Bedwars FFA: » et leur map (PR #116 ; noms, couleurs, icônes et ordre : choix de Claude à confirmer ([[Questions ouvertes]])) | [[Arènes ouvertes]] |
| 12/12 | Abel : « QUE DES MODS UNIQUE PAS TROUVABLE AILLEUR, des mods que les joueurs veulent, pvp gamesens, block placement AVEC NOS MAPS (ou les maps de minemen ou hypixle quand c'est obligé) pour l'instant toutes les mods et maps qu'on a faite tout est parfait il faut plus que rajouter des mods inovvant avec nos maps » ; en tête : battle royale, fireball royale « comme minemen mais en mieux », Tower Fast en 1v1 et en double, nouvelle map Emerald Rush ([[Idées de nouveaux modes]], « Direction d'Abel du 12/12 ») | [[Idées de nouveaux modes]] |
| 12/12 | « Dans les mods top fight rajoute des block, 10 block pour pouvoir laisser le joeur clutch » : 10 laines (couleur de l'équipe) dans les kits de Top Bridge 1v1, 2v2 et FFA, donc aussi Ranked Top Bridge 1v1, Red Rover Top Bridge et Top Bridge Rotation 2v2 (`kit-de:`) (PR #119 ; « top fight » lu comme les modes **Top Bridge** (les seuls du top bridge sans blocs ; Top BedFight a déjà 64 laines) : interprétation de Claude ; le Top Bridge FFA aussi : choix de Claude à confirmer ([[Questions ouvertes]])) | [[Duels]], [[Arènes ouvertes]] |
| 12/12 | « Intégrer un mod Tower Fast comme Seaven Games mais jouable en 1v1 et double » : `tower-fast-1v1` et `tower-fast-2v2` sur une map originale construite par le plugin (`TowerFast`) ; le puits adverse donne 1 point ; premier à 5 (1v1) ou 7 (2v2), 10 min au plus ; le kit du TowerFast à chaque vie ; 16 briques et les pommes d'or de la victime par kill ; pas d'ELO (PR #120 ; choix de Claude à confirmer ([[Questions ouvertes]]) : la map (originale, pas nos maps Bed Fight comme proposé le 12/12), le puits de 3 sur 3 profond de 3, premier à 5 et 7 en 10 min (Seaven : premier à 10 en 20 min, en 4v4), l'armure en cuir de l'équipe, la récompense d'un kill directement dans l'inventaire, une pomme d'or toutes les 30 s, pas d'ELO ; pas de toiles d'araignée dans le kit (les défenseurs de Seaven en posent autour de leur puits : À VÉRIFIER)) | [[Duels]], [[Idées de nouveaux modes]] |
| 12/12 | « Créer un mod Fireball Fight x Bedwars, une fireball royale comme minemen mais en mieux » : `fireball-royale-1v1`, `fireball-royale-2v2`, `fireball-royale-1v1v1v1` (maps du Ranked Bedwars) et `fireball-royale-8` (maps de First Rush) ; sans boutique : boules de feu et laine qui reviennent, 3 boules de feu par kill, coffres de butin (îles, diamants, milieu à 2:00), une meilleure armure par lit cassé ; mort subite à 5:00 et zone qui se referme ; 10 min au plus ; pas d'ELO (PR #121 ; choix de Claude à confirmer ([[Questions ouvertes]]) : pas de boutique, les valeurs (boules de feu, laine, coffres du milieu à 2:00, mort subite à 5:00, zone fermée en 3 min jusqu'à 20 blocs, 10 min au plus), le contenu des coffres, une meilleure armure par lit cassé, pas de dégâts de chute, une zone qui se referme au lieu des îles qui s'effritent et du vide qui monte (proposition du 12/12), pas de mode à 4 duos, pas d'ELO) | [[Duels]], [[Idées de nouveaux modes]] |
| 12/12 | Emerald Rush : Abel a répondu le 12/12 en donnant le dossier `AppData\Local\CapCut\Videos\Server Map\Nouvelle Map\Emerald Rush` : c'est la même sauvegarde World Downloader (`WorldDownloader.txt` du 12/12 à 14h51, `eu.minemen.club`) ; **pas intégrée** (décision de Claude : ce serait la map de Minemen, pas une map à nous ni « unique ») ; proposé à Abel : une map Emerald Rush originale faite par Claude, ou une map qu'il construit (réponse attendue, [[Questions ouvertes]]) | [[Idées de nouveaux modes]] |

## Abandonné
- 08/12 : sept modes retirés des menus (PR #115), Abel : « BedFight Handicap : Enlever », « Eco Round : Enlever », « Battle Rush : Enlever », « MLG rush : enlever », « Pillar Race : Enlever », « Ranked Bedwars Challenge : Enlever », « RBW Scenario : Enlever pour le moment » : Bed fight Handicap (1v1, 2v2, Draft 1v1), Eco Rounds (1v1, 2v2, Fixed Budget 1v1), Battle Rush+ (1v1, 2v2), MLG Rush+ (1v1, 2v2), Pillar Race 1v1, Bed Wars Challenges (1v1, 2v2) et RBW Scenarios ; `cache: true`, code, records et stats gardés (les titres de Bed Wars Challenges restent dans `/titles`, sans bouton Play).
- 04/12 : Rush Defense (`rush-defense-solo`, PR #91) hors des menus pour l'instant, Abel : « Deja supprime le mod Rush Defense pour l'instant » (`cache: true`, code gardé ; PR #100).
- 04/12 : le texte blanc après « RAGO » et le titre tout rouge (palette du 22/11, « rouge, blanc, gris ») : Abel : « les couleur sont moche c'est du rouge et du blanc » ; remplacé par la palette du 4/12 (PR #99).
- 03/12 : deux Ranked Bedwars 1v1, le 1v1 Classique (`ranked-classic-1v1`, dans l'ELO des 2v2/3v3/4v4) et le 1v1 RBW (`ranked-1v1`, son propre ELO, forge lente) (PR #98, 3ac7b1c, installé 07:03) : le 1v1 RBW retiré le jour même, Abel : « Supprime le RBW 1v1, supprime la stats et le mods, il ne sert a rien il y a deja 2 RBW 1v1 ? » ; il reste un Ranked Bedwars 1v1 (`ranked-1v1`) dans l'ELO RBW.
- 03/12 : Ranked Bedwars 1v1 seul + 2v2/3v3/4v4 ensemble (PR #98, b4988c3, installé 06:23) : remplacé le jour même, Abel : « relit tout les message que j'ai envoyé et fait » (1v1/2v2/3v3/4v4 Classique ensemble, 1v1 RBW seul).
- 03/12 : ELO partagé Ranked Bedwars 1v1+2v2 et 3v3+4v4 (PR #98, a1b7af8, installé 06:03) : remplacé le jour même, Abel : « 2 Mod, donc 2 Elo different » (1v1 seul, 2v2/3v3/4v4 ensemble).
- 02/12 : Swap Bed Fight 2v2 et 3v3 (PR #86) retirés, Abel : « met le en mod 1v3 uniquement » (PR #92) ; le jeu reste le même.
- 07/11 : ping simulé au corps à corps (PR #8 fermée) : injouable en jeu.
- 22/11 : PNJ des modérateurs jncl (« directement ») et nativ (« woryes ») au lobby, retirés à la demande de Sofiene ; le rang Mod en jaune clair reste.
- 22/11 : boussole « comme sur Minemen » (catégories en haut, modes en dessous) : remplacée par la boussole d'avant.
- 22/11 : Combo bot retiré des menus (code et records gardés).
- 22/11 : Find Your Sensitivity retiré des menus (code gardé).
- 23/11 : KB displace (1v1 et contre un bot), Pearl practice, Fireball practice, titre KB Displace retirés des menus (code et records gardés).
- 23/11 : Private game qui envoie la party au lobby d'attente d'Archway dès le clic : remplacée le 25/11 (la map d'abord, au lobby).
- 26/11 : CI sous Java 25 (PR #10 fermée sans fusion) : pas utile pour l'instant ; à refaire si l'hébergeur de production tourne sous Java 25. (La PR #48, fermée le même jour, n'abandonne rien : son contenu est dans la #47.)
- 27/11 : Bridge fight FFA (`bridge-fight`) retiré des Arenas et du `config.yml` du lobby (code et records gardés, le mode reste fermé) : liste d'Abel ; les Bridge fight 1v1 et 2v2 restent.
- 29/11 : Bridge fight 1v1 et 2v2 retirés des Duels (Abel : « Supprimer LE MOD BRIDGE FIGHT dans Duel », PR #65) : cachés, stats gardées ; le Ranked Bridge Fight 1v1 reste (il n'était pas nommé) ; puis, à la question, Abel : « Oui enleve le aussi » : Ranked Bridge Fight 1v1 retiré aussi (PR #66, son ELO gardé dans les stats).
- 29/11 : Low Mid FFA Artemis ajouté aux Arenas (Abel : « Rajouter un nouveau mod FFA dans Arena : Low Mid Artemis […] C'est le meme mod que FFA Archway mais sur une differente map et sans top bridge », PR #67) : un mode à lui (ses stats, son mur des kills), le kit du FFA (`kit-de: ffa`) ; seules les deux bases reliées par des ponts sont des équipes de la map.
- 29/11 : icônes des menus (Abel : « Changer les item des menu pour les mods », PR #69) ; l'Aim trainer prend l'épée en diamant demandée et quitte l'arc commun des jeux à l'arc (règle « un jeu, un objet » du 22/11 : la demande d'Abel, plus récente, passe devant).
- 29/11 : spawns des FFA (Abel, PR #71) : plus d'`iles:` sur Archway FFA et LowMidArtemisFFA, blocs partout comme en partie (sa demande, plus récente, passe devant la règle « îles seulement, rien sur les ponts » du 10/11) ; Random tire parmi les `apparitions:` seulement ; 2 s de protection d'apparition dans ces FFA (Bed Fight garde ses 1,5 s, mesurées par le propriétaire).
- 29/11 : Red Rover Boxing, Sumo 1v2 et Boxing 1v2, proposés pour les parties à 3 : refusés par Abel (« Integre les tous sauf Red Rover Boxing. Sumo 1v2 et Boxing 1v2. On oublie c'est 3 mods »), jamais codés.
- 29/11 : Chase (idée d'Abel) : une manche dure 3 minutes au plus, puis le joueur seul la gagne ; cisailles, ni pioche ni hache (Abel : « 1. Oui limite de temps de 3 minutes, la personne solo gagne. 2. Cisaille pas de pioche ni de hache 3. Oui »). Juggernaut sera codé « a la toute fin », après Chase.
- 29/11 : Juggernaut codé comme la proposition faite à Abel (« Code Juggernaut a la toute fin ») : maps et kit du Block placement, seul le Juggernaut marque (+1 par coup, +10 par chute d'un des deux), celui qui le fait tomber prend sa place, premier à 100 ou le plus de points à 10 minutes. Son stuff : le meilleur stuff du Bed Fight 1v2 (armure 2 = fer, déjà dans le kit, et épée en pierre) et son nom en rouge.
- 29/11 : demandes d'Abel sur les menus : FUN PRACTICE **hors des stats** (pas de bouton au PNJ de stats, ses modes hors de tous les totaux et classements ; ses parties restent enregistrées, mode par mode) ; la boussole met ses rangées côte à côte au centre, Fun Practice à part à droite ; la catégorie **Double** (tous les 2v2) remplace la catégorie **Party** (une party fait la file depuis n'importe quel menu, la taille est vue automatiquement ; Party Duels reste sur `/duel` en party) ; l'éditeur de kit centre ses rangées.
- 29/11 : 2e tour d'Abel : la ligne du haut de la boussole reste **une case entre chaque** (« ecarte les remet les comme avant ») ; seules la ligne du milieu et « Popular now » sont côte à côte au centre ; **Fun Practice est une catégorie à part** : aucun de ses modes dans Double ; la première page de l'éditeur de kit a une ligne vide au-dessus et au-dessous des catégories.
- 29/11 : le **PNJ Shop ouvre la Rago Shop**, le même menu que l'émeraude de la barre (Abel : « Le PNJ shop doit afficher le Menu Shop comme dans L'emerald », PR #78) ; le menu du Starter Pack (« Rago Store ») reste derrière le coffre de la Rago Shop et `/pack`.
- 29/11 : « My profile » a **6 lignes** : Titles et Daily reward à part, sur la dernière ligne, sous une ligne vide (Abel : « il faut séparé Tiitle / daily reward des autres items », PR #79).
- 29/11 : **plan d'Abel avant la release** : maps de Fun Practice, explication des modes Pattern Method, maps des modes à 3, finir RagoBot, lobby, fireballs de Hypixel, puis hébergement, nom de domaine, Discord et DA ; **Abel construit lui-même** les maps de Block Method 1v1, Block Pattern Practice, CTF, Parkour Duel, Fireball Fight, Chase Bedwars et Juggernaut ([[Plan de sortie publique]]).
- 29/11 : Low Mid FFA Artemis : Mid seulement sur les 2 générateurs à émeraude du milieu, en diagonale (Abel s'était trompé en disant 4) ; Random tire donc parmi 6 points.
- 29/11 : lobby (Abel : « Garde le lobby actuel ne touche a rien ne supprime rien mais build juste tout autour », thème vide, pierre, anges) : décor construit par Claude, seulement dans l'air et hors du centre, posé le 29/11 ([[Lobby]]). Pattern Method : attend l'explication d'Abel, qui refait ses maps et niveaux.
- 29/11 : lobby v2 (Abel : « Telecharge des model sur internet import les ») : seuls les modèles 3D dont la licence permet un usage commercial sont utilisés (CC BY, CC0, domaine public), avec leur crédit ; *Kiss of Victory* (CC BY-SA) écarté ([[Sources]]). `hauteur-vide` passe à 40 pour que personne ne reste sur le brouillard ([[Lobby]]).
- 27/11 : 2017 Bedwars (l'ancien Fast Bedwars) retiré des menus : remplacé par 2012 Bedwars (demande d'Abel) ; gardé caché seulement pour les bots de la CI.
- 27/11 : la cage de verre du Block edit, remplacée par des blocs barrière (demande d'Abel).
- 28/11 : Bow training (`bow-training`) et Block aim (`block-aim`) retirés des menus (liste d'Abel ; code et records gardés, hors de `/records`) ; Block aim remplacé par Block Method 1v1.
- 28/11 : les 3 niveaux de Block extend sur BlockClutchExtend (Gold, Diamond, Emerald : le coup vient du regard) : remplacés par la map Double Block Ladder d'Abel (un niveau).
- 28/11 : Block Method 1v1 dans Duels : déplacé dans Practice (demande d'Abel).
- 05/12 : confirmation avant de quitter une partie (proposée dans l'analyse du 5/12) : pas faite, remplacée par la règle d'Abel (« Pour le /l en duel c'est abandon instant meme en double. Mais dans les partie bedwars le joueur peu rejoin. »).
- 06/12 : Fireball Lab (`fireball-lab`, PR #106) retiré des menus, Abel : « Fireball lab : enleve le mod » (PR #113) : enlevé du `config.yml` du lobby (et de sa config en place) et du site ; code et records gardés, branché nulle part (sa rangée d'arènes reste réservée ; `fireball-lab.cartes` n'est plus lu).
