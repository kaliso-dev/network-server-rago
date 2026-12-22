---
type: fonctionnalité
tags: [practice, entraînements, ragopractice]
maj: 2026-12-22
code: bukkit/rago-practice (Training et ses sous-classes)
---
# Entraînements

Les entraînements solo de la catégorie **Practice** (`entrainement`), joués par **RagoPractice**. Chaque entraînement est une suite d'essais sur une arène reconstruite à chaque essai (`Training`, 1 244 lignes), avec un record personnel et un record du serveur par variante ([[Records des entraînements]]), un menu **Settings** dans la barre (variante, réglages ; gardé par joueur dans `plugins/RagoPractice/reglages.yml`, `TrainingPrefs`), des objets **Trainings** (changer d'entraînement) et **Leave**. Une **poudre verte** passe au niveau suivant, une **poudre rouge** au niveau d'avant ; un **bâton de blaze** relance là où une chute ne relance pas toute seule ; aucun coup n'est donné pendant qu'un menu est ouvert (PR #28, #29). Le Block clutch est le mode « Start here » et le premier de la catégorie : depuis le 27/11, les entraînements suivent **l'ordre d'Abel** (celui du [[Catalogue des modes]]). Détail complet : `bukkit/rago-practice/README.md`, « Les entraînements ». Retour à [[Catalogue des modes]].

| Mode (id) | Ce qu'on travaille | Points notables |
|---|---|---|
| Block clutch (`clutch`) | au bord d'une petite île de Bed Wars (île de la map BlockClutchNew du propriétaire), un coup jette dans le vide : poser sa laine pour se sauver | knockback, moment du coup et distance réglables dans la barre ; le premier coup après une chute un peu plus tard (PR #29) ; top 3 commun et tableau des plus grands clutchs sur chaque île ; distances de clutch de la semaine |
| Block clutch : top fight (`clutch-top-fight`) | le même clutch sur une plateforme de top fight à la limite de hauteur | aucun bloc au-dessus |
| Block in (`block-in`) | tomber sur la défense d'un lit, s'enfermer, creuser jusqu'au lit, chrono par couche | **4 niveaux** changés aux teintures : 3 couches côté bois, 3 couches côté laine, 2 couches, et depuis le 28/11 **« RBW defense »** (PR #57, demande d'Abel du 27/11 : un niveau, pas un mode à part) : sur la map d'Abel « Block In Practice RBW » (section `block-in.rbw`), le lit rouge et sa défense de partie RBW (end stone, verre rouge) lus sur la map autour du lit et remis à chaque essai, l'île copiée une fois 64 blocs à l'est de celle du Block in ; même anneau de verre 10 blocs au-dessus du lit, mêmes départs tournés vers ce lit, même stuff, même ennemi ; sans ce monde, le niveau RBW se joue sur l'île du Block in (IMPLÉMENTÉ, `BlockInRbwTest`, installé le 28/11, pas encore joué en jeu). Depuis le 28/11 au soir (PR #62, demande d'Abel : « Il y a 2 couche de verre supprime celle en dessous »), **une seule couche de verre** au niveau RBW : l'anneau de verre de la map, sous celui de l'entraînement, est enlevé (`BlockInTraining.lowerGlass`). Depuis le 21/11 un **ennemi** sur un côté casse pour entrer et ne frappe que par le trou (`BlockInEnemy`) ; records remis à zéro le 21/11 (après sauvegarde) ; TESTÉ EN JEU le 21/11 (avant le niveau RBW) |
| Fast defense (`fast-defense`) | couvrir son lit le plus vite possible | défenses du propriétaire : Ranked (end stone, verre) ou duo (end stone, laine) ; depuis le 28/11 au soir (PR #62, demande d'Abel), la défense Ranked est **tournée de 90°** : on arrive face au lit, qui pointe vers le joueur comme en partie (comme la défense duo) ; IMPLÉMENTÉ (`TrainingsTest`), pas encore joué en jeu |
| Block edit (`block-edit`) | casser un bloc du mur de laine, frapper le bot derrière, remettre le bloc avant qu'il frappe | comme la map Block Edit Practice du propriétaire (`EditStation`) ; depuis le 28/11 la **cage est en blocs barrière** (invisibles) au lieu du verre, pour toute la cage (murs, toit, bord), aussi au Block edit 1v1 et au Red Rover Block Edit (PR #55, demande d'Abel du 27/11 ; installé le 28/11, pas encore vu en jeu) |
| Extend practice (`extend-practice`) | doubles et triples extends (5+1, 6+0, 6+1, 7+0, 7-1, 7-2) ; « Chain » : 10 pads d'affilée | sauts du Clutch Training de Flarefin |
| Block extend (`block-extend`) | RagoBot frappe le joueur au-dessus d'une fosse : **double extend** à la laine et aux échelles, puis tenir sur ses blocs | depuis le 28/11 au soir (PR #62, demande d'Abel, à la place des 3 niveaux sur BlockClutchExtend) sur sa map **Double Block Ladder** (section `block-extend` : `monde`, `joueur`, `bot`, `sol`) : le joueur part au bord de la fosse, figé jusqu'au coup (il peut regarder autour), devant **RagoBot**, un zombie d'entraînement immobile (pas le vrai client [[RagoBot]]) ; une seconde après, RagoBot frappe : depuis la PR #63 (Abel, 28/11 dans la nuit : « on prend trop de recul, il faut qu'on prenne un kb normal ») un **coup normal de la 1.8** (celui d'un joueur sans sprint, plus de Knockback II) ; depuis la PR #64 (Abel, 28/11 dans la nuit, après l'avoir joué : « Le Kb est beaucoup trop bas il faut un kb comme au kb stick normal »), le coup d'une épée en bois **Knockback I** au premier niveau, comme un kb stick ; toujours le même, droit en arrière ; le joueur part **un bloc en arrière** du bord (`joueur: [0.5, 100, 1.5, 180, 0]`, « il faut que le joueur spawn 1 block derriere ») ; une demi-seconde debout sur ses blocs ou sur son échelle, au moins deux blocs au-dessus du sol de la fosse = « SAVED! », sons, retour au départ (de la PR #63 à la #64 : à la hauteur du niveau seulement, plus haut ou plus bas raté) ; le sol de la fosse touché = retour au départ tout de suite, nouveau coup une seconde après ; **5 niveaux** à la teinture verte (« met plusieurs niveau qu'on peu switch avec la teinture verte »), les noms des panneaux de la map (Very Easy, Easy, Medium, Hard, Impossible) : depuis la PR #64 (« il faut que ca augmente juste le kb a chaque niveau »), **Knockback I, II, III, IV et V**, réglables dans `niveaux-knockback` (de 0 à 10 ; un de plus par niveau jusqu'à V : choix de Claude, à régler par Abel en jeu) ; de la PR #63 à la #64, les niveaux étaient les bandes de couleur des murs (hauteur du save, lecture des panneaux par Claude, pas le sens voulu par Abel) ; record : saves d'affilée par niveau (IMPLÉMENTÉ, `BlockMapsTest` ; la version de la PR #63 jouée par Abel le 28/11 dans la nuit ; la #64 : installée le 29/11 à 0h03, pas encore jouée) |
| Timed bridge (`bridge-chrono`) | bridger 16, 32 ou 64 blocs au chrono | droit ou diagonale, à plat ou en montée, et depuis le 22/11 **avec un virage** ; un record par combinaison ; depuis le 4/12 (PR #100) dans le groupe **Timed bridge** avec les deux suivants, et ses zones à **400 blocs** l'une de l'autre (Abel : « ca ne doit pas etre partager ») : plus que la distance de vue (160 blocs), personne ne voit les autres ni leurs blocs |
| Timed bridge: Bed Fight (`bridge-chrono-bed-fight`, PR #100) | depuis le spawn d'une base de la map BedFight, monter jusqu'à la limite de hauteur de la map (y 98) au-dessus du milieu, le plus vite possible, comme en vraie partie | chacun sur sa copie de la map (`MapBridgeTraining`, `MapZones`, 8 copies faites au démarrage) ; aucun bloc au-dessus de la limite ni hors de la copie ; chrono du premier bloc au premier pas sur un bloc à la limite (ou un dessous) à 2 blocs du milieu ; 60 s au plus ; laine rouge rechargée ; un record (`.top`) et le défi du jour ; réglages `bridge-chrono-bed-fight:` |
| Timed bridge: RBW (`bridge-chrono-rbw`, PR #100) | la même chose depuis la base rouge d'Archway (map de la file RBW), limite y 87, « 2 block par 2 block » | 4 copies, 120 s au plus ; « 2 block par 2 block » est lu comme un escalier (un bloc plus haut tous les deux), écrit dans la description mais pas imposé : **À VÉRIFIER** avec Abel |
| Timed bridge: Bed Rush (`bridge-chrono-bed-rush`, 6/12, PR #114) | Abel : « Nouveau Mod dans bridge Training : Sur des maps bedwars 4s, cassé le lit adverse le plus rapidement en bridgant. » : depuis le spawn de la base rouge d'une map Bed Wars à 4 équipes, face au lit de la base bleue (la voisine), bridger jusqu'à lui et le casser le plus vite possible | 18 maps (Aquarium, Archway, Artemis, Boletum, Carapace, Catalyst, Chained, Eastwood, Extinction, Invasion, Katsu, Obelisk, Paladin, Planet98, Rise, Stonekeep, Swashbuckle, Treenan), une copie de chacune (`BedRush`, `MapZones`) ; la map choisie dans le menu des maps du mode (« Random map » en premier), par `/queue bridge-chrono-bed-rush <map>`, par l'objet « Change map » de la barre ou par un tableau de `/records` ; une map dont la copie est prise : une autre, avec un message ; la limite de hauteur de la map, laine rouge, seuls les blocs posés et le lit visé se cassent ; chrono du premier pas (0,3 bloc) ou du premier bloc jusqu'au lit cassé, 120 s au plus, tombé à 6 blocs sous le sol des bases ; étincelles au-dessus du lit ; un record par map ; les zones mesurées sur les mondes : toute la map sauf le lobby d'attente au-dessus (877 blocs ; sur Treenan une feuille dessous aussi) ; pas encore joué en jeu : **À VÉRIFIER** (copies construites au démarrage, lits et départs) |
| Ladder practice (`ladder-practice`) | block-ladder clutch : sauter de 4 à 24 blocs, laine et échelle avant le sol | map de lavy ; une échelle posée juste avant l'atterrissage compte |
| Fast Shop (`shop-practice`, joué par RagoBedwars) | acheter des listes d'objets au shop le plus vite possible, avec son propre quick buy Hypixel | records par liste (`FastShopRecords`, `fastshop.yml`) ; [[Import Hypixel]] |
| Hypixel Bow Practice (`bow-practice`, 28/11) | un zombie avance vers le joueur sur un pont de laine au-dessus du vide : la 1re flèche le fait tomber (elle ne compte pas), puis **2 touches en l'air** = victoire ; le zombie au bout du pont, ou dans le vide sans les 2 touches = défaite ; un nouveau zombie tout de suite, sons de victoire et de défaite | PR #56, demande d'Abel du 27/11 ; map d'Abel `BowPractice` (section `bow-practice`, classe `BowPractice`) ; **3 niveaux** changés aux teintures comme les autres entraînements : pont droit (blocs d'or de la map), pont en diagonale (diamant), pont en hauteur (émeraude) ; arc Infinity + Power IV, une flèche ; depuis le 28/11 au soir (PR #62, demande d'Abel) le joueur va **partout sauf sur les ponts des zombies** (d'où la 2e flèche est impossible : il revient où il était), le zombie prend **1,5 fois** le recul d'une flèche (`recul`, de 0,5 à 4 ; valeur de départ, à régler par Abel en jeu, pour qu'il tombe aussi du pont en diagonale) et a **deux fois plus de temps** dans le vide (mort 50 blocs sous son pont au lieu de 25, environ 3 s de chute) ; depuis la PR #63 (Abel, 28/11 dans la nuit : « parfait », mais « il faut qu'il marche plus vite legerement » et « des fois il n'avance pas il est bug ») il marche à **0,13 bloc par tick** (2,6 blocs/s, 0,115 avant) ; depuis la PR #64 (Abel, 28/11 dans la nuit, après l'avoir joué : « Augmentente legerment le KB du zombi / Augmente legerment leur vitesse ») recul **1,8** (1,5 avant) et **0,15 bloc par tick** (3 blocs/s) ; la cause du blocage, trouvée sur la map : envoyé par une flèche sur l'île ou sur un pont plus bas que le sien (le niveau 3 sur le pont du niveau 1, le niveau 1 sur l'île), il y restait pour toujours, le jeu attendant le vide ; maintenant, posé hors de son pont un quart de seconde = raté et nouveau zombie, et coincé sur son pont = remis sur sa ligne un peu plus loin ; record « wins in a row » par niveau ; sans le monde, 3 niveaux du plugin sur des blocs simples (IMPLÉMENTÉ, `BowPracticeTest` ; la version de la PR #63 jouée par Abel le 28/11 dans la nuit ; la #64 : installée le 29/11 à 0h03, pas encore jouée) |
| Aim trainer (`aim-trainer`) | une cible de la taille d'un joueur qui strafe, saute ou tourne | XP par seconde sur la cible ; `/aimtop` |
| Block Method 1v1 (`block-method-1v1`, joué par RagoBedwars) | une Bed Fight sans fin contre un RagoBot moins fort | dans Practice depuis le 28/11 au soir (PR #62, à la place de Block aim ; avant dans Duels) ; voir plus bas |
| Course Maker (`course-maker`, 6/12, PR #111) | créer des parcours de bridge ou de clutch, jouer ceux des autres et voter : la rotation de la semaine, les plus récents, les plus aimés, les siens (le livre de la barre) | le huitième des neuf modes de l'[[Analyse face à Minemen et Hypixel]] (sur le modèle du Technique Maker de Voxyl) ; **à part depuis le 6/12** (PR #113, Abel : « c'est pas un mod practice mais un mod a par ») : son propre objet en bas à droite de la boussole, hors du menu de la Practice ([[Boussole et menus]]) ; **éditeur** (l'établi du menu du livre) : en survie avec le vol, ouvert au-dessus du centre de la boîte (où que soit le départ, depuis le 6/12), les blocs des parcours sans fin, le bloc d'émeraude = le départ (tourné où l'on regarde ; **un seul** depuis le 6/12 : un deuxième est refusé, pour déplacer le départ il faut d'abord l'enlever d'un clic gauche ; Abel : « un bug avec les block d'emrald qui deplace le spawn », PR #113), les blocs d'or = l'arrivée, les blocs de redstone = un coup, une fois, dans le sens où regardait le créateur (le recul d'un coup de combat de Block clutch, `ClutchTraining.throwOf(3)`, aucune valeur nouvelle), un clic gauche enlève un bloc ; une boîte de 40 blocs autour du centre, 20 dessous, 40 dessus, 600 blocs au plus ; **Bridge** (blocs sans fin) ou **Clutch** (1 à 16 blocs donnés une fois) ; **publier** : un nom (3 à 24 lettres, `/course name`), le parcours fini une fois en test tel qu'il est (2 s au moins ; un changement demande un nouveau test), 5 parcours par joueur ; **votes** like ou dislike, cliquables dans le chat après une arrivée, jamais sur le sien ni sur les deux parcours du plugin ; **rotation** de 5 parcours par semaine ISO (heure de Paris), faite une fois sur les votes de la semaine d'avant, une place libre prise par le meilleur depuis ; sans parcours des joueurs, les deux du plugin (First Bridge, Gap Clutch) ; chaque parcours garde le meilleur temps de chaque joueur (top 3 sur la sidebar), pas de record dans `records.yml` ; avec un outil Owner, rien n'est compté ; `/course` ([[Commandes et permissions]]) ; données dans `courses.yml` de RagoPractice (écrit toutes les 10 s s'il a changé, et à l'arrêt ; un parcours enlevé ou devenu injouable est gardé à part ; un fichier illisible ou avec des lignes écartées est d'abord copié tel quel, `courses.yml.kept-…`) ; choix de Claude à confirmer ([[Questions ouvertes]]) ; installé le 6/12, essayé par Abel le 6/12 (« Bonne idée, un peu comme housing ») |
| RBW Scenarios (`rbw-scenarios`, 6/12, PR #112) | une situation de vraie partie de Ranked Bed Wars à chaque essai, seul contre RagoBot (un mode « seul » de RagoBot, `ragobot.seul`) ; le livre choisit la situation et montre les records, le bâton de blaze recommence l'essai | le dernier des neuf modes de l'[[Analyse face à Minemen et Hypixel]] ; sur les maps de Ranked Bed Wars ; **Stop the Rush** : RagoBot arrive par son pont depuis le mid vers le lit du joueur (à 12 blocs de l'île au départ), le tuer ou le faire tomber avant qu'il casse le lit ; **Beat the Respawn** : RagoBot vient de mourir chez lui, le joueur est au bout de son pont vers son lit : le casser avant son retour (son temps de réapparition de Bed Wars) ; **Save Your Bed** : le joueur est sur son pont vers l'île de diamant (8 blocs) quand RagoBot rushe : revenir et le tuer ; les ponts en laine de leur équipe, puis la défense de Ranked Bed Wars (`BedDefense.RANKED`) sur le lit de la situation, tout posé comme par des joueurs (cassable) ; RagoBot creuse jusqu'au lit comme dans Rush Defense, à la vitesse de ses outils ; un essai réussi = un temps ; raté par une mort, le lit perdu ou le temps écoulé (60 s) ; RagoBot tombé tout seul : pas de résultat ; le pont coupé sous lui compte ; l'essai suivant 3 s après, la map remise ; ni stats ni ELO, les quêtes des entraînements comptent ; réglages `rbw-scenarios:` du `config.yml` de RagoBedwars (`secondes-max`, `vide-blocs`, `retour-blocs`) ; choix de Claude à confirmer ([[Questions ouvertes]]) ; « tenir un 2v1 » pas fait (deux RagoBots) ; installé le 6/12, pas encore joué (**À VÉRIFIER** en jeu) |
| Ascent (`ascent`, `ascent-duo`, 22/12, PR #149) | une ascension roguelite de 10 étages de la RagoSpire, en solo ou en duo : 8 épreuves tirées de nos Practice (sky bridge, clutch drop, extend, bed breach, Block Method et Sumo contre RagoBot, fireball leap, bed defense), 3 vies, une offre sur 3 entre deux étages | la même graine pour tous chaque jour, un classement du jour (gardé pour toujours) ; `/ascent` ; installé le 22/12, pas encore joué (**À VÉRIFIER** en jeu) ; détail plus bas |

**Retirés des menus** (code et records gardés, hors de `/records` et du mur) : KB displace et KB displace contre un bot, Pearl practice, Fireball practice (23/11) ; Combo bot (22/11, « le combo bot on le supprime ») ; Find Your Sensitivity (22/11, 19h51) ; **Bow training** et **Block aim** (28/11 au soir, liste d'Abel : Block aim remplacé par Block Method 1v1) ; **Fireball Lab** (6/12, PR #113, Abel : « Fireball lab : enleve le mod »).

## Commun à tous les entraînements
- XP Network des entraînements (`xp-entrainement:` de RagoPractice, `PracticeXp`) : un peu par minute, par essai, plus par réussite, plafonné.
- **Défi du jour** (`/challenge`, `defi-du-jour:`) : un entraînement pour tout le monde chaque jour (heure de Paris), le top 3 gagne de l'XP ([[Progression et récompenses]]).
- Les arènes sont des zones du monde `arenes`, refait à chaque démarrage (`rago-arenas.txt`) ; chaque bloc changé est remis à la fin d'un essai ou d'une partie (`Arena`, corrigé le 21/11 : bug 1.1).
- Spectateurs possibles (`/spectate`), jusqu'à 10 en même temps testés en CI ([[Replays et spectateurs]]).
- Rien ne s'use (`Unbreakable`).

## Block Pattern Practice (`block-pattern-practice`, depuis le 28/11)

Tiré de la vidéo « Block Method » d'Abel (34 techniques contre un adversaire, [[Sources]]). Le plan d'Abel du 27/11 (« Oui je suis d'accord ») :
- c'est un entraînement de Practice ;
- **un niveau par technique**, du plus simple au plus dur ;
- d'abord 10 techniques.

Historique :
- **PR #58**, fusionnée et installée le 28/11 : les techniques #1 à #10. Testé en CI : un bot pose le #1 puis touche RagoBot en premier ; le #2 arrive seul ; RagoBot court et touche quand rien n'est posé ; la teinture rouge mène au dernier niveau (`pattern-bots.mjs`).
- **Le 22/12** (commit `b3fa805` de la PR #149, aujourd'hui dans la branche de la PR #47 ; installé sur le [[Serveur de test]] le 22/12 ; testé en CI avec `pattern-bots.mjs`, qui va jusqu'au #34) : les **24 autres techniques, #11 à #34**, dans l'ordre et la numérotation de la vidéo. Il y a donc **34 niveaux**.
- Les 4 « Pattern » en solo de la fin de la vidéo (vers 2:36) ne sont **pas** faits : ils attendent Abel.
- **Pas encore joué en jeu.**

Le mode :
- Mode `block-pattern-practice` (« Block Pattern Practice », Practice, icône de redstone depuis la PR #69). Classes `BlockPatternPractice`, `BlockPatterns` et `PatternBot` ([[Code de rago-practice]]).
- Les 34 techniques se changent avec les teintures : la verte passe à la suivante, la rouge revient à la précédente ; on fait le tour dans les deux sens.
  - #1 Block in front, #2 Pillar, #3 Hook, #4 T, #5 Arch, #6 Roof, #7 Door, #8 Far hook, #9 Window, #10 Tunnel ;
  - #11 Hook and step, #12 Overhang, #13 Zigzag, #14 Short arch ;
  - #15 Bridge block, #16 Bridge rail, #17 Bridge pillar ;
  - #18 Bed roof, #19 Bed arch, #20 Bed hook ;
  - #21 Bridge wall, #22 Wall door, #23 Hanging bar, #24 Tunnel door, #25 T and roof, #26 Hanging wall, #27 Pocket ;
  - #28 Bridge door, #29 Bridge cut, #30 Bed overhang ;
  - #31 T and step, #32 Face booth, #33 Wall hole, #34 Slot.
- Les formes et le trajet du bot sont **lus dans la vidéo, à régler avec Abel en jeu** (le tableau plus bas dit ce qui est lu et ce qui est à vérifier).
- **Les ponts au-dessus du vide** (#15, #16, #17, #21, #28, #29) :
  - le sol disparaît pour la manche, avec les deux couches dessous ; il revient à la remise en état suivante ;
  - un pont de laine bleu clair, la laine du joueur, va de l'île du joueur à celle de RagoBot ;
  - le pont fait 1 bloc de large, ou 3 pour le #17 ;
  - un bloc posé au sol doit tenir sur le sol ou sur le pont.
- **#29 Bridge cut** : rien à poser. Le joueur casse deux blocs du pont avec ses cisailles (une poussière rouge les montre) et RagoBot tombe dans le trou.
- **Les défenses de lit** (#18, #19, #20, #30) :
  - une couche d'argile gris clair de 3 sur 4 ;
  - au milieu, deux blocs d'argile à la place du lit ; **pas de vrai lit** ;
  - c'est un décor jamais cassé, comme le tunnel du #10.
- « RagoBot » est ici un **bot d'entraînement**, pas le vrai client [[RagoBot]] : un zombie avec la tête de qRago, comme le Combo bot.
  - Il court vers le joueur sur le trajet de la technique, avec la physique d'un joueur 1.8 (`PatternBot`, inchangé).
  - Il saute un bloc qui a de la place au-dessus.
  - Il contourne un mur qu'il ne peut pas sauter.
  - Il casse pour passer dans le tunnel du #10 et dans le mur du pont du #21.
  - Dans trois pièges, il reste coincé à portée : #6, #27 et #32.
- Le joueur pose les blocs de la technique (une poussière bleue les montre tant qu'ils manquent), puis **touche RagoBot en premier**. C'est une réussite, et le temps va sur le tableau de la technique.
- Une chute de RagoBot compte aussi comme une réussite si la technique est construite.
- Si RagoBot touche en premier (seulement ce qu'il voit, à 3 blocs), si le temps est écoulé ou si le joueur tombe : la même technique est à refaire.
- Réglages : « Next technique on success » (activé : on passe seul à la suivante) et « Show the pattern » (activé).
- Records : un tableau par technique (le temps), soit **34 tableaux** ([[Records des entraînements]]).
- Le texte du menu du lobby dit « 34 techniques » au lieu de « Ten techniques ». Sur le serveur de test, ce texte est en place depuis l'installation du 22/12.

Son pendant contre le vrai RagoBot, **Block Method 1v1**, est plus bas.

### Les techniques #11 à #34 dans la vidéo

Les temps sont ceux de `Block Method.mp4`. « Lu dans la vidéo » veut dire que la forme se voit sur une image nette. Tout le reste est la meilleure lecture d'images floues ou trop rapides.

| # | Nom | Temps | Ce qui est codé | Statut |
|---|---|---|---|---|
| 11 | Hook and step | 0:44-0:47 | crochet + bloc au sol où il contourne | À VÉRIFIER |
| 12 | Overhang | 0:48-0:51 | barre de 2 au sol + bras à hauteur de tête | À VÉRIFIER |
| 13 | Zigzag | 0:52-0:55 | pilier avec marche à gauche, bloc à droite | forme lue à 0:55.3 ; distances À VÉRIFIER |
| 14 | Short arch | 0:56-0:59 | arche à jambe gauche courte | forme lue à 0:59.3 ; distances À VÉRIFIER |
| 15 | Bridge block | 1:00-1:02 | pont, 1 bloc là où il touche l'île | **lu dans la vidéo** (1 bloc, la laine passe de 53 à 52) ; distances À VÉRIFIER |
| 16 | Bridge rail | 1:03-1:06 | pont, mur de 4 à droite | À VÉRIFIER |
| 17 | Bridge pillar | 1:07-1:09 | pont de 3, pilier de 2 au milieu | À VÉRIFIER |
| 18 | Bed roof | 1:10-1:16 | toit de 3x4 sur la défense + 1 bloc devant (13 blocs) | 13 blocs vus ; forme À VÉRIFIER |
| 19 | Bed arch | 1:17-1:21 | arche au-dessus de la défense | À VÉRIFIER |
| 20 | Bed hook | 1:22-1:24 | crochet devant la défense + bloc sous le bras | À VÉRIFIER |
| 21 | Bridge wall | 1:25-1:29 | pont, mur de 2 que RagoBot casse | **1 seul bloc dans la vidéo** ; codé en mur de 2 pour obliger à casser : À VÉRIFIER |
| 22 | Wall door | 1:30-1:34 | mur de 5 avec porte + bloc devant (14 blocs) | À VÉRIFIER |
| 23 | Hanging bar | 1:35-1:40 | barre à hauteur de tête entre deux piliers | forme lue à 1:40.35 ; distances À VÉRIFIER |
| 24 | Tunnel door | 1:41-1:45 | porte + tunnel jusqu'au joueur (18 blocs) | **19 blocs dans la vidéo, 18 codés** (le bloc au-dessus du joueur est enlevé) : À VÉRIFIER |
| 25 | T and roof | 1:46-1:50 | T + bloc avec un toit | À VÉRIFIER |
| 26 | Hanging wall | 1:51-1:55 | mur suspendu à un pilier, ouvert à gauche | forme lue en partie à 1:55.5 : À VÉRIFIER |
| 27 | Pocket | 1:56-2:01 | poche avec toit et trou à hauteur de tête (piège) | À VÉRIFIER |
| 28 | Bridge door | 2:02-2:05 | porte au bout du pont + bloc sur le pont | À VÉRIFIER (le bloc au-dessus du joueur est enlevé, comme au #24) |
| 29 | Bridge cut | 2:06-2:09 | rien à poser, 2 blocs du pont à casser | **0 laine et cisailles lues dans la vidéo** ; le pont coupé est un choix : À VÉRIFIER |
| 30 | Bed overhang | 2:10-2:15 | toit au-dessus du lit, en avancée vers le joueur | À VÉRIFIER |
| 31 | T and step | 2:16-2:18 | T + bloc au sol à gauche devant | forme lue ; distances À VÉRIFIER |
| 32 | Face booth | 2:19-2:22 | cabine ouverte derrière, trou à hauteur de tête (piège) | À VÉRIFIER |
| 33 | Wall hole | 2:23-2:27 | mur avec un trou au sol + bloc devant | forme lue en partie : À VÉRIFIER |
| 34 | Slot | 2:28-2:31 | bloc au sol, puis deux piliers avec un bloc entre | fente entre piliers lue : distances À VÉRIFIER |

### Choix de Claude

- **L'ordre de la vidéo est gardé** : #11 à #34 dans l'ordre et la numérotation de la vidéo, comme le demandait la consigne.
  - Les techniques avec lit sont donc les #18 à #20 et la #30, **pas toutes à la fin**.
  - La note [[RagoBot]] disait « les techniques avec lit à la fin ».
- **Les noms anglais** (« Hook and step », « Slot »…) sont choisis par Claude après le numéro de la vidéo, comme pour #1 à #10.
- **Les distances** (combien de blocs devant le joueur) sont choisies pour que la technique se fasse à temps et que RagoBot arrive vraiment sur elle. Sur la plupart des images, on ne les voit pas.
- **Les ponts sont codés comme un vide pour la manche**, sur l'île de l'arène, sans nouvelle map. La map construite par Abel pour ce mode (liste du 29/11) n'est pas encore arrivée.
- **#21** est un mur de 2 que RagoBot casse avec ses cisailles. La vidéo n'a qu'un bloc, mais RagoBot sauterait un bloc seul.
- **#29** : la vidéo montre 0 laine et des cisailles. Le choix est que le joueur coupe 2 blocs du pont et que RagoBot tombe.
- **#24 et #28** : le bloc du toit juste au-dessus du joueur est enlevé, car un bloc ne peut pas être sur la case du joueur.
- **La défense de lit** est en argile gris clair, sans vrai lit. Dans la vidéo, elle est violette avec un lit.
- **Les pièges** (#6, #27, #32) : RagoBot y reste coincé à portée de coup, et le test vérifie qu'il ne passe pas. Le #6 a été ajouté aux pièges, car son texte dit déjà « it can neither jump nor come ».
- **Le temps d'attente** de RagoBot avant de partir, par technique : de 15 ticks (#15) à 100 ticks (#24, 18 blocs). Il est calculé pour que la technique se pose à temps.
- **Rien de nouveau pour RagoBot** : pas de nouvelle valeur de poussée, `PatternBot` est inchangé.
- **Le test CI** (`pattern-bots.mjs`) suit ce chemin :
  - la teinture rouge, de #1 jusqu'à #34 ;
  - la verte, de #1 jusqu'à #10 et son tunnel ;
  - puis jusqu'à #15, où il vérifie le pont de laine au-dessus du vide.

### À VÉRIFIER en jeu

- Avec Abel, chaque technique de #11 à #34 : la forme, les distances, le côté où RagoBot contourne et le temps d'attente (voir le tableau).
- #15 : le bloc est posé au début du pont, contre l'île du joueur, et le pont mesure 8 blocs. Il faut voir si ces distances sont les bonnes.
- #21 : faut-il un mur de 2 cassé, ou 1 bloc comme dans la vidéo ?
- #24 : la vidéo a 19 blocs, le code en a 18. Où va le 19e ?
- #29 : couper le pont est-il bien la technique de la vidéo ?
- Les défenses de lit (#18, #19, #20, #30) : faut-il un vrai lit, et la couleur violette ?
- Les pièges #27 et #32 : RagoBot coincé, est-ce bien l'idée ?
- RagoBot qui tombe du pont : c'est une réussite si la technique est construite, sinon c'est raté. Est-ce le bon choix ?
- Les 4 « Pattern » en solo de la fin de la vidéo (vers 2:36) : à faire avec Abel.

## Block Method 1v1 (`block-method-1v1`, PR #61, 28/11)
Tiré de la vidéo « Block Method » d'Abel ; demande d'Abel du 28/11 : « On est contre rago bot mais en beaucoup moins fort, il doit avancé de maniere precise comme un vrai joueur. On gagne pas, c'est du practice mais a chaque fois qu'on tue le bot ca recommence ». Dans **Practice** depuis le 28/11 au soir (PR #62, demande d'Abel : « Block AIm a remplacer par Block Method 1v1 (le deplacer dans practice et l'enlever de DUEL) »), à la place de Block aim, avant Aim trainer ; avant, dans Duels après Bed Fight 1v1. Hébergé par RagoBedwars (sorte `block-method`, `BlockMethodGame`, une Bed Fight sans fin).
- **Seul dans la file** : RagoBot vient (`ragobot.seul` du `config.yml` du lobby, niveau `SOLO`, bien moins fort que celui des parties). Pas de victoire : chaque mort (du joueur ou de RagoBot) **recommence la manche**, la map remise comme au début (blocs posés enlevés, lits remis). Ni stats, ni ELO, ni compte de parties ; le tableau de côté montre la map, la manche, les kills et les morts.
- **Kit** : celui de Bed Fight 1v1, 20 PV, mêmes dégâts (même kit pour RagoBot). En plus : **bâton de blaze** (« Reset », clic droit : la manche recommence, une seconde entre deux) et **carte** (« Maps » : menu des maps, la map jouée en vert ; un clic emmène sur une autre copie). Les deux restent à la place où le joueur les a mis ; on ne peut pas les jeter.
- **Maps** (de Abel, 28/11) : GodMethod1, GodMethod2, MapV2, MinemenBedFight (`block-method-1v1:` du `config.yml` de RagoBedwars, [[Maps et mondes]]).
- **RagoBot** avance comme un joueur : pont en marche arrière, accroupi au bord, bloc posé contre le côté du dernier ; il suit l'axe où l'autre est le plus loin, saute les marches, casse ce qui le gêne à la tête ; enfermé dans une **full box**, il creuse du côté opposé au joueur (cisaille pour la laine) ([[RagoBot]]).
- `/spawn` ramène au lobby ; RagoBot quitte alors le serveur.
- Joué par Abel environ 4 minutes le 28/11 à 16h54 (aucune erreur dans le log) ; pas encore d'avis. Les 4 « Pattern » solo de la vidéo : en attente d'Abel ([[Questions ouvertes]]).
- Même demande, 28/11 au soir : RagoBot « qui fait des movment et chemin bien precis pour que le joueur puisse s'entrainer sur ses pattern et full box et block placemnt » : **pas encore changé** (il bridge toujours droit vers le joueur, sur un axe) ; quels trajets précis : **À VÉRIFIER** avec Abel ([[Questions ouvertes]]).

## Ascent (`ascent`, `ascent-duo`, PR #149, 22/12)

- **État :** commit `a488ec0` de la PR #149 (la consolidation du 21-22/12 ; fermée le 22/12, son contenu est dans la branche de la PR #47, `claude/project-thread-wi9w0x`, à `fc223d9`, pas encore dans `main`, [[Branches et PR]]) ; installé sur le [[Serveur de test]] le 22/12 ; **pas encore joué en jeu**.
- **La demande :** liste avancée des modes d'Abel, point 9 : « **Ascent** (roguelite, solo ou duo) : 10 étages tirés de nos Practice (clutch, extend, block-in, Block Method, une vague de Rush Defense), 3 vies, un bonus à choisir sur 3 entre deux étages ; la même graine pour tous chaque jour, un classement du jour. » Abel, 21/12 : « Finis tout ce que tu as commencé. »

### Fait

- **Nouveau mode dans RagoPractice**, en dernier dans Practice, dans son propre groupe « Ascent » (icône balise) :
  - `ascent` (Ascent Solo) ;
  - `ascent-duo` (Ascent Duo : deux joueurs, ou une party de deux).
- **La map RagoSpire** (classe `AscentTower`) :
  - c'est une map à nous, construite par le plugin dans chaque zone du monde des arènes, la première fois que la zone sert ; aucun nouveau monde ;
  - **La flèche :** un octogone de quartz blanc sur une île de pierre flottante, avec une bande d'argile rouge à chaque étage, des fenêtres de verre rouge et des lanternes marines ;
  - **Les balcons :** un balcon par étage, à l'est, tous les 12 blocs ;
  - **La couronne :** une balise sur de l'or, dont le faisceau monte jusqu'au ciel ;
  - rien ne tombe, ne pourrit ni ne saute.
- **Les scènes :**
  - **Placement :** la scène de l'étage en cours flotte à l'est de son balcon, posée pour la manche seulement.
  - **Mesures :** celles des Practice existants :
    - longueurs du timed bridge ;
    - sauts et pads de l'Extend ;
    - défense du Block-in ;
    - île et techniques du Block Pattern Practice ;
    - plateforme de sumo ;
    - sauts de boule de feu ;
    - lit et ponts d'une Rush Defense.
  - **En duo :** deux couloirs identiques, à 12 blocs de part et d'autre du milieu.
- **Les 8 épreuves** (`AscentRun.Kind`) :
  1. Sky bridge ;
  2. Clutch drop ;
  3. Extend run ;
  4. Bed breach (block-in) ;
  5. Block Method contre RagoBot (poser la technique, puis toucher RagoBot le premier) ;
  6. Sumo contre RagoBot ;
  7. Fireball leap (pas de blocs : sauter de pad en pad à la boule de feu) ;
  8. Bed defense (une vague de RagoBots qui suivent les ponts et cisaillent la défense : tenir le lit jusqu'à la fin de l'horloge).
- **Le plan des 10 étages** (tiré de la graine) :
  - le 1er étage est une ouverture (bridge, extend ou clutch), le 10e un boss (sumo ou bed defense) ;
  - chaque épreuve sort au moins une fois, et jamais deux fois de suite ;
  - **La difficulté** monte avec le palier (de 0 au 1er étage à 9 au 10e) : vides et montées, horloges, coups et knockback du clutch, réserve de l'extend, couches de défense, technique du Block Method, niveau de RagoBot, sauts de boule de feu, nombre de rushers et de ponts.
- **Les vies :**
  - 3 par ascension (`ascent.vies`, de 1 à 5) ;
  - une chute, un coup de RagoBot reçu en premier, un lit perdu ou l'horloge coûte une vie, et l'étage recommence ;
  - plus de vie : l'ascension s'arrête là ;
  - aucun dégât nulle part.
- **Entre deux étages,** sur le balcon du suivant (avec un aperçu de la scène), on choisit une offre sur 3 en `ascent.secondes-choix` secondes (20 par défaut) ; sinon la première est prise :
  - **7 bénédictions :** Extra Life, Wool Cache, Ender Pearl, Overtime, Safety Net, Swift, Knockback Stick ;
  - **4 malédictions :** Glass Cannon, Tight Clock, Scarce Wool, Heavy Hits ;
  - une bénédiction baisse le multiplicateur du score et une malédiction le monte (jamais sous x0,50) ; la 3e offre est une malédiction 60 % du temps.
- **Le score :**
  - **Par étage :** 1000 points plus 10 par seconde restante ; une bed defense vaut 1000 plus 50 par RagoBot jeté dans le vide.
  - **Sommet :** 2000 points, plus 500 par vie restante.
  - Le tout est multiplié par le multiplicateur.
- **La tour du jour :**
  - une graine par jour (heure de Paris), la même pour tous, écrite en 5 caractères (ex. K3J9Q) ;
  - un classement du jour en solo et un en duo.
- **`/ascent`** (alias `/ascend`, `/spire`) :
  - `/ascent` : la tour du jour, ses étages, son meilleur score et son rang ;
  - `top [solo|duo]` : le classement du jour et le meilleur de tous les temps ;
  - `seed <code|random|daily>` : une graine d'entraînement, hors classements ;
  - `play` : lance une ascension.
- **Les records,** tous sous de nouvelles clés ; rien d'existant n'est touché :
  - `ascent.score` et `ascent.duo-score` (meilleur score) ;
  - `ascent.summit` et `ascent.duo-summit` (sommet le plus rapide) ;
  - dans le menu des records (`RecordsMenu`), dernière entrée ; « Play » y lance le solo ou le duo selon le classement ;
  - les classements du jour s'appellent `ascent-day.<date>.solo|duo`.
- **Duo :**
  - les vies sont partagées ;
  - le choix de l'offre alterne entre les deux joueurs ;
  - si l'un quitte, l'autre continue seul.
- **Knockback, rien d'inventé :**
  - coups du clutch : `ClutchTraining.throwOf` et `thrownWay` ;
  - coups de RagoBot : `ComboAi.knockback`, comme `ComboBot` ;
  - boules de feu : `Fireballs.launch` et son délai ;
  - Knockback Stick : l'enchantement vanilla Knockback I ;
  - les rushers cassent au rythme d'un joueur (`BlockPatternPractice.BREAK_TICKS`).
- **Réglages** (`ascent:` dans le config.yml de RagoPractice) : `vies: 3` et `secondes-choix: 20`.
- **Scripts de config** (patch en place, idempotents, testés deux fois sur des copies, en LF et en CRLF, lancés sur le [[Serveur de test]] à l'installation du 22/12) :
  - `travail/af-ascent/install_config_practice.py` → `plugins/RagoPractice/config.yml` ;
  - `travail/af-ascent/install_config_lobby.py` → `plugins/RagoLobby/config.yml`.
- **Tests :**
  - rago-practice : 395 tests au vert, dont 17 nouveaux (`AscentRunTest` 11, `AscentTowerTest` 6) ;
  - rago-lobby : 488 tests au vert (sur sa branche) ;
  - après la consolidation (`fc223d9`) : practice 438 et lobby 526, 0 échec.

### Choix de Claude

- **Les épreuves :** 8 au lieu des 5 citées (clutch, extend, block-in, Block Method, vague de Rush Defense). J'ai ajouté le sky bridge (timed bridge), le sumo contre RagoBot et le fireball leap pour varier les 10 étages.
- **Rush Defense :** « la vague de Rush Defense » est l'étage Bed defense : des RagoBots suivent les ponts et cisaillent la défense du lit.
- **Le plan :** une ouverture au 1er étage, un boss au 10e, jamais deux fois la même épreuve de suite.
- **Bénédictions et malédictions :** le « bonus sur 3 » est devenu bénédiction ou malédiction. Une malédiction rapporte un multiplicateur plus haut : on prend un risque pour plus de points.
- **Les valeurs du score** (1000 par étage, 10 par seconde, 2000 au sommet, 500 par vie) sont des valeurs de départ.
- **Le duo :** vies partagées, choix à tour de rôle. Il n'est pas dans la catégorie « double », car c'est de la coopération, pas un 2v2.
- **Les classements du jour** sont tous gardés, sans limite de durée (règle du projet : ne jamais effacer de stats), comme les records de tous les temps. La première version les effaçait après 35 jours ; changé à la consolidation du 21-22/12 (choix de Claude, [[Décisions]]).
- **Les graines d'entraînement** et les joueurs en outils Owner ne vont jamais dans un classement.
- **Aucun dégât :** la seule sanction est la vie perdue.
- **Les clés de config** sont en français (`vies`, `secondes-choix`), comme les autres.

### À VÉRIFIER en jeu

- **La courbe de difficulté :** les étages 1 à 3 doivent être faciles et les 8 à 10 durs mais faisables (horloges, vides, knockback du clutch, niveau de RagoBot, nombre de rushers).
- **Les rushers de la bed defense :** vitesse de cassage (`BREAK_TICKS` 6), trajet sur les ponts, chute dans le vide.
- **Le Block Method contre RagoBot :** si RagoBot tombe avant que la technique soit posée, l'essai est rejoué sans perte de vie.
- **Le fireball leap :** les distances entre pads avec le knockback réel de nos boules de feu (3 boules par saut, plus 2).
- **Le score et le multiplicateur :** équilibre bénédictions / malédictions (Glass Cannon +50 %, Heavy Hits +40 %, etc.).
- **Le spectateur :** sa vue (au nord de l'étage en cours, au-dessus, vers le sud) montre bien les deux couloirs d'un duo.
- **La tour :** la beauté en jeu, le faisceau de la balise visible, et le temps de construction de la RagoSpire au premier usage d'une zone.
- **Le changement de jour :** une ascension commencée avant minuit (Paris) compte pour le jour de son départ.
- **Le duo :** deux joueurs inconnus en file, une party de deux, et un joueur qui quitte en plein étage.

Voir aussi [[Duels]], [[Arènes ouvertes]], [[Code de rago-practice]].
