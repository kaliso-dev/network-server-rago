# RagoBedwars : les modes Bed Wars

Un plugin Bukkit 1.8.8 qui joue les modes Bed Wars du lobby (`bukkit/rago-lobby`) : **Ranked
Bedwars 1v1, 2v2, 3v3 et 4v4**, **RBW Sky Rise** en solo et en duo (et **Sky Rise Resources**), avec
les règles d'une partie classique d'Hypixel, **First Rush** en solo et en duo (la même partie, sur deux îles voisines), les
**parties privées** d'une party (le lobby choisit le 1v1, 2v2, 3v3 ou 4v4 selon sa taille), et
neuf jeux à part sur des maps de Bed Wars : **Top Bridge**, **Red Rover Top Bridge**, **Attack
and Defense**, **Clutch Scenario**, **Bed Break Simulator**,
**FFA** (dont le Top Bridge FFA), **Lobby Fight** (1v1 et FFA, dans la salle d'attente de la map),
**Invis practice** et **Fast Shop**. Chaque mode a ses maps.

Les parties en équipes sont enregistrées pour `/replay` : le lobby les montre à nouveau dans une
copie libre de leur map (voir le [README du lobby](../rago-lobby/README.md)). Pas les FFA, Fast
Shop, Invis, le Bed Break Simulator ni le Top Bridge d'entraînement d'une party.

Toutes les parties se regardent avec `/spectate` (voir le README du lobby) : le spectateur vole
dans le monde de la partie (pas loin sous son vide), sans rien toucher, pas même un coffre. Il
entend ce que les spectateurs d'une partie entendent (pas le chat d'une équipe), parle avec les
autres spectateurs et les joueurs éliminés (« [SPECTATOR] »), voit le sidebar du joueur qu'il est
venu voir et revient au lobby à la fin, avant les joueurs. Les joueurs lisent l'arrivée de chacun
en rouge et en gras, avec un ding.

**Le ding** (ta demande du 22/11) : chaque manche, point (une capture du CTF) ou partie gagnés le fait sonner pour ceux
qui l'ont gagné, le son de l'orbe d'XP (`ORB_PICKUP`). La victoire garde aussi son son de level up.

## La partie

- Chaque équipe apparaît sur son île, avec une épée en bois et une armure en cuir à sa couleur.
  Compte à rebours de 3 secondes, immobile, puis « Fight! ». Sur une map qui a plus d'îles que la
  partie n'a d'équipes, les équipes prennent des îles éloignées (un duel sur une map à 4 se joue sur
  deux îles opposées, rouge contre vert), et les lits des îles vides sont enlevés.
- **Forges** : chaque île a sa forge de fer et d'or, à la vitesse de sa map comme sur Hypixel
  (débits mesurés sur Hypixel). Un « nœud » de fer donne 30 lingots par minute ; une forge a 1 nœud
  sur les maps lentes, 2 sur les moyennes, 3 sur les rapides, et un de plus sur les maps à 4
  équipes ; le fer tombe 2 lingots à la fois. Ça fait environ 90 fers par minute sur une map
  rapide à 8 îles et 120 sur une map à 4 îles. L'or donne 8 lingots
  par minute, 12 sur les maps de 4 îles ou moins ; au plus 48 fers et 16 ors par terre ; deux fois
  plus vite pendant les 30 premières secondes. Toutes les maps sont rapides, sauf Lighthouse et Lotus (lentes en solo,
  moyennes en duo), comme sur Hypixel (réglable dans `forge:`). La file RBW a des forges plus lentes
  sur toutes ses maps (`forge.modes`, réglable par mode) : 60 fers et 8 ors par minute en 1v1, 90
  fers et 12 ors en 2v2, 3v3 et 4v4, au lieu des 120 d'un 4v4. Sur ses maps à 4 îles, les îles
  des côtés, où personne ne joue, ont aussi leur forge, un item shop et les upgrades pour qui va
  les prendre (`forges-partout:` et `shops-partout:`). Les générateurs de diamant et
  d'émeraude affichent leur tier et le temps avant le prochain objet. Ils passent tier II puis III
  pendant la partie.
- **Split de la forge** : comme sur Hypixel, ce qu'un joueur ramasse à une forge d'île, chaque
  coéquipier qui se tient dans les 5×5 blocs autour d'elle le reçoit aussi, autant chacun
  (`forge.partage-rayon`, 2.5 blocs de chaque côté, 0 pour couper). On attend à côté de la forge
  sans toucher ses objets pendant qu'un coéquipier marche dessus. Toutes les forges d'île
  splittent, celles des îles vides aussi (`forges-partout:`), mais seulement le fer et l'or : pas
  les émeraudes de l'Emerald Forge, comme sur Hypixel. Seul ce que la forge a fait tomber compte :
  un lingot jeté dessus par un joueur ne se copie pas.
- **Événements** (réglables) : Diamond II à 6 min, Emerald II à 12, Diamond III à 18, Emerald III
  à 24, tous les lits détruits à 30, fin de la partie (égalité) à 45. Le scoreboard montre le
  prochain, les équipes (✔ tant que le lit tient, sinon le nombre de joueurs encore en vie), et
  les kills, final kills et lits cassés du joueur.
- **Shop** : le villageois « ITEM SHOP » de chaque île (son nom flotte au-dessus de lui sur deux
  lignes, « ITEM SHOP » et « RIGHT CLICK », comme sur Hypixel, et il regarde droit devant). Le Quick Buy et les sept catégories en
  haut (Blocks, Melee, Armor, Tools, Ranged, Potions, Utility), trois rangées de sept objets, aux
  prix d'Hypixel en solo et en duo. Le Quick Buy est celui que le joueur a copié d'Hypixel
  (`/hypixel import`, ou l'émeraude du livre du lobby), sinon un Quick Buy par défaut. Les objets
  achetés vont dans la case que leur donne le hotbar manager Hypixel du joueur, si elle est libre.
  L'armure achetée reste jusqu'à la fin ; la pioche et la hache montent tier par tier et perdent un
  tier à chaque mort ; les cisailles restent. TNT allumée en la posant, seau d'eau à usage unique.
- **Boules de feu** : lancées au clic droit, comme sur Hypixel (les valeurs de BedWars1058, la copie
  ouverte du Bed Wars d'Hypixel). Leur souffle pousse les joueurs à 3 blocs ou moins : loin de lui
  à l'horizontale (1,0) et vers le haut (0,65 × 1,5), ce qui fait le saut à la boule de feu ; il
  fait 1 cœur, armure ou pas, à celui qui la lance et aux autres équipes, rien à ses coéquipiers.
  Réglable dans `boule-de-feu:`.
- **Elo** : dans un mode classé (Ranked), la barre d'expérience affiche l'elo du joueur dans ce
  mode pendant toute la partie, comme sur les serveurs RBW.
- **Morts** : un coup qui tuerait, une chute dans le vide ou une chute mortelle. Le kill revient au
  dernier joueur qui a frappé dans les 10 secondes, avec le fer, l'or, les diamants et les
  émeraudes du mort. Tant que son lit tient, le joueur revient au bout de 5 secondes (il regarde la
  partie en spectateur en attendant) ; sans lit, c'est un **final kill** et il est éliminé. Le
  message donne le total de final kills du tueur, toutes parties confondues, comme sur Hypixel :
  « vaggww78 was qAbel's final #41,000. FINAL KILL! » (sans total dans une partie privée, qui ne
  compte pas dans les stats).
- **Protection au respawn**, dans tous les modes où l'on revient pendant la partie (d'abord faite
  pour Bed Fight, puis demandée pour les autres modes) : 1,5 seconde, la durée de Minemen, pendant
  laquelle aucun coup d'un ennemi ne fait rien, ni dégât ni recul ; elle est coupée dès que le
  joueur frappe un ennemi.
- **Lits** : on ne casse pas le sien. Casser celui d'une autre équipe l'annonce à tous, avec le
  total de lits cassés du joueur (« Red Bed was destroyed by qAbel's bed #1,250! »), et ses joueurs
  ne reviendront plus.
- **Ce que la map a gardé d'une partie** : une map capturée sur un serveur garde parfois ce qui
  traînait au moment de la capture (les lingots et émeraudes posés sur les forges, les hologrammes
  « ITEM SHOP » ou « Tier I Diamond », des mobs). Tout ça est retiré de chaque copie de la map
  avant la partie : une forge commence vide.
- **Blocs** : on ne casse que les blocs posés pendant la partie (et les lits). Pas de bloc posé à
  moins de 3 blocs d'un spawn, à moins de 2 d'un générateur, ni au-dessus de la hauteur maximale.
  Les explosions (TNT et boules de feu) ne cassent que les blocs posés, jamais le verre
  « blast-proof », l'obsidienne ni les lits ; l'end stone résiste aux boules de feu, pas à la TNT,
  comme sur Hypixel. Pas de tir ami.
- **Équipe éliminée** : quand le dernier joueur d'une équipe sans lit est éliminé, toute la partie
  le lit, comme sur Hypixel : « TEAM ELIMINATED > Red Team has been eliminated! ». Le joueur
  éliminé reçoit **[PLAY AGAIN]** et **[LEAVE]** dans le chat : il repart tout de suite dans la
  file du même mode (`/playagain`) sans attendre la fin, sa victoire ou sa défaite comptant quand
  même à la fin de la partie.
- **Fin** : la dernière équipe en vie gagne. Le résultat va dans les stats du lobby (victoires,
  défaites, ELO du mode classé, kills). Le récap donne le gagnant, puis les trois meilleurs tueurs
  (« 1st Killer », « 2nd Killer », « 3rd Killer », kills et final kills) et les stats du joueur.
  Tout le monde reste 3 secondes dans l'arène (`fin-de-partie-secondes` du config.yml du lobby,
  0 pour repartir tout de suite), le temps de voir les gagnants et leur effet de victoire, avec le
  papier **Play again** et le lit **Leave** dans la barre (et les deux boutons dans le chat) qui
  marchent tout de suite ; puis retour au lobby. Après une égalité, retour immédiat. Taper
  `/spawn` (ou `/l`) pendant la partie, lit debout : retour au lobby, et la partie l'attend comme
  après une déconnexion (ci-dessous) ; sans lit, c'est l'abandonner (une défaite).
- **Déconnexion et `/spawn`** (ta demande du 23/11, dans les parties classiques : Ranked Bedwars,
  Sky Rise, First Rush, les parties privées de Bedwars Normal ; pas les duels ni les autres modes,
  où quitter le serveur ou taper `/spawn` reste un abandon, même en 2v2) : la partie continue
  (« X disconnected. »), son équipe le garde. Depuis le 5/12 (Abel : « dans les partie bedwars le
  joueur peu rejoin »), `/spawn` (ou `/l`) fait pareil tant que son lit tient : le joueur va au
  lobby (« X went to the lobby: they may come back. »), où rien de la partie ne lui arrive, et
  **`/rejoin`** (ou [REJOIN] dans le chat) l'y remet. Tant qu'un coéquipier joue encore, il peut
  revenir quand il veut ; sinon (un 1v1, ou le dernier de son équipe), il a 3 minutes
  (`retour-secondes`, 180, de 10 à 600) : passé ce temps, il est éliminé (« did not come back in
  time », un abandon : files classées fermées un moment) et la partie continue sans lui (en 1v1,
  l'autre gagne) ; au lobby, il lit « Your game of ... went on without you: you are out of it. ».
  Si son lit est cassé pendant qu'il est parti et qu'aucun coéquipier ne joue, il est éliminé tout
  de suite (« has no bed any more: out of the game. »). De retour (sur le serveur, ou `/rejoin`),
  il revient dans la partie (« X reconnected. ») comme après une mort : inventaire perdu, outils
  d'un niveau en moins, spectateur 10 secondes, puis sur son île ; sans lit (cassé pendant son
  absence ou pendant ces 10 secondes), il est éliminé.

## Bedwars Normal

`bedwars-normal-4s` et `bedwars-normal-2s` (tes réponses du 22/11) : la partie privée d'une party
du lobby, une partie classique, sur toutes les maps du serveur (`toutes`), seulement celles de 4
équipes pour la 4s et de 8 équipes pour la 2s (`equipes-exactes:`). Le lobby choisit la map et les
équipes (voir le README de RagoLobby) : son match donne les équipes de la map dans l'ordre des
couleurs, une équipe que personne n'a choisie vide. Elle ne joue pas : son lit est enlevé, comme
celui des îles vides. Le menu des équipes du lobby montre les couleurs que l'hôte donne pour la
map (`teamIcons`).

**Le lobby d'attente** (ta demande du 25/11 ; `PrivateWaitingLobby`) : la map choisie par le chef
au lobby, la party part dans la salle d'attente de cette map (`salle-attente:` de son bedwars.yml,
posée avec `/bw lobbyfight` sur son sol), dans une copie à elle seule, au milieu du sol, en mode
aventure, sans rien en main ; chacun y choisit son équipe pendant que le chef règle la partie, avec
les objets et les menus du lobby (voir le README de RagoLobby). Personne n'y prend de dégâts ni n'a
faim, personne n'y construit ni n'utilise les portes, coffres ou boutons ; qui tombe du sol (3 blocs
sous lui) revient au milieu ; on n'y jette rien ; son chat est celui de la party seule. La partie se
joue ensuite sur cette même copie, sous leurs pieds. Une map sans salle d'attente : la party attend
dans celle de la map de `salle-attente-privee:` (Archway FFA, la seule réglée sur ton serveur pour
l'instant, à confirmer), puis joue sur une copie de la map choisie ; cette copie-là est libre dès
que le dernier joueur en est parti. Aucune : les équipes se choisissent au lobby, comme avant.

Les réglages du chef de party (`reglages-prives:`, `PrivateRules`, testés par `PrivateRulesTest`),
tes quatre d'abord ; chacun est celui d'une partie normale tant qu'il n'est pas changé :
- **Speed** : aucun, Speed I, II ou III pour tous, toute la partie (une potion du shop plus forte
  passe devant le temps qu'elle dure) ;
- **Max Diamond** (« tout les enchantement debloqué ») : chaque équipe commence avec Sharpened
  Swords et Reinforced Armor IV. Maniac Miner, la Forge et le Heal Pool restent à acheter, à
  confirmer ;
- **Max Emerald** (« event au max Emerald 3 mais avec le temps normal d'une game ») : les
  générateurs d'émeraudes partent au Tier III ; Emerald II et III ne viennent plus, les lits et la
  fin de partie à leur heure ;
- **Break the Map** : tout bloc de la map se casse, sauf autour des spawns et des générateurs (là
  où on ne peut rien poser) ; les lits restent ceux de la partie, la copie de la map part avec elle.
Puis ceux des parties privées d'Hypixel (« comme sur hypixel »), comme son menu les décrit :
- **Health Buff** : Normal, Double ou Triple Health (10, 20 ou 30 cœurs), par un Health Boost sur
  chaque joueur, ses cœurs pleins au départ et à chaque retour ;
- **Low Gravity** : Jump Boost III pour tous, toute la partie ;
- **Respawn Time** : 1 ou 10 secondes au lieu de celui de la partie (`reapparition-secondes`, 5) ;
- **Event Times** : 0.5x (plus lent), 2x (plus rapide) ou 4x (le plus rapide) : chaque événement
  (les tiers des générateurs, la fin des lits, la fin de partie) vient deux fois plus tard, deux ou
  quatre fois plus tôt ; avec Max Emerald, toujours sans Emerald II ni III ;
- **Bed Instabreak** : le lit d'une autre équipe se casse d'un seul coup de poing (le sien, jamais) ;
- **One Hit One Kill** (ton choix du 23/11 : « Le chef choisit les armes ») : comme le menu d'Hypixel (« Select which items should instantly kill enemies »), un clic
  ouvre les armes, chacune On ou Off : Wooden Sword, Stone Sword, Iron Sword, Diamond Sword,
  Knockback Stick, Bow, Fireball, TNT (les armes de la boutique, la liste exacte d'Hypixel n'étant
  écrite nulle part ; le poing n'y est pas). Un coup d'une arme cochée sur un ennemi
  le tue d'un coup, comme un coup mortel : l'épée ou le bâton en main, la flèche d'un arc, la TNT
  allumée par un joueur, la fireball par son explosion (jamais sur soi ni un coéquipier, jamais
  pendant la protection après un retour).

## First Rush

`first-rush` (1v1) et `first-rush-duo` (2v2) sont de vraies parties, comme RBW Sky Rise, mais les
deux équipes jouent sur des **îles voisines** au lieu d'îles opposées (`iles-voisines:` du
config.yml) : le premier rush décide souvent de la partie. Le joueur choisit sa map parmi les dix
maps duo.

`first-rush-full` (1v1) et `first-rush-full-duo` (2v2), « First rush full map », sont la même
partie avec toute la map : les diamants et les émeraudes, et les forges des îles où personne ne
joue tournent aussi, leur fer et leur or pour qui va les prendre (`forges-partout:` du config.yml),
et chacune de ces îles a son item shop et ses upgrades pour acheter sur place (`shops-partout:`) :
le PNJ d'upgrades d'une île vide ouvre celles de l'équipe de qui clique.

`skyrise-resources-1v1` et `skyrise-resources-2v2`, « RBW Sky Rise Resources », font de même sur
Sky Rise, les équipes sur des îles opposées comme en RBW Sky Rise : les forges et les item shops
des six îles vides sont à qui va les prendre. Leurs forges sont lentes (`forge.modes:`) : 40 fer
et 5 or par minute chacune, au lieu de 90 et 8.

## Top Bridge

`top-bridge-1v1`, `top-bridge-2v2` et la version classée `ranked-top-bridge-1v1` (plan 3.7 : sa propre
file et son ELO, catégorie Ranked) (le jeu `top-bridge`) se jouent sur les 20 maps de la file,
sur le **top bridge** construit sur Antenna : au début de la partie, le plugin pose sur la copie
une plateforme de laine de 17 blocs de large au-dessus du milieu, chaque moitié à la couleur de
l'équipe de son côté (un bloc blanc au centre), et depuis le bord de chaque île un escalier de laine
d'un bloc de large qui monte d'un bloc tous les deux blocs. Sur Antenna, c'est exactement la
construction d'origine : 16 blocs au-dessus des lits (y 99), 79 blocs de long, 1445 blocs. Sur les
autres maps, la plateforme reste à 16 blocs au-dessus des lits si rien de la map n'est dedans ni
juste au-dessus, sinon elle prend la hauteur la plus proche où elle est dégagée ; elle est plus
basse quand les îles sont proches, pour garder au moins 16 blocs de long. Entre deux lits qui ne
sont pas alignés (Invasion, Lectus), tout suit la ligne d'un lit à l'autre. On construit jusqu'à
10 blocs au-dessus de la plateforme ; elle ne se casse pas, et la copie l'enlève après la partie.
Les modes qui l'ont sont listés dans `top-bridge:` du config.yml.

Ni lit ni forge ni shop : seul le combat sur le pont compte. Chaque équipe démarre en haut, sur sa
moitié, à 12 blocs de la ligne blanche du milieu, côte à côte en 2v2, face à l'autre moitié, avec
le stuff de combat du propriétaire : une épée en pierre et un stack de pommes d'or (arrangeables
dans l'éditeur de kit), l'armure de combat d'une partie, Protection IV : jambières et bottes en
diamant, casque et plastron en cuir à la couleur de l'équipe, sans effet d'absorption. Celui qui tombe à 10
blocs sous la plateforme est mort, comme dans le vide (on a le temps d'un clutch). Ceux qui
attendent regardent depuis le dessus du milieu.

- **Dans la file** : des manches d'une vie. Une manche est gagnée quand tous les joueurs de l'autre
  équipe sont morts ; la première équipe à 5 points gagne. La manche suivante part tout de suite,
  sans attente ni compte à rebours : la copie redevient la map (les blocs posés partent), le pont
  est reposé et tout le monde repart d'en haut. Une party qui fait la file joue dans la même équipe. Au bout de
  30 minutes, l'équipe en tête gagne. Une party qui remplit le match depuis les Duels (deux
  joueurs en 1v1, quatre en 2v2) joue les mêmes manches jusqu'à 5 points, en partie privée : rien
  ne compte dans les stats.
- **Le practice des Private games** (le Private top bridge, remplacé par Bedwars Normal le 22/11 :
  aucun mode du lobby ne le joue plus, le code reste) : un practice sans fin. Personne
  n'est éliminé : on revient en haut tout de suite après une mort, les blocs posés partent au bout de
  45 secondes, et la partie dure 30 minutes au plus. Rien ne compte dans les stats.

`red-rover-top-bridge` (le jeu `red-rover-top-bridge`, `RedRoverTopBridgeGame`) est le Red Rover
du Top Bridge (plan 6.5) : trois joueurs (une équipe de trois de la file du lobby) sur le top bridge,
sur les maps de Top Bridge, en 1v1 chacun leur tour ; celui qui attend regarde au-dessus du pont en
spectateur. Les deux qui se battent sont les deux équipes d'un Top Bridge 1v1 (ses deux îles, son
kit rangé par chaque joueur) et jouent ses manches d'une vie : le premier à
`red-rover.points-par-1v1-top-bridge` manches (1, choisi par le propriétaire) gagne le 1v1, puis le 1v1 suivant
part tout de suite sur la map refaite. Qui affronte qui et comment la partie se gagne sont ceux des
Red Rovers du practice (`RedRoverRotation` du `rago-game-model`), avec leurs réglages : `red-rover:`
du config.yml de **RagoPractice**, lu par ce plugin (sans RagoPractice, ou s'ils sont faux, les
réglages par défaut, dit une fois dans la console). Au bout de `secondes-par-1v1`, celui qui a porté
le plus de coups dans le 1v1 le gagne. Celui qui quitte est éliminé (une défaite) ; un seul gagne la
partie, tous les autres la perdent. À la fin, le top 3 de la partie, comme pour les Red Rovers du
practice (voir son README).

`top-bridge-ffa` est le FFA libre sur le pont, sur Invasion seulement : on entre et on sort quand on veut,
chacun pour soi, avec le même stuff de combat à chaque vie. Le top bridge relie les
deux îles les plus éloignées ; on apparaît et on revient tout de suite après une mort sur la
plateforme, à l'endroit le plus loin des autres joueurs, et celui qui tombe en dessous est mort.
Un kill soigne.

## Attack and Defense

`attack-defense-1v1` et `attack-defense-2v2` (le genre `attaque-defense`), sur les maps d'attack
and defense du propriétaire : d'abord **BioHazard** (Bio Hazard, dont il ne reste que la base
grise et le pont rose qui y mène). Le premier camp à 3 manches gagne : les rôles s'échangent à
chaque manche (5 manches au plus), la map redevient comme au départ, une seconde après la fin de
la manche.

- **Les attaquants** partent du bout du pont (les `attaquants:` du `bedwars.yml` de la map), avec
  une seule vie, une armure en fer et le kit d'attaque qu'ils ont choisi. Ils posent des blocs et
  lancent des boules de feu comme dans une vraie partie.
- **Les défenseurs** partent de leur base avec le stuff d'un début de partie (épée en bois), en
  armure de fer comme les attaquants, avec leur forge et leur shop, sans améliorations, plus leur
  kit de défense à leur première vie de la manche (son épée remplace celle en bois ; sa pioche,
  sa hache ou ses cisailles restent comme achetées). Ils reviennent tant que leur lit tient ;
  après, une mort est un final kill, comme dans une vraie partie.

Les armures des deux camps ont Protection II (`attaque-defense.protection:` du config.yml, de 0 à
4), pour que les combats durent. Un joueur invisible (la potion du Ninja, ou une achetée au shop)
frappé par l'autre camp redevient visible, armure comprise, jusqu'à ce qu'il en boive une autre.

**Les kits.** Avant chaque manche, un menu s'ouvre tout seul avec les kits du rôle du joueur ; le
décompte dure 5 secondes avant la première manche, 3 avant les suivantes (le kit de la manche
d'avant est gardé), et la manche part tout de suite dès que tout le monde a choisi. `/kit` (ou le bouton [CHANGE KIT] du
chat) le rouvre ; un choix pendant la manche vaut pour la prochaine manche dans ce rôle. Le
dernier kit choisi est retenu. Les objets suivent la place que le joueur leur a donnée dans
l'éditeur de kit du lobby, sinon sa hotbar Hypixel.

| Attaque | Objets |
|---|---|
| Rusher | épée en pierre, 64 laines, 3 boules de feu, pioche en or (Efficacité III, Tranchant II), cisailles |
| Breaker | épée en pierre, 32 laines, 2 TNT, pioche en diamant (Efficacité III), cisailles |
| Ninja | épée en pierre, 32 laines, potion d'invisibilité (30 s), ender pearl, pioche en fer, cisailles |

| Défense | Objets |
|---|---|
| Guardian | épée en pierre, bâton Recul I, 16 laines, pomme d'or |
| Archer | arc, 24 flèches, 16 laines |
| Builder | 24 end stone, 32 laines, cisailles |

Les kits se changent dans `attaque-defense:` du `config.yml` (de 1 à 7 par camp, les objets du
shop par leur id, avec leur nombre).

La défense que la map a sur le lit (sur Bio Hazard, l'end stone et la laine capturées avec la map)
est celle des défenseurs, comme dans une vraie partie : on peut la casser, et elle revient entière
à chaque manche.

Les attaquants gagnent la manche en cassant le lit et en tuant tous les défenseurs ; les
défenseurs en tuant tous les attaquants, ou en tenant 5 minutes. Le premier camp à 3 manches
gagne la partie.

## Clutch Scenario

`clutch-scenario-1v1`, `-1v2`, `-1v3` et `-1v4` (le genre `clutch-scenario`), comme Invis Practice
et le Bed Break Simulator (ton choix du 22/11, à la place des 2v2, 3v3 et 4v4) : une vraie partie de
Ranked Bedwars sur Sky Rise ou Archway (les maps du mode dans `config.yml`), les deux équipes sur
des îles opposées. L'une a déjà perdu son lit : une seule vie, elle doit clutch. En 1v1, l'un des
deux tiré au sort ; à partir du 1v2, le joueur seul (ton choix du 21/11) : le lobby envoie les 3 à
5 joueurs en une équipe, et la partie en tire un au sort, seul sur son île, contre les autres
ensemble ; une party reste ensemble (ton choix du 22/11) : le joueur seul est tiré parmi ceux qui
n'ont pas d'ami de leur party dans la partie, parmi tous quand chacun en a un. L'autre garde le sien, sous une défense duo déjà posée, celle de la map
« Defense Claude » du propriétaire : de l'end stone autour du lit et dessus (avec un bloc de plus
derrière la tête), puis de la laine de l'équipe par-dessus (12 end stone, 23 laines). Tout le monde part de sa base en armure de fer avec une épée en pierre, sans
enchantement ni émeraude. Toutes les forges de la map marchent, celles des îles vides aussi
(`forges-partout`), et partent pleines de fer et d'or : leurs ressources sont à qui va les prendre ;
ces îles ont aussi leur item shop et leurs upgrades (`shops-partout`). La partie est déjà à moitié
jouée, comme une vraie à 18 minutes : générateurs de diamant au Tier III, d'émeraude au Tier II,
puis Emerald III dans 6 minutes et la fin des lits dans 12. Et ça se voit :

- **Les ponts sont déjà là.** Chaque base a les siens, en laine de sa couleur, d'un bloc de large
  comme les joueurs les posent : un vers son île de diamants, un vers le mid (le générateur
  d'émeraude le plus proche). Sur Archway, les deux partent de la base : tout droit vers le mid, en
  diagonale vers les diamants. Sur Sky Rise, le pont des diamants part tout droit de la base, et
  celui du mid repart de l'île de diamants, qui est sur le chemin : il fait le tour de la tour du
  coin par l'île d'à côté. Un pont va tout droit le long d'un axe quand les deux îles se font face,
  sinon sur la ligne entre les deux (ou jusqu'à 3 blocs à côté si elle est bouchée), sinon le long
  d'un axe puis de l'autre. Il ne comble que le vide entre deux îles : plat à la hauteur du bord
  qu'il quitte, puis une marche d'un bloc à la fois jusqu'à la hauteur du bord qu'il atteint, avec
  la place pour un joueur au-dessus. Ses blocs sont posés comme par un joueur : on les casse, et la
  copie de la map les perd après la partie (`Bridges`).
- **La défense de l'équipe sans lit est cassée.** La défense duo est là où était son lit, avec le
  trou de l'attaquant qui l'a cassé : un bloc de large et deux de haut, du côté du mid jusqu'au lit
  (les blocs au-dessus du lit restent).

Ensuite, c'est une partie comme les autres : shop, améliorations, diamants et émeraudes, jusqu'à ce
qu'il ne reste qu'une équipe.

## Bed Fight

`bed-fight-1v1`, `bed-fight-2v2`, `bed-fight-1v2` et leur version classée `ranked-bed-fight-1v1`
(plan 3.7 : sa propre file et son ELO, catégorie Ranked) (le genre `bed-fight`), comme le Bed Fight de Minemen, sur la
map BedFight du propriétaire : deux îles face à face, chaque lit sous la défense que la map a déjà
(bois et end stone), que les joueurs cassent comme dans une partie. Ni forge, ni shop, ni
amélioration, ni diamant : chacun a le kit du mode (l'éditeur de kit du lobby ; sinon une épée,
une pioche et une hache en bois, des cisailles et un stack de laine) en armure de cuir
de la couleur de son équipe, à chaque vie ; la pioche et la hache ont Efficiency I. Chaque vie
rend le kit rangé comme le joueur l'avait au moment de sa mort, quelle qu'elle soit (un coup, le
vide) : un objet déplacé pendant la partie y reste à la vie suivante (une sorte d'objet épuisée,
toute la laine posée, garde la case qu'elle avait). La première vie a le rangement du lobby. On revient tant
que son lit tient, 3 secondes après une mort (au plus : `reapparition-secondes` si c'est moins),
protégé 1,5 seconde (la durée de Minemen) : aucun coup d'un ennemi ne lui fait rien, ni dégât ni
recul, sauf s'il frappe un ennemi le premier, ce qui coupe sa protection tout de suite ; la
dernière équipe en vie gagne. Les lits partent à 10 minutes, égalité à 15. Les blocs se posent
partout sous la limite de construction, spawns compris : à chaque respawn, les deux blocs où le
joueur revient (pieds et tête) partent. Aucun dégât de chute. Chaque mort fait sonner le ding de
l'XP chez tous les joueurs de la partie.

Le 1v2 (le « stuff amélioré » du plan, ton choix du 22/11) : les trois joueurs arrivent du lobby en
une seule équipe de 3, que la partie partage comme le Clutch Scenario. Le joueur seul est tiré au
sort parmi eux, mais pas un joueur d'une party : des amis jouent ensemble. Il a un meilleur stuff que
les deux autres, à chaque vie, réglé dans `stuff-ameliore:` du `config.yml` : `armure`, le niveau
de ses jambières et bottes (0 cuir comme les autres, 1 maille, 2 fer, 3 diamant) ; `epee`, son
épée à la place de celle du kit, dans la case où il l'a rangée (`STONE_SWORD`, `IRON_SWORD`…) ;
`protection`, la Protection sur son armure, de 0 à 4. Les valeurs de départ (fer, épée en pierre,
sans Protection) sont à régler en jeu. Au début, le chat dit à chacun le stuff du joueur seul.

La map n'est pas dans le dépôt : son `bedwars.yml` donne à chaque équipe son spawn (sur la map du
propriétaire, le petit bloc de laine rouge ou bleue de sa base) et son lit ; le générateur et le
shop, que le mode n'utilise pas, sont posés sur le spawn.

## Top BedFight

`top-bed-fight-1v1` (le genre `top-bed-fight`), sur la map TopBedFight du propriétaire : sa map
Bed Fight avec un pont de laine tout en haut, à la limite de construction (le pont en y 97, les
joueurs dessus en y 98, `hauteur-max: 98`). Les deux joueurs partent des spawns de la map, aux deux
bouts du pont, chacun devant un bloc de sa couleur. Les manches de Top Bridge : une vie, un kill ou
une chute du pont (sous `hauteur-vide`, 4 blocs sous le pont) donne un point à l'autre, le premier
à 5 gagne ; avant chaque manche suivante, un décompte de 3 secondes, les deux joueurs immobiles sur
leur spawn. Le kit du mode (l'éditeur
de kit du lobby ; sinon une épée en bois, un stack de laine et des cisailles) en armure de cuir de
la couleur de son équipe, à chaque manche.

Le pont est celui de la map : aucune plateforme n'est construite, ses blocs se cassent comme les
blocs posés (casser le pont sous l'autre pour le faire tomber) et chaque manche le remet entier.
Personne ne passe derrière le bloc qu'il a dans le dos, ni n'y construit, ni ne le casse : un joueur
qui recule s'arrête contre lui, et un joueur qui s'y retrouve quand même (un téléport) revient sur
son spawn. On pose des blocs partout sur le pont, devant le spawn de l'autre aussi, mais pas à plus
de 10 blocs sur les côtés du pont. Les lits restent en bas, sur les îles, hors du jeu.

La map n'est pas dans le dépôt : son `bedwars.yml` donne les deux spawns (juste devant le bloc du
bout, face à face), les lits des îles, et le générateur et le shop, inutilisés, sur les spawns.

## Capture the Flag

Le CTF du plan (6.2), en deux types, tes deux du 22/11 : The Bridge, `ctf-bridge-1v1` et
`ctf-bridge-2v2` (le genre `ctf-bridge`), et le type normal, château contre château avec un mid,
`ctf-castle-2v2` et `ctf-castle-4v4` (le genre `ctf-chateau`). Tous dans Fun Practice.

Chaque équipe a son drapeau, une bannière de sa couleur sur un bloc d'or au fond de sa base (le
point du lit de la map). Un ennemi qui marche dessus le prend : la bannière passe sur sa tête, toute
la partie l'entend. Il marque en l'apportant sur son propre drapeau, si celui-ci est chez lui (sinon
le chat le lui dit) ; le drapeau ennemi retourne à sa base. Le porteur qui meurt lâche le drapeau là
où il tombe, une bannière qui flotte avec le temps qui reste : un ennemi le reprend en marchant
dessus, un joueur de son équipe le ramène chez lui en le touchant, sinon il rentre seul après
`ctf.retour-drapeau-secondes` (30). Tombé dans le vide, il rentre tout de suite ; un porteur qui
quitte la partie aussi. Personne n'est jamais éliminé : il n'y a pas de lit. On ne pose aucun bloc
sur un drapeau (son bloc et celui du dessus), pour qu'il puisse toujours rentrer ; autour, oui. Un
porteur n'est jamais invisible. La première équipe à `ctf.captures` (3) captures gagne ; à la fin du
temps, celle qui en a le plus, égalité si elles en ont autant. Le tableau de droite donne le score,
l'état de chaque drapeau (« Safe », « Taken », « Dropped 24s ») et les captures du joueur.

**The Bridge** : sur CtfBridge, une map que le plugin construit lui-même la première fois qu'un mode
de `modes:` la cite (comme la map démo), rouge à l'ouest et bleu à l'est. Comme le The Bridge
d'Hypixel : un pont d'argile d'un bloc de large et de 41 de long entre les deux bases (rouge sur la
moitié rouge, bleu sur la bleue, blanc au milieu), qu'on casse et sur lequel on construit, de 4 blocs
sous le pont à 4 au-dessus (les 9 blocs de hauteur de The Bridge). Les bases, en quartz, ne se
cassent pas ; leur drapeau est au fond, devant un mur aux vitres de la couleur de l'équipe. Ni forge
ni shop ; on revient tout de suite après une mort, avec le kit de The Bridge (le wiki Hypixel) rangé
comme on l'avait à sa mort : l'armure de cuir de l'équipe sans le casque, une épée en fer, un arc,
une pioche en diamant Efficiency II, deux stacks d'argile de l'équipe, 8 pommes en or et une flèche
qui revient 3,5 secondes après avoir été tirée, dans la case où elle était (jamais plus d'une).
Une pomme en or remet toute la vie d'un coup et donne deux cœurs d'absorption. Les deux tailles
partagent un kit, à ranger dans l'éditeur de kit du lobby. `ctf.minutes-bridge` (15, la durée
d'Hypixel en 1v1 et 2v2).

**Château contre château** : sur CtfCastle, l'autre map que le plugin construit (même règle), une
grande map de 151 blocs de long, rouge à l'ouest et bleu à l'est. Deux châteaux de pierre taillée
(un peu moussue et fissurée, pareil des deux côtés) de 31 blocs sur 31, et un mid rond entre les
deux, à 34 blocs de vide de chaque château, avec l'émeraude au centre et deux diamants, entre des
ruines. Chaque château a ses murs de deux blocs d'épaisseur avec leurs créneaux, quatre tours aux
coins, une porte de 3 de large vers le mid, une cour avec le spawn, la forge (sur du fer), l'item
shop et les améliorations, et au fond le donjon, où le drapeau est posé sur de l'or ; les murs et
les tours sont éclairés. C'est une partie de Bed Wars : la forge, le shop, les améliorations et les
pièges de chaque équipe, les générateurs du mid qui montent de niveau comme dans une partie, les
blocs que l'on pose pour traverser le vide ; seuls les blocs posés par les joueurs se cassent. Sans
lit, on revient toujours, après `reapparition-secondes`. `ctf.minutes-chateau` (20).

Les valeurs (captures, durées, retour du drapeau) sont dans `ctf:` du `config.yml`, à régler en
jeu. Le dessin des deux maps est à valider : on peut les modifier en jeu et les sauver, le plugin
ne les reconstruit pas tant que leur dossier existe.

## 2012 Bedwars

Ta demande du 27/11, à la place de 2017 Bedwars dans les menus : `bedwars-2012` et
`bedwars-2012-classique` (le genre `bedwars-2012`, classe `Bedwars2012Game`), en 4v4, sur sa propre
map `Bedwars2012` (la map « Rush » de Dono9999 : ses deux bases gardées, un milieu à émeraudes et
deux îles à diamants ajoutés, son lobby en redstone retiré ; `cartes:` du `config.yml`).

- **le lit caché** : pendant la première minute, chaque joueur a le lit de son équipe dans sa barre ;
  un clic droit sur le dessus d'un bloc le pose, partout où un bloc peut aller (pas sur un spawn ni
  un générateur, comme dans toute partie) et pas à moins de 3 blocs d'un PNJ. Le premier posé est
  celui de l'équipe, les autres disparaissent. Une équipe qui ne l'a pas caché a le lit de la map,
  derrière sa base ;
- **de l'argile à la place de la laine** (même prix, même place dans le Quick Buy), le shop et les
  forges d'une partie, **pas d'améliorations d'équipe** ;
- `bedwars-2012` a les diamants des îles et les émeraudes du milieu, `bedwars-2012-classique`
  seulement les forges des bases.

Le reste est une partie de Bed Wars ; rien n'est gardé d'une partie à l'autre.

## 2017 Bedwars (Fast Bedwars avant le 23/11)

Cachés des menus depuis le 27/11 (2012 Bedwars les remplace) : `fast-bedwars-1v1` et `-2v2` restent
dans le `config.yml` du lobby, avec `cache: true`, pour les bots de la CI.

Renommé « 2017 Bedwars » le 23/11 (ta demande) : seul le nom que voient les joueurs change (les
`nom:` du `config.yml` du lobby et le titre) ; les ids `fast-bedwars-*` et la section
`fast-bedwars:` restent, les stats avec eux.

Le Bedwars simplifié du plan (6.1), « rapide, simple et amusant », comme proposé le 21/11 :
`fast-bedwars-1v1` et `fast-bedwars-2v2` (le genre `fast-bedwars`), dans Fun Practice, sur les 20
maps de la file RBW. C'est une partie de Bed Wars (lits, îles, forge, shop, émeraudes, réapparition
tant que le lit tient), avec :

- **des forges plus rapides** : celles de ses modes dans `forge.modes`, deux fois celles d'une map
  Hypixel de quatre équipes ou moins pour commencer (240 fers et 24 ors par minute) ;
- **des événements plus tôt** : `fast-bedwars.evenements`, deux fois plus tôt qu'une partie pour
  commencer (Emerald II à 6 minutes, Emerald III à 12, la fin des lits à 15, la fin à 22 min 30) ;
- **un shop plus petit** : `fast-bedwars.shop`, la liste des objets vendus, par leur id ; pour
  commencer, les 20 objets du Quick Buy par défaut (laine, planches, end stone, verre, épées en
  pierre et en fer, armures en mailles et en fer, cisailles, pioche, hache, arc, flèches, potions de
  vitesse et de saut, TNT, seau d'eau, pomme en or, fireball, ender pearl). Les autres ne sont ni
  dans les catégories ni dans le Quick Buy du joueur (une case vide, sans le panneau « Empty slot! ») ;
- **pas d'améliorations d'équipe** : `fast-bedwars.ameliorations: false`, ni PNJ des améliorations
  ni pièges ; les diamants n'achetant que les améliorations, la map n'a alors pas de générateur de
  diamants (ni Diamond II ni III). `true` remet les améliorations et les diamants.

Le message d'accueil le dit en une ligne. Toutes ces valeurs, les tailles (1v1, 2v2) et les maps
sont des valeurs de départ à régler en jeu ; ce que « le Bedwars de 2018 » veut dire pour toi est
encore à préciser.

## Améliorations et pièges

Le villageois « TEAM UPGRADES » de chaque île ouvre « Upgrades & Traps », comme sur Hypixel. Tout
se paie en diamants, pour toute l'équipe, aux prix d'Hypixel. C'est la map qui choisit, pas le
nombre de joueurs : sur une map de solo et doubles (huit îles : Sky Rise, les maps First Rush), les
prix du solo et du doubles, même en 3v3 ; sur une map de 3v3v3v3 et 4v4v4v4 (quatre îles) ou une
map ranked (deux îles, une map 4v4), ceux du 4v4v4v4, même en 1v1 (le second prix ci-dessous) :

- **Sharpened Swords** (4, ou 8) : Tranchant I sur les épées et les haches de l'équipe, celles
  qu'elle a et celles qu'elle achètera.
- **Reinforced Armor I à IV** (2, 4, 8, 16, ou 5, 10, 20, 30) : Protection sur toutes les armures.
- **Maniac Miner I et II** (2, 4, ou 4, 6) : Haste pour toujours.
- **Forge** (2, 4, 6, 8, ou 4, 8, 12, 16) : Iron Forge +50 %, Golden Forge +100 %, Emerald Forge
  (une émeraude par minute à la forge de l'île), Molten Forge +200 %.
- **Heal Pool** (1, ou 3) : Régénération I dans la base.

**Les pièges** se mettent en file, trois au plus, pour 1, 2 puis 4 diamants. Le premier ennemi qui
entre dans la base déclenche le premier : **It's a Trap!** (Cécité et Lenteur 8 secondes),
**Counter-Offensive** (Speed II et Jump Boost II 15 secondes pour l'équipe dans sa base),
**Alarm** (l'intrus perd son invisibilité) ou **Miner Fatigue** (10 secondes). L'équipe le voit en
grand et l'entend ; un autre piège ne part pas avant 15 secondes. La base est le cercle autour du
spawn qui va jusqu'au lit, au générateur et aux villageois, plus 6 blocs (de 12 à 22 blocs).

## Objets spéciaux

Les objets de la catégorie Utility du shop, comme sur Hypixel :

- **Bedbug** : la boule de neige libère un poisson d'argent de l'équipe, 15 secondes, qui va sur
  l'ennemi le plus proche.
- **Dream Defender** : un golem de fer de l'équipe, 4 minutes, qui attaque les ennemis à 16 blocs
  (3 cœurs par coup). Les deux portent le nom de leur équipe et leur temps restant, ne touchent
  jamais leur équipe, et un kill de leur part revient au joueur qui les a sortis.
- **Bridge Egg** : l'œuf pose la laine de l'équipe sous lui tant qu'il vole (27 blocs au plus).
- **Magic Milk** : 30 secondes sans déclencher de piège.
- **Compact Pop-up Tower** : posée, elle monte en un instant autour du joueur, tournée vers où il
  regarde : quatre murs de 5 blocs, une échelle à l'intérieur, un toit plus large avec ses créneaux.
  Elle ne remplace aucun bloc et ne se pose jamais dans un joueur.

## Coffres, noms, chat et invisibilité

- **Noms** : dans une partie classique, au-dessus de la tête et dans la liste Tab, le pseudo montre
  l'équipe comme sur Hypixel (« **R** Steve » en rouge) ; le rang revient au retour au lobby.
- **Coffres** : le coffre d'une île est le même pour tous ceux qui l'ouvrent (on peut piller celui
  d'un ennemi), l'ender chest est à chacun. Un clic gauche sur un coffre ou un ender chest avec du
  fer, de l'or, des diamants ou des émeraudes en main les y met directement, tout le stack
  (« You deposited x16 Iron into the Chest! ») ; le clic droit l'ouvre.
- **Chat** : chaque partie a son chat, à part du lobby. Dans un mode à équipes, on parle à son
  équipe ; un message qui commence par `!` va à toute la partie, en « [SHOUT] » ; les éliminés
  parlent entre eux.
- **Invisibilité** : un joueur sous potion d'invisibilité l'est tout entier, comme sur Hypixel :
  les autres ne voient plus son armure (elle le protège toujours) ni les particules de la potion.
  C'est le paquet d'équipement du serveur, trouvé par réflexion ; s'il manque, l'armure se voit et
  la console le dit une fois.

## Les jeux à part

Dans `jeux:` du config.yml, un mode peut jouer autre chose qu'une partie classique :

- **FFA** (`ffa`, sur Archway FFA seulement, pas de choix de map) : chacun pour soi, ouvert,
  on entre et on sort quand on veut. Le kit du mode (rangé dans l'éditeur de kit du lobby) est le
  stuff de combat du propriétaire, une épée en pierre et un stack de pommes d'or, avec 3 boules de
  feu, une perle, 2 stacks de laine et des cisailles, et à chaque vie l'armure de combat d'une partie,
  Protection IV : jambières et bottes en diamant, casque et plastron en cuir rouge (sans effet
  d'absorption) ; on revient tout de suite après une mort ; un kill soigne et redonne tout le kit
  (ta demande du 22/11 : chaque objet remis au nombre du kit, boules de feu, perle, laine, pommes,
  sur ses piles ou à sa place dans le kit) ; les blocs posés partent au bout de 10 secondes ; les kills comptent dans les stats. Archway FFA (le
  dossier `ArchwayFFA`) est l'Archway du propriétaire : des ponts de laine entre les îles, une
  défense d'end stone et de verre sur les lits rouge et vert pour les top fights, et depuis ces deux
  îles un escalier jusqu'au top bridge au-dessus du milieu (sa plateforme à y 85) ; on construit
  jusqu'à y 95. En arrivant, un menu demande où apparaître : **Top bridge** (la plateforme du
  top bridge), **Low** (sous l'arche du milieu, près de l'émeraude du bas), **Mid** (sur l'arche)
  ou **Random** (n'importe lequel de ces endroits, les bases et les diamants). Le menu revient à
  chaque réapparition : on garde son choix (Échap) ou on en prend un autre, qui fait changer de
  place tout de suite. `/ffaspawn` (ou [CHOOSE] dans le chat) le rouvre ; un choix fait plus de
  10 secondes après l'apparition, ou après avoir été touché, vaut pour la vie suivante. Parmi les
  points du choix, on prend au hasard un endroit sans
  joueur à moins de 12 blocs, sinon le plus éloigné des autres. Ces points sont les `apparitions:`
  du `bedwars.yml` de la map (un nom, puis sa liste de points ; 8 au plus). Une map sans
  `apparitions:` fait revenir sur l'île la plus éloignée des autres.
  **Low Mid FFA Artemis** (`ffa-low-mid-artemis`, ta demande du 29/11 : « le meme mod que FFA
  Archway mais sur une differente map et sans top bridge ») : le même FFA, même kit (`kit-de: ffa`
  dans le lobby, rangé comme celui du FFA), même armure, mêmes dégâts et mêmes règles, sur Low Mid
  FFA Artemis (le dossier `LowMidArtemisFFA`) : l'Artemis du propriétaire avec des ponts de laine
  entre la base nord, la base sud, les quatre îles à diamant et le milieu, et une défense d'end
  stone et de verre sur les lits de ces deux bases ; pas de top bridge : le menu propose **Low**,
  **Mid** ou **Random** (Low garde son icône d'herbe et Mid son émeraude). Son `bedwars.yml` ne
  garde que les deux bases reliées (les bases est et ouest n'ont pas de pont), pour que Random n'y
  fasse jamais apparaître.
  **Où poser des blocs** : sur Archway FFA, seulement sur les îles, jamais sur les ponts. Les îles
  sont les `iles:` du `bedwars.yml` de la map, chacune une boîte (`de:` et `a:`, deux coins, comme
  `retirer:`) ou un disque (`centre: {x, z}`, `rayon`, de y `bas` à y `haut`) : le milieu est un
  disque de rayon 27,5 qui s'arrête à y 80, 5 blocs sous le top bridge (rien sur le top bridge,
  ni pour y monter), puis les 4 bases et les 4 îles à diamants. Une map sans `iles:` laisse poser
  partout sous sa hauteur max. Aucun bloc non plus près d'un endroit où l'on apparaît : les spawns
  des bases (comme en Bed Wars), les points des `apparitions:` et les diamants (Random y fait
  apparaître), 3 blocs autour et 3 au-dessus.
  Dans le FFA et le Top Bridge FFA, un **classement des kills** flotte en l'air à côté du
  combat : « TOP KILLS », puis les 10 joueurs qui ont le plus de kills à vie dans le mode, avec
  leur rang et leurs kills (les stats du lobby, relues toutes les 5 secondes). Sur Archway FFA, il
  y en a deux : un à côté du top bridge, 5 blocs après son bord est, sa ligne du haut à y 90 (à
  hauteur des yeux sur la plateforme), et un au low, devant l'entrée nord de l'arche, sa ligne du
  haut à y 73,5, au-dessus des têtes (`classement:` dans le
  `bedwars.yml` de la map, un point `{x, y, z}` ou une liste de points) ; une map sans
  `classement:` en met un haut au-dessus du milieu des îles. En Top Bridge FFA, il est à côté du
  milieu de la plateforme, 8 blocs après son bord et 7 blocs au-dessus. La sidebar montre le
  **top 3 des kills** de la partie en cours (les joueurs présents), sous ses kills, morts et
  série.
  **FFA Archway** (`ffa-archway-partie`, ton choix du 23/11 : « 30 minutes, puis classement des
  kills ») : le FFA d'une party seule, lancé par son chef dans les Private games du lobby. Une
  partie de `ffa` lancée comme partie privée d'une party (le lobby le dit à `BedwarsHost.start`)
  a sa propre copie de la map, que personne d'autre ne rejoint ; le premier joueur la commence, les
  autres y entrent aussitôt, chacun dans sa couleur. Mêmes règles et même kit que le FFA, sans le
  classement des kills à vie (la partie ne compte dans aucune stat). La sidebar montre « Ends in »,
  « One minute left. » une minute avant la fin, puis au bout de `ffa-privee-minutes` (30, de 1 à
  120) « Time is up. » : celui qui a le plus de kills gagne (plusieurs à égalité en tête : égalité),
  et le résumé de fin donne le **classement des kills** de la partie, tous les joueurs encore là,
  du plus de kills au moins (par nom à égalité, à la même place), avec leurs morts
  (`FfaGame.leaderboard`). Puis tout le monde revient au lobby.
- **Lobby Fight** (`lobby-fight` pour `lobby-fight-1v1`, `lobby-fight-ffa` pour `lobby-fight-ffa`) :
  le combat dans la **salle d'attente** de la map, là où l'on attend le début d'une partie de Bed
  Wars (sur Archway FFA, son sol de verre tout en haut au-dessus du milieu), avec la même armure
  de combat que le FFA (le cuir à la couleur de l'équipe en 1v1, rouge dans le FFA). Le 1v1 et le
  FFA ont le même kit, rangé une seule fois dans l'éditeur de kit du lobby (`lobby-fight-ffa:` dans
  le `config.yml` du lobby, que le 1v1 joue avec `kit-de:`) : une épée en pierre, 5 pommes en or,
  3 fireballs, 12 end stone, une pioche en bois, et ce qu'avait le 1v1 avant : une pearl, 2 stacks
  de laine et des cisailles (ajoutés en dernier : un rangement fait avant garde ses objets à leur
  place), avec Haste I pour miner l'end stone. Les blocs posés ne vont que dans la salle et partent 10 secondes après avoir été posés ;
  seuls les blocs posés se cassent, jamais ceux de la salle. Dans le FFA, chaque kill soigne le
  tueur et remet ses pommes en or à 5 (au nombre du kit), sur sa pile de pommes ou, s'il n'en a
  plus, à leur place dans son kit.
  En **1v1**, des manches d'une vie comme le Top Bridge : les deux joueurs partent face à face de
  part et d'autre du milieu de la salle, le plus loin possible sans rien entre eux (les poteaux du
  pavillon), au plus aux trois quarts du rayon ; un kill ou une chute hors de la salle (3 blocs
  sous son sol) donne le point à l'autre, le premier à 3 gagne, 3 secondes de compte à rebours
  avant chaque manche ; la copie redevient la map à chaque manche. Le **FFA** est ouvert comme le
  FFA (12 joueurs au plus) : on apparaît n'importe où sur le sol, le plus loin des autres, et on
  revient tout de suite après une mort. Les blocs ne se posent que dans la salle, jusqu'à 6 blocs
  au-dessus de son sol. La salle est `salle-attente:` dans le `bedwars.yml` de la map (son centre,
  la hauteur de son sol, son rayon), que `/bw lobbyfight` écrit (voir Les maps) ; les modes ne
  prennent que les maps qui en ont une.
- **Free FFA** (`arene`) : la même chose avec les forges, les diamants et les émeraudes, un shop
  à lui (les diamants achètent aussi), l'armure et les outils gardés comme en Bed Wars, et sur
  chaque lit une défense de trois couches prête pour les top fights, remise quand personne n'est à
  côté ; on y revient 3 secondes après une mort. Aucun mode ne le joue pour l'instant : Arena Free (`free-ffa`) se joue sur l'Arena du
  propriétaire, dans le plugin practice ; il suffit d'un mode sous `jeux:` en `arene` pour le
  rouvrir.
- **Invis practice** (`invis`) : sur les 20 maps de la file, en 1v1, 1v2, 1v3 ou 1v4 (de 2 à 5
  joueurs, un mode par format : `invis-practice-1v1` à `invis-practice-1v4`), des manches de 3
  minutes. À chaque manche, un joueur attaque, au mid (le générateur d'émeraudes en face de
  la base à attaquer), tourné vers le lit, avec le kit du mode (rangé dans l'éditeur de
  kit du lobby) : une potion d'invisibilité (30 s) et une de Jump V (45 s), 16 planches, une pioche
  en or, une fireball, une hache en fer, des cisailles, une épée en pierre, 2 Bridge Eggs, 2 stacks
  de laine, en armure de fer Protection I (cachée tant qu'il est invisible). Il laisse des traces
  de pas au sol (une tous les 0,8 bloc, pied gauche puis pied droit, qui restent quelques
  secondes) et les tourbillons gris de la potion autour de lui : les défenseurs peuvent le
  repérer, et un coup d'un défenseur lui fait perdre son invisibilité pour le reste de la manche.
  Les autres modes gardent l'invisibilité complète d'Hypixel. Les autres, de un à quatre selon le
  format, défendent le lit de l'île voisine sous une défense de ranked sans sa couche de laine : end stone
  sur le lit, puis verre et bois (les couches que l'île a la place de porter) ; cisailles, outils en bois et Haste,
  épée en fer Sharpness, 2 stacks de laine, armure de fer Protection IV, là où la hotbar Hypixel
  les met, puis là où le joueur les a rangés pendant une manche d'avant (le lobby garde ce
  rangement sous `invis-practice/defense`, comme le kit de l'attaquant sous `invis-practice`, le
  même pour les quatre formats).
  L'attaquant gagne la manche en cassant le lit, les défenseurs en le tuant (une vie) ou en tenant
  3 minutes. Chacun attaque à son tour ; le plus de points gagne. La partie part 3 secondes après
  l'arrivée des joueurs de son format, avec ceux qui sont encore là (à moins de deux, elle
  s'arrête) ; une manche part 3 secondes après sa mise en place, une seconde après la fin de la
  précédente. Un mode de ce jeu sans `joueurs-par-equipe` de 2 ou plus dans le lobby reste ouvert,
  comme avant les formats : de 2 à 5 joueurs, il part 10 secondes après l'arrivée du deuxième, 3
  secondes quand ils sont cinq.
- **Fast Shop** (`fast-shop`) : acheter le plus vite possible avec son propre quick buy (copié
  d'Hypixel dans le lobby). Dix listes à la suite, chacune avec ses records (`fastshop.yml`) : Rush
  start, les défenses de lit Ranked et Solo, l'armure de fer et les outils, un fireball fight, un
  bed break, deux clutchs, les émeraudes et un rush invisible (`FastShopGame.ORDERS`). Un clic
  sur un objet qui n'est pas sur la liste compte comme une erreur. Dans les menus du lobby, Fast
  Shop montre à la place de sa Daily Streak le record Lifetime de sa première liste, Rush start,
  celle par laquelle chaque partie commence : le top 3 et le meilleur temps du joueur avec sa
  place. Comme les entraînements du
  practice, il garde la place du joueur dans les files : la partie trouvée l'en sort directement,
  et ses scores et ses minutes font avancer les quêtes du lobby (Getting started, les réussites,
  les records, les minutes d'entraînement).
- **Bed Break Simulator** (`bed-break`) : une situation de Ranked Bedwars, sur Archway et Invasion,
  en 1v1, 1v2, 1v3 ou 1v4 (de 2 à 5 joueurs, `bed-break-simulator-1v1` à `bed-break-simulator-1v4`),
  en manches de 3 minutes, sur deux îles opposées. À chaque manche, un joueur attaque. Sur une map
  qui a son chemin par le haut (`bed-break:` de son `bedwars.yml`, voir plus bas), il vient d'en
  haut : la plateforme du Top Bridge (17 de large, chaque moitié à la couleur de l'équipe de son
  côté, un bloc blanc au milieu) est posée au haut de l'escalier que le propriétaire a construit
  depuis l'île défendue ; l'escalier est posé en laine des défenseurs, comme par un joueur (ils
  peuvent le casser), la plateforme fait partie de la map pour la manche ; les deux disparaissent
  à la fin de la manche ; l'attaquant part du milieu de la plateforme, tourné vers la moitié des
  défenseurs. Sinon, son bridge
  est posé comme un joueur le construit en Ranked Bedwars : un bloc de large, en laine de sa
  couleur, de son île jusqu'au lit, à la hauteur des îles, droit le long d'un axe, ou le long d'un
  côté de la map puis de l'autre avec un seul virage, jamais en diagonale ; sur une île
  au bord arrondi, il part du haut du bord, pas du dessous. Les défenseurs peuvent le casser, et il
  disparaît à la fin de la manche ; l'attaquant part du milieu de son bridge, tourné vers la suite
  du chemin. Il a une seule vie et le kit qu'il a choisi, ne pose aucun bloc au-dessus de la
  hauteur max de la map (`hauteur-max:` de son `bedwars.yml`), et ne gagne la manche qu'en cassant
  le lit. Les autres, de un à quatre selon le format, défendent sans kit : l'épée en bois
  d'un début de partie, leur forge pleine de fer et d'or (la forge de la file RBW en 2v2 à 4v4) et
  le shop de leur île, sans améliorations, ni diamants ni émeraudes ; le lit est sous la défense
  de Ranked Bedwars (end stone sous le verre, celle de l'entraînement Fast defense), et ils
  reviennent 5 secondes après une mort. Ils
  gagnent la manche en tuant l'attaquant ou en tenant 3 minutes. Tout le monde est en armure de
  fer Protection II (`bed-break.protection:`, de 0 à 4), sans Sharpness. Chacun attaque à son tour
  (deux fois chacun à 2 ou 3 joueurs) ; un lit cassé ou l'attaquant tué rapporte un point, le plus
  de points gagne, le lit le plus rapide départage. La partie part 3 secondes après l'arrivée des
  joueurs de son format (comme l'Invis practice). Avant chaque manche, le menu des kits s'ouvre
  tout seul pour l'attaquant (`/kit` ou le bouton [CHANGE KIT] du chat le rouvre, aussi pour
  choisir, en défendant, le kit de sa prochaine attaque) ; la manche part 5 secondes après sa mise
  en place, 2 secondes dès que l'attaquant a choisi.

| Kit d'attaque | Objets |
|---|---|
| Classic | épée en pierre, pioche en or (tier III : Efficacité III, Tranchant II), hache en fer (tier III : Efficacité II), cisailles, 2 stacks de laine |
| Fireball | épée en pierre, une boule de feu, pioche en fer (tier II : Efficacité II), hache en pierre (tier II : Efficacité I), cisailles, 2 stacks de laine |
| Fighter | épée en pierre, pioche en bois et hache en bois (tier I : Efficacité I), cisailles, pomme d'or, 8 échelles, bâton Recul I |

Le chemin par le haut d'une map, dans son `bedwars.yml` (relevé dans `/bw edit`, gardé par les
sauvegardes de `/bw`) :

```yaml
bed-break:
  # l'escalier, de l'île défendue jusqu'en haut : ses blocs, "x y z"
  escalier:
  - 33 93 -39
  - 32 93 -39
  # la plateforme : sa hauteur et deux coins opposés ; sous la hauteur max de la map
  plateforme:
    y: 114
    de: {x: -8, z: -21}
    a: {x: 8, z: 21}
```

Les kits du Bed Break Simulator se changent dans `bed-break:` du `config.yml` (de 1 à 7, les objets
du shop par leur id, avec leur nombre) ; un kit sans épée reçoit l'épée en bois. Les objets suivent
la place que le joueur leur a donnée dans l'éditeur de kit du lobby (le mode caché
`bed-break-simulator`, rangé une fois pour les quatre formats), sinon sa hotbar Hypixel.

## Les maps

Une map est un monde du dossier des mondes du serveur, avec un fichier `bedwars.yml` dans son
dossier, qui garde ses points. Les points se placent en jeu avec `/bw` (opérateurs, permission
`rago.bedwars.admin`), en se tenant à l'endroit voulu. Dans l'ordre, pour une map à deux équipes
red et blue :

1. `/monde import NomDeLaMap` si la map vient d'ailleurs (le dossier du monde copié dans
   `mondes`), puis `/bw edit NomDeLaMap` pour y aller (en créatif).
2. Sur l'île rouge : `/bw spawn red` là où les joueurs apparaissent, en regardant vers où ils
   doivent regarder ; `/bw bed red` en visant le lit ; `/bw generator red` sur le générateur de fer
   et d'or ; `/bw shop red` là où se tient le villageois du shop, tourné vers où il doit regarder ;
   `/bw upgrades red` pour le villageois des améliorations (facultatif).
3. La même chose pour `blue` (et `green`, `yellow`, `aqua`, `white`, `pink`, `gray` pour une map à
   plus d'équipes).
4. `/bw diamond` sur chaque générateur de diamant, `/bw emerald` sur chaque générateur
   d'émeraude.
5. `/bw spectators` là d'où les morts regardent la partie (sinon au-dessus du milieu des spawns).
6. Si besoin, `/bw height 100` (hauteur maximale de construction ; sinon 25 blocs au-dessus du
   spawn le plus haut), `/bw void 40` (la hauteur où l'on meurt ; sinon 30 blocs sous le spawn le
   plus bas) et `/bw floor 63` (`hauteur-min:`, le bloc le plus bas qu'on pose, pour ne pas clutcher
   loin sous les îles ; sinon jusqu'au vide). Sur SkyRise, dont les tours descendent jusqu'en
   y 25, le `bedwars.yml` de la map a `hauteur-min: 63`.
7. `/bw info` dit ce qui manque ; `/bw enable` ouvre la map aux parties.
8. Facultatif, à écrire dans le `bedwars.yml` : `retirer:`, des boîtes de blocs que chaque copie
   enlève en étant faite, toutes ou seulement certains blocs. Antenna s'en sert pour laisser de
   côté la plateforme de laine construite dessus (le mode Top Bridge pose la sienne) :
   ```yaml
   retirer:
   - de: {x: -8, y: 81, z: -73}
     a: {x: 8, y: 120, z: 73}
     blocs: [WOOL]
   ```
9. Pour une map d'attack and defense, à écrire aussi dans le `bedwars.yml` : une seule équipe
   complète (la base défendue) et `attaquants:`, la couleur des attaquants (une couleur que la map
   n'a pas) et leurs départs, le premier attaquant au premier :
   ```yaml
   attaquants:
     equipe: pink
     departs:
     - {x: 94.5, y: 77, z: 20.5, yaw: 27}
     - {x: 94.5, y: 77, z: 18.5, yaw: 27}
   ```

10. Pour Lobby Fight : `/bw lobbyfight` debout sur le sol de la salle d'attente de la map. Le
    plugin suit le sol autour du bloc sous les pieds (les blocs pleins à cette hauteur, 8000 au
    plus, à 48 blocs au plus du centre) et écrit `salle-attente:` dans le `bedwars.yml` : le
    milieu du sol, sa hauteur et son rayon. `/bw lobbyfight remove` l'enlève. Sur Archway FFA :
    ```yaml
    salle-attente: {centre: {x: 0.5, z: 0.5}, y: 117, rayon: 11.5}
    ```

`/bw maps` liste les maps, `/bw remove red|diamond|emerald|diamonds|emeralds` enlève une équipe ou
un générateur (le plus proche, à 5 blocs), `/bw disable` ferme la map. Chaque changement est
enregistré tout de suite ; les parties en cours gardent la map comme elle était.

**Les maps de chaque mode** : dans `modes:` du config.yml, chaque mode a sa liste de maps (les noms
de leurs dossiers), ou `toutes`. Par défaut : les Ranked sur les 20 maps de la file RBW (Antenna,
Aquarium, Archway, Artemis, Boletum, Carapace, Catalyst, Chained, Eastwood, Extinction, Invasion,
Katsu, Lectus, Obelisk, Paladin, Planet98, Rise, Stonekeep, Swashbuckle, Treenan), chacune avec la
hauteur limite de la file (`hauteur-max` dans son `bedwars.yml`) ; RBW Sky Rise et Sky Rise Resources sur SkyRise ; First Rush sur Acropolis, Ambush, Aqil, Cascade,
Crogorm, Frosted, Gelato, Lighthouse, Lotus et Nebuc. Une map absente du serveur est sautée (la
console le dit au démarrage). Quand un mode a deux maps prêtes ou plus, le joueur **choisit sa
map** en cliquant le mode dans le sélecteur (ou `/queue first-rush Gelato`), ou prend « Random
map » pour attendre moins ; il ne joue qu'avec ceux qui ont choisi la même map ou n'importe
laquelle. C'est pareil pour les modes classés (Ranked). Avec « Random map », la map est tirée au
hasard à chaque partie, une autre que la dernière du mode (sa copie est préparée à l'avance, pour
ne pas attendre).

Une map sert à un mode si elle a au moins autant d'équipes complètes que le mode a d'équipes,
qu'elle en ait exactement autant ou plus (les équipes prennent alors des îles éloignées, ou
voisines en First Rush) : Antenna, à deux équipes, est une des 20 maps des Ranked, pas la seule. Une équipe est complète avec son spawn, son lit, son générateur et son shop. Une map
d'attack and defense compte deux camps : sa base et ses attaquants.

Pour une map d'Hypixel, [tools/bedwars-maps](../../tools/bedwars-maps/README.md) trouve tous ces
points à partir des lits, des coffres et des îles, et écrit le `bedwars.yml` : il ne reste qu'à
les vérifier en jeu.

**La map de démo** : au premier démarrage, le plugin crée `bw-demo`, une map à lui (deux îles
rouge et bleue face à face, un milieu avec un générateur d'émeraude et deux îles de diamant), pour
jouer tout de suite. Elle ne sert que tant qu'aucune des maps du mode ne peut l'accueillir.
`carte-demo: false` dans le config.yml l'empêche de la créer.

## Les copies

Chaque partie se joue dans une copie de sa map (`bw_<map>_<n>`), jamais dans la map elle-même.
La première copie est faite quelques secondes après le démarrage, les suivantes quand il n'y en a
plus de libre (pendant ce temps, les joueurs gardent leur place dans la file). Après une partie, la
copie retire les blocs posés, remet les lits et les blocs que l'eau ou les blocs avaient
remplacés, et sert à la partie suivante. Les copies sont supprimées quand le serveur s'arrête (ou,
s'il a été coupé net, au démarrage suivant).
`parties-max` limite le nombre de copies, donc de parties en même temps. À la limite, une partie
qui attend une map sans copie libre fait de la place : une copie libre d'une autre map est
retirée.

## Configuration

`plugins/RagoBedwars/config.yml` : les modes joués (leurs ids dans le config.yml du lobby) avec
leurs maps, les modes joués sur des îles voisines, `parties-max`, `carte-demo`, le temps de
réapparition, la forge (le fer d'un nœud, l'or, les maximums, la vitesse de chaque map), la vitesse
et le maximum des générateurs de diamant et d'émeraude (trois tiers), les minutes des événements,
la vitesse, le recul et les dégâts des boules de feu. L'ancienne forme de `modes:` (une
simple liste) se lit encore : chaque mode sur toutes les maps.

## Construire et tester

```bash
./gradlew :rago-bedwars:build
```

Les maps (lecture et écriture de `bedwars.yml`, les maps de chaque mode, les îles d'un duel et
de First Rush), la forge de chaque map, le recul des boules de feu, le catalogue du shop et la
lecture des ids Hypixel, les améliorations et les pièges (prix, noms, vitesse de la forge, la
base, le menu), les objets spéciaux (la Pop-up Tower et son échelle, le Bridge Egg), la
configuration et la map de démo ont des tests unitaires. Une partie de Ranked Bedwars 1v1 et un
First Rush sur la map de démo sont joués par deux bots sur un vrai serveur : voir
[tools/lobby-check](../../tools/lobby-check/README.md).
