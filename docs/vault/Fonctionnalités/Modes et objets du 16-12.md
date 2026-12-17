---
type: fonctionnalité
tags: [duels, bedwars, objets, nouveaux-modes]
maj: 2026-12-16
code: bukkit/rago-bedwars (GameItems, BreachGame, PickBanGame, SkyClaimGame, LivingBedGame, ChainedGame), bukkit/rago-lobby (PlayerClones, menus)
---
# Modes et objets du 16/12

Demande d'Abel (15/12) : « Fais tout les mods et tout les nouveau item, créé de nouvelle map optimizé puor le game sens, le block placement, les possiblité de jouer et de faire des moove mais faut aussi qu'elle soit belle, et se base sur les maps connue de hypixel et minemen. Pousse les mods loins, reflechit, pousse la reflexion il faut qu'il soit le plus complet possible. »

La liste vient de [[Idées de nouveaux modes]] (« Liste avancée de modes et d'objets innovants », 14/12). Les cinq modes sont dans [[Duels]], en dernier. Chaque map est faite par le plugin au premier démarrage ; elle est **inspirée** des mesures des maps connues (distances, hauteurs, place autour du lit), **pas copiée**.

PR empilées : #140 (objets) → #141 (Breach) → #142 (Pick & Ban Bed Fight) → #143 (Sky Claim) → #144 (Living Bed) → #145 (Chained), chacune sur la précédente, la première sur #139.

Pas finis (arrêtés par la limite d'usage, rien de poussé) : Sky Heist, Bot Lanes, Ghost Ranked et Ascent (travail commencé dans leurs worktrees), Rago Cup (pas commencé).

## Les nouveaux objets : Wind Charge, Launch Pad, Grapple Rod, Decoy, Recall, Smoke Bomb, Bed Lock, Sonar (PR #140)

Demande d'Abel (15/12) : « Fais tout les mods et tout les nouveau item […] il faut qu'il soit le plus complet possible. » Ce sont les 8 objets de la liste du 14/12 ([[Idées de nouveaux modes]]).

Branche `claude/new-items`, PR #140.

### Fait
- **8 objets communs** dans rago-bedwars, chacun dans sa classe : `WindCharge`, `LaunchPad`, `GrappleRod`, `Decoy`, `Recall`, `SmokeBomb`, `BedLock`, `Sonar`.
  - `GameItem` les liste et `GameItems` les gère dans chaque partie.
  - Chaque objet a un nom et une description en anglais, et une attente par joueur (`attente-ms`).
  - Tout est nettoyé à la mort, au départ, à la fin de la partie et à chaque manche de Rush to Mid.
- **Wind Charge** (étoile de feu d'artifice cyan) : on la lance. À l'impact, une rafale pousse tous ceux qui sont près, le lanceur compris, sans dégâts ni bloc cassé.
  - La poussée et la portée sont exactement celles de la fireball.
  - Lancée à ses pieds, elle fait un saut.
  - Elle compte comme un coup : le kill dans le vide va au lanceur.
- **Launch Pad** (bloc de slime) : on le pose. Le premier joueur qui marche dessus est lancé tout droit vers le haut, puis le bloc disparaît.
  - La poussée est celle du slime du lobby, 1,3 vers le haut.
  - Pas de dégâts de chute pendant 8 s, comme le Wind Boost.
  - On ne peut pas le poser sous un plafond plus bas que le saut.
  - Un ennemi peut le prendre.
- **Grapple Rod** (canne à pêche) : quand le crochet est planté dans un bloc, il tire le joueur vers lui ; sur un joueur, c'est une canne normale.
  - 3 tirs, visibles sur la barre d'usure ; portée 32 blocs.
  - La poussée suit la formule du crochet du lobby, plafonnée à celle du Wind Boost (1,6 en avant, 1,9 vers le haut).
- **Decoy** (tête de joueur) : un clone du joueur (son skin, son nom, son armure, son épée) court 3 s là où il regarde, puis disparaît.
  - Le clone existe seulement côté client : aucune entité sur le serveur, il est montré seulement à ceux qui voient le joueur.
  - Il disparaît au premier coup (épée, flèche, boule de neige) et le frappeur lit « That was a decoy! ». Les coups des coéquipiers ne font rien.
  - Il court à la vitesse du sprint vanilla, monte une marche, s'arrête contre un mur et tombe des bords.
- **Recall** (montre) : un clic pose une balise ; un second clic, entre 0,5 et 8 s plus tard, ramène dessus.
  - Prendre un coup éteint la balise, et on ne peut pas en poser une autre pendant 3 s.
  - Une balise recouverte par un bloc est refusée.
  - L'objet n'est consommé que quand il ramène le joueur.
- **Smoke Bomb** (étoile grise) : on la lance. Elle fait un nuage de 3 blocs de rayon pendant 6 s.
  - Tous ceux qui sont dedans (le lanceur et ses coéquipiers aussi) ont Cécité 1 s, renouvelée chaque seconde.
- **Bed Lock** (crochet) : à 5 blocs au plus de son lit, le lit devient incassable 4 s ; en Emerald Rush+, c'est le bloc d'émeraude.
  - Une fois par vie, et un seul verrou à la fois par équipe.
  - Des étincelles le montrent, les attaquants sont prévenus, et un essai de casse dit « This bed is locked! N s left. ».
- **Sonar** (œil de l'End) : pendant 3 s, l'équipe voit des colonnes de particules au-dessus des ennemis à moins de 24 blocs.
  - Les ennemis trouvés reçoivent un titre, un message et un ping.
- **Où ils sont** (clé `objets-speciaux.<objet>.jeux` du `config.yml` de RagoBedwars) :
  - **Wind Charge** : Rising Void, Battle Royale, Fireball Royale ; dans les coffres, 2 à la fois.
  - **Launch Pad** : Rising Void, Battle Royale ; dans les coffres.
  - **Grapple Rod** : Battle Royale et Bed Hunt dans les coffres ; Rail Rush, un à chaque vie.
  - **Decoy** : Bed Hunt et Battle Royale dans les coffres ; Emerald Rush+ dans la boutique, à 1 vie.
  - **Recall** : Emerald Rush+ dans la boutique, à 1 vie ; Rail Rush, un à chaque vie ; Fireball Royale dans les coffres.
  - **Smoke Bomb** : Rush to Mid dans la boutique, à 2 ors ; Tower Fast, une à chaque vie.
  - **Bed Lock** : Emerald Rush+ et Fireball Royale, dans le kit à chaque vie ; jamais dans un coffre ni une boutique.
  - **Sonar** : Bed Hunt et Battle Royale ; dans les coffres.
- **Exclusions** : jamais dans Bridge Race ; la Smoke Bomb et le Sonar jamais dans les modes invisibles. Les modes classiques ne changent pas. Une config qui en met là est refusée au chargement.
- **`/items`** (op, `rago.bedwars.admin`) : `/items` liste les objets ; `/items <objet|all> [1-64]` les donne dans n'importe quelle partie, pour les essais.
- **Une API pour les prochains modes** (Pick & Ban Bed Fight, Breach, Sky Heist) :
  - dans `GameItem` : `create`, `loot` et `sold` ;
  - dans `BedwarsGame` : `offeredItems`, `giveItems`, `objective` et `hidesPlayers` ;
  - `ShopCatalog.withItems` ;
  - `LobbyService.spawnClone`, dans rago-lobby : la nouvelle classe `PlayerClones`, faite de paquets seulement.
- **Tests :**
  - 27 nouveaux tests, dans `GameItemTest`, `MovementItemsTest`, `TacticalItemsTest` et `SpecialItemsSettingsTest`.
  - Builds verts : bedwars 481 tests, lobby 488 tests, 0 échec.
- **Config du serveur :** `travail/af-items/install_config_bedwars.py <plugins/RagoBedwars/config.yml>` ajoute la section `objets-speciaux:` à la fin.
  - Il est idempotent : le second passage dit « already done ».
  - Il a été essayé à blanc sur des copies LF et CRLF.
- **Rien d'autre à installer :** pas de nouveau monde et pas de changement dans la config du lobby. Il faut les deux jars (le Decoy a besoin de rago-lobby).

### Choix de Claude
- **Les modes de chaque objet** sont ceux de la liste du 14/12, sauf les modes qui n'existent pas encore : Breach, Sky Heist, et le Bed Lock en Bed Fight 2v2 (la consigne : les modes classiques ne changent pas).
- **Pas de Launch Pad dans Bridge Race**, comme le dit la consigne.
- **Comment chaque mode les donne :**
  - Les modes à coffres (Battle Royale, Fireball Royale, Bed Hunt) les ajoutent à leur butin à partir d'un palier ; Rising Void les ajoute à ses coffres de ravitaillement, sans palier :
    - palier 1 : Wind Charge, Launch Pad, Grapple Rod ;
    - palier 2 : Decoy, Recall, Smoke Bomb, Sonar.
  - Les modes à boutique (Emerald Rush+, Rush to Mid) les vendent.
  - Rail Rush et Tower Fast, qui n'ont ni coffres ni boutique, en donnent un de chaque à chaque vie.
- **Prix dans les boutiques** :
  - Wind Charge : 24 fers ;
  - Launch Pad : 4 ors ;
  - Grapple Rod : 6 ors ;
  - Decoy : 3 ors ;
  - Recall : 4 ors ;
  - Smoke Bomb : 2 ors ;
  - Sonar : 3 ors.
  - En Emerald Rush+, chaque objet coûte 1 vie, réglable dans `emerald-rush.boutique`.
- **Le Bed Lock** est un objet de kit, jamais un butin : une fois par vie, comme dans la liste.
- **Les matériaux** : étoile de feu d'artifice (Wind Charge et Smoke Bomb, aux couleurs différentes), slime, canne à pêche, tête de joueur, montre, crochet, œil de l'End.
- **Les contres** :
  - la Smoke Bomb aveugle aussi son équipe ;
  - le Launch Pad sert à tous ;
  - le Recall s'éteint quand on est touché ;
  - le Sonar prévient ceux qu'il trouve ;
  - le Bed Lock se voit et ne se cumule pas ;
  - le Decoy tombe au premier coup.
- **Aucune valeur de recul inventée** : fireball, slime du lobby, crochet du lobby plafonné au Wind Boost, sprint vanilla pour le clone.
- **`/items`** marche dans toutes les parties, même celles qui n'ont pas l'objet, pour pouvoir tout essayer.

### À VÉRIFIER en jeu avec Abel
- **Launch Pad** : le slime du lobby donne 1,3 vers le haut **et** 3,5 vers l'avant ; ici, c'est seulement vers le haut (environ 7 à 8 blocs). Est-ce assez haut ?
- **Grapple Rod** : la sensation du tir (le plafond 1,6 / 1,9) et les 3 usages.
- **Decoy** :
  - le rendu du clone (skin, armure, épée) ;
  - les coups qui le touchent ;
  - le clone d'un joueur « nick » ;
  - aucun RagoBot ne sait que c'est un leurre.
- **Wind Charge** : la distance du lancer (celle d'une boule de neige) et la force de la rafale, qui est celle de la fireball.
- **Smoke Bomb** : le rayon de 3 et les 6 s ; un nuage à chaque vie en Tower Fast, est-ce trop ?
- **Sonar** : le rayon de 24 blocs.
- **Bed Lock** : à chaque vie en Fireball Royale, est-ce trop fort ?
- **Les quantités et les prix** : en particulier le Decoy et le Recall à 1 vie en Emerald Rush+, et les objets dans les coffres (assez souvent ? trop souvent ?).
- **Les fusions** avec les autres branches AF (Chained, Living Bed, Sky Claim) : conflits possibles sur `BedwarsGame`, `BedwarsHost`, `BedwarsSettings` et la fin du `config.yml`.

## Breach (PR #141)

- **Breach** (`breach-2v2`, `breach-3v3`, `breach-4v4`, 16/12, branche `claude/breach`, PR #141 ; Abel : « Fais tout les mods et tout les nouveau item, créé de nouvelle map optimizé puor le game sens, le block placement, les possiblité de jouer et de faire des moove mais faut aussi qu'elle soit belle, et se base sur les maps connue de hypixel et minemen. Pousse les mods loins, reflechit, pousse la reflexion il faut qu'il soit le plus complet possible. ») : un mode à **deux sites de bombe** avec les blocs de Bed Wars, joué dans RagoBedwars (`BreachGame`, qui étend `BedFightGame`). À la différence d'Attack and Defense, qui n'a qu'un lit, les défenseurs tiennent **deux lits, le Site A et le Site B**, et les attaquants choisissent où frapper. Le mode se joue sur **notre propre map, `RagoKasbah`** (`BreachMap`), que le plugin construit la première fois qu'elle est jouée et qui ne sert qu'à ce mode.
  - **La map.** Une kasbah du désert au-dessus du vide, d'environ 74 × 79 blocs, en grès lisse et ciselé, grès rouge, argile, prismarine sombre et lanternes de mer, avec des rondins d'acacia.
    - Au nord, **le Keep** des défenseurs (le spawn sur la laine bleue) s'ouvre sur deux **Ramparts**, un vers chaque site.
    - Au sud, **la Gatehouse** des attaquants (le spawn sur la laine rouge) ouvre trois chemins.
      - **A Long** et **B Long** longent le bord sud jusqu'à **A Main** et **B Main**. De là, on passe par **A Arch**, un pont ouvert qui est la longue ligne de vue de la map, ou par **B Tunnel**, couvert, haut de 3 blocs, avec des fenêtres pour regarder.
      - La **Mid Lane** s'arrête à 5 blocs du **Mid** : c'est le chemin rapide, à condition de bridger sous les yeux du Mid.
    - **Le Mid** a une fontaine surélevée de 2 blocs (le terrain haut, avec un obélisque pour se cacher) et des murets. **A Short** et **B Short** sont deux passerelles de 2 de large, sans muret, au-dessus du vide, qui mènent au flanc de chaque site.
    - **Le Site A** : le lit est dans une alcôve du hall, sous un toit, dans une défense de Bed Fight (end stone autour du lit, planches de chêne autour). Une colonnade borde le côté du vide. Dans le coin, **le Minaret** s'élève de 9 blocs (échelle et trappe) et voit l'Arch et le Short.
    - **Le Site B** : le lit est à découvert sous un anneau de poutres porté par quatre piliers (on peut tomber dessus d'en haut), dans de l'end stone autour de la laine. Dans le coin, **la B Terrace** est 5 marches plus haut.
    - Le Keep est à 11 blocs de vide du Mid.
    - On construit jusqu'à y 80 (16 blocs au-dessus du sol) ; le vide tue sous y 44.
    - Rien ne tombe ni ne pourrit.
    - **Le sol est en miroir** (x vers −x), mais ce qui est posé dessus diffère d'un site à l'autre. **Les deux sites sont à la même distance à pied** de chaque spawn (test de parcours) : le Keep est à 39 pas de A comme de B, la Gatehouse à 87.
  - **Les manches.** Une vie par manche.
    - **La charge** est une Nether Star « Breach Charge », dans le dernier slot de la hotbar, donnée au hasard à un attaquant. Avant la manche, Q la passe à l'attaquant suivant.
    - On la pose en restant **accroupi 4 s** contre le lit d'un site, en le regardant. Un coup, un pas ou un relâchement fait recommencer.
    - Si son porteur meurt, part ou la jette (Q), la charge reste là où il se tenait : une étoile au-dessus d'une flamme. Un attaquant la ramasse en marchant dessus, un défenseur jamais. Les attaquants savent où elle est (le nom de la zone), les défenseurs non.
    - Posée, elle brûle **40 s** avec des bips qui accélèrent. Les défenseurs la désamorcent **accroupis 5 s** contre le lit. Une fois la moitié atteinte, elle est acquise : un coup ou un relâchement ramène à la moitié, sinon à zéro.
    - Si elle explose, le lit disparaît dans une énorme explosion d'effets seulement (ni dégâts, ni poussée), et la manche va aux attaquants.
    - **Les attaquants gagnent** si la charge explose ou si tous les défenseurs sont morts. **Les défenseurs gagnent** s'ils la désamorcent, s'ils tuent tous les attaquants avant la pose, ou si **100 s** passent sans pose. Après la pose, tuer les attaquants ne suffit plus.
  - **L'économie.** Avant chaque manche, chacun est dans son spawn et **la boutique est ouverte 10 s**.
    - Elle s'ouvre seule ; un clic droit la rouvre.
    - Elle vend : laine, end stone, échelles, planches, épées en pierre et en fer, maille, bottes en fer, pommes d'or, fireballs, TNT, et **le Decoy, la Smoke Bomb et le Sonar**.
    - On paie avec sa **banque** [fer, or, émeraudes] :
      - au départ et à la mi-temps : 32 fer et 2 or ;
      - une manche gagnée : 40/4 ;
      - une manche perdue : 24/2, plus 8/1 par défaite de suite au-delà de la première (3 fois au plus) ;
      - un kill : 8 fer ;
      - une pose : 8/1 pour chaque attaquant ;
      - un désamorçage : 8/1 pour celui qui le fait ;
      - jamais plus de 128/16.
    - Ce qui n'est pas dépensé revient dans la banque.
    - **Qui survit garde ce qu'il a** (sauf la charge), avec sa laine remise à 64. Qui est mort repart du kit de Bed Fight (celui du lobby, tel que chacun l'a rangé), en cuir.
  - **Le match.** Le premier à **5 manches** gagne. Après 4 manches, c'est **la mi-temps** : les côtés s'échangent, et les banques et les kits repartent comme au début.
    - À 4-4, c'est **la prolongation** : les côtés alternent à chaque manche, chaque banque a au moins 48/6, et il faut **deux manches d'avance**. Après 6 manches de prolongation, la prochaine manche gagnée l'emporte.
    - La map est remise comme au début entre les manches : les blocs posés partent, les lits et leurs défenses reviennent.
    - Il n'y a pas de dégâts de chute (comme en Bed Fight) et pas de perle.
  - **L'affichage.** Les titres ATTACK et DEFEND, puis le décompte et GO!.
    - **Au-dessus de la hotbar**, chacun lit la zone où il se trouve (« A Main », « Mid », « B Tunnel », « A Minaret », « Mid Fountain »…), ou la barre de la pose ou du désamorçage en cours.
    - En fin de manche : ROUND WON ou ROUND LOST, le score, et le **MVP de la manche**. En fin de partie, le récap de toutes les manches.
    - La sidebar montre :
      - le temps de la boutique, de la manche ou de la charge ;
      - la manche (« first to 5 » ou Overtime) ;
      - Defense et Attack, avec leurs manches gagnées et leurs joueurs en vie ;
      - où est la charge ;
      - la banque et les kills.
  - **Le reste.**
    - Les morts regardent un coéquipier encore en vie.
    - Un côté vide perd la partie.
    - `/forcestart` est accepté. Avec un seul côté, ce côté attaque toujours, et la partie ne compte dans aucune stat.
    - Les kills comptent dans les kills du mode, et chaque charge qui explose compte comme un lit cassé pour celui qui l'a posée. La victoire et la défaite sont comptées par mode.
  - **Les réglages** sont dans la section `breach:` du config.yml de RagoBedwars (des choix de Claude, à régler en jeu avec Abel). Les objets se règlent par `objets-speciaux.decoy/smoke_bomb/sonar.jeux` (+ `breach`).
  - **Le menu.**
    - Texte du groupe : « Rounds of one life: attackers plant a charge on Site A or B, defenders defuse it. Buy each round, swap at half time. First to 5. 2v2, 3v3 or 4v4. »
    - 2v2 : « plant on A or B, or defuse. » ; 3v3 : « split the sites, trade kills. » ; 4v4 : « fake a site, hit the other. »
    - Le groupe Breach (2v2, 3v3, 4v4, icône Nether Star) est le dernier des Duels, et Breach 2v2 le dernier du Double.
  - **Pas d'ELO pour l'instant.** Pour le classer : de nouveaux modes `breach-ranked-2v2/3v3/4v4` (`classe: true`), une ligne dans `elo.partage` et un nom « Breach ». Ce sont de nouvelles clés, aucun autre ELO ne change ; la marche à suivre est écrite en commentaire dans le config du lobby.
  - Pas encore installé ni joué.

### Choix de Claude

- Le nom du mode (Breach) et celui de la map (RagoKasbah, une kasbah du désert). Le plan est original : ce n'est la copie d'aucune map de Hypixel, de Minemen ni d'un jeu de bombe. Les repères repris sont des mesures, pas des plans :
  - un rush au Mid de 40 à 60 blocs sur Hypixel et Minemen ;
  - des défenseurs qui s'installent les premiers (39 pas contre 87) ;
  - deux sites à la même distance.
- Les deux sites sont volontairement différents : A est fermé, couvert et a une hauteur (le Minaret) ; B est ouvert, on peut tomber dessus d'en haut, et il a une terrasse.
- Les deux chemins vers chaque site sont différents eux aussi : Arch est ouvert, Tunnel est fermé. La Mid Lane est coupée de 5 blocs, à bridger.
- **Pas de Bed Lock** : la pose ne casse pas le lit. Après la pose, les attaquants peuvent remurer le lit, et les défenseurs doivent alors casser la défense pour désamorcer.
- Pas de perles (elles sauteraient les chemins de la map). Pas de dégâts de chute (hérité de Bed Fight).
- L'explosion de la charge ne fait que des effets : aucune vitesse n'est donnée à un joueur. La règle « ne jamais inventer un recul » est donc respectée.
- Un attaquant ramasse la charge en marchant dessus. Le joueur qui l'a jetée doit attendre 2 s avant de la reprendre.
- Le désamorçage garde la moitié une fois qu'elle est atteinte. La pose, elle, recommence à zéro.
- Toutes les durées et toute l'économie sont des choix de Claude :
  - les durées : 10 s de boutique, 100 s de manche, 4 s de pose, 40 s de mèche, 5 s de désamorçage ;
  - l'économie : la banque de départ, les gains, le bonus de défaites, le plafond, la banque de prolongation ;
  - le premier à 5 et les 6 manches de prolongation.
- La boutique ne vend pas d'épée en diamant ni d'armure en fer complète. Elle propose les blocs pour bridger, remurer et grimper (laine, end stone, échelles, planches), ainsi que les fireballs et la TNT pour ouvrir une défense.
- Le kit est celui de Bed Fight (`kit-de: bed-fight-1v1`), rangé par chacun dans l'éditeur.
- Les spawns sont côte à côte, à 2 blocs d'écart (0, −2, +2, −4, +4).
- Les poses et les désamorçages ne sont pas encore des stats à part (à faire plus tard, avec de nouvelles clés).
- Pas d'ELO : seulement le crochet expliqué en commentaire.

### À VÉRIFIER en jeu

- Le rythme : est-ce que 100 s suffisent aux attaquants pour traverser, casser une défense et poser en 2v2 comme en 4v4 ? Est-ce que 40 s de mèche et 5 s de désamorçage laissent une vraie reprise de site ?
- L'économie : peut-on acheter une épée ou une armure au départ, mais pas les deux ? Les équipes qui perdent remontent-elles assez vite ?
- La barre au-dessus de la hotbar (action bar, envoyée par NMS) sous PandaSpigot : est-ce qu'elle s'affiche ? Une erreur n'est notée qu'une fois dans la console.
- Le marqueur de la charge au sol (l'étoile au-dessus d'une flamme) : est-il assez visible de loin ? Le ramassage à 1,5 bloc se fait-il bien ?
- La pose et le désamorçage « en regardant le lit » : est-ce naturel, ou trop strict à travers la défense ?
- Les morts qui regardent un coéquipier : la caméra suit-elle bien et change-t-elle quand ce coéquipier meurt ?
- Les spawns en 3v3 et 4v4 : la place sur la laine, personne dans un mur.
- La map en vrai (vue seulement de haut, `kasbah.png`) :
  - la beauté ;
  - l'échelle et la trappe du Minaret ;
  - les marches de la B Terrace ;
  - les fenêtres du B Tunnel ;
  - la fontaine du Mid ;
  - l'équilibre entre A (couvert) et B (ouvert).
- La remise de la map entre les manches en 4v4 : est-ce que ça laggue ?
- L'explosion finale : les effets, et le lit qui revient bien à la manche suivante.

## Pick & Ban Bed Fight (PR #142)

- **Pick & Ban Bed Fight** (`pick-ban-bed-fight-1v1`, `pick-ban-bed-fight-2v2`, 16/12)
  - **Origine :** l'item 7 de la liste des modes. Abel, 15/12 : « Pousse les mods loins, reflechit, pousse la reflexion il faut qu'il soit le plus complet possible ».
  - **Code :** RagoBedwars, `PickBanGame` (une sous-classe de `BedFightGame`), `PickBanDraft`, `PickBanMenu`, `PickBanItem` et `PickBanStats`.
  - **Le principe :** c'est un Bed Fight précédé d'une draft. Il n'y a qu'une draft par partie : ni manches ni shop, contrairement à Eco Rounds et Handicap.
  - **Pendant la draft :**
    - Les joueurs restent figés à leur spawn.
    - Le côté A est tiré au sort.
    - Les bans alternent : A, B, A, B.
    - Les picks suivent un serpent : A, B, B, A, A, B. Le côté qui banne en premier choisit en dernier.
    - On choisit parmi 11 objets : les 8 nouveaux (Wind Charge, Launch Pad, Grapple Rod, Decoy, Recall, Smoke Bomb, Bed Lock, Sonar), plus la perle, la fireball et la TNT.
  - **Les picks sont exclusifs :** un objet banni ou pris disparaît pour les deux côtés. Chaque côté sait donc ce que l'autre aura, et la draft devient un jeu de contres.
  - **Le menu** est un coffre double :
    - Les objets sont rangés en trois rangées : Mouvement, Siège, Ruses.
    - Le lore de chaque objet dit ce qu'il fait, comment le contrer et combien on en reçoit par vie.
    - On y voit aussi l'horloge (le nombre d'objets = les secondes restantes), l'ordre des tours, et les bans et picks des deux côtés.
    - Chaque étape joue un son.
    - Un clic droit rouvre le menu.
  - **Les tours :** chaque tour dure 7 s (`secondes-tour`).
    - À la fin du temps, le tour prend la suggestion du coéquipier, sinon un objet tiré au sort.
    - Après 2 tours manqués de suite (`tours-manques`), le côté n'a plus que 3 s par tour (`secondes-absent`) jusqu'à ce qu'il choisisse de nouveau.
    - Une draft complète dure environ 70 s au plus.
  - **En 2v2 :**
    - Les deux joueurs d'un côté choisissent chacun à leur tour.
    - L'autre suggère d'un clic, et le menu montre sa suggestion.
    - Le chat d'équipe reste normal.
  - **Un départ pendant la draft :** le tour passe au coéquipier. Un côté vide perd, comme en Bed Fight.
  - **Après la draft :** un compte à rebours de 5 s pour lire les picks, puis le Bed Fight normal (on revient tant que son lit tient).
  - **Le stuff à chaque vie :**
    - Le kit Bed Fight, tel que le joueur l'a rangé (`kit-de: bed-fight-1v1`).
    - Plus les picks de son côté, dans les quantités de `pick-ban.quantites` : 2 Wind Charges, 2 fireballs, 1 de chaque autre objet.
    - Le Bed Lock n'est donné que tant que le lit tient.
  - **L'affichage :** le scoreboard montre les picks des deux côtés pendant toute la partie, et le résumé de fin rappelle la draft.
  - **Party et /forcestart :** `/forcestart` marche et une party joue en deux équipes. Ces parties ne comptent pas dans les stats.
  - **Les stats** (`plugins/RagoBedwars/pick-ban.yml`, de nouvelles clés, rien n'est supprimé) :
    - par mode : `games` ;
    - par objet : `bans`, `picks`, `first-picks`, `wins`, `losses` et `draws`.
    - `/pickban [mode]` (staff) affiche les taux de ban, de pick et de victoire.
  - **Les maps :** deux maps à nous, faites par le plugin la première fois qu'elles sont jouées. Le côté sud est le côté nord tourné d'un demi-tour.
    - **`RagoArsenal`** (`RagoArsenalMap`) : une forteresse de pierre, avec des bastions, des tours, un donjon au milieu avec un pont surélevé, et des rochers à flèche sur les flancs.
    - **`RagoReef`** (`RagoReefMap`) : un atoll de prismarine et de grès, avec des bases arrondies, un disque au milieu avec un phare, des hauts-fonds et des piliers de corail.
  - **Les mesures des maps :**
    - Le spawn est derrière le lit.
    - Le lit est dans une défense Bed Fight peu épaisse : de l'end stone et des planches, libérée au départ.
    - Les lits sont à 46 blocs l'un de l'autre, et les fronts des bases à 30.
    - Le couloir du milieu fait 10 blocs : il faut des blocs, une perle ou le grappin pour le traverser.
    - Sur les flancs, les trous font de 5 à 9 blocs, pour la Wind Charge.
    - La limite de construction est à 78 et le vide à 44.
  - **Les spots des objets :**
    - Launch Pad : des emplacements marqués, avec 12 blocs de hauteur libre, mènent à des hauteurs (6 à 8 blocs) qu'aucun saut n'atteint.
    - Grapple : des ancres (flèches, piliers, tours) à portée depuis le front de chaque base.
    - Smoke et Decoy : des murets de couvert sur les bases et au milieu.
  - **Lobby :** le groupe `pick-ban` (livre et plume) est le dernier des Duels. Le 2v2 est aussi le dernier du Double.

### Choix de Claude
- **Picks exclusifs plutôt que partagés :**
  - Avec des picks partagés, les deux côtés prendraient les mêmes objets forts.
  - Avec des picks exclusifs, chaque pick enlève une option à l'adversaire, et le dernier pick est un contre.
- **L'ordre « esport » :** des bans alternés, puis des picks en serpent. Le premier à bannir choisit en dernier, ce qui équilibre l'avantage du premier pick.
- **2 bans et 3 picks par côté** dans un pool de 11 objets : il reste toujours au moins un objet en trop (10 objets sont pris).
- **Les quantités** sont pensées pour l'équilibre : 2 Wind Charges et 2 fireballs, mais 1 seul Recall, 1 seule TNT et 1 seul Bed Lock.
- **La suggestion du coéquipier** est prise quand le temps est écoulé, et les tours raccourcissent pour un côté absent : une draft ne bloque jamais la partie.
- **Les stats** ne comptent que les parties de la file (pas les parties privées ni celles lancées avec /forcestart), pour que les taux servent à l'équilibrage.
- **Deux maps** de styles différents (pierre et mer), toutes deux symétriques par un demi-tour, pour que tout soit parfaitement équitable.
- **Une défense peu épaisse,** pour que le Bed Lock et la TNT comptent.
- **Le couloir du milieu à 10 blocs,** plus long que le saut de la Wind Charge : traverser coûte des blocs, une perle ou le grappin.
- Aucune valeur de knockback ou de poussée n'a été inventée : les objets gardent les valeurs du commit des objets.
- Les noms RagoArsenal et RagoReef ont été vérifiés : ils ne sont pas utilisés ailleurs.

### À VÉRIFIER en jeu
- **La portée de la Wind Charge :** un trou de 9 blocs passe-t-il, et le couloir de 10 est-il bien infranchissable sans blocs ? La valeur `MAX_GAP` = 9 vient des sauts à la fireball de Rago Blaze.
- **Le Launch Pad :** arrive-t-on bien sur le pont, la tour ou le phare depuis les emplacements marqués ?
- **Le grappin :** les ancres sont-elles toutes atteignables (portée 32, 3 tractions) ?
- **La TNT :** casse-t-elle l'end stone de la défense, comme le dit son lore ?
- **La durée de la draft** (7 s par tour, environ 70 s en tout) : trop longue ou trop courte ?
- **L'équilibre :** à lire avec `/pickban` après quelques parties (Recall, Smoke et Sonar à 1, Wind Charge à 2).
- **Le menu :** est-il lisible en 1v1 et en 2v2 ? La suggestion du coéquipier est-elle claire ?
- **Le serveur :** il ne doit pas avoir de mondes `RagoArsenal` ni `RagoReef`, pour que le plugin les construise.
- **La CI :** la ligne « Bed Wars maps ready » de `ci.yml` et de `run-lobby-test.sh`, et `site/web/src/data/game.json` (`npm run data:check`), n'ont pas été touchées : ce n'était pas à moi de le faire. Elles devront sans doute ajouter les deux maps et les deux modes.

## Sky Claim (PR #143)

- **Sky Claim** (`sky-claim-2v2`, `sky-claim-4v4`, 15/12, branche `claude/sky-claim`, PR #143 ; liste des nouveaux modes, point 2 : « chaque laine de sa couleur posée au-dessus du vide rapporte … le pont, c'est le score » ; Abel le 15/12 : « Fais tout les mods … créé de nouvelle map optimizé puor le game sens, le block placement … mais faut aussi qu'elle soit belle, et se base sur les maps connue de hypixel et minemen ») : `sky-claim-2v2` et `sky-claim-4v4` (RagoBedwars, `SkyClaimGame` qui étend `BedFightGame`, `SkyClaimTerritory`) sur **notre propre map, `RagoClaim`** (`SkyClaimMap`), faite par le plugin la première fois qu'elle est jouée, jouée par ce mode seul (`MapStore.ownModesOnly`) ; **deux citadelles dans le ciel**, rouge à l'ouest, bleue à l'est, la même map pour les deux équipes vue dans un miroir (chacune a la voie haute au nord, la voie basse au sud) ; **la citadelle** : un pont de quartz bordé de prismarine sombre, le spawn sur un pad d'argile de l'équipe devant un portail garni de sa laine, deux murets de couverture à l'avant, des lanternes marines sur des poteaux ; le **Balcony** (escalier qui monte à une terrasse 5 blocs au-dessus du sol, départ de la voie haute) et le **Dock** (escalier qui descend à un quai 5 blocs en dessous, départ de la voie basse) ; entre les deux, **le Field** : le vide entre les bases (71 × 45 colonnes), dont les seuls blocs de la map sont les **ancres** d'où partent les ponts : de chaque côté le **Cairn** (3 × 3 d'andésite au niveau du sol, voie du milieu), le **Perch** (tour fine de prismarine, à la hauteur du Balcony) et la **Buoy** (à la hauteur du Dock) ; au milieu, à tous : **la Crown** (9 × 9 de vide encadré de quatre obélisques de quartz), **l'Eyrie** (flèche blanche sur la voie haute, au nord) et **le Hollow** (îlot sur la voie basse, au sud), chacune avec son nom flottant et ce que vaut une case ; les distances : 16 blocs de vide de la base au Cairn, 11 du Cairn aux obélisques, 17 puis 16 sur la voie haute, 17 puis 15 sur la basse (repères : les maps Hypixel à 4 équipes, 15 à 25 de la base à l'île de diamant puis au milieu ; jamais une copie) ; limite de construction 12 blocs au-dessus du sol, 8 en dessous au plus bas, vide mortel 20 sous le sol ; aucune île ne s'élargit en descendant (qui tombe tombe dans le vide, jamais sur une corniche) ; rien ne tombe, ne coule ni ne saute ; **le jeu** : toutes les 5 s (une **pulsation**), chaque case du Field (une colonne x, z) que couvre au moins un bloc de laine de la couleur d'une équipe au-dessus du vide rapporte 1 point à cette équipe, une seule fois par pulsation quel que soit le nombre de blocs dedans (un pilier = 1 case, un pont = 1 case par bloc : **le pont, c'est le score**) ; ×3 dans la Crown, ×2 dans l'Eyrie et le Hollow, et **tout ×2 dans la dernière minute** (titre « FINAL MINUTE », laine de tout le monde remplie) ; les deux équipes peuvent couvrir la même case à deux hauteurs, seul l'effacement la reprend ; une seconde couche sous un pont ne rapporte rien mais garde les cases si la première saute ; **boules de feu, TNT et cisailles effacent la laine adverse** (les points déjà gagnés restent) ; une zone est tenue par l'équipe qui y a le plus de cases (annoncé à chaque changement, son contour en poussière de la couleur de l'équipe, blanc si personne) ; le kit : épée en bois, cisailles, 64 laines, 2 boules de feu, 1 TNT, armure en cuir de l'équipe (éditeur de kit) ; recharges : +16 laines toutes les 10 s (max 64), +1 boule de feu toutes les 20 s (max 3), +1 TNT toutes les 45 s (max 1) ; un kill rapporte +16 laines et +1 boule de feu ; **pas de lit** : une mort n'est jamais la dernière, retour en 3 s au plus, avec seulement la laine, les boules de feu et la TNT qu'on avait (mourir ne remplit rien) ; **remontée** : une équipe à 15 % ou plus derrière le meneur, ou avec moins de joueurs présents, reçoit une boule de feu de plus à mi-chemin entre deux recharges ; aucun bloc de la map ne se casse, rien sur un spawn ni loin hors de l'arène ; aucun recul nouveau (boules de feu et TNT de l'hôte) ; **la fin** : à 4:00, le plus de points gagne, à égalité le plus de cases, sinon égalité (comptée comme telle) ; **règle de pitié** : une avance de 600 points par joueur d'une équipe (1 200 en 2v2, 2 400 en 4v4) gagne tout de suite ; un joueur qui part : règles habituelles de Bed Wars (une équipe vide perd, `/rejoin` après une déconnexion), sa laine continue de rapporter tant qu'elle tient ; la sidebar : le temps (×2 en dernière minute), les points de chaque équipe et leur gain à la dernière pulsation, qui tient chaque zone, ses cases, ses effacements et ses kills ; la barre d'action : les points, les gains et « Pulse in Ns » (nouveau `LobbyService.actionBar`) ; titres : « GO! », « FINAL MINUTE », les 5 dernières secondes, « takes the lead » (au plus un toutes les 15 s, jamais dans les 15 premières), « -N blocks by X » à l'équipe qui perd 8 blocs ou plus d'un coup ; trois messages d'accueil (le but, les zones et l'effacement, la mort et le temps) ; le résumé de fin : le score final, **Top Claimer** (points), **Top Eraser** (blocs effacés), **Top Killer**, et la ligne de chaque joueur ; nouveau crochet `blasted` dans `BedwarsGame` (ce qu'une boule de feu ou une TNT a cassé, et qui l'a lancée) ; réglages `sky-claim:` de RagoBedwars (des choix de Claude, à régler en jeu avec Abel) ; textes du menu : « Cover the void with your wool: every square scores, the middle most. Blow up their bridges with fireballs. 2v2 or 4v4. », 2v2 « your bridges are your score. », 4v4 « claim the sky, erase theirs. » ; le groupe Sky Claim (2v2, 4v4) dernier des Duels (icône laine bleu clair), Sky Claim 2v2 dernier du Double ; stats par mode habituelles, pas d'ELO ; `/forcestart` l'accepte ; pas encore installé ni joué ; choix de Claude listés dans les [[Questions ouvertes]].

### Choix de Claude (à confirmer avec Abel)

- Score à la **pulsation** (une case tenue rapporte tant qu'elle tient) plutôt qu'un point par bloc posé : sinon c'est une course de pose où l'effacement ne compte pas ; ici tenir un pont = le défendre, effacer celui d'en face = couper son revenu.
- **Une case = une colonne** (x, z) : un pilier ne vaut qu'une case, seuls les ponts paient ; un bloc compte s'il n'y a rien de la map en dessous, dans le Field (pas sur les ancres, pas au-dessus des bases).
- Pas de durée minimale de tenue : ce qui est debout à la pulsation compte.
- Trois zones bonus (Crown ×3, Eyrie et Hollow ×2), une par voie, pour que chaque voie ait un enjeu.
- Dernière minute ×2 avec la laine remplie : un retour reste possible jusqu'au bout.
- Pas de lit, réapparition en 3 s (comme Bed Fight) avec ce qu'on portait : mourir exprès ne recharge pas.
- Kit : épée en bois (pas mieux, le combat n'est pas le but), cisailles, 64 laines, 2 boules de feu, 1 TNT ; recharges 16 laines/10 s, 1 boule de feu/20 s (max 3), 1 TNT/45 s (max 1) ; kill = +16 laines +1 boule de feu.
- Remontée par les **boules de feu** (l'outil qui efface) plutôt que par des points offerts : seuil 15 % ou moins de joueurs.
- Règle de pitié à 600 points par joueur ; égalité départagée par les cases, puis vraie égalité.
- Durée 4:00, pulsation 5 s.
- La map : citadelles de quartz et prismarine (thème « ciel »), écarts de 15 à 17 blocs (ponts longs, à la Hypixel), voies à ±5 blocs, limite à +12.
- Contours des zones en poussière colorée, titre de prise de tête limité à un toutes les 15 s, gros effacement annoncé à partir de 8 blocs.

### À VÉRIFIER en jeu

- Toutes les valeurs de `sky-claim:` (durée, pulsation, poids, recharges, pitié, retard) : des choix de Claude.
- Les contours en poussière : la couleur (astuce des offsets de la poussière de redstone en 1.8), la visibilité, et le coût (environ 150 paquets par seconde par partie).
- Le niveau de la règle de pitié (600 par joueur) : ni trop tôt, ni jamais.
- La boule de feu en plus de l'équipe en retard : assez pour revenir, pas trop.
- Les annonces de zone : pas trop de messages quand une zone change de main à chaque pulsation.
- La barre d'action et la sidebar lisibles en 4v4.
- La map : beauté, distances des ponts (assez longues sans être pénibles), voies haute et basse vraiment jouées, sauts en boule de feu, couverture des murets, que personne ne reste coincé sur une ancre.
- La première création du monde `RagoClaim` (ligne `Map RagoClaim created by the plugin` dans le journal).

## Living Bed (PR #144)

- **Living Bed** (`living-bed-3v3`, `living-bed-4v4`, 16/12). C'est le n° 3 de la « Liste avancée de modes et d'objets innovants » (14/12) : « pas de lit ; l'équipe réapparaît à côté de son Capitaine tant qu'il vit (pas s'il a été touché dans les 3 dernières secondes) ; Capitaine mort = lit cassé ». Abel, le 15/12 : « Fais tout les mods [...] Pousse les mods loins, reflechit, pousse la reflexion il faut qu'il soit le plus complet possible. »
  - Le code : RagoBedwars, `LivingBedGame`. Le mode se joue sur **notre propre map, `RagoHaven`** (`LivingBedMap`).
  - **Le principe.** Une partie de Bed Wars (générateurs, boutique, améliorations, pièges), mais **sans lit** :
    - chaque équipe élit un **Capitaine** ;
    - tant qu'il vit, un coéquipier mort réapparaît **à côté de lui** ;
    - Capitaine mort = lit cassé.
  - **L'élection.** Pendant le compte à rebours (`vote-secondes`, 15 s) :
    - chacun vote dans un menu des joueurs de son équipe ; voter pour soi, c'est se porter volontaire ;
    - un clic droit rouvre le vote ;
    - le compte à rebours tombe à 3 s quand tout le monde a voté.
    - Au départ, le plus de voix l'emporte ; à égalité, le volontaire d'abord, puis le hasard. Cet ordre est **l'ordre de succession**.
    - Le chef de partie n'est pas Capitaine d'office.
  - **Voir le Capitaine.**
    - Il porte une **bannière de son équipe** à la place du casque en cuir. Elle garde la Protection du casque mais donne un point d'armure de moins : c'est le prix de la couronne.
    - Une **couronne de poussière d'or** tourne au-dessus de sa tête.
    - Un `♛` est affiché devant son nom.
    - La sidebar montre la vie de chaque Capitaine, et à chacun son Capitaine et sa distance.
    - Chaque kit a un **Captain Tracker**, une boussole qui vise le Capitaine ennemi le plus proche. Un clic droit dit où sont tous les Capitaines.
    - Un Capitaine ne peut pas acheter de potion d'invisibilité. Un héritier qui en a bu une la perd en prenant la couronne.
  - **La réapparition.**
    - Elle se fait au temps habituel, à 2 à `distance-max` (4) blocs du Capitaine, sur la place la plus sûre :
      - le plus de sol autour (sur un pont, on reste sur le pont ; on évite le bord d'une île) ;
      - la même hauteur d'abord ;
      - loin de l'ennemi le plus proche ;
      - jamais dans un mur, une toile ou sur un cactus.
    - Seulement si le Capitaine est **au sol** et qu'aucun ennemi ne l'a touché depuis `combat-secondes` (3 s, la valeur d'Abel).
    - Sinon, « CAPTAIN UNDER ATTACK » : on attend au plus `attente-max-secondes` (4 s), puis on réapparaît à sa base.
    - La protection de réapparition habituelle (1,5 s) s'applique.
    - L'équipe reçoit « Your Captain is under attack! », au plus une fois toutes les 8 s.
  - **La chute du Capitaine.**
    - Le lit est cassé : le tueur a un lit dans ses stats, et tout le monde voit « CAPTAIN DOWN > ... ».
    - L'équipe voit « CAPTAIN DOWN! You will no longer respawn! ».
    - L'ancien Capitaine réapparaît une fois à sa base, puis il est à sa dernière vie comme les autres.
    - À `fin-des-lits` (25:00, « Captains Fall » sur la sidebar), tous les Capitaines tombent. À `fin-de-partie` (35:00), c'est l'égalité.
  - **Les départs.**
    - Un Capitaine qui part en plein combat (touché dans les 10 s du crédit d'un kill) tombe, crédité à l'ennemi.
    - Sinon, le suivant dans l'ordre de succession prend la couronne.
    - Sans héritier, le Capitaine tombe.
  - **La fin.** Le tableau de fin donne, pour chaque équipe, son Capitaine et son sort (« still standing », « slain by ... », « fell »). La ligne de chacun donne ses kills, ses kills finaux et ses « Captains slain ».
  - **La map `RagoHaven`.**
    - Elle est faite par le plugin la première fois qu'elle est jouée. Elle est dans `MapStore.ownModesOnly`.
    - Elle est originale. Elle reprend les mesures des maps 3v3/4v4 connues, pas leur plan :
      - une île de 25 × 23 par équipe ;
      - une trentaine de blocs de vide jusqu'au milieu ;
      - les diamants sur une île à part ;
      - les émeraudes au milieu ;
      - la limite à 20 blocs au-dessus du sol.
    - Elle est la même pour les deux équipes après un demi-tour : rouge à l'ouest, bleue à l'est.
    - **Les Havens.** Chacun a le spawn sur la laine de l'équipe, la forge, la boutique à gauche et les améliorations à droite. Deux tours d'angle avec échelle. Au fond, **le Keep** : une salle de pierre avec une porte devant et une derrière, un trône (le « point du lit ») et une trappe vers le toit, où un Capitaine peut se cacher.
    - **Le Heart.** Une île ronde 2 blocs plus haute, avec un monument de quartz au centre et un générateur d'émeraudes de chaque côté.
    - **Les flancs.** Pour chaque équipe : une **Watchpost** (tour, la hauteur, au-dessus du chemin vers les diamants adverses), une **Lantern isle** (pavillon couvert), son **Grove** (île verte, générateur de diamants) et une **Stepstone** basse. Ensemble, une chaîne d'îles de chaque côté : la route de flanc.
  - **Le reste.**
    - Les stats sont seulement sous les nouveaux ids de mode ; aucune clé existante ne change.
    - `/forcestart` l'accepte.
    - Dans le menu : le groupe « Living Bed » (casque en or), **dernier des Duels**, avec 3v3 et 4v4.
    - Réglages : `living-bed:` de RagoBedwars.
    - Pas encore installé ni joué.
    - Les choix de Claude sont listés dans les [[Questions ouvertes]].

### Choix de Claude

- Le Capitaine est **élu** par son équipe (menu pendant le compte à rebours), pas tiré au hasard ni donné au chef de partie : choisir son Capitaine fait partie du jeu. Départage : volontaire, puis hasard.
- L'ordre du vote sert d'**ordre de succession** quand un Capitaine quitte hors combat. Un Capitaine qui fuit en plein combat tombe quand même : quitter ne sauve pas l'équipe.
- Le Capitaine est **visible de partout** : couronne de poussière, `♛`, sa vie sur la sidebar, la boussole Captain Tracker dans chaque kit, pas d'invisibilité. Sans cela, le traquer serait du hasard.
- Le prix de la couronne : la bannière remplace le casque en cuir (un point d'armure de moins, la Protection gardée).
- La réapparition demande le Capitaine **au sol** en plus des 3 s sans coup : le faire sauter ou le renvoyer en l'air coupe aussi les retours. On n'attend que 4 s au plus avant la base, pour ne pas bloquer un joueur.
- La place de réapparition : 2 à 4 blocs, le plus de sol autour, même hauteur, loin de l'ennemi. Jamais collé au Capitaine (on ne bloque pas ses coups), jamais au bord du vide.
- Capitaine mort = lit cassé, **crédité comme un lit** au tueur (stat de lit existante sous les nouveaux ids de mode). L'ancien Capitaine garde une réapparition à sa base, comme un joueur dont le lit vient de tomber.
- Les temps : vote 15 s, combat 3 s (Abel), attente 4 s, distance 4, événements 5/10/15/20, fin des lits 25:00, fin 35:00 (égalité).
- La map : un Keep avec trône comme « point du lit » à défendre ou d'où se cacher, des tours et une Watchpost pour la hauteur, une route de flanc par les îles de diamants, le Heart plus haut avec ses deux émeraudes.
- Le menu : catégorie Duels (comme Rail Rush et Bridge Race), en dernier, icône casque en or.

### À VÉRIFIER en jeu

- Toutes les valeurs de `living-bed:` (vote, combat, attente, distance, événements) : des choix de Claude, sauf les 3 s.
- La place de réapparition sur un pont de 1 bloc, sur une tour, dans le Keep et près du vide : toujours sûre, jamais dans un bloc.
- La couronne de poussière d'or et la bannière : bien visibles de loin, pas trop chargées en 4v4.
- Le Captain Tracker : la boussole suit bien le Capitaine ennemi le plus proche, le message du clic droit est clair.
- Le menu du vote : il s'ouvre bien au départ, le clic droit le rouvre, le compte à rebours tombe à 3 s quand tous ont voté.
- Que le chef de partie ne soit pas Capitaine d'office convienne à Abel.
- La map : beauté, distances (ponts ni trop courts ni trop longs), le Keep (cachette trop forte ou non), la route de flanc vraiment jouée, l'équilibre entre les deux équipes.
- La catégorie Duels plutôt qu'une autre.
- La première création du monde `RagoHaven` (ligne `Map RagoHaven created by the plugin` dans le journal).

## Chained (PR #145)

Liste des modes d'Abel, point 10 : « Bed Fight 2v2 et 3v3. Les coéquipiers sont reliés : 6 blocs max entre joueurs liés. Celui qui tombe tire l'autre, sauf si l'autre est accroupi sur un bloc (ancre), qui les retient tous les deux. » C'est un mode pour les vidéos de créateurs.

### Fait
- **Nouveau mode** Chained dans Duels, en dernier :
  - `chained-2v2` et `chained-3v3`, de genre `chained` dans rago-bedwars (`ChainedGame`, qui étend `BedFightGame`) ;
  - le reste est du Bed Fight : kit Bed Fight tel que chaque joueur l'a rangé (`kit-de: bed-fight-1v1`), lits, knockback normal, horloge, fin ;
  - stats sous les ids `chained-2v2` et `chained-3v3`. Ce sont de nouvelles clés ; rien d'existant n'est touché.
- **La chaîne** (classe `Tether`, sans valeur de poussée inventée) :
  - **Molle :** à moins de 6 blocs, elle ne fait rien.
  - **Tendue :** elle annule la vitesse à laquelle les deux s'écartent. Cette vitesse est partagée comme entre deux corps de même poids : celui qui tombe donne la moitié de sa chute à l'autre.
  - **Traction :** puis elle les rapproche comme la laisse vanilla 1.8.8 (`EntityCreature` : au-delà de 6 blocs, `dir*|dir|*0.4` par tick, casse à 10), sans jamais les renvoyer au-delà de sa longueur.
  - **Au bord du vide :** si l'un pend sous l'autre qui est au sol, celui du dessus est traîné vers le bord.
- **L'ancre** (accroupi sur un bloc, avec de la prise) :
  - elle ne bouge pas et retient l'autre ; si elle recule, elle le remonte ;
  - **Prise :** 3 s quand elle retient quelqu'un dans le vide, deux fois plus vite épuisée si elle en retient deux (le milieu d'un 3v3) ;
  - **Recharge :** la prise revient entière en 10 s quand elle ne retient personne ;
  - **Lâcher :** quand la prise est épuisée, la chaîne de l'ancre est lâche pendant 2 s ;
  - si le vol est désactivé, une prise s'arrête à 70 ticks, avant le kick « flying » à 80 ;
  - **Sauvetage :** une prise qui finit avec le coéquipier de nouveau sur un bloc compte comme un « Save ».
- **Le ping :**
  - le serveur voit le joueur avec un aller-retour de retard ; un joueur en l'air est donc projeté un aller-retour plus loin avec la physique du client ;
  - une seule vitesse est envoyée par aller-retour, et la traction ferme l'écart sur cet aller-retour ;
  - le knockback d'un ennemi n'est jamais touché : la chaîne attend que le serveur le voie ;
  - simulé dans `TetherTest` jusqu'à 200 ms : le joueur retenu se stabilise près de 6 blocs au lieu de rebondir.
- **Lien trop étiré :** un lien étiré de plus de 4 blocs au-delà de sa longueur (respawn, téléportation, lag) est rattaché là où sont les joueurs, puis raccourcit à mesure qu'ils se rapprochent. Pas d'arrachement à travers la map.
- **3v3 :**
  - les trois sont attachés en ligne A–B–C, dans un ordre tiré au début ; le milieu tient les deux bouts ;
  - pendant le respawn du milieu, ou après sa mort finale, A et C sont reliés entre eux ;
  - le dernier d'une équipe joue sans chaîne.
- **Affichage :**
  - **Chaîne :** particules de la couleur de l'équipe ; elle pend quand elle est molle, devient rouge quand elle est lâche, et des étincelles marquent l'ancre.
  - **Barres :** la barre d'XP montre la prise, le niveau la distance au coéquipier le plus proche.
  - **Scoreboard :** chaque lien (`4/6` en vert, jaune si tendu, rouge si lâche), la prise (en %, ou « slipping »), les kills et les saves.
  - **Sons :** au début d'une prise, à un save, et quand une prise lâche.
  - **Messages :** un message d'accueil explique la chaîne ; les joueurs sont prévenus quand ils sont rattachés ou quand ils sont les derniers de l'équipe.
- **Mort dans le vide :** un joueur tiré par la chaîne est crédité à l'ennemi qui a frappé son coéquipier (« was dragged into the void by »).
- **Fin :** le résumé affiche les saves, et le tableau de fin ajoute « Best Anchor ».
- **Party et /forcestart :** une party seule reste une seule équipe face à une équipe vide, jamais le 1v2 du Bed Fight.
- **Nouvelle map** `RagoMoorings` (Rago Moorings, classe `ChainedMap`), construite par le plugin la première fois qu'on la joue :
  - **Disposition :** deux quais de port face à face au-dessus du vide, identiques à un demi-tour près.
  - **Mesures :** celles des maps Bed Fight connues, avec un plan à nous : îles d'environ 20 blocs de profondeur, spawns à 40 blocs, lit au centre sous une défense end stone et planches, limite de construction 7 blocs au-dessus du sol.
  - **Le milieu :** 29 blocs de vide entre les fronts, rien sur le chemin : on bridge à deux, côte à côte.
  - **Largeur :** fronts de 19 blocs et voies de 9 autour de la défense, assez pour deux joueurs liés côte à côte.
  - **Sous chaque front :** un mur de quai avec deux passerelles 4 blocs plus bas et des échelles pour remonter ; on y atterrit, ou son coéquipier nous y descend.
  - **Points d'ancrage :** deux bouées au milieu du vide, un bloc sous le sol, pour ancrer à mi-chemin, et le Mooring 4 blocs sous la ligne du milieu, pour un clutch.
  - **Thème :** un phare de la couleur de l'équipe, une grue, des caisses pour se couvrir ; briques de pierre, ponts en sapin et chêne noir, lanternes marines. Rien ne tombe, ne pourrit ni ne saute.
  - Le nom est dans `MapStore.ownModesOnly`. Le nom « Chained » est déjà celui d'une map ranked dans `mondes` : le monde s'appelle donc RagoMoorings.
- **Réglages** (`chained:` dans le config.yml de rago-bedwars) :
  - `corde-blocs: 6` (de 3 à 10) ;
  - `prise-secondes: 3` (de 1 à 10) ;
  - `recharge-prise-secondes: 10` (de 1 à 120) ;
  - `lacher-secondes: 2` (de 1 à 10) ;
  - `traction: 0.4` (de 0.0 à 1.0, la laisse vanilla).
- **Scripts de config** (patch en place, idempotents, testés deux fois sur des copies, aussi en CRLF et sans les ancres) :
  - `travail/af-chained/install_config_bedwars.py` → `plugins/RagoBedwars/config.yml`
  - `travail/af-chained/install_config_lobby.py` → `plugins/RagoLobby/config.yml`
- **Tests :**
  - nouveaux : `TetherTest` (10), `ChainedGameTest` (9), `ChainedMapTest` (7 : symétrie, spawns, lits, défense, rien ne tombe ni ne flotte, limites, marche depuis le spawn) ;
  - mis à jour : `BedwarsSettingsTest`, `LobbySettingsTest` ;
  - builds verts : bedwars 481 et lobby 488 tests, 0 échec.

### Choix de Claude
- **La physique de la chaîne :** les vitesses viennent des joueurs eux-mêmes et de la laisse vanilla (0.4). Aucune valeur de poussée inventée ; la physique du client sert seulement à prévoir où sera le joueur.
- **Les limites de l'ancre :** 3 s de prise, 10 s de recharge, 2 s de lâcher. Le but est qu'on ne puisse pas ancrer à l'infini, ni bloquer un coéquipier dans le vide.
- **3v3 en ligne :** une ligne plutôt que tous attachés à un seul. Le milieu a un vrai rôle, et chaque chute peut entraîner toute l'équipe.
- **Le dernier d'une équipe joue sans chaîne**, pour qu'un joueur resté seul ne soit pas puni deux fois.
- **Le crédit du kill :** un joueur tiré dans le vide par la chaîne compte pour l'ennemi qui a frappé son coéquipier. Les saves s'affichent en jeu mais ne sont pas enregistrés en stat.
- **Le knockback :** le Bed Fight normal n'est jamais modifié ; la chaîne n'agit qu'après que le coup a été encaissé.
- **La map :** une seule pour le 2v2 et le 3v3, pensée pour deux à trois joueurs liés (largeurs, bouées, passerelles).

### À VÉRIFIER en jeu avec Abel
- Les valeurs de prise, recharge et lâcher (3 s / 10 s / 2 s) : trop ou pas assez ?
- La sensation de la chaîne avec du ping (testée en simulation seulement, jusqu'à 200 ms) et la traction de 0.4.
- Le dessin de la chaîne : lisible sans gêner le PvP ?
- La map en jeu : largeur des quais, bouées, passerelles, distance de 29 blocs à bridger à deux.
- Le nom du mode « Chained », alors qu'une map ranked s'appelle déjà « Chained ».
- Le serveur ne doit pas avoir de monde `RagoMoorings` pour que le plugin le construise.
- Fusion avec les autres branches AF : conflits possibles sur `RagoBedwars.java` (`ctfMap`), `BedwarsSettings.java`, les config.yml, `LobbySettingsTest` (nombre de modes, fin de la liste Duels).
