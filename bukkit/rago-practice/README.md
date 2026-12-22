# RagoPractice : les modes d'entraînement

Un plugin Bukkit 1.8.8 qui joue les modes d'entraînement du lobby (`bukkit/rago-lobby`) : les
duels, les entraînements en solo et les arènes ouvertes (block placement, bridge fight).
Chaque mode prend son kit dans l'éditeur de kit du lobby, rangé comme le joueur l'a laissé. Rien ne
s'use dans une partie : les épées, les armures, les cisailles et les arcs ne perdent jamais de
durabilité.

## Les duels

Deux joueurs (ou deux équipes de deux), par la file ou par `/duel`. Le résultat compte dans les
stats du lobby. Quitter le serveur ou taper `/spawn` pendant le duel, c'est perdre par abandon.
Le nom de chaque joueur prend la couleur de son équipe (rouge ou bleu) au-dessus de sa tête et dans
le Tab, avec sa vie en dessous et son niveau Network à côté. À la fin d'un duel gagné, tout le
monde reste 3 secondes dans l'arène pour voir le gagnant et son effet de victoire, avec le papier
**Play again** et le lit **Leave** qui marchent tout de suite (`fin-de-partie-secondes` du lobby).
Comme les « match details »
des serveurs practice, chacun reçoit le **récap du duel** : pour chaque joueur, ses coups qui sont
passés (pas ceux du délai entre deux coups) et son meilleur combo, les coups d'affilée sans en
prendre un (« Ann: 34 hits, best combo 7 »), puis une seconde ligne avec ce que le duel a eu : la
vie qui lui restait (dès qu'un coup ou une chute a fait mal), les pommes d'or mangées, les blocs
posés et les lits cassés, chacun quand quelqu'un l'a fait (« 7.5❤ left, 2 golden apples »).
**[View]** au bout de la ligne d'un joueur montre ce qu'il avait à la fin (ou quand il est sorti de
la manche) : son inventaire, la barre en bas comme dans le sien, son armure, sa vie, ses effets et
ses chiffres du récap, dans un coffre où rien ne bouge (`/matchinv`, gardé 10 minutes). Au sumo
aussi (sans [View]) ; pas dans les events.
Ceux qui regardent un duel ou un entraînement (`/spectate`, voir le
[README du lobby](../rago-lobby/README.md)) lisent ses messages et son récap, voient le sidebar du
joueur qu'ils sont venus voir, ne s'éloignent pas de l'arène et reviennent au lobby à la fin.
Les joueurs lisent l'arrivée de chacun en rouge et en gras, avec un ding.
**Le ding** (ta demande du 22/11) : chaque point, manche ou partie gagnés le fait sonner pour ceux
qui l'ont gagné, le son de l'orbe d'XP (`ORB_PICKUP`). La victoire garde aussi son son de level up.
Chaque duel, sumo compris, est enregistré : `/replay` le montre à nouveau depuis le lobby, avec
**[REPLAY]** dans la ligne d'après-partie (voir le [README du lobby](../rago-lobby/README.md)).
Trois duels ont leur version classée (plan 3.7, catégorie Ranked de la boussole) : `ranked-sumo`,
`ranked-boxing` et `ranked-block-fight-1v1` (`ranked-bridge-fight-1v1` retiré le 29/11, ta réponse
« Oui enleve le aussi »). Chacune est jouée par l'hôte
de son mode de Solo, sur ses zones et ses maps (les rangées des autres modes ne bougent pas), avec
sa propre file et son propre ELO ; les stats, les kills et le replay de la partie vont à la version
jouée.

- **Sumo** : sur les maps sumo du serveur (Ponsen, Fort Royale, White Crystal, Space Mine, Sumo,
  dans le dossier des mondes), tirées au hasard à chaque duel ; sans elles, une plateforme ronde.
  Des coups sans dégâts, en une seule manche : le premier qui tombe (ou touche l'eau) perd
  (`sumo.points-pour-gagner` pour en jouer plus). La manche commence par 3 secondes immobiles, face
  à face.
  Les maps sont copiées dans les zones du sumo au démarrage, quelques milliers de blocs par tick ;
  elles ne sont pas dans le dépôt.
- **Boxing**, comme sur Minemen : sur les arènes Minemen de 2022 du propriétaire (Cobble, Shy Guy,
  Redstone, Cave, Fishtank, Goku, Lollipop, Pokemon : les mondes `Minemen …` du dossier des
  mondes, `boxing.cartes`), tirées au hasard, chacun sur son bloc de diamant ; sans elles, un ring
  fermé. Speed II, une épée sans dégâts ; le premier à 100 coups gagne. Le scoreboard compte les
  coups et le combo. `/speed` enlève la Speed au joueur qui la tape, ou la lui rend (tout de
  suite en partie, sinon pour ses prochains boxings, jusqu'au redémarrage). Avec un nombre, c'est
  toujours la vitesse de vol des builders (`/vitesse` de RagoBuildTools). Les arènes sont copiées
  comme les maps du sumo et ne sont pas dans le dépôt.
- **KB displace** (retiré des menus le 23/11, ta demande : il n'est plus ouvert, ses records et ses victoires restent dans les données, hors de `/records` et du mur ; son code reste, débranché. Ce qui suit le décrit tel qu'il était), comme un vrai top fight de Bed Fight, sur la map KbDisplace du propriétaire
  (section `kb-displace` de `config.yml`, copiée une fois au démarrage) : son pont d'un bloc de
  large, rien sur les côtés : l'attaquant part du bloc d'or, le défenseur se tient dans le creux du
  pont, entre ses deux blocs surélevés, 9 blocs devant lui.
  Sans le monde, le pont du plugin : le défenseur en haut de la défense, un bloc plus bas que le
  pont, le pont devant lui et un bloc derrière. L'attaquant court sur le pont et, dans le tick du coup, tourne la
  tête d'un côté : le knockback du sprint envoie le défenseur sur le côté, dans le vide. Seul un
  coup donné depuis le pont devant le creux compte (jamais depuis le creux lui-même, d'un côté ni
  de derrière), avec le regard sur le défenseur, sprint ou pas. Des murs invisibles (barrières)
  bordent le pont devant le défenseur : l'attaquant reste au milieu du pont. Et le recul d'un coup
  part toujours dans l'axe du pont, comme d'un coup donné bien en face, où que soit l'attaquant :
  le jeu pousse à l'opposé de l'endroit où se tient l'attaquant, donc un coup donné du bord du bloc
  devant le défenseur, un peu de biais, ou depuis le creux où l'attaquant l'avait repoussé, le
  jetait sur le côté sans tourner la tête. Seul le coup de tête (la poussée du sprint, dans le sens
  où regarde l'attaquant) l'envoie maintenant sur le côté. En 1v1, ce recul remplace celui du
  serveur au moment où le jeu l'envoie, tout de suite après le coup. Contre le bot, le réglage « Bot KB » de la hotbar
  dit quelle part du knockback il prend (60 à 100 %, 80 % par défaut) : un zombie part plus loin
  qu'un joueur qui tient sa place. Chaque coup est un
  essai : défenseur tombé, un point pour l'attaquant ; les rôles changent à chaque coup (ou après
  15 secondes sans coup). Le défenseur qui retombe sur le pont a tenu, dès que le recul est fini
  (une demi-seconde après le coup). Le défenseur reste à sa place, coups sans dégâts, pas de blocs. Premier
  à 3.
- **Block placement 1v1 et 2v2**, sur les maps de block placement du propriétaire
  (`block-fight.cartes` dans `config.yml` : chaque camp part de son bloc d'or, en 2v2 côte à
  côte), copiées comme celles du sumo : épée en bois Sharpness I, pioche et hache Efficiency I,
  cisailles, deux stacks de laine, 12 end stone, 16 échelles, armure en fer Protection IV.
  Construire, clutch, casser leurs blocs, faire tomber. Comme sur Minemen, les points sont les
  coups : chaque coup donné à l'autre camp vaut un point (le coup ne fait pas de dégâts, seulement
  son recul), et faire tomber un adversaire dans le vide donne 10 points à son camp ; seul celui
  qui est tombé revient tout de suite sur son bloc d'or, avec tout son kit à nouveau (deux stacks
  de laine), les autres continuent et les blocs restent. Un bloc cassé tombe par terre, comme
  au Fireball Fight : la laine de sa couleur, l'end stone, l'échelle, à ramasser par n'importe qui
  (ta demande du 22/11). **Anti full box** (ton choix du 22/11) : un bloc qui enfermerait
  complètement un joueur, celui qui le pose ou un autre (ses quatre côtés aux pieds et à la tête,
  et au-dessus de sa tête), est refusé (« You can't box yourself in! », « You can't box a player
  in! ») ; le sol ne compte pas. Et comme en Bed Fight (ta demande du 23/11 : on revenait coincé
  dans des blocs) : les deux blocs où un joueur revient, pieds et tête, sont enlevés juste avant,
  après une chute comme au début d'un 1v1 du Red Rover. Les deux valent pour le 1v1, le 2v2, le
  Ranked et le Red Rover Block Placement, le même jeu. Premier à
  `points-pour-gagner.block-fight` (100). Les cœurs disent le score : un joueur a toute sa vie
  tant que l'autre camp n'a aucun point, et plus rien quand il en a 100 (20 PV à 0 coup, 0 PV à
  100 coups, une demi-vie au moins : le score ne tue pas) ; la vie ne remonte pas toute seule.
  Sans ces mondes, deux petites plateformes au-dessus du vide.
- **Fireball fight** : chaque camp a son île et son lit sous une défense de bois et de laine. Le
  stuff des maps du propriétaire : épée en pierre, pioche et hache Efficiency I, 6 boules de feu,
  un stack de laine, 8 end stone, 2 TNT, cisailles, 8 échelles, armure en cuir. Tant que le lit
  tient, on revient au bout de 3 secondes ; ensuite, une mort est définitive. Le dernier camp
  debout gagne. Le bois et l'end stone qu'on casse tombent par terre, comme un vrai bloc. Une
  boule de feu qui explose près d'une TNT allumée l'écarte de deux blocs environ. Les boules de feu et la
  TNT poussent (la TNT comme celle du jeu, sans ses dégâts) et
  cassent les blocs posés et la défense des lits (l'end stone seulement à la TNT), sans faire de
  dégâts ; pas de dégâts de chute non plus. Sur une map de `fireball.cartes` (`config.yml`), chaque
  camp part de son départ et les lits sont ceux de la map (un lit est au camp dont le départ est le
  plus proche) ; la défense que la map a sur chaque lit (bois, end stone, laine... collés au lit, à
  4 blocs au plus) se casse à la main et saute comme si des joueurs l'avaient posée, et revient à
  chaque partie ; `lits` remet ceux qu'une map a perdus. Fournie : la map Fireball Fight du propriétaire (son lit de
  l'île ouest, perdu, revient dans sa défense d'end stone).
- **Bow duel** (`bow-duel`) : un 1v1 à l'arc sur la place du bow training (la base rouge et le
  nord du milieu d'Archway) : rouge sur le devant de la base, bleu au bord du milieu, face à face.
  Un arc (Infinity) et de la laine ; chaque flèche qui touche l'autre est un point (son
  knockback, pas de dégâts), une chute dans le vide donne un point à l'autre et relance la manche.
  Épées et poings ne font rien. Premier à 10 (`points-pour-gagner.bow`).
- **Block edit 1v1** : la station du block edit avec une pièce de chaque côté du mur de laine.
  Casser un bloc du mur, frapper l'autre par le trou, et remettre un bloc dans le mur avant qu'il
  ne frappe : un point. S'il frappe en retour d'abord, le point passe de son côté. Coups sans
  dégâts, que le knockback. Premier à 5 (`points-pour-gagner.block-edit`).

## Les entraînements

Un joueur seul. La fin de la hotbar garde les commandes, côte à côte, le kit prend les cases
d'avant : la poudre verte **Next level** passe au niveau suivant et la poudre rouge **Previous
level** à celui d'avant (seulement quand l'entraînement en a plusieurs ; après le dernier, le
premier, et avant le premier, le dernier), la boussole **Trainings** ouvre le menu Practice du lobby (un clic sur un autre entraînement y
emmène directement, sans repasser par le lobby), le comparateur **Settings** ouvre les réglages
(seulement quand l'entraînement en a), et la blaze rod **Restart** recommence (seulement là où
elle sert : pas dans block extend, block clutch, block edit, combo bot, extend sauf la chaîne,
fireball, ladder et pearl, où une chute ou un raté relance l'essai tout seul). Pas de lit :
`/spawn` ramène au lobby.

Le joueur range son inventaire comme il veut, une fois : en le fermant, la place des objets du kit
est gardée par le lobby pour cet entraînement, et celle des commandes (poudres, boussole,
comparateur, blaze rod) dans `plugins/RagoPractice/reglages.yml` (`_barre`), pour tous les
entraînements (« Hotbar saved »). Un objet du kit qui tombe sur la case d'une commande va dans la
première case libre. L'entraînement attend tant qu'un menu est ouvert (les réglages, les
entraînements de la boussole) ou que le joueur range son inventaire (un clic dedans, jusqu'à ce
qu'il le ferme, 15 secondes au plus) : aucun coup, aucun nouvel essai qui redonnerait le kit. Si une
chute commencée avant recommence l'essai, les réglages se rouvrent aussitôt.
Le menu des réglages a une ligne pour le mode (chaque variante, avec le meilleur score du joueur et
le défi du jour), puis une ligne par réglage : − et + autour de sa valeur (avec sa valeur par
défaut), ou un clic pour un réglage oui/non. En bas, **Reset to default**, les préréglages de
l'entraînement s'il en a, et **Close**. L'essai recommence avec les nouveaux réglages quand le menu
se ferme. Le block clutch a trois préréglages : **Hypixel** (un coup d'un combat, de face : KB 3,
1 coup), **RBW** (des coups en sprint, de n'importe quel côté : KB 5, 2 coups, côté aléatoire) et
**Hard** (KB 5, 3 coups, KB stick, côté aléatoire).

Pendant un entraînement, le joueur garde sa place dans les files qu'il attendait au lobby, et peut
en rejoindre depuis la boussole **Trainings** (la flèche ramène aux catégories) ou `/queue` : le
scoreboard montre l'attente sur l'avant-dernière ligne, et la partie trouvée le sort de
l'entraînement directement.

Chaque entraînement a ses variantes, et chaque variante son record : le meilleur score du joueur et celui du serveur, gardés dans
`plugins/RagoPractice/records.yml`. Le premier score et chaque nouveau record font avancer
« Getting started » dans le lobby (« Play a training », « Beat one of your records »), et les
quêtes du lobby comptent les réussites, les records, les scores au défi du jour et les minutes
d'entraînement (une minute où le joueur a cliqué ou posé un bloc). Le scoreboard montre le top 3 du serveur, une ligne vide, le
meilleur score du joueur et son rang, et le dernier score à côté du ping (12 lignes au plus :
quand l'essai en prend beaucoup, la ligne du mode, puis la 3e et la 2e place, puis la ligne vide
sous le top s'effacent avant le reste). L'extend practice et le block extend n'ont pas de
classement dans le scoreboard, seulement l'essai et le ping. Après une réussite, on repart en
moins d'une seconde, et au block clutch comme au block extend le coup arrive moins d'une seconde
après le retour au départ (au block clutch, après une chute, un peu plus tard : 0,75 à 1,3 seconde,
le temps de se replacer). Au block clutch, Random side est désactivé par défaut. Chaque joueur retrouve, dans chaque entraînement, la variante et les
réglages qu'il avait la dernière fois (gardés dans `plugins/RagoPractice/reglages.yml`, sauf la
variante quand c'est le défi du jour qui la choisit) ; **Reset to default** (ou shift et un clic
droit sur la blaze rod, quand il y en a une) remet les réglages par défaut.

Les entraînements et les arènes libres (block clutch, bridge fight) donnent de l'XP Network :
un peu par minute de jeu, un peu par essai raté, plus par réussite (un temps, une série qui
continue), avec un plafond par minute (`xp-entrainement` dans `config.yml` : 1, 1, 3, 8 au plus).
Elle part au lobby toutes les deux minutes et quand le joueur sort, en un message. Les duels
donnent la leur à la fin ; l'aim trainer garde la sienne.

**Les records (`/records`).** `/records` ouvre tous les entraînements du serveur, avec le meilleur
score du joueur et sa place sur chaque record (une variante, une vitesse du bot du block edit, ou
un parcours du timed bridge),
et le résumé : combien de records, de premières places et de places dans un top 10. Un
entraînement ouvre ses records, chacun avec son top 10 Lifetime, la place du joueur (sous le top
quand il est plus loin) et sa place parmi ses amis (`/friend`), puis le top 3 de la semaine
(« This week », et le joueur sous lui quand il est plus loin) et le meilleur de chacune des cinq
semaines d'avant qui en a un (« Last week », « 2 weeks ago »…). Un clic sur un record le joue : dans cet
entraînement, il y passe et recommence ; depuis le lobby ou un autre entraînement, le lobby y
emmène et l'entraînement commence dessus. `/records <joueur>` montre ceux d'un autre.

**Lifetime et Weekly.** Les records sont Lifetime : jamais vidés (sauf une remise à zéro
demandée, comme celle du Block in), c'est eux que montrent d'abord `/records`, le mur et le
scoreboard des entraînements. Chaque score compte aussi pour la semaine, du lundi au dimanche,
heure de Paris (`weekly.2026w47.clutch.island` dans `records.yml`). Une semaine est gardée et
montrée encore cinq semaines après la sienne, au moins un mois, puis retirée du fichier ; les
records Lifetime restent. Pas de records Daily pour l'instant (le défi du jour garde son top du
jour).

**Le mur des records.** Au lobby, sur le point `records` (`/lobby point records`,
`mur-des-records` dans `config.yml`, `""` pour aucun), un tableau comme ceux du lobby montre le
top 10 Lifetime d'un record après l'autre (ceux qui ont au moins un score), toutes les 8 secondes,
avec le meilleur de la semaine (« This week »), la place de celui qui regarde et le défi du jour. Un clic gauche passe au record suivant (gardé
20 secondes, le temps de le lire), un clic droit ouvre `/records`.

**Le défi du jour (`/challenge`).** Chaque jour (heure de Paris), un entraînement pour tout le
serveur, le suivant de `defi-du-jour.epreuves` à tour de rôle (le même toute la journée, même après
un redémarrage) : Block-In côté bois, island clutch, aim trainer, fast defense, ladder, extend en
chaîne... Le meilleur score de chaque joueur du jour fait le classement du
jour ; à minuit, le 1er, le 2e et le 3e gagnent 750, 500 et 300 XP Network (`xp-podium`), annoncés à
tout le serveur (même si le serveur était éteint à minuit). Le premier score du jour d'un joueur
lui donne 100 XP, plus 25 par jour d'affilée où il a joué le défi (7 jours au plus : 250). À
l'arrivée, un joueur qui ne l'a pas encore joué aujourd'hui reçoit le défi du jour avec un
**[PLAY]**, entre deux lignes dorées pour qu'on le voie (comme le nouveau défi à minuit et le podium) ; `/challenge` montre l'entraînement, le top 5 du jour, sa place, sa série de jours et
ce qui se gagne ; `/challenge play` (ou le bouton) lance l'entraînement directement sur la bonne
variante. Le défi est aussi au bout de « Popular now », la ligne du haut de la boussole du lobby et
du menu Trainings : un clic le lance. Depuis un autre entraînement, `/challenge play` y emmène tout
droit ; dans l'entraînement du défi, il passe à sa variante et recommence. Pendant le défi, le
scoreboard de l'entraînement porte « ✦ Daily ». Gardé dans
`plugins/RagoPractice/defi.yml`. `actif: false` le coupe ; sans la section, il tourne avec ces
réglages. Un entraînement de la liste que le serveur ne joue pas est laissé de côté.

- **Block clutch** : le joueur est au bord d'une petite île de Bed Wars, son lit et sa défense
  à côté ; un coup le jette dans le vide, il pose sa laine pour se rattraper. L'île est celle du
  propriétaire : l'île seule de sa map BlockClutchNew, avec son lit et sa défense en end stone
  (section `clutch` de `config.yml`), copiée une fois au démarrage. Le joueur est au bord sud,
  face au lit : le coup vient de devant lui et le jette en arrière. Sans le monde, l'île du plugin
  (herbe, lit, défense end stone et laine). Les îles des joueurs sont côte à côte (28 blocs) :
  chacun voit les autres clutcher. La hotbar
  règle le knockback (1 à 5), le nombre de coups à la suite (1 à 3), le KB stick (bien plus loin)
  et un côté au hasard. Série de clutchs (un seul record pour tous les réglages). Chaque clutch
  réussi a une taille : la distance en blocs à laquelle le coup a envoyé le joueur de sa place
  avant qu'il se rattrape (« Clutch! Streak: 3 | 4.3 blocks »). Le top 3 du scoreboard et, au-dessus
  de chaque île devant le joueur, le tableau « BIGGEST CLUTCHES » (les dix premiers) montrent les
  plus gros clutchs de la semaine, le meilleur de chaque joueur, les mêmes pour tout le monde et mis
  à jour chez tous dès qu'un joueur bat son record. Ils repartent à zéro chaque lundi à minuit
  (heure de Paris) : le top 3 de la semaine finie gagne alors les Rago Points et la couronne des
  classements de la semaine du lobby (« Biggest clutches », et « Biggest top fight clutches » pour
  le top fight), et la semaine d'avant reste gardée jusque-là.
- **Block clutch : top fight** : le même clutch sur une plateforme de top fight en laine bleue et
  rouge, à la limite de construction : aucun bloc au-dessus de la plateforme, il faut se
  rattraper à son niveau ou plus bas.
- **Block in** : tomber sur la défense d'un lit, s'enfermer, puis creuser jusqu'au lit. Chrono dès
  le premier bloc. Le temps ne compte pour le classement que si le joueur s'est enfermé : une fois,
  les quatre côtés à ses pieds et à sa tête fermés, dont au moins un bloc à lui (sinon casser le lit
  au plus vite, sans bloc, serait premier). Sans ça, « Not counted ».
  Le dernier niveau, **RBW defense** (ta demande du 27/11), se joue sur ta map « Block In Practice
  RBW » (`block-in.rbw` dans `config.yml` : le monde, le pied `lit` et la tête `tete` du lit rouge,
  la zone) : la map est copiée une fois à côté de l'île, le lit et sa défense (end stone, verre
  rouge) sont lus sur la map et remis à chaque essai, l'anneau de verre et les départs tournés vers
  ce lit. Sans la map, ce niveau se joue sur l'île.
- **Fast defense** : couvrir son lit le plus vite possible, avec les défenses du propriétaire. La
  défense à construire se montre 3 secondes au premier essai de chaque défense ; les essais
  suivants partent tout de suite, le chrono au premier bloc.
  Ranked : end stone (le dessus du lit, deux rangées de chaque côté, un bloc à chaque bout) puis
  du verre par-dessus, les rangées du bord restant nues (26 blocs). Duo : celle de la map « Defense
  Claude » du propriétaire, le lit pointé vers le joueur, end stone autour du lit et dessus, avec
  un bloc de plus derrière la tête, puis de la laine sur le tout (35 blocs ; c'est aussi la défense
  du Clutch Scenario). Chrono.
- **Block extend**, sur ta map Double Block Ladder (`block-extend` dans `config.yml`, ta demande du
  28/11 au soir, à la place des trois niveaux sur BlockClutchExtend) : le joueur part un bloc
  derrière le bord d'une fosse, figé jusqu'au coup (il peut regarder autour), devant RagoBot, un
  zombie immobile ; une seconde après, RagoBot le frappe, toujours de la même façon, droit en
  arrière au-dessus de la fosse ; il se sauve en double extend, laine et échelles : une demi-seconde
  debout sur ses blocs (ou accroché à son échelle), au-dessus du sol, et c'est sauvé. Cinq niveaux à
  la teinture verte, les noms des panneaux de la map (Very Easy à Impossible) : le coup a le
  Knockback I au premier, comme un kb stick, puis un de plus à chaque niveau (`niveaux-knockback`,
  tes demandes du 28/11 dans la nuit). Le sol de la fosse touché : retour au départ, nouveau coup une
  seconde après. Série de saves par niveau.
- **Extend practice** : les sauts du Clutch Training de Flarefin, un vide trop long pour sauter
  entre deux pads de quartz : on court, on saute et on extend sa laine en l'air (double extend
  5+1 et 6+0 avec 2 blocs au plus, triple extend 6+1 et 7+0, sauts en descente 7-1 et 7-2 avec
  3). Mode **Chain** : dix pads à la suite avec tous les sauts entre eux, sans arrêt ni
  téléportation d'un saut à l'autre, au chrono. Des échelles viennent avec la laine (un réglage
  les retire) ; elles ne comptent pas dans les blocs du saut, une échelle sur le côté du pad
  rattrape un saut trop court.
- **Timed bridge** (`bridge-chrono`) : bridger d'un pad blanc jusqu'au pad vert, au chrono, avec
  n'importe quelle technique (speed bridge, ninja, breezily, god bridge, telly...) : 16, 32 ou 64
  blocs de vide, en ligne droite ou en diagonale (de coin à coin, la même distance), à plat ou en
  montée (le pad vert plus haut d'un quart de la distance : 4, 8 ou 16 blocs). Le chrono part au
  premier bloc posé et s'arrête au premier pas sur le pad vert (sa ligne d'or) ; les blocs ne se
  posent qu'entre les deux pads, et un essai a 3 secondes par bloc de distance au plus. La fin dit
  le temps, les blocs posés et les blocs par seconde. Laine et sandstone, sans fin. La distance se
  choisit dans la ligne du mode des réglages, la diagonale et la montée sont deux réglages oui/non.
  Le réglage « Turn » (Block Aim Practice, étape 7) donne un pont avec un virage : vers l'ouest
  jusqu'à la moitié de la distance, puis à droite (vers le nord) jusqu'au pad vert, à plat ; il
  enlève la diagonale et la montée, qui l'enlèvent à leur tour (le virage à droite et sa place à
  mi-chemin sont à confirmer). Les quinze parcours sont côte à côte dans l'arène, à moins de 64
  blocs du centre, chacun avec son record (`/records` les montre en trois rangées : à plat, en
  montée, avec un virage). Pour en faire un défi du jour : `bridge-chrono.16`, `.32` ou `.64`
  (droit et à plat) dans `defi-du-jour.epreuves`.
- **Ladder practice** : le block-ladder clutch de la map de lavy. Le joueur saute d'une
  plateforme de 4 à 24 blocs et, en tombant, pose une laine sur le pad de pierre et une échelle
  sur son côté, puis tombe dans l'échelle. De haut la chute va vite : l'échelle posée au dernier
  moment arrive au serveur juste après l'atterrissage, alors l'atterrissage est jugé 5 ticks plus
  tard, échelle comprise, au lieu de renvoyer le joueur tout de suite. Série.
- **Pearl practice** (retiré des menus le 23/11, ta demande : il n'est plus ouvert, ses records restent dans les données, hors de `/records` et du mur ; son code reste, débranché. Ce qui suit le décrit tel qu'il était) : en boucle sur les maps de Bed Wars, rien à choisir : chaque essai sur la
  map suivante de `pearl.cartes` (`config.yml`) que le serveur a (son monde dans le dossier des
  mondes, avec le `bedwars.yml` du plugin Bed Wars), à un autre endroit, dans une autre direction.
  De chaque map, le côté d'une équipe est copié une fois : sa base, ses îles aux diamants et le
  milieu (de trois côtés tirés à chaque démarrage, celui qui a le plus de genres de situations).
  Les situations viennent de la forme des îles (`MapFinder`) :
  une perle d'une île à l'autre (6 à 45 blocs de vide), un coup qui envoie dans le vide puis une
  perle pour revenir, et surtout le pearl block clutch : sur un bloc de pont à 10-14 blocs d'une
  île et 3-5 blocs sous son sol, un coup envoie le joueur dans le vide, il lance sa perle contre le
  flanc de l'île et pose aussitôt des blocs sous lui contre le mur. La boucle alterne perle,
  clutch, save, clutch ; les niveaux Pearls, Saves et Pearl clutches ne jouent qu'un genre. Une
  perle et un stack de laine par essai ; les blocs seulement après la perle, et jamais plus de
  16 blocs sous l'île la plus basse, comme sur Hypixel. L'essai compte quand le joueur tient
  debout sur l'île visée (ou sur ses blocs contre elle). Série. La zone garde une map à la fois :
  à chaque changement, ses blocs sont écrits directement dans les chunks (`FastBlocks`, une dizaine
  de ms au lieu de 2 à 3 s de lag), éclairés à fond, sans coffre rempli ni panneau écrit ; un chunk
  que personne ne voit (le joueur arrive du lobby, ou le bout d'une grande map) est chargé d'abord,
  sinon le serveur donne son chunk vide et les blocs se perdent. Chaque tour de la boucle passe par
  toutes les maps dans un nouvel ordre, jamais deux fois la même à la suite : une map ne revient pas
  toujours avec le même genre de situation. Sans aucune des maps, des îles simples du plugin.
- **Fireball practice** (retiré des menus le 23/11, ta demande : il n'est plus ouvert, ses records restent dans les données, hors de `/records` et du mur ; son code reste, débranché. Ce qui suit le décrit tel qu'il était) : en boucle comme le pearl practice, sur les mêmes maps (`pearl.cartes`,
  la même partie copiée), rien à choisir : chaque essai sur une autre map, à un autre endroit, dans
  une autre direction. Les situations viennent des ponts entre les îles (`MapFinder`), celles d'une
  vraie partie : le pont du joueur vers une île est cassé (7 à 9 blocs de vide), un fireball jump
  par-dessus ; la même chose avec un rusher qui arrive derrière lui en courant ; son pont finit 3 ou
  4 blocs sous une île, contre son flanc, un fireball jump pour monter dessus ; un ennemi qui bridge
  vers l'île du joueur, qui court sur un pont déjà fait jusqu'à elle, ou qui bridge entre deux autres
  îles à côté de lui (le joueur, sorti sur son propre pont, à 22 blocs au plus) : trois boules de feu
  pour le faire tomber dans le vide (ou casser la laine sous lui) avant qu'il arrive (il part trois
  quarts de seconde après le début, le temps de le voir), l'essai raté s'il arrive ou s'il n'en
  reste plus ; et, sur son pont vers une île, un ennemi qui lui lance trois boules de feu
  depuis cette île : les renvoyer à l'épée avant qu'elles le touchent. Les ennemis sont des bots
  (zombies en cuir) qui bridgent (un bloc tous les 6 ticks), courent et lancent comme des joueurs, et
  le souffle d'une boule de feu les pousse comme un joueur. La boucle alterne saut, bridger, renvoi,
  montée, rusher, fuite et côté ; les niveaux Fireball jumps, Knock them off et Send them back ne
  jouent que leurs genres. Une boule de feu par saut, trois pour faire tomber, une épée en bois pour
  renvoyer, pas de blocs. Série. Sans aucune des maps, quatre îles simples du plugin, avec tous les
  genres.
- **Bow training** (`bow-training`) : sur une vraie map de Bed Wars, la base rouge et le nord du
  milieu d'Archway copiés une fois (`bow-training` dans `config.yml` : le monde, la zone, le départ
  du joueur et les ponts des bots). Le joueur est sur le devant de sa base avec un arc (Infinity,
  Power I en réglage) ; des bots bridgent du milieu vers sa base, une laine à chaque pas, comme un
  rusher. Une flèche pousse le bot à l'opposé du tireur : il faut le prendre de côté pour le faire
  tomber de son pont, c'est un kill, et un nouveau bot repart sur ce pont reconstruit à neuf. Un bot
  qui arrive à la base termine l'essai ; le score est le nombre de kills. La barre de côté montre
  les touches, la précision et le tir le plus long. Réglages : la vitesse des bots (2,6 à 5 blocs
  par seconde) et combien viennent à la fois (1 à 3). Sans le monde, des plateformes aux mêmes
  endroits.
- **Hypixel Bow Practice** (`bow-practice`, ta demande du 27/11) : sur ta map BowPractice
  (`bow-practice` dans `config.yml` : le monde, le centre, la zone, et pour chaque niveau le départ
  du joueur et le premier et le dernier bloc du pont). Un zombie avance sur un pont de laine
  au-dessus du vide ; la première flèche le fait tomber (elle ne compte pas), puis il faut le
  toucher 2 fois en l'air avant qu'il meure dans le vide : une victoire. Il gagne s'il arrive au
  bout de son pont, ou s'il meurt sans ses deux touches. Arc Infinity et Power IV ; le joueur reste
  dans un carré de 5 sur 5 autour de son départ. Trois niveaux (les teintures) : Level 1 un pont
  droit, Level 2 un pont en diagonale, Level 3 un pont en hauteur. Un nouveau zombie aussitôt,
  avec le son d'une victoire ou d'une défaite ; le score est la série de victoires. Sans la map,
  trois plateformes du plugin.
- **Block Pattern Practice** (`block-pattern-practice`, ta demande du 27/11) : les techniques de ta
  vidéo Block Method, un niveau chacune (les teintures), les dix premières pour commencer
  (`BlockPatterns`) : #1 Block in front, #2 Pillar, #3 Hook, #4 T, #5 Arch, #6 Roof, #7 Door,
  #8 Far hook, #9 Window, #10 Tunnel. Sur une île du plugin, RagoBot (un bot d'entraînement avec ta
  tête, déplacé avec la physique d'un joueur par `PatternBot`) attend un peu puis court vers le
  joueur par le chemin de la technique : il saute un bloc qui a de la place au-dessus, contourne un
  mur qu'il ne peut pas sauter, et casse ce qui ferme le tunnel du #10. Le joueur pose les blocs de
  la technique (de la poussière bleue les montre tant qu'ils manquent ; laine bleu clair, épée en
  pierre, cisailles), puis touche RagoBot en premier : réussi, le temps va sur le tableau de la
  technique. RagoBot touche le joueur en premier (seulement ce qu'il voit, à 3 blocs), le temps
  passe (15 secondes) ou le joueur tombe : la même technique recommence. Réglages : « Next technique
  on success » (activé : la technique suivante vient seule après une réussite) et « Show the
  pattern » (la poussière). Les formes et les chemins sont lus dans la vidéo, à régler avec toi en
  jeu.
- **Aim trainer** : une cible de la taille d'un joueur qui strafe, saute ou tourne autour ; 30
  secondes, les coups qui touchent et la précision. Chaque seconde où le viseur reste sur la
  cible (12 ticks sur 20) ou la touche donne de l'XP, avec un son qui monte avec la série (et un
  carillon toutes les 5 secondes d'affilée) ; une seconde à côté ne donne rien. Le niveau de la
  barre d'XP montre l'XP de l'essai, la barre le temps qui reste. À la fin, le joueur reçoit
  cette XP en XP Network, plus 1 pour 10 coups (`aim-trainer` dans `config.yml`), et voit le top 5
  de la variante. `/aimtop [strafe|jump|circle]` montre le top de partout.
- **Find your sensitivity** (étape 7) : **retiré des menus** (ta demande du 22/11, 19h51 : « Find
  your sensivity supprime ») : RagoPractice ne l'ouvre plus, sa rangée de zones reste réservée et
  son code reste dans le dépôt, débranché. Ce qu'il faisait (le protocole de la proposition) : le joueur donne la
  sensibilité de ses options (Options > Controls > Mouse Settings) avec le comparateur (pas de 1
  ou de 10, 100 % par défaut comme dans le jeu), puis joue la même série à cette sensibilité et à
  deux autres autour : une qui tourne 20 % moins vite et une 20 % plus vite, sur la courbe du
  client 1.8.9 (100 % donne 88 % et 110 %). Une série : 12 flicks de 35 à 120° de part et d'autre
  du viseur et 4 demi-tours (une cible derrière), chacun fini par un clic sur la cible (3 secondes
  au plus), puis 20 secondes à suivre une cible qui strafe comme celle de l'aim trainer. Le
  joueur reste sur son bloc (des barrières autour), donc chaque cible est aussi loin (6 blocs).
  À la fin : chaque série (temps jusqu'à la cible, dépassements, arrêts avant la cible,
  corrections, suivi), la plus précise (le meilleur total des rangs sur ces quatre mesures), le
  sens à prendre (plus de dépassements : plus bas ; plus d'arrêts avant : plus haut), et que cela
  ne vaut que pour cette souris à son DPI, le ping pouvant le décaler. Rien n'est gardé : ni
  record, ni historique. Toutes ces valeurs sont des valeurs de départ, à confirmer.
- **Block aim** (`block-aim`, plan 6.4, le placement sur cible de la proposition de l'étape 7) :
  une île de 4 sur 3 avec un lit au milieu et un pont de laine de 3 blocs qui en sort. Une face
  s'allume (de la poussière verte dessus) : sous les pieds au bout du pont (il faut s'avancer au
  bord, shift tenu), sur le côté du pont, ou sur le lit à couvrir (dessus, ses côtés, ses bouts ;
  shift tenu pour poser contre le lit, comme sur Hypixel). Le joueur y pose un bloc le plus vite
  possible ; le bloc part aussitôt et la face suivante s'allume, à 4,5 blocs au plus de la
  précédente, jamais la même. Comme les hauteurs de Ladder practice, 5 niveaux de plus en plus
  rapides (3 s, 2,5 s, 2 s, 1,5 s puis 1 s par cible), chacun son record : chaque cible posée à
  temps ajoute un à la série, une cible pas posée à temps ou une chute la finit. La première cible
  d'un essai attend : elle lance la série quand le joueur est prêt. Le temps moyen par cible et les
  blocs posés ailleurs sont comptés et montrés (un bloc posé ailleurs part aussi, il ne finit pas
  la série). Toutes ces valeurs sont des valeurs de départ, à confirmer.
- **Combo bot** (retiré des menus le 22/11, ta demande « le combo bot on le supprime » : il n'est plus
  ouvert, ses records restent dans les données, hors de `/records` et du mur ; son combat, `ComboAi`,
  servira à RagoBot. Ce qui suit décrit l'entraînement tel qu'il était) : une IA qui se bat comme un joueur 1.8 (`ComboAi`), sans dégâts ; le plus long
  combo. Elle sprinte vers le joueur, strafe une fois proche, clique à son CPS avec sa précision et
  sa reach (mesurée jusqu'à la hitbox), et ses coups poussent comme ceux d'un joueur (un coup en
  sprint pousse plus loin). Après un coup elle peut w-tap, touchée au sol elle peut jump reset, et
  elle vise là où le joueur était il y a quelques ticks (son temps de réaction). Quatre niveaux :
  Easy (5 CPS, 2,7 de reach, pas de sprint), Normal (8 CPS, 2,9), Hard (11 CPS, 3,0), Expert
  (14 CPS, 3,0, w-tap et jump reset presque à chaque fois). Le réglage « Bot hits back » le rend
  passif, pour travailler un combo seul. Le zombie ne marche pas lui-même (lenteur) : le jeu le
  déplace chaque tick avec la physique d'un joueur. Le scoreboard compte aussi les coups de chacun
  et le plus long combo du bot. Sur les arènes du boxing : le joueur sur le premier bloc de
  diamant, le bot 8 blocs devant lui.
- **KB displace contre un bot** (retiré des menus le 23/11, ta demande : il n'est plus ouvert, ses records restent dans les données, hors de `/records` et du mur ; son code reste, débranché. Ce qui suit le décrit tel qu'il était) : le même pont (celui de la map KbDisplace quand le serveur l'a),
  le joueur sur le bloc d'or, le bot à la place du défenseur, dans le creux. Après chaque coup
  on revient tout de suite au départ, pour reprendre de l'élan, jusqu'à ce que le bot tombe ; seul
  un coup depuis le pont, de face, compte, et son recul part dans l'axe du pont : seul le coup de
  tête envoie le bot sur le côté. Le score est le temps, et le scoreboard compte les essais.
- **Block edit**, comme sur la map Block Edit Practice du propriétaire : une cage de blocs barrière (invisibles ; de verre jusqu'au 27/11, demande du propriétaire), un mur
  de laine rouge de 5 sur 3, et derrière, un bot dans une petite pièce en bois. Casser un bloc du
  mur, frapper le bot par le trou, remettre le bloc avant qu'il ne frappe. Le bot frappe comme un
  joueur, à 3 blocs, une fois qu'il a vu le trou pendant son temps de réaction ; la hotbar règle
  sa vitesse (500, 350 ou 200 ms). Chaque edit propre ajoute à la série, un coup du bot la finit ;
  un record par vitesse. Le défi du jour du block edit se joue à la vitesse par défaut (350 ms) :
  [PLAY] la donne, et une autre vitesse ne compte pas pour le défi. La station est construite par
  le plugin, la map n'est pas copiée.

## L'arène de block placement

Ouverte à tous : on entre et on sort quand on veut, avec une épée en bois, deux stacks de laine
à sa couleur (qui ne s'épuisent jamais) et des cisailles, et Résistance V à chaque vie : les
coups font reculer mais n'enlèvent pas de vie, on gagne en faisant tomber les autres dans le vide. Elle
se joue sur l'arène du propriétaire (`block-fight-arena.cartes` dans `config.yml`, le monde
`Arena`) : l'arène verte dans ses murs de barrières, copiée une fois. On arrive n'importe où sur
l'herbe ; le bloc de slime du cube noir, dans le coin, projette celui qui monte dessus 3 blocs en
haut et 2 devant lui (là où il regarde), pour sortir du trou. Le bloc d'or du milieu ne sert que de
repère : il n'est pas copié. Sans ce monde, une grande plateforme et quatre îles au-dessus du vide.
On revient tout de suite après une chute. Les blocs posés se fissurent de plus en plus
(les fissures d'un bloc qu'on casse) et se cassent au bout de 15 secondes, avec le bruit et les
éclats d'un bloc cassé. Les kills comptent dans les stats du mode.

**Arena Free** (`free-ffa`) se joue dans la même arène du propriétaire, avec son slime, pour un
FFA de combat pour s'entraîner : une épée en fer, rien d'autre, sans armure, et Résistance V à
chaque vie, si bien que personne ne meurt des coups (seul le vide renvoie au départ). `/center`
ramène au centre de l'arène (sur le sol le plus près du milieu où l'on tient debout), sauf dans
les 5 secondes qui suivent un coup : ce n'est pas une façon d'échapper à une chute.

## Le bridge fight

Un FFA ouvert à tous, comme l'arène de block placement, en stuff de Ranked Bedwars (armure de fer
Protection II, épée en bois, pommes d'or : les coups de la plateforme du milieu font moins mal),
sans poser de bloc. Les coups ne font que repousser (Résistance V,
aucun dégât : on fait tomber les autres dans le vide), sauf sur la **plateforme du milieu**, celle
dont le milieu est le plus près du `centre` de l'arène (sur la map, le H rouge et jaune au sud de la
cabine du milieu), où les coups font de vrais dégâts ; un kill sur cette plateforme remet le tueur
à fond de vie. En changeant de plateforme, un message dit
laquelle des deux règles s'applique. Sans la map, pas de plateforme du milieu : Résistance partout. Il se joue sur la map du
propriétaire (`bridge-fight.cartes` dans `config.yml`, le monde `Bridge Fight Plateform`) : son
étage du bas, copié une fois, avec ses cinq plateformes (deux bleu et jaune, deux noir et vert, le
H rouge et jaune) et les trois portails entre elles. Les plateformes sont ses sols de laine ou
d'argile à la hauteur du `centre` ; un portail, c'est la cabine autour d'une lanterne aquatique
posée au sol (7 sur 7, 9 de haut) : ce sont les trois îlots de l'arène, en ligne au centre. Un
clic sur un portail (clic droit en le visant, ou clic gauche sur un de ses blocs) fait juste
passer d'un îlot à l'autre, du côté où l'on regarde, sur la lanterne de l'îlot suivant : de celui
du milieu à celui de gauche ou de droite, et de ceux-ci au milieu. Pas de portail pendant un
combat. Les barrières de la map ne
sont pas copiées : celui qui tombe tombe dans le vide. Sans ce monde, quatre plateformes de laine
côte à côte au-dessus du vide (bleu et jaune, rouge et blanc, orange et noir, vert et vert clair) :
un pont relie chaque bout de plateforme à un petit carré, et une passerelle le long de chaque bout
relie les carrés, donc on passe d'une plateforme à l'autre à pied.

La plateforme d'un joueur suit l'endroit où il est (sauf dans une cabine, entre deux plateformes) ;
la boussole emmène sur n'importe laquelle (pas pendant un combat). En arrivant, on apparaît dans la
cabine la plus proche de sa plateforme (la petite île blanche en quartz), sur sa lanterne au milieu
du losange de quartz, face à la plateforme ; l'armure prend la couleur du bout de la plateforme côté
cabine. Après une mort ou une chute, on revient tout de suite dans la cabine de la plateforme où
l'on était, sur sa lanterne (sans la map : sur la plateforme, au bout le plus éloigné des autres
joueurs). Les cabines sont les spawns : on n'y frappe personne, et on ne frappe pas depuis une
cabine. Trois secondes sans dégâts ni recul au retour, sauf si on frappe le premier. Les kills comptent dans les stats du mode. La sidebar montre le **top 3 des
kills** de la partie en cours (les joueurs présents), et un **classement des kills** flotte
au-dessus de l'îlot du milieu, 12,5 blocs au-dessus de son sol, au-dessus du toit de sa cabine, vu
de toutes les plateformes : « TOP KILLS », puis les 10 joueurs qui ont le plus de kills à vie dans
le mode (les stats du lobby, relues toutes les 5 secondes).

`bridge-fight-1v1` est le vrai 1v1, à part : une seule plateforme (rouge à l'ouest, bleu à l'est)
avec ses carrés et ses ponts, une épée en bois, des pommes d'or et l'armure en fer avec Protection
II (`bridge-fight.protection-1v1`, 0 pour aucune), le tout incassable, aucun bloc. Une mort ou une chute donne le point à
l'autre (un son de victoire pour qui gagne la manche, un autre pour qui la perd) ; le premier à `points-pour-gagner.bridge-fight` (5) gagne.
`bridge-fight-2v2` est le même en 2v2 (avec la même épée en bois) : chaque équipe côte à côte sur son carré, le point quand
toute l'équipe d'en face est tombée ou morte.

Depuis le 29/11 (ta demande : « Supprimer LE MOD BRIDGE FIGHT dans Duel »), les deux sont cachés
(`cache: true` dans le `config.yml` du lobby) : plus dans les Duels, ni dans `/duel`, ni sur le site ;
leurs stats restent. Le Ranked Bridge Fight 1v1 est retiré aussi (« Oui enleve le aussi ») : plus
dans Ranked ni dans les classements ELO ; l'éditeur de kits ne montre plus aucun kit de Bridge fight.
`bridge-fight-1v1` reste enregistré par RagoPractice, pour que les zones des modes d'après ne bougent
pas.

## FUN PRACTICE (plan 6.1)

Trois modes dans la catégorie FUN PRACTICE du lobby (son PNJ Fun Practice, sur un bloc de quartz,
au point `prive` où était le PNJ Private game : ta demande du 22/11) : le Fireball Fight à trois,
chacun pour soi, le Snowball Spleef et le Parkour Duel en 1v1. Aucun dégât dans les trois. Au
Snowball Spleef, le premier qui tombe donne le point à l'autre, comme au sumo ; au Fireball Fight,
le dernier sur la plateforme gagne la manche ; au Parkour Duel, une chute ramène au dernier
checkpoint. Les valeurs de départ ci-dessous sont **à régler avec le propriétaire**.

- **Fireball Fight** (`fireball-knockback`, pas le Fireball fight des duels avec ses lits) : trois
  joueurs en même temps, chacun pour soi (rouge, bleu, vert ; une party de trois ou trois joueurs
  de la file), sur une grande plateforme ronde de quartz au-dessus du vide (`rayon` 20, 10 avant
  ta demande du 22/11 « agrandi beaucoup la plateforme » : à confirmer), chacun à mi-chemin du
  bord, à un tiers de tour des autres, tourné vers le milieu. Des fireballs (clic droit, une toutes
  les demi-secondes ; `fireballs` 0 : autant qu'on veut, la pile reste pleine) qui poussent les
  autres plus fort qu'en Bed Wars (`recul-horizontal` 1,5 et `recul-vertical` 1,2 fois), le saut
  sur sa propre fireball restant celui de Bed Wars. Le **double saut** dès le départ (sauter deux
  fois en l'air, à la place de la plume) : le saut de la plume du lobby, une fois toutes les
  `souffle-secondes` (3), la barre d'expérience montrant quand il revient. De la laine de sa
  couleur qui ne s'épuise jamais ; chaque bloc posé se fissure et part au bout de
  `blocs-secondes` (3, « despawn très vite » : à confirmer). Aucune frappe : ni poussée, ni dégât.
  Les maps du propriétaire pourront aller dans `fireball-knockback.cartes` (comme celles du sumo,
  avec un départ pour chacun des trois) ; sans map, la plateforme du plugin.
  Dans d'autres tailles aussi, en un seul objet du menu (ta demande du 28/11, « Oui 1v1 1v1v1 ou
  meme 1v1v1v1 et meme par team quand les joueurs lance en party ») : `fireball-knockback-1v1`,
  `fireball-knockback` (1v1v1), `fireball-knockback-1v1v1v1` (quatrième couleur : jaune),
  `fireball-knockback-2v2` et `fireball-knockback-3v3` (les joueurs d'une équipe côte à côte au
  départ, la dernière équipe sur la plateforme gagne la manche ; la fireball d'un coéquipier pousse
  comme en Bed Wars). Mêmes réglages, même plateforme ou mêmes maps (quatre départs pour le
  1v1v1v1), dans les mêmes arènes. En party : la taille cliquée si elle prend la party,
  sinon la plus petite qui la prend (2 : le 1v1, 3 : le 1v1v1, 4 : le 1v1v1v1 ou le 2v2, 5 ou 6 :
  le 3v3) ; une party de 3 qui clique le 2v2 ou le 3v3 joue le 1v1v1, pas 2 contre 1 (ta réponse
  du 28/11 dans la nuit).
- **Snowball Spleef** (`snowball-spleef`) : deux sols de neige au-dessus du vide, l'un sous
  l'autre (`etages` 2, `ecart-etages` 9 blocs entre eux, 6 avant ta demande du 22/11 à 19h55 ;
  `rayon` 18, à confirmer : ton choix du 22/11, « agrandi la map, fait 2 étages »), une pelle en
  diamant Efficacité V qui casse la neige d'un coup, et `boules-par-bloc` (1) boule de neige par
  bloc cassé. Une boule casse toujours le bloc de neige où elle tombe (ta demande du 23/11, « 100%
  du temps ») : le serveur suit son chemin bloc par bloc, même un coin ou une arête qu'elle frôle
  (avant, il regardait tous les dixièmes de bloc et pouvait passer à côté d'un coin). Sous les deux
  étages, un troisième plus étroit et plus proche (ta demande du 23/11, « plus petit (étroit) et
  moins bas (4-5 blocks) ») : `etage-etroit-ecart` 5 blocs sous le deuxième, `etage-etroit-rayon`
  9 (la moitié des autres, à confirmer ; 0 pour ne pas l'avoir) ; le départ de chacun, à 9 blocs du
  milieu, est au-dessus de son bord. Pas de coups à la main ; une boule qui
  touche un joueur le pousse comme dans Minecraft, sans dégât, et ne casse pas de neige là.
  Personne ne casse la neige d'un étage au-dessus de lui (ni à la pelle, ni avec une boule) ; à
  9 blocs, l'étage du haut est de toute façon hors de portée depuis celui du bas (en 1.8, la
  portée est de 4,5 blocs depuis les yeux, à 1,62 au-dessus des pieds, 1,25 de plus en haut d'un
  saut : jusqu'à 8,37 blocs au-dessus du sol du bas). Tomber sous le dernier étage fait perdre la
  manche (le troisième, étroit, est le dernier) ; les étages sont remis à neuf à chaque manche.
- **Parkour Duel** (`parkour-duel`, ton choix du 22/11, « dans une map stylée ») : une course sur un
  parcours du plugin (`ParkourCourse`), le même pour les deux, chacun sur sa piste (rouge et bleue,
  côte à côte, 10 blocs l'une de l'autre). Cinq sections à thème : des piliers de quartz, un
  escalier de verre bleu clair qui monte, un zigzag de prismarine et un saut de trois blocs au
  bout, des lanternes aquatiques qui descendent et remontent, une ligne d'or jusqu'à l'arrivée
  (de l'or, un bloc de diamant au milieu, sous une arche d'or et de glowstone). Quatre checkpoints
  entre les sections (une lanterne sous une plaque d'or, bordée de la couleur de la piste) : une
  chute ramène au dernier atteint. Le premier sur l'arrivée gagne la manche. Aucun kit, aucun coup,
  aucun dégât de chute. Chaque saut a été essayé avec la physique de Minecraft 1.8
  (prismarine-physics) : trois blocs de vide au plus (deux en montant d'un bloc).

Les trois : `points-pour-gagner` 1 (de 1 à 10). Des réglages faux sont signalés au démarrage, et le
mode joue alors avec les valeurs de départ.

## Red Rover (plan 6.5, solution 1)

Trois joueurs, une party de trois ou trois joueurs de la file, en 1v1 chacun leur tour ; celui
qui attend regarde le 1v1 en spectateur. Chaque 1v1 est une manche de son mode, avec une seconde de
décompte entre deux, et le suivant repart sur la map telle qu'elle a été construite. Les quatre
modes sont un seul item, **Red Rover**, dans Duels :

- **Red Rover Sumo** (`red-rover-sumo`) : sur la plateforme du sumo (ses maps `sumo.cartes`, ou
  une plateforme du rayon `sumo.rayon`), recul seul, le premier qui tombe perd le 1v1 ;
- **Red Rover Block Edit** (`red-rover-block-edit`) : le block edit en duel, au mur de laine ; un
  edit propre (ouvrir, toucher, refermer avant d'être touché) gagne le 1v1 ;
- **Red Rover Block Placement** (`red-rover-block-placement`) : le block placement en duel, sur ses
  maps `block-fight.cartes` (ou les deux plateformes du plugin) ; un coup +1, une chute dans le
  vide +10, le premier à `points-par-1v1-block-placement` (10) gagne le 1v1 ;
- **Red Rover Top Bridge** (`red-rover-top-bridge`), joué par RagoBedwars (voir son README) : sur
  le top bridge des maps de Top Bridge, des manches d'une vie, le premier à
  `points-par-1v1-top-bridge` manches (1) gagne le 1v1.

À la fin de la partie, tous lisent le **top 3** (ta demande du 22/11) : « 1st - Alice - 3 1v1 won »,
puis 2nd et 3rd, colorés comme les meilleurs tueurs de la fin d'une partie de Bed Wars. Le gagnant
de la partie est premier ; puis le classement va aux 1v1 gagnés ; à égalité, un joueur encore là
passe avant un joueur sorti, le dernier sorti avant ceux sortis plus tôt, sinon l'ordre du début
(`RedRoverRotation.top`, le même pour les quatre Red Rovers).

Block Edit et Block Placement sont les duels `BlockEditDuel` et `BlockFight` joués en Red Rover
(`Duel.asRedRover`) : chaque joueur est un camp à lui, les deux qui se battent ont une place dans le
1v1 (rouge, bleu), et `RedRoverTurns` tient les tours pour les trois modes du practice. Qui
affronte qui (`RedRoverRotation`) et les réglages sont dans `rago-game-model`, partagés avec
RagoBedwars. Les kits sont ceux du block edit, du block placement 1v1 et de Top Bridge 1v1, comme
chaque joueur les a rangés (`kit-de:` dans le lobby). Les réglages, dans `red-rover:`, valent pour
les quatre (RagoBedwars les lit dans ce config.yml) et sont des valeurs de départ **à régler avec
le propriétaire** :

- `variante` : `points` (le premier à `points-pour-gagner` 1v1 gagnés, 3, gagne la partie) ou
  `elimination` (le perdant d'un 1v1 est éliminé, le dernier en jeu gagne) ;
- `reste` (aux points) : qui reste pour le 1v1 suivant, `gagnant` ou `perdant` ; il affronte
  celui qui attendait, l'autre attend à son tour ;
- `secondes-par-1v1` (90, comme les events ; 0 : sans limite) : au bout de ce temps, celui qui a
  porté le plus de coups gagne le 1v1 ;
- `points-par-1v1-block-placement` (10, de 1 à 500 ; le duel se joue à 100) : les points qui
  gagnent un 1v1 de Red Rover Block Placement (choisi par le propriétaire) ;
- `points-par-1v1-top-bridge` (1, de 1 à 5 ; Top Bridge se joue à 5) : les manches d'une vie qui
  gagnent un 1v1 de Red Rover Top Bridge (choisi par le propriétaire).

Celui qui quitte la partie est éliminé (une défaite) ; le dernier en jeu gagne. Si c'était un des
deux combattants, celui qui attendait entre aussitôt contre l'autre.

## Les events (/host)

Comme sur Minemen, un joueur PREMIUM (`rago.perk.host`) lance un event pour tout le serveur avec
`/host` : un menu avec Sumo, Brackets (un tournoi en 1v1 avec épée et armure) et Last Man
Standing (tout le monde en même temps, le dernier debout gagne), ou directement
`/host sumo|brackets|lms`. Tout le serveur est prévenu dans le chat toutes les 20 secondes
(demande du propriétaire, 21/11), jusqu'au lancement : un message centré entre deux lignes
(« SUMO EVENT », « Hosted by … », l'event en une ligne, « Starts in 40s • 3/40 players ») et un
**[CLICK TO JOIN]** vert ; tout le message lance `/join`. Ses inscrits lisent « You are in! » à la
place du bouton. S'inscrire ne téléporte pas : le joueur continue sa partie ou son entraînement,
reste dans son mode Practice et garde son inscription. Au lobby, une poudre rouge prend le
dernier slot de sa barre (à la place du profil) tant que l'event attend : « Leave the event » le
désinscrit, et pour l'hôte « Cancel the event » l'annule (`/event leave` et `/event cancel` font
pareil). Après `attente-secondes`, l'event commence dès
qu'il a `joueurs-min` inscrits, en partie ou non : les inscrits encore en partie la quittent comme
avec `/spawn` (un abandon s'ils jouent, avec ses suites habituelles : après une partie classée, la
file classée leur est fermée `file.abandon-classe-minutes` du lobby), puis tous y vont ensemble. Il attend ses joueurs 10 secondes au plus sur
la plateforme, puis au Sumo et aux Brackets, un 1v1 à la fois pendant
que les autres regardent, par manches (un joueur sans adversaire passe), 90 secondes au plus par
combat (celui qui a touché le plus passe). Le gagnant est annoncé à tout le serveur et gagne
`xp-gagnant` XP Network, chaque autre joueur `xp-participation`. Un event à la fois, une pause
entre deux, et un délai pour chaque hôte (le staff n'attend pas). `/event` dit où en est l'event,
`/event leave` le quitte (avant le lancement : l'inscription ; pendant : comme `/spawn`),
`/event cancel` l'annule, avant ou après le lancement (son hôte ou le staff). Un event d'un
joueur attend tant qu'il n'a pas assez d'inscrits ; il tombe si son hôte quitte le serveur sans
autre inscrit.
Les events se jouent sur les maps du sumo, dans les modes cachés `event-sumo`, `event-brackets` et
`event-lms` du lobby. Tout se règle dans `evenements:`.

**Les events automatiques.** Quand personne n'en lance, le serveur en lance lui-même, au nom de
« Rago » : dès qu'il y a `joueurs-lobby` joueurs hors partie (6 par défaut) et qu'aucun event n'a
eu lieu depuis `minutes` minutes (20), il annonce le suivant de `types` (sumo, brackets, lms, à
tour de rôle) de la même façon, toutes les 20 secondes avec son **[CLICK TO JOIN]**. Les joueurs
s'y inscrivent comme à un event lancé par un joueur, et il commence de la même façon à la fin de
`attente-secondes` ; sans `joueurs-min` inscrits à ce moment, il tombe (sans un mot
si personne ne s'était inscrit). Tant que personne ne s'y est inscrit, un joueur PREMIUM peut
lancer le sien à sa place. Dans `evenements.automatiques` (`actif: false` les coupe ;
sans la section, ils tournent avec ces réglages).

## Les arènes

Les parties se jouent dans un monde vide (`arenes`, créé s'il n'existe pas). Chaque mode a sa
rangée, chaque partie sa zone, à `espacement` blocs (200) de la suivante : deux parties ne se
voient jamais. Une zone est construite la première fois qu'elle sert, puis réutilisée ; chaque
manche la remet comme elle était construite. Au-delà de `arenes-max` parties à la fois, les
joueurs gardent leur place dans la file. Un nouveau mode prend la rangée après les autres, pour
que les zones déjà construites ne bougent pas.

## Configuration

`plugins/RagoPractice/config.yml` : le monde des arènes, l'espacement, le nombre maximal de
parties, les points pour gagner de chaque duel, le rayon du sumo et ses maps (`sumo.cartes` :
le monde, le centre de la plateforme, la boîte copiée), la map du block in et le point du mur des
records (`mur-des-records`). L'attack and defense
est dans le plugin bedwars, sur les maps du propriétaire (Bio Hazard).

## Construire et tester

```bash
./gradlew :rago-practice:build
```

Le score des duels, les records, les formes des arènes (les couches d'une défense, le souffle des
boules de feu), les entraînements et la vérification de la configuration ont des tests
unitaires. Un duel sumo complet
est joué par deux bots sur un vrai serveur : voir
[tools/lobby-check](../../tools/lobby-check/README.md).
