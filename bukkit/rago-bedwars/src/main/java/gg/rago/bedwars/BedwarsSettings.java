package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import gg.rago.game.LoneRotation;
import gg.rago.game.PairRotation;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/** The settings of config.yml, checked. Immutable. */
final class BedwarsSettings {

    /**
     * A generator: one item every so many ticks on average, at most so many lying on it. They drop
     * in batches of one of these sizes, drawn at random (the iron of a forge: 2 at once), the next
     * batch waiting as many times the ticks.
     */
    static final class Rate {
        final int ticks;
        final int max;
        final int[] batches;

        Rate(int ticks, int max) {
            this(ticks, max, new int[] {1});
        }

        Rate(int ticks, int max, int[] batches) {
            this.ticks = ticks;
            this.max = max;
            this.batches = batches.clone();
        }
    }

    /** The speed of an island forge, as on Hypixel: its number of iron nodes. */
    enum Speed {
        SLOW(1, "lente"), MEDIUM(2, "moyenne"), FAST(3, "rapide");

        final int nodes;
        final String word;

        Speed(int nodes, String word) {
            this.nodes = nodes;
            this.word = word;
        }

        /** lente, moyenne or rapide (or slow, medium, fast); null for another word. */
        static Speed of(String word) {
            String key = word.trim().toLowerCase(java.util.Locale.ROOT);
            for (Speed speed : values()) {
                if (speed.word.equals(key) || speed.name().toLowerCase(java.util.Locale.ROOT).equals(key)) {
                    return speed;
                }
            }
            return null;
        }
    }

    /**
     * The island forges, as on Hypixel: each iron node drops an ingot every so many seconds; a forge
     * has the nodes of its map's speed, one more on a map of four teams or fewer; the iron comes in
     * batches (2 ingots at once); gold at its own pace, faster on a map of four teams or fewer;
     * twice as fast at the start of the game.
     */
    static final class Forge {
        final double nodeSeconds;
        final double goldSeconds;
        final double fewTeamsGoldSeconds;
        final int maxIron;
        final int maxGold;
        final int fastStartSeconds;
        final int[] ironBatches;
        final Speed fallback;
        /** By map name in lower case: the speed in solo, then with teams of two or more. */
        final Map<String, Speed[]> maps;
        /** By mode id: what its forges have instead, on every map. */
        final Map<String, ModeForge> modes;

        Forge(double nodeSeconds, double goldSeconds, int maxIron, int maxGold, int fastStartSeconds, Speed fallback,
                Map<String, Speed[]> maps) {
            this(nodeSeconds, goldSeconds, goldSeconds, maxIron, maxGold, fastStartSeconds, new int[] {1}, fallback, maps,
                    Collections.<String, ModeForge>emptyMap());
        }

        Forge(double nodeSeconds, double goldSeconds, double fewTeamsGoldSeconds, int maxIron, int maxGold,
                int fastStartSeconds, int[] ironBatches, Speed fallback, Map<String, Speed[]> maps,
                Map<String, ModeForge> modes) {
            this.nodeSeconds = nodeSeconds;
            this.goldSeconds = goldSeconds;
            this.fewTeamsGoldSeconds = fewTeamsGoldSeconds;
            this.maxIron = maxIron;
            this.maxGold = maxGold;
            this.fastStartSeconds = fastStartSeconds;
            this.ironBatches = ironBatches.clone();
            this.fallback = fallback;
            this.maps = Collections.unmodifiableMap(maps);
            this.modes = Collections.unmodifiableMap(modes);
        }

        /**
         * The forges of a game of this mode: those of forge.modes for it (one speed on every map,
         * their gold), else the maps' own.
         */
        Forge forMode(String modeId) {
            ModeForge mode = modes.get(modeId);
            if (mode == null) {
                return this;
            }
            double gold = mode.goldSeconds > 0 ? mode.goldSeconds : goldSeconds;
            double fewTeamsGold = mode.goldSeconds > 0 ? mode.goldSeconds : fewTeamsGoldSeconds;
            return new Forge(mode.ironSeconds > 0 ? mode.ironSeconds : nodeSeconds, gold, fewTeamsGold, maxIron, maxGold, fastStartSeconds, ironBatches,
                    mode.speed != null ? mode.speed : fallback,
                    mode.speed != null ? Collections.<String, Speed[]>emptyMap() : maps, Collections.<String, ModeForge>emptyMap());
        }

        /** The speed of this map's forge for teams of this many players. */
        Speed speed(String map, int teamSize) {
            Speed[] speeds = maps.get(map.toLowerCase(java.util.Locale.ROOT));
            return speeds == null ? fallback : speeds[teamSize <= 1 ? 0 : 1];
        }

        /** The iron of an island of this map, for a game of teams of this many players. */
        Rate iron(String map, int teamSize, int islands) {
            int nodes = speed(map, teamSize).nodes + (islands <= 4 ? 1 : 0);
            return new Rate(Math.max(1, (int) Math.round(nodeSeconds * 20 / nodes)), maxIron, ironBatches);
        }

        /** The gold of an island of a map of this many islands. */
        Rate gold(int islands) {
            double seconds = islands <= 4 ? fewTeamsGoldSeconds : goldSeconds;
            return new Rate(Math.max(1, (int) Math.round(seconds * 20)), maxGold);
        }
    }

    /**
     * What the forges of a mode have on every map: a speed (null: each map's own), the seconds of an
     * iron node (0: the usual), its gold (0: the usual).
     */
    static final class ModeForge {
        final Speed speed;
        final double ironSeconds;
        final double goldSeconds;

        ModeForge(Speed speed, double goldSeconds) {
            this(speed, 0, goldSeconds);
        }

        ModeForge(Speed speed, double ironSeconds, double goldSeconds) {
            this.speed = speed;
            this.ironSeconds = ironSeconds;
            this.goldSeconds = goldSeconds;
        }
    }

    /**
     * The fireball, as on Hypixel (the values of BedWars1058, the open copy of it): its speed at the
     * throw, in blocks a tick; the push of its blast on the players around it (within radius blocks
     * on each axis), away from the blast and upwards, which replaces the blast's own; its fixed
     * damage, armour or not, in half hearts.
     */
    /**
     * The better stuff of the player alone of a Bed Fight 1v2 (stuff-ameliore: in config.yml): the
     * tier of their leggings and boots (0 leather as the others, 1 chainmail, 2 iron, 3 diamond),
     * their sword in place of the kit's, the Protection level on their armour. Starting values, to
     * set in game with the owner.
     */
    static final class Stuff {
        final int armour;
        final Material sword;
        final int protection;

        Stuff(int armour, Material sword, int protection) {
            this.armour = armour;
            this.sword = sword;
            this.protection = protection;
        }
    }

    /**
     * The 1v2 in turn (rotation-1v2: in config.yml, Abel's ask of 29/11, « des mods 2v2 a 3 »):
     * the rounds of a Bed Fight 1v2 and of a Top BedFight 1v2, each player playing alone in turn,
     * and the points of a round won alone and by the duo. Starting values, to set in game with Abel.
     */
    static final class Rotation {
        final int bedFightRounds;
        final int topBedFightRounds;
        final int pointsAlone;
        final int pointsDuo;

        Rotation(int bedFightRounds, int topBedFightRounds, int pointsAlone, int pointsDuo) {
            this.bedFightRounds = bedFightRounds;
            this.topBedFightRounds = topBedFightRounds;
            this.pointsAlone = pointsAlone;
            this.pointsDuo = pointsDuo;
        }

        LoneRotation.Settings bedFight() {
            return new LoneRotation.Settings(bedFightRounds, pointsAlone, pointsDuo);
        }

        LoneRotation.Settings topBedFight() {
            return new LoneRotation.Settings(topBedFightRounds, pointsAlone, pointsDuo);
        }
    }

    /**
     * Chase (chase: in config.yml, Abel's mode of 29/11): the rounds and their points (each player
     * alone in turn), the seconds a round lasts (at the end the one alone has won it), the blocks the
     * one alone starts ahead of the two others, the seconds nothing is thrown, eaten nor drunk at the
     * start of a round, the armour of each side (0 leather to 3 diamond), the Protection on it, the
     * Sharpness on the swords, and the items of everyone ("id" or "id amount" of the shop). Starting
     * values, to set in game with Abel.
     */
    static final class Chase {
        /** objets: by default (Abel: blocks, fireballs, a jump potion, golden apples, an iron sword, an ender pearl, shears). */
        static final List<String> DEFAULT_ITEMS = Collections.unmodifiableList(Arrays.asList("iron_sword", "shears", "wool 64",
                "wool 64", "fireball 3", "golden_apple 2", "jump", "ender_pearl"));
        static final Chase DEFAULT = new Chase(new LoneRotation.Settings(3, 2, 1), 180, 5, 1, 3, 2, 4, 1, DEFAULT_ITEMS);

        final LoneRotation.Settings rounds;
        final int seconds;
        final int lead;
        final int lockSeconds;
        final int armourAlone;
        final int armourDuo;
        final int protection;
        final int sharpness;
        final List<String> items;

        Chase(LoneRotation.Settings rounds, int seconds, int lead, int lockSeconds, int armourAlone, int armourDuo,
                int protection, int sharpness, List<String> items) {
            this.rounds = rounds;
            this.seconds = seconds;
            this.lead = lead;
            this.lockSeconds = lockSeconds;
            this.armourAlone = armourAlone;
            this.armourDuo = armourDuo;
            this.protection = protection;
            this.sharpness = sharpness;
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
        }

        /** The items of everyone, from the shop. */
        List<RoundKit.Entry> kit(ShopCatalog catalog) {
            List<RoundKit.Entry> kit = new ArrayList<>();
            for (String item : items) {
                kit.add(RoundKit.entry(catalog, item, "chase.objets"));
            }
            return kit;
        }
    }

    /**
     * Capture the Flag (ctf: in config.yml): the captures that win, the minutes a game of The Bridge
     * and of the castles lasts at most, the seconds before a dropped flag goes back by itself.
     * Starting values, to set in game with the owner.
     */
    static final class Ctf {
        final int captures;
        final int bridgeMinutes;
        final int castleMinutes;
        final int returnSeconds;

        Ctf(int captures, int bridgeMinutes, int castleMinutes, int returnSeconds) {
            this.captures = captures;
            this.bridgeMinutes = bridgeMinutes;
            this.castleMinutes = castleMinutes;
            this.returnSeconds = returnSeconds;
        }
    }

    /**
     * Fast Bedwars (fast-bedwars: in config.yml): when its events come, in seconds of game (as the
     * six of evenements:), the ids of the items its shop sells, and whether it has the team
     * upgrades (their NPC; the diamonds of the map, which buy only them). Starting values, to set
     * in game with the owner.
     */
    static final class Fast {
        final int[] events;
        final List<String> shop;
        final boolean upgrades;

        Fast(int[] events, List<String> shop, boolean upgrades) {
            this.events = events.clone();
            this.shop = Collections.unmodifiableList(new ArrayList<>(shop));
            this.upgrades = upgrades;
        }
    }

    static final class Fireball {
        final double speed;
        final double radius;
        final double horizontal;
        final double vertical;
        final double self;
        final double enemies;
        final double teammates;

        Fireball(double speed, double radius, double horizontal, double vertical, double self, double enemies,
                double teammates) {
            this.speed = speed;
            this.radius = radius;
            this.horizontal = horizontal;
            this.vertical = vertical;
            this.self = self;
            this.enemies = enemies;
            this.teammates = teammates;
        }

        /**
         * The velocity the blast at (bx, by, bz) gives a player standing at (px, py, pz), as
         * BedWars1058 computes it: away from the blast horizontally, and up; more up when the blast
         * is under the player's feet (a fireball jump).
         */
        double[] push(double bx, double by, double bz, double px, double py, double pz) {
            double dx = bx - px;
            double dy = by - py;
            double dz = bz - pz;
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 1e-6) {
                dx = 0;
                dy = 1;
                dz = 0;
                length = 1;
            }
            double nx = dx / length;
            double ny = dy / length;
            double nz = dz / length;
            double y = ny < 0 ? ny + 1.5 : ny;
            y = y <= 0.5 ? vertical * 1.5 : y * vertical * 1.5;
            return new double[] {-nx * horizontal, y, -nz * horizontal};
        }

        /** True if a player at this offset from the blast is pushed by it. */
        boolean reaches(double dx, double dy, double dz) {
            return Math.abs(dx) <= radius && Math.abs(dy) <= radius && Math.abs(dz) <= radius;
        }
    }

    /**
     * The new items (objets-speciaux:, {@link GameItem}): the kinds of game (jeux:) that hand each one
     * out, in their loot, shop or kit (choix de Claude: Abel takes one out of a mode by taking its kind
     * out of the list), the wait between two uses of each (attente-ms) and the numbers of their rules.
     * Never in Bridge Race (Abel, 14/12: the mode is to bridge), never the Smoke Bomb nor the Sonar in a
     * mode where the players are invisible.
     */
    static final class SpecialItems {
        static final SpecialItems DEFAULT = new SpecialItems(defaultKinds(), defaultWaits(), Decoy.RUN_TICKS / 20,
                (int) (Recall.WINDOW_MS / 1000), SmokeBomb.SECONDS, SmokeBomb.RADIUS, BedLock.SECONDS, BedLock.DISTANCE,
                Sonar.SECONDS, Sonar.RADIUS, GrappleRod.MAX_SPEED, LaunchPad.UP);

        private final Map<GameItem, Set<Kind>> kinds;
        private final Map<GameItem, Long> waits;
        /** decoy.secondes: how long a Decoy runs. */
        final int decoySeconds;
        /** recall.secondes: how long a beacon waits for the second click. */
        final int recallSeconds;
        /** smoke_bomb.secondes, .rayon: how long a cloud stays, how far it reaches. */
        final int smokeSeconds;
        final double smokeRadius;
        /** bed_lock.secondes, .distance: how long a bed holds, how near it one must be. */
        final int lockSeconds;
        final double lockDistance;
        /** sonar.secondes, .rayon: how long the enemies show, how far they are found. */
        final int sonarSeconds;
        final double sonarRadius;
        /** grapple_rod.vitesse-max: the pull's top speed (the leap's forward, 1.6; À VÉRIFIER in game). */
        final double grappleSpeed;
        /** launch_pad.haut: the launch up (the lobby's slime pad, slime.haut 1.3). */
        final double padUp;

        SpecialItems(Map<GameItem, Set<Kind>> kinds, Map<GameItem, Long> waits, int decoySeconds, int recallSeconds,
                int smokeSeconds, double smokeRadius, int lockSeconds, double lockDistance, int sonarSeconds,
                double sonarRadius, double grappleSpeed, double padUp) {
            this.kinds = kinds;
            this.waits = waits;
            this.decoySeconds = decoySeconds;
            this.recallSeconds = recallSeconds;
            this.smokeSeconds = smokeSeconds;
            this.smokeRadius = smokeRadius;
            this.lockSeconds = lockSeconds;
            this.lockDistance = lockDistance;
            this.sonarSeconds = sonarSeconds;
            this.sonarRadius = sonarRadius;
            this.grappleSpeed = grappleSpeed;
            this.padUp = padUp;
        }

        /** The modes of each item (choix de Claude, 15/12). */
        static Map<GameItem, Set<Kind>> defaultKinds() {
            Map<GameItem, Set<Kind>> kinds = new EnumMap<>(GameItem.class);
            kinds.put(GameItem.WIND_CHARGE, EnumSet.of(Kind.RISING_VOID, Kind.BATTLE_ROYALE, Kind.FIREBALL_ROYALE));
            kinds.put(GameItem.LAUNCH_PAD, EnumSet.of(Kind.RISING_VOID, Kind.BATTLE_ROYALE));
            kinds.put(GameItem.GRAPPLE_ROD, EnumSet.of(Kind.BATTLE_ROYALE, Kind.BED_HUNT, Kind.RAIL_RUSH, Kind.SKY_HEIST));
            kinds.put(GameItem.DECOY, EnumSet.of(Kind.BED_HUNT, Kind.EMERALD_RUSH, Kind.BATTLE_ROYALE, Kind.BREACH,
                    Kind.SKY_HEIST));
            kinds.put(GameItem.RECALL, EnumSet.of(Kind.EMERALD_RUSH, Kind.RAIL_RUSH, Kind.FIREBALL_ROYALE, Kind.SKY_HEIST));
            kinds.put(GameItem.SMOKE_BOMB, EnumSet.of(Kind.RUSH_TO_MID, Kind.TOWER_FAST, Kind.BREACH, Kind.SKY_HEIST));
            kinds.put(GameItem.BED_LOCK, EnumSet.of(Kind.EMERALD_RUSH, Kind.FIREBALL_ROYALE));
            kinds.put(GameItem.SONAR, EnumSet.of(Kind.BED_HUNT, Kind.BATTLE_ROYALE, Kind.BREACH, Kind.SKY_HEIST));
            return kinds;
        }

        /** The waits between two uses: a double click never uses two. */
        static Map<GameItem, Long> defaultWaits() {
            Map<GameItem, Long> waits = new EnumMap<>(GameItem.class);
            waits.put(GameItem.WIND_CHARGE, WindCharge.COOLDOWN_MS);
            waits.put(GameItem.LAUNCH_PAD, 0L);
            waits.put(GameItem.GRAPPLE_ROD, 0L);
            waits.put(GameItem.DECOY, Decoy.RUN_TICKS * 50L);
            waits.put(GameItem.RECALL, Recall.AFTER_HIT_MS);
            waits.put(GameItem.SMOKE_BOMB, WindCharge.COOLDOWN_MS);
            waits.put(GameItem.BED_LOCK, WindCharge.COOLDOWN_MS);
            waits.put(GameItem.SONAR, Sonar.SECONDS * 1000L);
            return waits;
        }

        /** True if a game of this kind hands out this item. */
        boolean offers(GameItem item, Kind kind) {
            Set<Kind> in = kinds.get(item);
            return in != null && in.contains(kind);
        }

        /** The items a game of this kind hands out, in the order of {@link GameItem}. */
        List<GameItem> offered(Kind kind) {
            List<GameItem> offered = new ArrayList<>();
            for (GameItem item : GameItem.values()) {
                if (offers(item, kind)) {
                    offered.add(item);
                }
            }
            return Collections.unmodifiableList(offered);
        }

        /** The wait between two uses of this item by a player, in ms. */
        long waitMs(GameItem item) {
            Long wait = waits.get(item);
            return wait == null ? 0L : wait;
        }
    }

    static SpecialItems specialItems(ConfigurationSection config) {
        Map<GameItem, Set<Kind>> kinds = new EnumMap<>(GameItem.class);
        Map<GameItem, Long> waits = new EnumMap<>(GameItem.class);
        for (GameItem item : GameItem.values()) {
            String at = "objets-speciaux." + item.id;
            Set<Kind> in = EnumSet.noneOf(Kind.class);
            if (!config.contains(at + ".jeux")) {
                in.addAll(SpecialItems.DEFAULT.kinds.get(item));
            } else {
                for (String word : config.getStringList(at + ".jeux")) {
                    Kind kind = Kind.of(word);
                    if (kind == null) {
                        throw new IllegalArgumentException(at + ".jeux: \"" + word + "\" is no kind of game (" + Kind.words() + ")");
                    }
                    if (kind == Kind.BRIDGE_RACE) {
                        throw new IllegalArgumentException(at + ".jeux: never in bridge-race (its game is to bridge)");
                    }
                    if (kind == Kind.INVIS && item.notWhenInvisible()) {
                        throw new IllegalArgumentException(at + ".jeux: never in invis (the players are invisible there)");
                    }
                    in.add(kind);
                }
            }
            kinds.put(item, in);
            waits.put(item, (long) bounded(config, at + ".attente-ms", (int) SpecialItems.DEFAULT.waitMs(item), 0, 60_000));
        }
        String at = "objets-speciaux.";
        return new SpecialItems(kinds, waits,
                bounded(config, at + "decoy.secondes", SpecialItems.DEFAULT.decoySeconds, 1, 10),
                bounded(config, at + "recall.secondes", SpecialItems.DEFAULT.recallSeconds, 2, 30),
                bounded(config, at + "smoke_bomb.secondes", SpecialItems.DEFAULT.smokeSeconds, 1, 20),
                number(config, at + "smoke_bomb.rayon", SpecialItems.DEFAULT.smokeRadius, 1, 8),
                bounded(config, at + "bed_lock.secondes", SpecialItems.DEFAULT.lockSeconds, 1, 15),
                number(config, at + "bed_lock.distance", SpecialItems.DEFAULT.lockDistance, 1, 16),
                bounded(config, at + "sonar.secondes", SpecialItems.DEFAULT.sonarSeconds, 1, 10),
                number(config, at + "sonar.rayon", SpecialItems.DEFAULT.sonarRadius, 4, 64),
                number(config, at + "grapple_rod.vitesse-max", SpecialItems.DEFAULT.grappleSpeed, 0.5, 3.0),
                number(config, at + "launch_pad.haut", SpecialItems.DEFAULT.padUp, 0.5, 3.0));
    }

    /** The kind of game a mode plays (jeux: in config.yml). */
    enum Kind {
        /** A Bed Wars game: beds, forges, shops, until one team is left. */
        CLASSIC("classique"),
        /** Free for all with the mode's kit, no bed, back at once after a death. */
        FFA("ffa"),
        /** Free for all with the forges, diamonds, emeralds and a shop of its own, and defenses ready for top fights. */
        ARENA("arene"),
        /** Invis practice: 2 to 6 players, rounds of 2 minutes, one invisible against the others. */
        INVIS("invis"),
        /** Fast Shop: lists of items to buy as fast as possible, with the player's own quick buy. */
        FAST_SHOP("fast-shop"),
        /**
         * Top Bridge: the fight on the top bridge alone, no bed, no forge; rounds of one life to 5
         * points, or a practice without end in a party's private game.
         */
        TOP_BRIDGE("top-bridge"),
        /**
         * Top Bridge Rotation 2v2 (Abel, 29/11): Top Bridge 2v2 where the teams change at each
         * round, each player with each of the three others in turn (rotation-2v2).
         */
        TOP_BRIDGE_ROTATION("top-bridge-rotation-2v2"),
        /**
         * Attack and Defense: a map of one base and the attackers' bridge (attaquants: in its
         * bedwars.yml); two rounds, each side attacks once, as in a game.
         */
        ATTACK_DEFENSE("attaque-defense"),
        /**
         * Clutch Scenario: a real game, 1v1 to 1v4, where one team has lost its bed already (from
         * 1v2 the player alone, one life), the other keeps it under a ranked defense; iron armour,
         * a stone sword and full forges from the start.
         */
        CLUTCH_SCENARIO("clutch-scenario"),
        /**
         * Bed Fight, as on Minemen: two islands, each bed under the defense of the map, no forge
         * nor shop, the mode's kit at each life; back while the bed stands, the last team wins.
         */
        BED_FIGHT("bed-fight"),
        /**
         * Block Method 1v1 (the owner's ask of 28/11): Bed Fight as a practice against a RagoBot
         * that came for the player alone; each death starts the round again, the map as at the
         * start; a blaze rod to start it again, a map to go on on another map of the mode.
         */
        BLOCK_METHOD("block-method"),
        /**
         * Swap Bed Fight (Abel, 2/12): Bed Fight with one player of each team on the map at a time,
         * the next one taking over every swap-bed-fight.secondes-tour seconds where the other stood.
         */
        SWAP_BED_FIGHT("swap-bed-fight"),
        /**
         * Bed Fight Handicap (Abel, 2/12): Bed Fight in rounds; the winner of a round chooses a
         * handicap (no pickaxe, half the wool...), and wins the game by winning a round with
         * handicap-bed-fight.handicaps-pour-gagner of them.
         */
        HANDICAP_BED_FIGHT("handicap-bed-fight"),
        /** Bed Fight Handicap, Draft: the same, but the loser of the round chooses the winner's handicap. */
        HANDICAP_DRAFT("handicap-draft-bed-fight"),
        /**
         * Eco Rounds (Abel, 2/12: Bed Fight Economy reworked): Bed Fight in rounds with the kit of
         * Bed Wars, each round after a buy phase in the shop of Bed Wars with the iron, gold and
         * emeralds of the player's bank (eco-rounds: rounds won, kills, beds, a bonus for each round
         * lost); who survives a round keeps what they did not use.
         */
        ECO_ROUNDS("eco-rounds"),
        /** Eco Rounds, Fixed Budget: everyone has eco-rounds.budget-fixe at each round, nothing kept. */
        ECO_FIXED("eco-fixed-budget"),
        /**
         * Rising Void (Abel, 2/12; 13/12: no damage, endless wool, structures, items): on the
         * island of RisingVoid, the void eating the map layer after layer from below
         * (rising-void:); nobody is hurt, only the void eliminates; wool that never runs out, but
         * never more than a few blocks above the void; the edge of the arena closes in; supply
         * chests with items; the last team above the void wins, or at the end the most players
         * still in, then the most knock-offs.
         */
        RISING_VOID("rising-void"),
        /**
         * Emerald Rush+ (Abel, 2/12): on its own map, the Rago Quarry, emeralds from the Quarry in the
         * middle (fast) and the Geodes, one by each camp (slower), brought back to the team's emerald
         * block give lives; the lives
         * pay the shop; a death or the emerald block broken costs one (emerald-rush:); a team with
         * no life left is out at its next death.
         */
        EMERALD_RUSH("emerald-rush"),
        /**
         * RBW Roles (the analysis of 5/12): Bed Fight in 2v2 or 4v4, each player of a team in a
         * different role of Ranked Bed Wars ({@link RbwRole}), chosen during the countdown
         * (rbw-roles.secondes-choix), with its items at each life.
         */
        RBW_ROLES("rbw-roles"),
        /**
         * Bed Wars Challenges (the analysis of 5/12): a game of Ranked Bedwars where each player may
         * take on a challenge ({@link gg.rago.lobby.api.Challenge}) during the countdown
         * (challenges.secondes-choix); won with it kept, its title.
         */
        CHALLENGES("challenges"),
        /**
         * Rush to Mid (Abel, 13/12): on Aquarium with the kit of Bed Fight and no bed, every round is
         * played at the mid, held with no enemy in it rush-to-mid.secondes-tenir seconds in the first
         * round and rush-to-mid.secondes-en-plus more at each round; a shop before each round
         * ({@link RushToMidGame}).
         */
        RUSH_TO_MID("rush-to-mid"),
        /**
         * Tower Fast (Abel, 12/12: the TowerFast of Seaven Games in 1v1 and 2v2): on its own map, made
         * by the plugin ({@link TowerFastMap}), no bed; drop into the pool of the other team to score
         * ({@link TowerFastGame}), the kit of TowerFast at each life, bricks and golden apples for each
         * kill (tower-fast:).
         */
        TOWER_FAST("tower-fast"),
        /**
         * Fireball Royale (Abel, 12/12: Fireball Fight x Bed Wars; 14/12: its own map and the kit of
         * Bed Fight): on Rago Blaze ({@link RagoBlazeMap}), the beds in a defense of Bed Fight and no
         * forge, shop or upgrade; fireballs and wool given again, loot chests on the islands, the
         * watchtowers and in the middle, then a sudden death with a closing zone
         * ({@link FireballRoyaleGame}, fireball-royale:).
         */
        FIREBALL_ROYALE("fireball-royale"),
        /**
         * Rush Defense (Abel, 2/12): a practice alone on an island of Ranked Bed Wars; a budget of
         * blocks to defend the bed, then waves of a RagoBot that rushes it, a technique more each wave
         * (rush-defense:); the score is the waves held.
         */
        RUSH_DEFENSE("rush-defense"),
        /**
         * RBW Scenarios (the analysis of 5/12, game sense): alone against RagoBot on an island of
         * Ranked Bed Wars, a situation of a real game at each try ({@link ScenarioGame}), a record for
         * each (rbw-scenarios:).
         */
        RBW_SCENARIOS("rbw-scenarios"),
        /**
         * Top Bed Fight: Top Bridge's rounds of one life to 5 points on the bridge a map has on top,
         * the spawns of the map at its ends, in leather armour with the mode's kit.
         */
        TOP_BED_FIGHT("top-bed-fight"),
        /**
         * Top BedFight 1v2 (Abel, 29/11): on the bridge of Top Bed Fight, one alone in its middle,
         * the two others at its ends; rounds of one life, each player alone in turn, the points of
         * rotation-1v2.
         */
        TOP_BED_FIGHT_1V2("top-bed-fight-1v2"),
        /**
         * Chase (Abel, 29/11): on a Bed Wars map, one alone runs from the two others, one life each,
         * no bed; the one alone wins the round by killing both or by staying alive to its end; each
         * player alone in turn (chase:).
         */
        CHASE("chase"),
        /**
         * Lobby Fight: Top Bridge's rounds of one life to 5 points in the waiting lobby of the map
         * (salle-attente: in its bedwars.yml), with the kit of the FFA.
         */
        LOBBY_FIGHT("lobby-fight"),
        /** Lobby Fight FFA: the FFA in the waiting lobby of the map, open to everyone. */
        LOBBY_FIGHT_FFA("lobby-fight-ffa"),
        /**
         * Bed Break Simulator: 2 to 5 players, each in turn attacks from the top bridge with a kit
         * of bed-break: to break the bed of the others, who defend with their forge full.
         */
        BED_BREAK("bed-break"),
        /**
         * Red Rover Top Bridge (plan 6.5): three players or more on the top bridge, in 1v1 in turn,
         * each 1v1 played as Top Bridge's rounds; the settings of every Red Rover (red-rover in the
         * config.yml of RagoPractice).
         */
        RED_ROVER_TOP_BRIDGE("red-rover-top-bridge"),
        /**
         * Red Rover Top BedFight (Abel, 29/11): the Red Rover of Top Bridge, each 1v1 played as Top
         * Bed Fight on the bridge of its map.
         */
        RED_ROVER_TOP_BED_FIGHT("red-rover-top-bed-fight"),
        /**
         * Capture the Flag, The Bridge (plan 6.2): two bases joined by a bridge of clay that breaks,
         * the kit of The Bridge, a flag at the back of each base; no bed, no forge, no shop.
         */
        CTF_BRIDGE("ctf-bridge"),
        /**
         * Capture the Flag, castle against castle (plan 6.2): a big map, a castle for each team and a
         * middle, the forges, shops and upgrades of Bed Wars; a flag in each keep, no bed.
         */
        CTF_CASTLE("ctf-chateau"),
        /**
         * Fast Bedwars (plan 6.1): a game of Bed Wars made fast and simple, on the maps of Bed Wars:
         * its own forges (forge.modes), its events earlier, a smaller shop and no team upgrades by
         * default (fast-bedwars: in config.yml).
         */
        FAST_BEDWARS("fast-bedwars"),
        /**
         * 2012 Bedwars (the owner's ask of 27/11), as a rush of 2012: two great bases, each team hides
         * its bed where it likes in the first minute (else it goes behind its base), clay in the
         * place of the wool, the items and forges of a game, no team upgrades; with the diamonds
         * of the islands and the emeralds of the middle.
         */
        BEDWARS_2012("bedwars-2012"),
        /** The same without the diamond and emerald generators: the forges of the bases only. */
        BEDWARS_2012_CLASSIC("bedwars-2012-classique"),
        /**
         * The Battle Royale (Abel, 12/12): on its own map, the Rago Atlas ({@link BattleRoyaleMap}),
         * an open game of 4 to 16 players that waits on a platform in the sky, a gliding drop, loot
         * chests and supply drops, a bed to put anywhere for one more life, a map that breaks, a closing
         * zone ({@link BattleRoyaleGame}, battle-royale:).
         */
        BATTLE_ROYALE("battle-royale"),
        /**
         * Bed Hunt (Abel, 12/12: « Un mod dans une map type survie, on doit cache notre lit dans la
         * map et tuer l'adversaire et casserr son lit sauf qu'il n'y a pas de bridhe ou de bloc et peu
         * cacher notre lit dans tout la map »): on its own map, the Rago Wilds ({@link BedHuntMap}),
         * each team hides its bed anywhere, then hunts the others' with no block to place
         * ({@link BedHuntGame}, bed-hunt:).
         */
        BED_HUNT("bed-hunt"),
        /**
         * Bridge Race (Abel, 12/12: « Bridge Race pas mal avec vie limité »): on its own map, the Rago
         * Skyway ({@link BridgeRaceMap}), an open game of 2 to 8 players, each for themselves, who
         * bridge from island to island and knock each other into the void: the first on the Summit
         * wins, the fallen come back on their last checkpoint while they have lives
         * ({@link BridgeRaceGame}, bridge-race:).
         */
        BRIDGE_RACE("bridge-race"),
        /**
         * Rail Rush (Abel, 12/12: « Rail Rush pas mal : a condition de créé une map unique »): on its
         * own map, the Rago Railway ({@link RailRushMap}), each team lays rails for its cart of TNT
         * from its station to the depot of the other base, and breaks the other team's rails: the
         * first cart in the other depot wins ({@link RailRushGame}, rail-rush:).
         */
        RAIL_RUSH("rail-rush"),
        /**
         * Breach (Abel, 16/12: « Pousse les mods loins, reflechit »): on its own map, the Rago Kasbah
         * ({@link BreachMap}), two sides of 2 to 4 in rounds of one life each: the attackers carry a
         * charge to one of the defenders' two beds (Site A, Site B) and plant it, the defenders
         * defuse it or kill them all; a shop before each round paid with a bank, the sides swap at
         * half time ({@link BreachGame}, breach:).
         */
        BREACH("breach"),
        /**
         * Pick &amp; Ban Bed Fight (the vault's list of modes, item 7): Bed Fight on its own maps, Rago
         * Arsenal and Rago Reef ({@link RagoArsenalMap}, {@link RagoReefMap}), after a draft: the sides
         * ban then pick, in turn, among the new items, the pearl, the fireball and TNT; the picks come
         * on top of the kit at each life ({@link PickBanGame}, pick-ban:).
         */
        PICK_BAN("pick-ban"),
        /**
         * Sky Claim (Abel's list of new modes, item 2): on its own map, RagoClaim ({@link SkyClaimMap}),
         * each team covers the void of the Field with its wool; every few seconds each square covered
         * pays its team, the Crown and the side zones more, double in the final minute; fireballs, TNT
         * and shears erase the other team's wool. The most points wins ({@link SkyClaimGame}, sky-claim:).
         */
        SKY_CLAIM("sky-claim"),
        /**
         * Living Bed (Abel's list of 14/12, its third mode): Bed Wars without a bed, on its own map,
         * the Rago Haven ({@link LivingBedMap}); each team votes for its Captain, and respawns next to
         * them while they live (not while an enemy just hit them): the Captain dead, the team's bed is
         * broken ({@link LivingBedGame}, living-bed:).
         */
        LIVING_BED("living-bed"),
        /**
         * Chained (Abel's list of 14/12: Bed Fight 2v2 and 3v3, teammates tied by a chain of six blocks;
         * the one who falls pulls the other, unless the other sneaks on a block and holds them both): on
         * its own map, Rago Moorings ({@link ChainedMap}), {@link ChainedGame}, chained:.
         */
        CHAINED("chained"),
        /**
         * Sky Heist (Abel's advanced list, its fourth mode: an extraction game for 8 to 16 players, solo
         * or duo): loot the treasury city of Rago Bullion ({@link SkyHeistMap}), then get out through
         * one of the beacons lit in turn, ten seconds inside it, contested; only the loot brought out
         * counts, a death loses it all; a haul of the season ({@link SkyHeistGame}, sky-heist:).
         */
        SKY_HEIST("sky-heist"),
        /**
         * Bot Lanes (Abel's advanced list of new modes, item 8: Bed Wars as a MOBA): on its own map,
         * Rago Lanes ({@link BotLanesMap}), three lanes over the void, each team's RagoBots bridge
         * along them in waves to the towers and the bed of the other; the bed is shielded while all
         * its team's towers stand ({@link BotLanesGame}, bot-lanes:).
         */
        BOT_LANES("bot-lanes"),
        /**
         * Protect Our Base (Abel, 21/12: « Comme Bed Wars, mais le but est de protéger sa base »): on its
         * own map, the Rago Bastion ({@link BastionMap}), a game of Bed Wars where each team defends a
         * Core with points instead of a bed, after a fortification behind Veils; the Architect sells the
         * fortifications ({@link ProtectOurBaseGame}, protect-our-base:).
         */
        PROTECT_OUR_BASE("protect-our-base");

        /** True if this kind is played in the waiting lobby of its maps, which they must have. */
        boolean inWaitingLobby() {
            return this == LOBBY_FIGHT || this == LOBBY_FIGHT_FFA;
        }

        final String word;

        Kind(String word) {
            this.word = word;
        }

        static Kind of(String word) {
            String key = word.trim().toLowerCase(java.util.Locale.ROOT);
            for (Kind kind : values()) {
                if (kind.word.equals(key)) {
                    return kind;
                }
            }
            return null;
        }

        static String words() {
            List<String> words = new ArrayList<>();
            for (Kind kind : values()) {
                words.add(kind.word);
            }
            return String.join(", ", words);
        }
    }

    /** The modes this plugin plays, each with the names of its maps (empty: every map). */
    private final Map<String, List<String>> modes;
    /** The modes that are not a classic game, with their kind. */
    private final Map<String, Kind> kinds;
    private final int maxGames;
    private final boolean demo;
    private final int respawnSeconds;
    private final Forge forge;
    /**
     * How far from an island forge, on each side, a teammate gets what one picks up there: the split
     * (forge.partage-rayon; 2.5: the 5 x 5 blocks around it); 0: nobody.
     */
    private final double forgeShare;
    private final List<Rate> diamond;
    private final List<Rate> emerald;
    /** In seconds of game: tier II and III of the diamonds and the emeralds, the end of the beds, the end. */
    private final int diamondII;
    private final int emeraldII;
    private final int diamondIII;
    private final int emeraldIII;
    private final int bedsGone;
    private final int gameEnd;
    private final Fireball fireball;
    /** The modes whose teams play on neighbouring islands (First Rush), not opposite ones. */
    private final List<String> neighbourModes;
    /** The modes whose games have a top bridge (Top Bridge). */
    private final List<String> topBridgeModes;
    /** The modes whose games keep every forge of the map going, the empty islands' too. */
    private final List<String> allForgeModes;
    /** The modes whose games have an item shop on every island of the map, the empty ones' too. */
    private final List<String> allShopModes;
    /** equipes-exactes: see {@link #exactTeams}. */
    private List<String> exactTeamModes = Collections.emptyList();
    /** reglages-prives: see {@link #privateRules}. */
    private List<String> privateRuleModes = Collections.emptyList();
    /** ffa-privee-minutes: see {@link #privateFfaMinutes}. */
    private int privateFfaMinutes = 30;
    /** ffa-coupe-minutes: see {@link #cupFfaMinutes}. */
    private int cupFfaMinutes = 5;
    /** retour-secondes: see {@link #returnMillis}. */
    private int returnSeconds = 180;
    /** rotation-1v2: see {@link Rotation}. */
    private Rotation rotation = new Rotation(3, 6, 2, 1);
    /** chase: see {@link Chase}. */
    private Chase chase = Chase.DEFAULT;
    /** swap-bed-fight.secondes-tour: see {@link #swapSeconds}. */
    private int swapSeconds = 20;
    /** rbw-roles.secondes-choix: see {@link #rolesChoiceSeconds}. */
    private int rolesChoiceSeconds = 15;
    /** challenges.secondes-choix: see {@link #challengesChoiceSeconds}. */
    private int challengesChoiceSeconds = 15;
    /** rush-to-mid: see {@link RushToMidRules}. */
    private RushToMidRules rushToMid = RushToMidRules.DEFAULT;
    /** tower-fast: see {@link TowerFastRules}. */
    private TowerFastRules towerFast = TowerFastRules.DEFAULT;
    /** fireball-royale: see {@link FireballRoyaleRules}. */
    private FireballRoyaleRules fireballRoyale = FireballRoyaleRules.DEFAULT;
    /** battle-royale: see {@link BattleRoyaleRules}. */
    private BattleRoyaleRules battleRoyale = BattleRoyaleRules.DEFAULT;
    /** bed-hunt: see {@link BedHuntRules}. */
    private BedHuntRules bedHunt = BedHuntRules.DEFAULT;
    /** bridge-race: see {@link BridgeRaceRules}. */
    private BridgeRaceRules bridgeRace = BridgeRaceRules.DEFAULT;
    /** rail-rush: see {@link RailRushRules}. */
    private RailRushRules railRush = RailRushRules.DEFAULT;
    /** breach: see {@link BreachRules}. */
    private BreachRules breach = BreachRules.DEFAULT;
    /** sky-claim: see {@link SkyClaimRules}. */
    private SkyClaimRules skyClaim = SkyClaimRules.DEFAULT;
    /** living-bed: see {@link LivingBedRules}. */
    private LivingBedRules livingBed = LivingBedRules.DEFAULT;
    /** chained: see {@link ChainedRules}. */
    private ChainedRules chained = ChainedRules.DEFAULT;
    /** sky-heist: see {@link SkyHeistRules}. */
    private SkyHeistRules skyHeist = SkyHeistRules.DEFAULT;
    /** bot-lanes: see {@link BotLanesRules}. */
    private BotLanesRules botLanes = BotLanesRules.DEFAULT;
    /** protect-our-base: see {@link ProtectOurBaseRules}. */
    private ProtectOurBaseRules protectOurBase = ProtectOurBaseRules.DEFAULT;
    /** rbw-scenarios: see {@link ScenarioRules}. */
    private ScenarioRules scenarios = ScenarioRules.DEFAULT;
    /** pick-ban: see {@link PickBanRules}. */
    private PickBanRules pickBan = PickBanRules.DEFAULT;
    /** handicap-bed-fight: see {@link HandicapRules}. */
    private HandicapRules handicap = HandicapRules.DEFAULT;
    /** eco-rounds: see {@link EcoRules}. */
    private EcoRules eco = EcoRules.DEFAULT;
    /** rising-void: see {@link RisingVoidRules}. */
    private RisingVoidRules risingVoid = RisingVoidRules.DEFAULT;
    /** emerald-rush: see {@link EmeraldRushRules}. */
    private EmeraldRushRules emeraldRush = EmeraldRushRules.DEFAULT;
    /** rush-defense: see {@link RushDefenseRules}. */
    private RushDefenseRules rushDefense = RushDefenseRules.DEFAULT;
    /** objets-speciaux: see {@link SpecialItems}. */
    private SpecialItems specialItems = SpecialItems.DEFAULT;
    /** rotation-2v2.manches-top-bridge: see {@link #topBridgePairRounds}. */
    private int topBridgePairRounds = 6;
    /** salle-attente-privee: see {@link #privateWaitingMap}. */
    private String privateWaitingMap = "";
    /** The kits of Attack and Defense to choose from, each side its own (attaque-defense:). */
    private final List<RoundKit> attackKits;
    private final List<RoundKit> defenseKits;
    /** The Protection level on the armour of both sides of Attack and Defense (attaque-defense.protection). */
    private final int attackDefenseProtection;
    /** The kits of the attacker of the Bed Break Simulator to choose from (bed-break.kits). */
    private final List<RoundKit> bedBreakKits;
    /** The Protection level on the armour of everyone in the Bed Break Simulator (bed-break.protection). */
    private final int bedBreakProtection;
    /** The better stuff of the player alone of a Bed Fight 1v2 (stuff-ameliore:). */
    private final Stuff strongStuff;
    /** Capture the Flag (ctf:). */
    private final Ctf ctf;
    /** Fast Bedwars (fast-bedwars:). */
    private final Fast fast;

    private BedwarsSettings(Map<String, List<String>> modes, Map<String, Kind> kinds, int maxGames, boolean demo,
            int respawnSeconds, Forge forge, double forgeShare, List<Rate> diamond, List<Rate> emerald, int[] events,
            Fireball fireball,
            List<String> neighbourModes, List<String> topBridgeModes, List<String> allForgeModes, List<String> allShopModes,
            List<RoundKit> attackKits, List<RoundKit> defenseKits, int attackDefenseProtection, List<RoundKit> bedBreakKits,
            int bedBreakProtection, Stuff strongStuff, Ctf ctf, Fast fast) {
        this.modes = Collections.unmodifiableMap(modes);
        this.kinds = Collections.unmodifiableMap(kinds);
        this.maxGames = maxGames;
        this.demo = demo;
        this.respawnSeconds = respawnSeconds;
        this.forge = forge;
        this.forgeShare = forgeShare;
        this.diamond = Collections.unmodifiableList(diamond);
        this.emerald = Collections.unmodifiableList(emerald);
        this.diamondII = events[0];
        this.emeraldII = events[1];
        this.diamondIII = events[2];
        this.emeraldIII = events[3];
        this.bedsGone = events[4];
        this.gameEnd = events[5];
        this.fireball = fireball;
        this.neighbourModes = Collections.unmodifiableList(neighbourModes);
        this.topBridgeModes = Collections.unmodifiableList(topBridgeModes);
        this.allForgeModes = Collections.unmodifiableList(allForgeModes);
        this.allShopModes = Collections.unmodifiableList(allShopModes);
        this.attackKits = attackKits;
        this.defenseKits = defenseKits;
        this.attackDefenseProtection = attackDefenseProtection;
        this.bedBreakKits = bedBreakKits;
        this.bedBreakProtection = bedBreakProtection;
        this.strongStuff = strongStuff;
        this.ctf = ctf;
        this.fast = fast;
    }

    /** The word for every map, in the maps of a mode. */
    static final String EVERY_MAP = "toutes";

    /** The settings of config.yml. Throws IllegalArgumentException naming the wrong setting. */
    static BedwarsSettings read(ConfigurationSection config) {
        Map<String, List<String>> modes = modes(config);
        int maxGames = config.getInt("parties-max", 8);
        if (maxGames < 1 || maxGames > 50) {
            throw new IllegalArgumentException("parties-max: from 1 to 50");
        }
        int respawn = config.getInt("reapparition-secondes", 5);
        if (respawn < 0 || respawn > 30) {
            throw new IllegalArgumentException("reapparition-secondes: from 0 to 30");
        }
        Forge forge = forge(config);
        double forgeShare = number(config, "forge.partage-rayon", 2.5, 0, 8);
        List<Rate> diamond = tiers(config, "generateurs.diamant", new double[] {30, 23, 12}, 4);
        List<Rate> emerald = tiers(config, "generateurs.emeraude", new double[] {65, 50, 35}, 2);
        int[] events = events(config, "evenements.", new double[] {6, 12, 18, 24, 30, 45});
        Fireball fireball = new Fireball(number(config, "boule-de-feu.vitesse", 1.0, 0.1, 5),
                number(config, "boule-de-feu.rayon", 3, 1, 8),
                number(config, "boule-de-feu.recul-horizontal", 1.0, 0, 5),
                number(config, "boule-de-feu.recul-vertical", 0.65, 0, 5),
                damage(config, "boule-de-feu.degats-sur-soi", 2.0),
                damage(config, "boule-de-feu.degats-sur-les-autres", 2.0),
                damage(config, "boule-de-feu.degats-sur-les-coequipiers", 0.0));
        List<String> neighbours = new ArrayList<>();
        List<String> listed = config.contains("iles-voisines") ? config.getStringList("iles-voisines")
                : Arrays.asList("first-rush", "first-rush-duo");
        for (String mode : listed) {
            neighbours.add(modeId(mode, "iles-voisines"));
        }
        List<String> topBridge = new ArrayList<>();
        for (String mode : config.getStringList("top-bridge")) {
            topBridge.add(modeId(mode, "top-bridge"));
        }
        List<String> allForges = new ArrayList<>();
        for (String mode : config.getStringList("forges-partout")) {
            allForges.add(modeId(mode, "forges-partout"));
        }
        List<String> allShops = new ArrayList<>();
        List<String> shopsListed = config.contains("shops-partout") ? config.getStringList("shops-partout")
                : Arrays.asList("ranked-1v1", "ranked-2v2", "ranked-3v3", "ranked-4v4", "first-rush-full", "first-rush-full-duo",
                        "skyrise-resources-1v1", "skyrise-resources-2v2", "clutch-scenario-1v1", "clutch-scenario-1v2",
                        "clutch-scenario-1v3", "clutch-scenario-1v4");
        for (String mode : shopsListed) {
            allShops.add(modeId(mode, "shops-partout"));
        }
        List<RoundKit> attackKits = RoundKit.read(config.getList("attaque-defense.kits-attaque"),
                "attaque-defense.kits-attaque", RoundKit.ATTACK);
        List<RoundKit> defenseKits = RoundKit.read(config.getList("attaque-defense.kits-defense"),
                "attaque-defense.kits-defense", RoundKit.DEFENSE);
        int attackDefenseProtection = config.getInt("attaque-defense.protection", 2);
        if (attackDefenseProtection < 0 || attackDefenseProtection > 4) {
            throw new IllegalArgumentException("attaque-defense.protection: from 0 to 4");
        }
        List<RoundKit> bedBreakKits = RoundKit.read(config.getList("bed-break.kits"), "bed-break.kits", RoundKit.BED_BREAK);
        int bedBreakProtection = config.getInt("bed-break.protection", 2);
        if (bedBreakProtection < 0 || bedBreakProtection > 4) {
            throw new IllegalArgumentException("bed-break.protection: from 0 to 4");
        }
        List<String> exactTeams = new ArrayList<>();
        for (String mode : config.getStringList("equipes-exactes")) {
            exactTeams.add(modeId(mode, "equipes-exactes"));
        }
        BedwarsSettings settings = new BedwarsSettings(modes, kinds(config), maxGames, config.getBoolean("carte-demo", true),
                respawn, forge, forgeShare, diamond, emerald, events, fireball, neighbours, topBridge, allForges, allShops,
                attackKits, defenseKits, attackDefenseProtection, bedBreakKits, bedBreakProtection, strongStuff(config),
                ctf(config), fast(config));
        settings.exactTeamModes = Collections.unmodifiableList(exactTeams);
        List<String> privateRules = new ArrayList<>();
        for (String mode : config.getStringList("reglages-prives")) {
            privateRules.add(modeId(mode, "reglages-prives"));
        }
        settings.privateRuleModes = Collections.unmodifiableList(privateRules);
        int ffaMinutes = config.getInt("ffa-privee-minutes", 30);
        if (ffaMinutes < 1 || ffaMinutes > 120) {
            throw new IllegalArgumentException("ffa-privee-minutes: from 1 to 120");
        }
        settings.privateFfaMinutes = ffaMinutes;
        int cupMinutes = config.getInt("ffa-coupe-minutes", 5);
        if (cupMinutes < 1 || cupMinutes > 60) {
            throw new IllegalArgumentException("ffa-coupe-minutes: from 1 to 60");
        }
        settings.cupFfaMinutes = cupMinutes;
        int returnSeconds = config.getInt("retour-secondes", 180);
        if (returnSeconds < 10 || returnSeconds > 600) {
            throw new IllegalArgumentException("retour-secondes: from 10 to 600");
        }
        settings.returnSeconds = returnSeconds;
        settings.rotation = rotation(config);
        settings.swapSeconds = swapSeconds(config);
        settings.rolesChoiceSeconds = rolesChoiceSeconds(config);
        settings.challengesChoiceSeconds = challengesChoiceSeconds(config);
        settings.rushToMid = rushToMid(config);
        settings.towerFast = towerFast(config);
        settings.fireballRoyale = fireballRoyale(config);
        settings.battleRoyale = battleRoyale(config);
        settings.bedHunt = bedHunt(config);
        settings.bridgeRace = bridgeRace(config);
        settings.railRush = railRush(config);
        settings.breach = breach(config);
        settings.skyClaim = skyClaim(config);
        settings.livingBed = livingBed(config);
        settings.chained = chained(config);
        settings.skyHeist = skyHeist(config);
        settings.botLanes = botLanes(config);
        settings.protectOurBase = ProtectOurBaseRules.read(config);
        settings.scenarios = scenarios(config);
        settings.pickBan = pickBan(config);
        settings.handicap = handicap(config);
        settings.eco = eco(config);
        settings.risingVoid = risingVoid(config);
        settings.emeraldRush = emeraldRush(config);
        settings.rushDefense = rushDefense(config);
        settings.specialItems = specialItems(config);
        settings.chase = chase(config);
        settings.topBridgePairRounds = config.getInt("rotation-2v2.manches-top-bridge", 6);
        if (PairRotation.check(settings.topBridgePairRounds) != null) {
            throw new IllegalArgumentException("rotation-2v2.manches-top-bridge: from 1 to " + PairRotation.MAX_ROUNDS);
        }
        settings.privateWaitingMap = config.getString("salle-attente-privee", "").trim();
        return settings;
    }

    /** The keys of the six timed events of a game, in their order. */
    private static final String[] EVENT_KEYS = {"diamant-2", "emeraude-2", "diamant-3", "emeraude-3", "fin-des-lits",
        "fin-de-partie"};

    /** The six timed events under this path (evenements.), in seconds, each after the one above. */
    private static int[] events(ConfigurationSection config, String prefix, double[] defaults) {
        int[] events = new int[EVENT_KEYS.length];
        int previous = 0;
        for (int i = 0; i < EVENT_KEYS.length; i++) {
            String path = prefix + EVENT_KEYS[i];
            double minutes = config.getDouble(path, defaults[i]);
            events[i] = (int) Math.round(minutes * 60);
            if (events[i] <= previous || minutes > 180) {
                throw new IllegalArgumentException(path + ": in minutes of game, after the event above and 180 at most");
            }
            previous = events[i];
        }
        return events;
    }

    /**
     * fast-bedwars: Fast Bedwars; by default its events twice as early as those of a game (3, 6,
     * 9, 12, 15 and 22.5 minutes), the shop of the items of the default quick buy, no upgrades.
     */
    private static Fast fast(ConfigurationSection config) {
        int[] events = events(config, "fast-bedwars.evenements.", new double[] {3, 6, 9, 12, 15, 22.5});
        List<String> shop = new ArrayList<>();
        if (config.contains("fast-bedwars.shop")) {
            if (!config.isList("fast-bedwars.shop")) {
                throw new IllegalArgumentException("fast-bedwars.shop: a list of the items of the shop, such as [wool, stone_sword]");
            }
            ShopCatalog catalog = ShopCatalog.standard();
            for (String id : config.getStringList("fast-bedwars.shop")) {
                String key = id.trim().toLowerCase(java.util.Locale.ROOT);
                if (catalog.byId(key) == null) {
                    throw new IllegalArgumentException("fast-bedwars.shop: \"" + id + "\" is not an item of the shop (its ids:"
                            + " wool, stone_sword, chainmail, pickaxe, bow, speed, tnt...)");
                }
                if (!shop.contains(key)) {
                    shop.add(key);
                }
            }
            if (shop.isEmpty()) {
                throw new IllegalArgumentException("fast-bedwars.shop: at least one item");
            }
        } else {
            for (String id : ShopCatalog.DEFAULT_QUICK_BUY) {
                if (id != null) {
                    shop.add(id);
                }
            }
        }
        return new Fast(events, shop, config.getBoolean("fast-bedwars.ameliorations", false));
    }

    /** ctf: Capture the Flag (3 captures, 15 minutes on The Bridge, 20 in the castles, 30 seconds by default). */
    private static Ctf ctf(ConfigurationSection config) {
        int captures = config.getInt("ctf.captures", 3);
        if (captures < 1 || captures > 20) {
            throw new IllegalArgumentException("ctf.captures: from 1 to 20");
        }
        int bridge = config.getInt("ctf.minutes-bridge", 15);
        if (bridge < 1 || bridge > 60) {
            throw new IllegalArgumentException("ctf.minutes-bridge: from 1 to 60");
        }
        int castle = config.getInt("ctf.minutes-chateau", 20);
        if (castle < 1 || castle > 60) {
            throw new IllegalArgumentException("ctf.minutes-chateau: from 1 to 60");
        }
        int back = config.getInt("ctf.retour-drapeau-secondes", 30);
        if (back < 5 || back > 300) {
            throw new IllegalArgumentException("ctf.retour-drapeau-secondes: from 5 to 300");
        }
        return new Ctf(captures, bridge, castle, back);
    }

    /** rotation-1v2: the 1v2 in turn (3 rounds of Bed Fight, 6 of Top BedFight, 2 points alone, 1 in the duo by default). */
    private static Rotation rotation(ConfigurationSection config) {
        int bedFight = config.getInt("rotation-1v2.manches-bed-fight", 3);
        int topBedFight = config.getInt("rotation-1v2.manches-top-bed-fight", 6);
        int alone = config.getInt("rotation-1v2.points-seul", 2);
        int duo = config.getInt("rotation-1v2.points-duo", 1);
        if (bedFight < 1 || bedFight > LoneRotation.MAX_ROUNDS) {
            throw new IllegalArgumentException("rotation-1v2.manches-bed-fight: from 1 to " + LoneRotation.MAX_ROUNDS);
        }
        if (topBedFight < 1 || topBedFight > LoneRotation.MAX_ROUNDS) {
            throw new IllegalArgumentException("rotation-1v2.manches-top-bed-fight: from 1 to " + LoneRotation.MAX_ROUNDS);
        }
        if (alone < 0 || alone > LoneRotation.MAX_POINTS) {
            throw new IllegalArgumentException("rotation-1v2.points-seul: from 0 to " + LoneRotation.MAX_POINTS);
        }
        if (duo < 0 || duo > LoneRotation.MAX_POINTS) {
            throw new IllegalArgumentException("rotation-1v2.points-duo: from 0 to " + LoneRotation.MAX_POINTS);
        }
        return new Rotation(bedFight, topBedFight, alone, duo);
    }

    /** The longest and shortest turn of Swap Bed Fight. */
    static final int MIN_SWAP_SECONDS = 5;
    static final int MAX_SWAP_SECONDS = 120;

    /** swap-bed-fight.secondes-tour: the seconds of a turn on the map in Swap Bed Fight (20 by default). */
    private static int swapSeconds(ConfigurationSection config) {
        int seconds = config.getInt("swap-bed-fight.secondes-tour", 20);
        if (seconds < MIN_SWAP_SECONDS || seconds > MAX_SWAP_SECONDS) {
            throw new IllegalArgumentException("swap-bed-fight.secondes-tour: from " + MIN_SWAP_SECONDS + " to " + MAX_SWAP_SECONDS);
        }
        return seconds;
    }

    /** The longest and shortest time to choose the roles of RBW Roles. */
    static final int MIN_ROLES_SECONDS = 5;
    static final int MAX_ROLES_SECONDS = 60;

    /** rbw-roles.secondes-choix: the seconds to choose the roles of RBW Roles before the game (15 by default). */
    private static int rolesChoiceSeconds(ConfigurationSection config) {
        return bounded(config, "rbw-roles.secondes-choix", 15, MIN_ROLES_SECONDS, MAX_ROLES_SECONDS);
    }

    /**
     * challenges.secondes-choix: the seconds to choose the challenges of Bed Wars Challenges before the
     * game (15 by default, from 5 to 60 as the roles of RBW Roles).
     */
    private static int challengesChoiceSeconds(ConfigurationSection config) {
        return bounded(config, "challenges.secondes-choix", 15, MIN_ROLES_SECONDS, MAX_ROLES_SECONDS);
    }

    /** rush-to-mid: the settings of Rush to Mid. Coins are {iron, gold, emeralds}. */
    static final class RushToMidRules {
        /**
         * What the shop sells before each round (ids of the shop): what makes a fight for a zone,
         * blocks, a sword, armour, the fireball and the TNT (their knockback is the server's), the
         * pearl to come back, the golden apple to hold on.
         */
        static final List<String> DEFAULT_SHOP = Collections.unmodifiableList(Arrays.asList("wool", "end_stone",
                "stone_sword", "iron_sword", "chainmail", "iron_boots", "golden_apple", "fireball", "tnt", "ender_pearl"));
        static final RushToMidRules DEFAULT = new RushToMidRules(3, 5, 5, 5, 15, 64, 8, new int[] {24, 3, 0},
                new int[] {24, 3, 1}, new int[] {8, 1, 0}, new int[] {16, 2, 1}, new int[] {8, 0, 0}, DEFAULT_SHOP);

        /** The rounds a team needs to win. */
        final int pointsToWin;
        /** How long the mid is held, with no enemy in it, to win the first round. */
        final int holdSeconds;
        /** How much longer it is held at each round after. */
        final int moreSeconds;
        /** How far around its centre the mid goes, in blocks. */
        final int radius;
        /** The minutes of play at most: then the team ahead wins, or it is a draw. */
        final int maxMinutes;
        /** The wool given at each life on top of the kit of Bed Fight. */
        final int extraWool;
        /** How long the shop is open before each round. */
        final int buySeconds;
        /** The bank of each player at the start. */
        final int[] start;
        /** What each player gets after each round. */
        final int[] perRound;
        /** What each player of the team that won the round gets on top. */
        final int[] win;
        /** What each player of a team that lost the round gets on top (to come back). */
        final int[] loss;
        /** What a kill gives its author. */
        final int[] kill;
        /** The ids of the shop sold. */
        final List<String> shop;

        RushToMidRules(int pointsToWin, int holdSeconds, int moreSeconds, int radius, int maxMinutes, int extraWool,
                int buySeconds, int[] start, int[] perRound, int[] win, int[] loss, int[] kill, List<String> shop) {
            this.pointsToWin = pointsToWin;
            this.holdSeconds = holdSeconds;
            this.moreSeconds = moreSeconds;
            this.radius = radius;
            this.maxMinutes = maxMinutes;
            this.extraWool = extraWool;
            this.buySeconds = buySeconds;
            this.start = start;
            this.perRound = perRound;
            this.win = win;
            this.loss = loss;
            this.kill = kill;
            this.shop = shop;
        }
    }

    /** rush-to-mid: see {@link RushToMidRules} ({@link RushToMidRules#DEFAULT} for each one missing). */
    static RushToMidRules rushToMid(ConfigurationSection config) {
        RushToMidRules base = RushToMidRules.DEFAULT;
        String at = "rush-to-mid";
        List<String> shop = config.isSet(at + ".boutique") ? config.getStringList(at + ".boutique") : base.shop;
        if (shop.isEmpty()) {
            throw new IllegalArgumentException(at + ".boutique: a list of ids of the shop (wool, fireball...)");
        }
        return new RushToMidRules(bounded(config, at + ".points-victoire", base.pointsToWin, 1, 15),
                bounded(config, at + ".secondes-tenir", base.holdSeconds, 1, 30),
                bounded(config, at + ".secondes-en-plus", base.moreSeconds, 0, 30),
                bounded(config, at + ".rayon", base.radius, 2, 8),
                bounded(config, at + ".minutes-max", base.maxMinutes, 5, 30),
                bounded(config, at + ".laine-en-plus", base.extraWool, 0, 192),
                bounded(config, at + ".secondes-achat", base.buySeconds, 3, 30), coins(config, at + ".depart", base.start),
                coins(config, at + ".par-manche", base.perRound), coins(config, at + ".victoire", base.win),
                coins(config, at + ".defaite", base.loss), coins(config, at + ".kill", base.kill),
                Collections.unmodifiableList(new ArrayList<>(shop)));
    }

    /** tower-fast: the settings of Tower Fast. */
    static final class TowerFastRules {
        static final TowerFastRules DEFAULT = new TowerFastRules(5, 7, 10, 16, 30);

        /** The points a team of one needs to win (1v1). */
        final int pointsToWinAlone;
        /** The points a team of two or more needs to win (2v2). */
        final int pointsToWinTeams;
        /** The minutes of play at most: then the team ahead wins, or it is a draw. */
        final int maxMinutes;
        /** The bricks a kill gives the killer. */
        final int bricksPerKill;
        /** A golden apple appears in the middle every this many seconds; 0: never. */
        final int midAppleSeconds;

        TowerFastRules(int pointsToWinAlone, int pointsToWinTeams, int maxMinutes, int bricksPerKill, int midAppleSeconds) {
            this.pointsToWinAlone = pointsToWinAlone;
            this.pointsToWinTeams = pointsToWinTeams;
            this.maxMinutes = maxMinutes;
            this.bricksPerKill = bricksPerKill;
            this.midAppleSeconds = midAppleSeconds;
        }

        /** The points to win a game whose biggest team has this many players. */
        int pointsToWin(int teamSize) {
            return teamSize > 1 ? pointsToWinTeams : pointsToWinAlone;
        }
    }

    /** tower-fast: see {@link TowerFastRules} ({@link TowerFastRules#DEFAULT} for each one missing). */
    static TowerFastRules towerFast(ConfigurationSection config) {
        TowerFastRules base = TowerFastRules.DEFAULT;
        String at = "tower-fast";
        return new TowerFastRules(bounded(config, at + ".points-victoire-1v1", base.pointsToWinAlone, 1, 20),
                bounded(config, at + ".points-victoire-equipes", base.pointsToWinTeams, 1, 20),
                bounded(config, at + ".minutes-max", base.maxMinutes, 3, 30),
                bounded(config, at + ".briques-par-kill", base.bricksPerKill, 0, 64),
                bounded(config, at + ".pomme-milieu-secondes", base.midAppleSeconds, 0, 300));
    }

    /** fireball-royale: the settings of Fireball Royale, in seconds, items and blocks. */
    static final class FireballRoyaleRules {
        static final FireballRoyaleRules DEFAULT = new FireballRoyaleRules(3, 6, 8, 0, 8, 64, 3, 120, 300, 180, 20, 2, 600);

        /** The fireballs of each life. */
        final int fireballsStart;
        /** The fireballs a player holds at most by the recharge (a kill or a chest gives more). */
        final int fireballsMax;
        /** A fireball and wool come back every this many seconds. */
        final int rechargeSeconds;
        /** The wool of each life on top of the 64 of the kit of Bed Fight (none by default, 14/12). */
        final int woolStart;
        /** The wool given at each recharge. */
        final int woolGiven;
        /** The wool a player holds at most by the recharge. */
        final int woolMax;
        /** The fireballs a kill gives the killer. */
        final int fireballsPerKill;
        /** When the chests of the middle come; 0: at the start. */
        final int middleChests;
        /** When the beds go and the zone starts to close (the sudden death). */
        final int suddenDeath;
        /** The seconds the zone takes to close. */
        final int zoneClosing;
        /** The side of the zone once closed, in blocks. */
        final int zoneFinal;
        /** The health points a player out of the zone loses each second (2: a heart). */
        final int zoneDamage;
        /** The end: the team still in with the most kills wins, else it is a draw. */
        final int duration;

        FireballRoyaleRules(int fireballsStart, int fireballsMax, int rechargeSeconds, int woolStart, int woolGiven, int woolMax,
                int fireballsPerKill, int middleChests, int suddenDeath, int zoneClosing, int zoneFinal, int zoneDamage,
                int duration) {
            this.fireballsStart = fireballsStart;
            this.fireballsMax = fireballsMax;
            this.rechargeSeconds = rechargeSeconds;
            this.woolStart = woolStart;
            this.woolGiven = woolGiven;
            this.woolMax = woolMax;
            this.fireballsPerKill = fireballsPerKill;
            this.middleChests = middleChests;
            this.suddenDeath = suddenDeath;
            this.zoneClosing = zoneClosing;
            this.zoneFinal = zoneFinal;
            this.zoneDamage = zoneDamage;
            this.duration = duration;
        }
    }

    /** fireball-royale: see {@link FireballRoyaleRules} ({@link FireballRoyaleRules#DEFAULT} for each one missing). */
    static FireballRoyaleRules fireballRoyale(ConfigurationSection config) {
        FireballRoyaleRules base = FireballRoyaleRules.DEFAULT;
        String at = "fireball-royale";
        return new FireballRoyaleRules(bounded(config, at + ".boules-depart", base.fireballsStart, 0, 16),
                bounded(config, at + ".boules-max", base.fireballsMax, 1, 32),
                bounded(config, at + ".recharge-secondes", base.rechargeSeconds, 2, 60),
                bounded(config, at + ".laine-depart", base.woolStart, 0, 64),
                bounded(config, at + ".laine-recharge", base.woolGiven, 0, 64),
                bounded(config, at + ".laine-max", base.woolMax, 0, 256),
                bounded(config, at + ".boules-par-kill", base.fireballsPerKill, 0, 16),
                bounded(config, at + ".coffres-milieu-secondes", base.middleChests, 0, 1800),
                bounded(config, at + ".mort-subite-secondes", base.suddenDeath, 30, 3600),
                bounded(config, at + ".zone-fermeture-secondes", base.zoneClosing, 10, 600),
                bounded(config, at + ".zone-taille-finale", base.zoneFinal, 4, 200),
                bounded(config, at + ".zone-degats", base.zoneDamage, 1, 20),
                bounded(config, at + ".duree-secondes", base.duration, 120, 3600));
    }

    /** battle-royale: the settings of the Battle Royale, in players, seconds and blocks. */
    static final class BattleRoyaleRules {
        /** The most players a game holds: a colour each in the solo. */
        static final int MOST_PLAYERS = TeamColor.values().length;
        static final BattleRoyaleRules DEFAULT = new BattleRoyaleRules(4, 16, 30, 10, 25, 32, 1, 2,
                new int[] {120, 270, 390, 510}, new int[] {150, 300, 420, 540}, new int[] {260, 150, 70, 24}, 60, 1, 720);

        /** The game starts once this many players are in (joueurs-min), of two teams at least... */
        final int minPlayers;
        /** ...and holds this many at most (joueurs-max). */
        final int maxPlayers;
        /** It starts this many seconds once enough players are in (attente-secondes)... */
        final int waitSeconds;
        /** ...or this many once it is full (attente-pleine-secondes). */
        final int fullWaitSeconds;
        /** A player still gliding after this many seconds is put down on the nearest island (plane-secondes). */
        final int glideSeconds;
        /** The wool of the start (laine-depart). */
        final int wool;
        /** The ender pearls of the start (perles-depart). */
        final int pearls;
        /** The Wind Boosts of the start (vents-depart). */
        final int windBoosts;
        /** When the supply drops fall (ravitaillements-secondes), from the drop. */
        final int[] supplyDrops;
        /** When the zone closes a step more (zone-paliers-secondes), from the drop. */
        final int[] zoneSteps;
        /** The side of the zone once each step is closed (zone-tailles), in blocks. */
        final int[] zoneSizes;
        /** The seconds a step takes to close (zone-fermeture-secondes). */
        final int zoneClosing;
        /** The health a player out of the zone loses each second at the first step (zone-degats), more at each step. */
        final int zoneDamage;
        /** The end (duree-secondes): the team still in with the most kills wins, else it is a draw. */
        final int duration;

        BattleRoyaleRules(int minPlayers, int maxPlayers, int waitSeconds, int fullWaitSeconds, int glideSeconds, int wool,
                int pearls, int windBoosts, int[] supplyDrops, int[] zoneSteps, int[] zoneSizes, int zoneClosing, int zoneDamage,
                int duration) {
            this.minPlayers = minPlayers;
            this.maxPlayers = maxPlayers;
            this.waitSeconds = waitSeconds;
            this.fullWaitSeconds = fullWaitSeconds;
            this.glideSeconds = glideSeconds;
            this.wool = wool;
            this.pearls = pearls;
            this.windBoosts = windBoosts;
            this.supplyDrops = supplyDrops.clone();
            this.zoneSteps = zoneSteps.clone();
            this.zoneSizes = zoneSizes.clone();
            this.zoneClosing = zoneClosing;
            this.zoneDamage = zoneDamage;
            this.duration = duration;
        }
    }

    /** battle-royale: see {@link BattleRoyaleRules} ({@link BattleRoyaleRules#DEFAULT} for each one missing). */
    static BattleRoyaleRules battleRoyale(ConfigurationSection config) {
        BattleRoyaleRules base = BattleRoyaleRules.DEFAULT;
        String at = "battle-royale";
        int most = bounded(config, at + ".joueurs-max", base.maxPlayers, 2, BattleRoyaleRules.MOST_PLAYERS);
        int duration = bounded(config, at + ".duree-secondes", base.duration, 120, 3600);
        int[] steps = ascending(config, at + ".zone-paliers-secondes", base.zoneSteps, 0, duration);
        int[] sizes = descending(config, at + ".zone-tailles", base.zoneSizes, 4, 2000);
        if (sizes.length != steps.length) {
            throw new IllegalArgumentException(at + ".zone-tailles: one side for each of zone-paliers-secondes ("
                    + steps.length + ")");
        }
        return new BattleRoyaleRules(
                bounded(config, at + ".joueurs-min", Math.min(base.minPlayers, most), 2, most),
                most,
                bounded(config, at + ".attente-secondes", base.waitSeconds, 5, 300),
                bounded(config, at + ".attente-pleine-secondes", base.fullWaitSeconds, 3, 60),
                bounded(config, at + ".plane-secondes", base.glideSeconds, 5, 60),
                bounded(config, at + ".laine-depart", base.wool, 0, 64),
                bounded(config, at + ".perles-depart", base.pearls, 0, 16),
                bounded(config, at + ".vents-depart", base.windBoosts, 0, 16),
                ascending(config, at + ".ravitaillements-secondes", base.supplyDrops, 0, duration),
                steps, sizes,
                bounded(config, at + ".zone-fermeture-secondes", base.zoneClosing, 10, 600),
                bounded(config, at + ".zone-degats", base.zoneDamage, 1, 20),
                duration);
    }

    /**
     * The times of Bed Hunt (bed-hunt:), in seconds of game: the teams hide their beds until
     * cache-secondes; then each bed beats every battement-secondes, every bed is shown from
     * lits-reveles-secondes and the beds go at mort-subite-secondes; the game ends at duree-secondes.
     * Choices of Claude, to set in game with Abel.
     */
    static final class BedHuntRules {
        static final BedHuntRules DEFAULT = new BedHuntRules(60, 20, 15, 360, 540, 720);

        /** The time to hide the beds (cache-secondes). */
        final int hideSeconds;
        /** Each bed beats every this many seconds of the hunt (battement-secondes). */
        final int heartbeatSeconds;
        /** A kill shows the victim's bed to the killer's team on its Tracker this long (revele-kill-secondes; 0: never). */
        final int killRevealSeconds;
        /** Every bed is shown from this second on (lits-reveles-secondes)... */
        final int revealSeconds;
        /** ...and the beds go at this one (mort-subite-secondes). */
        final int suddenDeath;
        /** The end (duree-secondes): the team with the most players left wins, then the one with the most kills. */
        final int duration;

        BedHuntRules(int hideSeconds, int heartbeatSeconds, int killRevealSeconds, int revealSeconds, int suddenDeath,
                int duration) {
            this.hideSeconds = hideSeconds;
            this.heartbeatSeconds = heartbeatSeconds;
            this.killRevealSeconds = killRevealSeconds;
            this.revealSeconds = revealSeconds;
            this.suddenDeath = suddenDeath;
            this.duration = duration;
        }
    }

    /** bed-hunt: see {@link BedHuntRules} ({@link BedHuntRules#DEFAULT} for each one missing). */
    static BedHuntRules bedHunt(ConfigurationSection config) {
        BedHuntRules base = BedHuntRules.DEFAULT;
        String at = "bed-hunt";
        BedHuntRules rules = new BedHuntRules(
                bounded(config, at + ".cache-secondes", base.hideSeconds, 10, 600),
                bounded(config, at + ".battement-secondes", base.heartbeatSeconds, 5, 300),
                bounded(config, at + ".revele-kill-secondes", base.killRevealSeconds, 0, 300),
                bounded(config, at + ".lits-reveles-secondes", base.revealSeconds, 0, 3600),
                bounded(config, at + ".mort-subite-secondes", base.suddenDeath, 0, 3600),
                bounded(config, at + ".duree-secondes", base.duration, 120, 3600));
        if (rules.hideSeconds >= rules.revealSeconds || rules.revealSeconds >= rules.suddenDeath
                || rules.suddenDeath >= rules.duration) {
            throw new IllegalArgumentException(at + ": cache-secondes < lits-reveles-secondes < mort-subite-secondes"
                    + " < duree-secondes, one after the other");
        }
        return rules;
    }

    /**
     * bridge-race: the settings of Bridge Race, in players, lives, wool, seconds and the Storm.
     * Choices of Claude, to set in game with Abel (« avec vie limité »: the lives; 13/12, « une zone qui
     * arrive derriere pour forcer les joueur a avancé »: the Storm; « pourquoi pas rajouter des
     * item a voir »: the items of the perches).
     */
    static final class BridgeRaceRules {
        /** The most players a game holds: a slot each on the Gate. */
        static final int MOST_PLAYERS = BridgeRaceMap.TEAMS.length;
        /** The Storm goes a block a second at most: slower than anyone who bridges. */
        static final int FASTEST_STORM = 60;
        static final BridgeRaceRules DEFAULT = new BridgeRaceRules(2, 8, 30, 10, 3, 64, 3, 480, 60, 30, 5, true);

        /** The game starts once this many players are in (joueurs-min)... */
        final int minPlayers;
        /** ...and holds this many at most (joueurs-max). */
        final int maxPlayers;
        /** It starts this many seconds once enough players are in (attente-secondes)... */
        final int waitSeconds;
        /** ...or this many once it is full (attente-pleine-secondes). */
        final int fullWaitSeconds;
        /** The lives of each player (vies): each fall or death costs one, none left and they are out. */
        final int lives;
        /** The wool of the kit (laine), full again at each checkpoint reached and at each life. */
        final int wool;
        /** The seconds before a fallen player is back on their last checkpoint (reapparition-secondes). */
        final int respawnSeconds;
        /** The end (duree-secondes): the player still in who went the farthest wins, else it is a draw. */
        final int duration;
        /** The Storm rises behind the Gate this many seconds after the start (zone-debut-secondes)... */
        final int stormStart;
        /** ...and comes east this many blocks a minute (zone-blocs-par-minute), up to the last checkpoint... */
        final int stormSpeed;
        /** ...and a player in it this many seconds in a row loses a life (zone-secondes). */
        final int stormSeconds;
        /** The block of emerald of each perch gives its item, a Fireball or a Bridge Egg (objets). */
        final boolean items;

        BridgeRaceRules(int minPlayers, int maxPlayers, int waitSeconds, int fullWaitSeconds, int lives, int wool,
                int respawnSeconds, int duration, int stormStart, int stormSpeed, int stormSeconds, boolean items) {
            this.minPlayers = minPlayers;
            this.maxPlayers = maxPlayers;
            this.waitSeconds = waitSeconds;
            this.fullWaitSeconds = fullWaitSeconds;
            this.lives = lives;
            this.wool = wool;
            this.respawnSeconds = respawnSeconds;
            this.duration = duration;
            this.stormStart = stormStart;
            this.stormSpeed = stormSpeed;
            this.stormSeconds = stormSeconds;
            this.items = items;
        }
    }

    /** bridge-race: see {@link BridgeRaceRules} ({@link BridgeRaceRules#DEFAULT} for each one missing). */
    static BridgeRaceRules bridgeRace(ConfigurationSection config) {
        BridgeRaceRules base = BridgeRaceRules.DEFAULT;
        String at = "bridge-race";
        int most = bounded(config, at + ".joueurs-max", base.maxPlayers, 2, BridgeRaceRules.MOST_PLAYERS);
        return new BridgeRaceRules(
                bounded(config, at + ".joueurs-min", Math.min(base.minPlayers, most), 2, most),
                most,
                bounded(config, at + ".attente-secondes", base.waitSeconds, 5, 300),
                bounded(config, at + ".attente-pleine-secondes", base.fullWaitSeconds, 3, 60),
                bounded(config, at + ".vies", base.lives, 1, 20),
                bounded(config, at + ".laine", base.wool, BridgeRaceMap.LEAST_WOOL, 64),
                bounded(config, at + ".reapparition-secondes", base.respawnSeconds, 0, 10),
                bounded(config, at + ".duree-secondes", base.duration, 120, 3600),
                bounded(config, at + ".zone-debut-secondes", base.stormStart, 0, 3600),
                bounded(config, at + ".zone-blocs-par-minute", base.stormSpeed, 6, BridgeRaceRules.FASTEST_STORM),
                bounded(config, at + ".zone-secondes", base.stormSeconds, 2, 30),
                config.getBoolean(at + ".objets", base.items));
    }

    /**
     * rail-rush: the settings of Rail Rush, in rails, wool, ticks and seconds. Choices of Claude, to
     * set in game with Abel.
     */
    static final class RailRushRules {
        static final RailRushRules DEFAULT = new RailRushRules(32, 64, 10, 8, 16, 20, 600);

        /** A refill gives rails up to this many in the inventory (rails-max)... */
        final int railsMax;
        /** ...and wool up to this many (laine-max). */
        final int woolMax;
        /** Each player gets a refill every this many seconds (recharge-secondes; 0: never)... */
        final int rechargeSeconds;
        /** ...of this many rails (rails-recharge)... */
        final int railsRecharge;
        /** ...and this much wool (laine-recharge). */
        final int woolRecharge;
        /** A cart rolls a block in this many ticks (chariot-ticks-par-bloc; 20: a block a second). */
        final int ticksPerBlock;
        /** The end (duree-secondes): the cart closer to its depot wins, else it is a draw. */
        final int duration;

        RailRushRules(int railsMax, int woolMax, int rechargeSeconds, int railsRecharge, int woolRecharge, int ticksPerBlock,
                int duration) {
            this.railsMax = railsMax;
            this.woolMax = woolMax;
            this.rechargeSeconds = rechargeSeconds;
            this.railsRecharge = railsRecharge;
            this.woolRecharge = woolRecharge;
            this.ticksPerBlock = ticksPerBlock;
            this.duration = duration;
        }
    }

    /** rail-rush: see {@link RailRushRules} ({@link RailRushRules#DEFAULT} for each one missing). */
    static RailRushRules railRush(ConfigurationSection config) {
        RailRushRules base = RailRushRules.DEFAULT;
        String at = "rail-rush";
        return new RailRushRules(
                bounded(config, at + ".rails-max", base.railsMax, 1, 256),
                bounded(config, at + ".laine-max", base.woolMax, 0, 256),
                bounded(config, at + ".recharge-secondes", base.rechargeSeconds, 0, 120),
                bounded(config, at + ".rails-recharge", base.railsRecharge, 0, 64),
                bounded(config, at + ".laine-recharge", base.woolRecharge, 0, 64),
                bounded(config, at + ".chariot-ticks-par-bloc", base.ticksPerBlock, 2, 100),
                bounded(config, at + ".duree-secondes", base.duration, 120, 3600));
    }

    /**
     * breach: the settings of Breach, in rounds, seconds and coins {iron, gold, emeralds}. Choices of
     * Claude, to set in game with Abel.
     */
    static final class BreachRules {
        /**
         * What the shop sells before each round (ids of the shop): blocks to cross the gaps and to
         * shut a bed in again (wool, end stone, planks, ladders to climb), a sword, armour, the
         * golden apple, the fireball and the TNT (their knockback is the server's, measured); no
         * ender pearl, which would skip the ways of the map. The new items of objets-speciaux whose
         * jeux list breach come on top (Smoke Bomb, Decoy, Sonar).
         */
        static final List<String> DEFAULT_SHOP = Collections.unmodifiableList(Arrays.asList("wool", "end_stone", "ladder",
                "plank", "stone_sword", "iron_sword", "chainmail", "iron_boots", "golden_apple", "fireball", "tnt"));
        static final BreachRules DEFAULT = new BreachRules(5, 6, 10, 100, 4, 40, 5, new int[] {32, 2, 0},
                new int[] {40, 4, 0}, new int[] {24, 2, 0}, new int[] {8, 1, 0}, 3, new int[] {8, 0, 0},
                new int[] {8, 1, 0}, new int[] {8, 1, 0}, new int[] {128, 16, 0}, new int[] {48, 6, 0}, DEFAULT_SHOP);

        /** The rounds a side wins the game with (manches-victoire); a half is one round fewer. */
        final int roundsToWin;
        /**
         * The rounds of overtime (prolongation-max) played to win by two once both sides are one
         * round from the win; after them, the next round won decides.
         */
        final int overtimeMax;
        /** How long the shop is open before each round (secondes-achat). */
        final int buySeconds;
        /** How long the attackers have to plant the charge (secondes-manche): then the defenders win the round. */
        final int roundSeconds;
        /** How long the carrier of the charge sneaks at a bed to plant it (secondes-pose). */
        final int plantSeconds;
        /** How long the charge burns once planted (secondes-charge): then it goes off. */
        final int fuseSeconds;
        /** How long a defender sneaks at the bed to defuse it (secondes-desamorcage); half of it is kept once done. */
        final int defuseSeconds;
        /** The bank of each player at the start, and again at half time (depart). */
        final int[] start;
        /** What each player of the side that won a round gets (victoire)... */
        final int[] win;
        /** ...and of the side that lost it (defaite)... */
        final int[] loss;
        /** ...with this more for each round lost in a row after the first (bonus-defaite)... */
        final int[] lossBonus;
        /** ...counted up to this many (defaites-max). */
        final int lossStreakMax;
        /** What a kill gives its author (kill). */
        final int[] kill;
        /** What each attacker gets when the charge is planted (pose). */
        final int[] plant;
        /** What the defender who defuses it gets (desamorcage). */
        final int[] defuse;
        /** A bank never holds more than this (plafond). */
        final int[] cap;
        /** At each round of overtime, each bank holds at least this (prolongation). */
        final int[] overtimeBank;
        /** The ids of the shop sold (boutique). */
        final List<String> shop;

        BreachRules(int roundsToWin, int overtimeMax, int buySeconds, int roundSeconds, int plantSeconds, int fuseSeconds,
                int defuseSeconds, int[] start, int[] win, int[] loss, int[] lossBonus, int lossStreakMax, int[] kill,
                int[] plant, int[] defuse, int[] cap, int[] overtimeBank, List<String> shop) {
            this.roundsToWin = roundsToWin;
            this.overtimeMax = overtimeMax;
            this.buySeconds = buySeconds;
            this.roundSeconds = roundSeconds;
            this.plantSeconds = plantSeconds;
            this.fuseSeconds = fuseSeconds;
            this.defuseSeconds = defuseSeconds;
            this.start = start;
            this.win = win;
            this.loss = loss;
            this.lossBonus = lossBonus;
            this.lossStreakMax = lossStreakMax;
            this.kill = kill;
            this.plant = plant;
            this.defuse = defuse;
            this.cap = cap;
            this.overtimeBank = overtimeBank;
            this.shop = shop;
        }
    }

    /** breach: see {@link BreachRules} ({@link BreachRules#DEFAULT} for each one missing). */
    static BreachRules breach(ConfigurationSection config) {
        BreachRules base = BreachRules.DEFAULT;
        String at = "breach";
        List<String> shop = config.isSet(at + ".boutique") ? config.getStringList(at + ".boutique") : base.shop;
        if (shop.isEmpty()) {
            throw new IllegalArgumentException(at + ".boutique: a list of ids of the shop (wool, fireball...)");
        }
        return new BreachRules(bounded(config, at + ".manches-victoire", base.roundsToWin, 2, 10),
                bounded(config, at + ".prolongation-max", base.overtimeMax, 0, 20),
                bounded(config, at + ".secondes-achat", base.buySeconds, 3, 30),
                bounded(config, at + ".secondes-manche", base.roundSeconds, 30, 300),
                bounded(config, at + ".secondes-pose", base.plantSeconds, 1, 15),
                bounded(config, at + ".secondes-charge", base.fuseSeconds, 10, 120),
                bounded(config, at + ".secondes-desamorcage", base.defuseSeconds, 1, 20),
                coins(config, at + ".depart", base.start), coins(config, at + ".victoire", base.win),
                coins(config, at + ".defaite", base.loss), coins(config, at + ".bonus-defaite", base.lossBonus),
                bounded(config, at + ".defaites-max", base.lossStreakMax, 0, 5), coins(config, at + ".kill", base.kill),
                coins(config, at + ".pose", base.plant), coins(config, at + ".desamorcage", base.defuse),
                coins(config, at + ".plafond", base.cap), coins(config, at + ".prolongation", base.overtimeBank),
                Collections.unmodifiableList(new ArrayList<>(shop)));
    }

    /**
     * pick-ban: the settings of Pick &amp; Ban Bed Fight. Choices of Claude, to set in game with Abel:
     * the eleven items in the pool, 2 bans and 3 picks a side, 7 seconds a turn.
     */
    static final class PickBanRules {
        static final PickBanRules DEFAULT = new PickBanRules(Arrays.asList(PickBanItem.values()), 2, 3, 7, 3, 2,
                new EnumMap<PickBanItem, Integer>(PickBanItem.class));

        /** The items of the draft (objets), in their order. */
        final List<PickBanItem> pool;
        /** The bans (bans) and the picks (choix) of each side. */
        final int bans;
        final int picks;
        /** The seconds of a turn (secondes-tour); the item is drawn when they run out. */
        final int turnSeconds;
        /** The seconds of a turn of a side away (secondes-absent): once it let tours-manques turns run out. */
        final int awaySeconds;
        final int missedTurns;
        /** How many of each item a life gives (quantites); the item's default when it is not there. */
        private final Map<PickBanItem, Integer> amounts;

        PickBanRules(List<PickBanItem> pool, int bans, int picks, int turnSeconds, int awaySeconds, int missedTurns,
                Map<PickBanItem, Integer> amounts) {
            this.pool = Collections.unmodifiableList(new ArrayList<>(pool));
            this.bans = bans;
            this.picks = picks;
            this.turnSeconds = turnSeconds;
            this.awaySeconds = awaySeconds;
            this.missedTurns = missedTurns;
            this.amounts = amounts.isEmpty() ? Collections.<PickBanItem, Integer>emptyMap()
                    : Collections.unmodifiableMap(new EnumMap<>(amounts));
        }

        /** How many of this item a life gives. */
        int amount(PickBanItem item) {
            Integer amount = amounts.get(item);
            return amount != null ? amount : item.defaultAmount;
        }

        /**
         * The most of an item a life may give: one Bed Lock (it locks once a life, a second would never
         * be used), one Grapple Rod or two (each with its pulls), 16 of the others.
         */
        static int most(PickBanItem item) {
            return item == PickBanItem.BED_LOCK ? 1 : item == PickBanItem.GRAPPLE_ROD ? 2 : 16;
        }
    }

    /** pick-ban: see {@link PickBanRules} ({@link PickBanRules#DEFAULT} for each one missing). */
    static PickBanRules pickBan(ConfigurationSection config) {
        PickBanRules base = PickBanRules.DEFAULT;
        String at = "pick-ban";
        List<PickBanItem> pool = new ArrayList<>();
        if (config.isList(at + ".objets")) {
            for (String id : config.getStringList(at + ".objets")) {
                PickBanItem item = PickBanItem.byId(id);
                if (item == null) {
                    throw new IllegalArgumentException(at + ".objets: " + id + " is not an item of the draft (one of "
                            + String.join(", ", PickBanItem.ids()) + ")");
                }
                if (pool.contains(item)) {
                    throw new IllegalArgumentException(at + ".objets: " + id + " twice");
                }
                pool.add(item);
            }
        } else {
            pool.addAll(base.pool);
        }
        int bans = bounded(config, at + ".bans", base.bans, 0, 3);
        int picks = bounded(config, at + ".choix", base.picks, 1, 4);
        if (pool.size() < 2 * (bans + picks)) {
            throw new IllegalArgumentException(at + ".objets: " + 2 * (bans + picks) + " items at least, for the bans and"
                    + " the choix of both sides");
        }
        int turn = bounded(config, at + ".secondes-tour", base.turnSeconds, 3, 30);
        int away = bounded(config, at + ".secondes-absent", base.awaySeconds, 1, turn);
        int missed = bounded(config, at + ".tours-manques", base.missedTurns, 1, 10);
        Map<PickBanItem, Integer> amounts = new EnumMap<>(PickBanItem.class);
        for (PickBanItem item : PickBanItem.values()) {
            amounts.put(item, bounded(config, at + ".quantites." + item.id, base.amount(item), 1, PickBanRules.most(item)));
        }
        ConfigurationSection given = config.getConfigurationSection(at + ".quantites");
        if (given != null) {
            for (String id : given.getKeys(false)) {
                if (PickBanItem.byId(id) == null || !PickBanItem.byId(id).id.equals(id)) {
                    throw new IllegalArgumentException(at + ".quantites: " + id + " is not an item of the draft");
                }
            }
        }
        return new PickBanRules(pool, bans, picks, turn, away, missed, amounts);
    }

    /**
     * sky-claim: the settings of Sky Claim, in seconds, points, wool, fireballs and TNT. Choices of
     * Claude, to set in game with Abel.
     */
    static final class SkyClaimRules {
        static final SkyClaimRules DEFAULT = new SkyClaimRules(240, 5, 60, 2, 3, 2, 600, 64, 10, 16, 3, 20, 1, 45, 16, 1,
                15);

        /** The end (duree-secondes): the most points wins. */
        final int duration;
        /** Every this many seconds the squares covered pay (pulsation-secondes). */
        final int pulseSeconds;
        /** The last this many seconds of the game (minute-finale-secondes; 0: none)... */
        final int finalSeconds;
        /** ...pay this many times more (multiplicateur-final). */
        final int finalMultiplier;
        /** A square of the Crown pays this many points (poids-couronne)... */
        final int crownWeight;
        /** ...one of the Eyrie or the Hollow this many (poids-eyrie-hollow); any other square 1. */
        final int sideWeight;
        /** A lead of this many points per player of a team ends the game at once (ecart-victoire-par-joueur; 0: never). */
        final int mercyPerPlayer;
        /** The refills give wool up to this much in the inventory (laine-max)... */
        final int woolMax;
        /** ...every this many seconds (laine-recharge-secondes; 0: never)... */
        final int woolSeconds;
        /** ...this much at a time (laine-recharge). */
        final int woolRefill;
        /** Fireballs: up to this many (boules-de-feu-max)... */
        final int fireballsMax;
        /** ...one every this many seconds (boules-de-feu-recharge-secondes; 0: never). */
        final int fireballSeconds;
        /** TNT: up to this many (tnt-max)... */
        final int tntMax;
        /** ...one every this many seconds (tnt-recharge-secondes; 0: never). */
        final int tntSeconds;
        /** A kill gives this much wool (laine-par-kill)... */
        final int woolPerKill;
        /** ...and this many fireballs (boules-de-feu-par-kill), never past the most. */
        final int fireballsPerKill;
        /**
         * A team this far behind the leader, in percent of the leader's points, or with fewer players
         * there, gets a fireball more half-way between two refills (retard-pourcent; 0: never).
         */
        final int underdogPercent;

        SkyClaimRules(int duration, int pulseSeconds, int finalSeconds, int finalMultiplier, int crownWeight, int sideWeight,
                int mercyPerPlayer, int woolMax, int woolSeconds, int woolRefill, int fireballsMax, int fireballSeconds,
                int tntMax, int tntSeconds, int woolPerKill, int fireballsPerKill, int underdogPercent) {
            this.duration = duration;
            this.pulseSeconds = pulseSeconds;
            this.finalSeconds = finalSeconds;
            this.finalMultiplier = finalMultiplier;
            this.crownWeight = crownWeight;
            this.sideWeight = sideWeight;
            this.mercyPerPlayer = mercyPerPlayer;
            this.woolMax = woolMax;
            this.woolSeconds = woolSeconds;
            this.woolRefill = woolRefill;
            this.fireballsMax = fireballsMax;
            this.fireballSeconds = fireballSeconds;
            this.tntMax = tntMax;
            this.tntSeconds = tntSeconds;
            this.woolPerKill = woolPerKill;
            this.fireballsPerKill = fireballsPerKill;
            this.underdogPercent = underdogPercent;
        }
    }

    /** sky-claim: see {@link SkyClaimRules} ({@link SkyClaimRules#DEFAULT} for each one missing). */
    static SkyClaimRules skyClaim(ConfigurationSection config) {
        SkyClaimRules base = SkyClaimRules.DEFAULT;
        String at = "sky-claim";
        int duration = bounded(config, at + ".duree-secondes", base.duration, 60, 1800);
        return new SkyClaimRules(
                duration,
                bounded(config, at + ".pulsation-secondes", base.pulseSeconds, 1, 30),
                bounded(config, at + ".minute-finale-secondes", base.finalSeconds, 0, duration),
                bounded(config, at + ".multiplicateur-final", base.finalMultiplier, 1, 5),
                bounded(config, at + ".poids-couronne", base.crownWeight, 1, 10),
                bounded(config, at + ".poids-eyrie-hollow", base.sideWeight, 1, 10),
                bounded(config, at + ".ecart-victoire-par-joueur", base.mercyPerPlayer, 0, 100000),
                bounded(config, at + ".laine-max", base.woolMax, 1, 256),
                bounded(config, at + ".laine-recharge-secondes", base.woolSeconds, 0, 120),
                bounded(config, at + ".laine-recharge", base.woolRefill, 0, 64),
                bounded(config, at + ".boules-de-feu-max", base.fireballsMax, 0, 16),
                bounded(config, at + ".boules-de-feu-recharge-secondes", base.fireballSeconds, 0, 300),
                bounded(config, at + ".tnt-max", base.tntMax, 0, 8),
                bounded(config, at + ".tnt-recharge-secondes", base.tntSeconds, 0, 600),
                bounded(config, at + ".laine-par-kill", base.woolPerKill, 0, 64),
                bounded(config, at + ".boules-de-feu-par-kill", base.fireballsPerKill, 0, 4),
                bounded(config, at + ".retard-pourcent", base.underdogPercent, 0, 100));
    }

    /**
     * living-bed: the settings of Living Bed, in seconds and blocks. Choices of Claude, to set in game
     * with Abel.
     */
    static final class LivingBedRules {
        static final LivingBedRules DEFAULT = new LivingBedRules(15, 3, 4, 4, new int[] {300, 600, 900, 1200, 1500, 2100});

        /** The countdown before the game: the time to vote for the Captain (vote-secondes). */
        final int voteSeconds;
        /**
         * A Captain an enemy hit less than this many seconds ago is in a fight: nobody respawns at
         * their side then (combat-secondes; 0: never in a fight).
         */
        final int combatSeconds;
        /**
         * How long a dead player waits at most, once their respawn time is over, for their Captain to
         * be out of the fight, before they respawn at their base (attente-max-secondes; 0: at once).
         */
        final int maxWaitSeconds;
        /** How far from the Captain one respawns at most, in blocks (distance-max). */
        final int maxDistance;
        /**
         * The six timed events, in seconds of game (evenements:, in minutes, as those of a game): the
         * tiers of the generators, the fall of every Captain (fin-des-lits), the end in a draw.
         */
        private final int[] events;

        LivingBedRules(int voteSeconds, int combatSeconds, int maxWaitSeconds, int maxDistance, int[] events) {
            this.voteSeconds = voteSeconds;
            this.combatSeconds = combatSeconds;
            this.maxWaitSeconds = maxWaitSeconds;
            this.maxDistance = maxDistance;
            this.events = events.clone();
        }

        /** The six timed events, in seconds of game. */
        int[] events() {
            return events.clone();
        }
    }

    /** living-bed: see {@link LivingBedRules} ({@link LivingBedRules#DEFAULT} for each one missing). */
    static LivingBedRules livingBed(ConfigurationSection config) {
        LivingBedRules base = LivingBedRules.DEFAULT;
        String at = "living-bed";
        int[] times = base.events();
        double[] minutes = new double[times.length];
        for (int i = 0; i < times.length; i++) {
            minutes[i] = times[i] / 60.0;
        }
        return new LivingBedRules(
                bounded(config, at + ".vote-secondes", base.voteSeconds, 5, 60),
                bounded(config, at + ".combat-secondes", base.combatSeconds, 0, 10),
                bounded(config, at + ".attente-max-secondes", base.maxWaitSeconds, 0, 15),
                bounded(config, at + ".distance-max", base.maxDistance, 3, 8),
                events(config, at + ".evenements.", minutes));
    }

    /**
     * chained: the chain of Chained, in blocks and seconds. Choices of Claude, to set in game with Abel;
     * the pull is the vanilla leash's ({@link Tether#LEASH_PULL}).
     */
    static final class ChainedRules {
        static final ChainedRules DEFAULT = new ChainedRules(6, 3, 10, 2, Tether.LEASH_PULL);

        /** The length of the chain between two tied players, in blocks (corde-blocs; Abel: 6). */
        final int rope;
        /** How long an anchor holds a partner over the void before their grip gives out (prise-secondes)... */
        final int gripSeconds;
        /** ...how long a grip takes to come back whole when it holds nobody (recharge-prise-secondes)... */
        final int refillSeconds;
        /** ...and how long the chain of one whose grip gave out stays loose (lacher-secondes). */
        final int slipSeconds;
        /** The pull of a taut chain, each tick, as the vanilla leash's (traction; 0.4: the leash's). */
        final double pull;

        ChainedRules(int rope, int gripSeconds, int refillSeconds, int slipSeconds, double pull) {
            this.rope = rope;
            this.gripSeconds = gripSeconds;
            this.refillSeconds = refillSeconds;
            this.slipSeconds = slipSeconds;
            this.pull = pull;
        }
    }

    /** chained: see {@link ChainedRules} ({@link ChainedRules#DEFAULT} for each one missing). */
    static ChainedRules chained(ConfigurationSection config) {
        ChainedRules base = ChainedRules.DEFAULT;
        String at = "chained";
        return new ChainedRules(
                bounded(config, at + ".corde-blocs", base.rope, 3, 10),
                bounded(config, at + ".prise-secondes", base.gripSeconds, 1, 10),
                bounded(config, at + ".recharge-prise-secondes", base.refillSeconds, 1, 120),
                bounded(config, at + ".lacher-secondes", base.slipSeconds, 1, 10),
                number(config, at + ".traction", base.pull, 0.0, 1.0));
    }

    /**
     * sky-heist: the settings of Sky Heist, in players and seconds of the raid. Choices of Claude, to
     * set in game with Abel.
     */
    static final class SkyHeistRules {
        /** The most players a game holds: an insertion pod each. */
        static final int MOST_PLAYERS = SkyHeistMap.POD_COUNT;
        /** The most beacons lit in a raid: never two side by side on the ring of eight pads. */
        static final int MOST_BEACONS = 4;
        static final SkyHeistRules DEFAULT = new SkyHeistRules(8, 16, 30, 10, 32, 0, new int[] {120, 210, 300}, 240, 480,
                600, 10);

        /** The raid starts once this many players are in (joueurs-min), of two teams at least... */
        final int minPlayers;
        /** ...and holds this many at most (joueurs-max). */
        final int maxPlayers;
        /** It starts this many seconds once enough players are in (attente-secondes)... */
        final int waitSeconds;
        /** ...or this many once it is full (attente-pleine-secondes). */
        final int fullWaitSeconds;
        /** The wool of the start (laine-depart). */
        final int wool;
        /** The ender pearls of the start (perles-depart). */
        final int pearls;
        /** When each extraction beacon lights (balises-secondes): one more each time, drawn at random. */
        final int[] beacons;
        /** When the doors of the Grand Vault open (coffre-fort-secondes). */
        final int vaultSeconds;
        /** The final call (dernier-appel-secondes): one beacon only stays lit; 0: none. */
        final int finalCall;
        /** The end of the raid (duree-secondes): whoever is still in is lost with all they carry. */
        final int duration;
        /** The seconds in a beacon's circle to get out (extraction-secondes). */
        final int extractSeconds;

        SkyHeistRules(int minPlayers, int maxPlayers, int waitSeconds, int fullWaitSeconds, int wool, int pearls,
                int[] beacons, int vaultSeconds, int finalCall, int duration, int extractSeconds) {
            this.minPlayers = minPlayers;
            this.maxPlayers = maxPlayers;
            this.waitSeconds = waitSeconds;
            this.fullWaitSeconds = fullWaitSeconds;
            this.wool = wool;
            this.pearls = pearls;
            this.beacons = beacons.clone();
            this.vaultSeconds = vaultSeconds;
            this.finalCall = finalCall;
            this.duration = duration;
            this.extractSeconds = extractSeconds;
        }
    }

    /** sky-heist: see {@link SkyHeistRules} ({@link SkyHeistRules#DEFAULT} for each one missing). */
    static SkyHeistRules skyHeist(ConfigurationSection config) {
        SkyHeistRules base = SkyHeistRules.DEFAULT;
        String at = "sky-heist";
        int most = bounded(config, at + ".joueurs-max", base.maxPlayers, 2, SkyHeistRules.MOST_PLAYERS);
        int duration = bounded(config, at + ".duree-secondes", base.duration, 180, 3600);
        int[] beacons = ascending(config, at + ".balises-secondes", base.beacons, 0, duration - 1);
        if (beacons.length < 1 || beacons.length > SkyHeistRules.MOST_BEACONS) {
            throw new IllegalArgumentException(at + ".balises-secondes: 1 to " + SkyHeistRules.MOST_BEACONS
                    + " times, the seconds each beacon lights");
        }
        int finalCall = bounded(config, at + ".dernier-appel-secondes", base.finalCall, 0, duration - 1);
        if (finalCall > 0 && finalCall <= beacons[beacons.length - 1]) {
            throw new IllegalArgumentException(at + ".dernier-appel-secondes: after the last of balises-secondes ("
                    + beacons[beacons.length - 1] + "), or 0 for none");
        }
        return new SkyHeistRules(
                bounded(config, at + ".joueurs-min", Math.min(base.minPlayers, most), 2, most),
                most,
                bounded(config, at + ".attente-secondes", base.waitSeconds, 5, 300),
                bounded(config, at + ".attente-pleine-secondes", base.fullWaitSeconds, 3, 60),
                bounded(config, at + ".laine-depart", base.wool, 0, 64),
                bounded(config, at + ".perles-depart", base.pearls, 0, 16),
                beacons,
                bounded(config, at + ".coffre-fort-secondes", base.vaultSeconds, 0, duration - 1),
                finalCall,
                duration,
                bounded(config, at + ".extraction-secondes", base.extractSeconds, 3, 60));
    }

    /**
     * bot-lanes: the waves, the towers and the shields of Bot Lanes, in seconds, blocks and points of
     * health. Choices of Claude, to set in game with Abel (À VÉRIFIER).
     */
    static final class BotLanesRules {
        static final BotLanesRules DEFAULT = new BotLanesRules(30, 15, 2, 100, 2, 3, 6, 2, 4, 2, 6, 12 * 60,
                new int[] {300, 600, 900, 1200, 1500, 2100});

        /** A wave of RagoBots for each lane of each team every this many seconds (vague-secondes)... */
        final int waveSeconds;
        /** ...the first one this many seconds after the start (premiere-vague-secondes). */
        final int firstWaveSeconds;
        /**
         * The RagoBots of a team on a lane at most at once (bots-par-voie): a wave sends one more to
         * a lane short of them; three lanes, so three times as many for each team at most.
         */
        final int botsPerLane;
        /** The health of a tower (vie-tour). */
        final int towerHealth;
        /** What a tower loses each second for each enemy RagoBot at its foot (siege-bot)... */
        final int botSiege;
        /** ...and for each enemy player there, only with one of their RagoBots there too (siege-joueur). */
        final int playerSiege;
        /** How far from its core a tower is at its foot, across (rayon-tour). */
        final int towerRadius;
        /** A tower strikes the nearest enemy at its foot every this many seconds (tir-secondes)... */
        final int boltSeconds;
        /** ...for this much damage, in half hearts, its RagoBots first (tir-degats). */
        final int boltDamage;
        /** The gold for killing an enemy RagoBot (or-par-bot). */
        final int goldPerBot;
        /** The gold for each player of the team that takes a tower (or-par-tour). */
        final int goldPerTower;
        /** When the shields of the beds fall even with all their towers up, in seconds of game (fin-des-boucliers, in minutes). */
        final int shieldsDown;
        /** The six timed events, in seconds of game (evenements:, in minutes). */
        private final int[] events;

        BotLanesRules(int waveSeconds, int firstWaveSeconds, int botsPerLane, int towerHealth, int botSiege, int playerSiege,
                int towerRadius, int boltSeconds, int boltDamage, int goldPerBot, int goldPerTower, int shieldsDown, int[] events) {
            this.waveSeconds = waveSeconds;
            this.firstWaveSeconds = firstWaveSeconds;
            this.botsPerLane = botsPerLane;
            this.towerHealth = towerHealth;
            this.botSiege = botSiege;
            this.playerSiege = playerSiege;
            this.towerRadius = towerRadius;
            this.boltSeconds = boltSeconds;
            this.boltDamage = boltDamage;
            this.goldPerBot = goldPerBot;
            this.goldPerTower = goldPerTower;
            this.shieldsDown = shieldsDown;
            this.events = events.clone();
        }

        /** The six timed events, in seconds of game. */
        int[] events() {
            return events.clone();
        }

        /** The RagoBots of a team at most: those of its three lanes. */
        int botsPerTeam() {
            return BotLanesMap.LANES * botsPerLane;
        }
    }

    /** bot-lanes: see {@link BotLanesRules} ({@link BotLanesRules#DEFAULT} for each one missing). */
    static BotLanesRules botLanes(ConfigurationSection config) {
        BotLanesRules base = BotLanesRules.DEFAULT;
        String at = "bot-lanes";
        int[] times = base.events();
        double[] minutes = new double[times.length];
        for (int i = 0; i < times.length; i++) {
            minutes[i] = times[i] / 60.0;
        }
        int[] events = events(config, at + ".evenements.", minutes);
        double shields = config.getDouble(at + ".fin-des-boucliers", base.shieldsDown / 60.0);
        int shieldsDown = (int) Math.round(shields * 60);
        if (shieldsDown < 60 || shieldsDown > events[4]) {
            throw new IllegalArgumentException(at + ".fin-des-boucliers: in minutes of game, from 1 to fin-des-lits");
        }
        return new BotLanesRules(
                bounded(config, at + ".vague-secondes", base.waveSeconds, 10, 120),
                bounded(config, at + ".premiere-vague-secondes", base.firstWaveSeconds, 3, 120),
                bounded(config, at + ".bots-par-voie", base.botsPerLane, 1, 3),
                bounded(config, at + ".vie-tour", base.towerHealth, 10, 1000),
                bounded(config, at + ".siege-bot", base.botSiege, 0, 50),
                bounded(config, at + ".siege-joueur", base.playerSiege, 0, 50),
                bounded(config, at + ".rayon-tour", base.towerRadius, 3, 8),
                bounded(config, at + ".tir-secondes", base.boltSeconds, 1, 10),
                bounded(config, at + ".tir-degats", base.boltDamage, 0, 20),
                bounded(config, at + ".or-par-bot", base.goldPerBot, 0, 16),
                bounded(config, at + ".or-par-tour", base.goldPerTower, 0, 64),
                shieldsDown,
                events);
    }

    /**
     * A list of whole numbers of the config (the default when it is missing), each from min to max,
     * sorted from the smallest (a number given twice is refused).
     */
    static int[] ascending(ConfigurationSection config, String path, int[] otherwise, int min, int max) {
        int[] values = numbers(config, path, otherwise, min, max);
        Arrays.sort(values);
        for (int i = 1; i < values.length; i++) {
            if (values[i] == values[i - 1]) {
                throw new IllegalArgumentException(path + ": " + values[i] + " twice");
            }
        }
        return values;
    }

    /** The same, sorted from the largest. */
    static int[] descending(ConfigurationSection config, String path, int[] otherwise, int min, int max) {
        int[] values = ascending(config, path, otherwise, min, max);
        for (int i = 0; i < values.length / 2; i++) {
            int swap = values[i];
            values[i] = values[values.length - 1 - i];
            values[values.length - 1 - i] = swap;
        }
        return values;
    }

    private static int[] numbers(ConfigurationSection config, String path, int[] otherwise, int min, int max) {
        if (!config.isSet(path)) {
            return otherwise.clone();
        }
        List<?> list = config.isList(path) ? config.getList(path) : null;
        if (list == null) {
            throw new IllegalArgumentException(path + ": a list of whole numbers, for example [120, 240]");
        }
        int[] values = new int[list.size()];
        for (int i = 0; i < values.length; i++) {
            Object value = list.get(i);
            if (!(value instanceof Integer)) {
                throw new IllegalArgumentException(path + ": a list of whole numbers, for example [120, 240]");
            }
            values[i] = (Integer) value;
            if (values[i] < min || values[i] > max) {
                throw new IllegalArgumentException(path + ": each from " + min + " to " + max);
            }
        }
        return values;
    }

    /** rbw-scenarios: the settings of RBW Scenarios. */
    static final class ScenarioRules {
        static final ScenarioRules DEFAULT = new ScenarioRules(60, 12, 8);

        /** The seconds of a try at most: then it is failed. */
        final int maxSeconds;
        /** How far from the edge of the player's island RagoBot starts on its bridge, in blocks. */
        final int botVoid;
        /** How far out on their bridge the player starts in Save Your Bed, in blocks. */
        final int back;

        ScenarioRules(int maxSeconds, int botVoid, int back) {
            this.maxSeconds = maxSeconds;
            this.botVoid = botVoid;
            this.back = back;
        }
    }

    /** rbw-scenarios: see {@link ScenarioRules} ({@link ScenarioRules#DEFAULT} for each one missing). */
    static ScenarioRules scenarios(ConfigurationSection config) {
        ScenarioRules base = ScenarioRules.DEFAULT;
        String at = "rbw-scenarios";
        return new ScenarioRules(bounded(config, at + ".secondes-max", base.maxSeconds, 20, 180),
                bounded(config, at + ".vide-blocs", base.botVoid, 3, 30),
                bounded(config, at + ".retour-blocs", base.back, 3, 30));
    }

    /** A whole number of the config, from min to max; the default when it is missing. */
    static int bounded(ConfigurationSection config, String path, int otherwise, int min, int max) {
        int value = config.getInt(path, otherwise);
        if (value < min || value > max) {
            throw new IllegalArgumentException(path + ": from " + min + " to " + max);
        }
        return value;
    }

    /** The rounds of a Bed Fight in rounds: the sudden death and the end of a round, the most rounds. */
    static final class Rounds {
        /** When the beds go, in seconds from the start of a round. */
        final int bedsGone;
        /** When a round ends with no winner. */
        final int end;
        /** The most rounds a game plays. */
        final int max;

        Rounds(int bedsGone, int end, int max) {
            this.bedsGone = bedsGone;
            this.end = end;
            this.max = max;
        }

        /** From the section of a mode (lits-detruits, fin-manche, manches-max), these values for each one missing. */
        static Rounds of(ConfigurationSection config, String section, Rounds otherwise) {
            int bedsGone = bounded(config, section + ".lits-detruits", otherwise.bedsGone, 10, 1800);
            int end = bounded(config, section + ".fin-manche", otherwise.end, 20, 3600);
            if (end <= bedsGone) {
                throw new IllegalArgumentException(section + ".fin-manche: after " + section + ".lits-detruits");
            }
            return new Rounds(bedsGone, end, bounded(config, section + ".manches-max", otherwise.max, 1, 30));
        }
    }

    /** handicap-bed-fight: the settings of Bed Fight Handicap. */
    static final class HandicapRules {
        static final HandicapRules DEFAULT = new HandicapRules(new Rounds(180, 300, 12), 3, 10);

        final Rounds rounds;
        /** The handicaps a team must have when it wins a round to win the game. */
        final int toWin;
        /** How long the choice of a handicap lasts before one is drawn at random. */
        final int choiceSeconds;

        HandicapRules(Rounds rounds, int toWin, int choiceSeconds) {
            this.rounds = rounds;
            this.toWin = toWin;
            this.choiceSeconds = choiceSeconds;
        }
    }

    /** handicap-bed-fight: see {@link HandicapRules} ({@link HandicapRules#DEFAULT} for each one missing). */
    static HandicapRules handicap(ConfigurationSection config) {
        HandicapRules base = HandicapRules.DEFAULT;
        return new HandicapRules(Rounds.of(config, "handicap-bed-fight", base.rounds),
                bounded(config, "handicap-bed-fight.handicaps-pour-gagner", base.toWin, 1, Handicap.values().length),
                bounded(config, "handicap-bed-fight.secondes-choix", base.choiceSeconds, 3, 60));
    }

    /** eco-rounds: the settings of Eco Rounds. Coins are {iron, gold, emeralds}. */
    static final class EcoRules {
        /** What the shop sells in Eco Rounds (ids of the shop): what the first rush of Ranked Bed Wars buys. */
        static final List<String> DEFAULT_SHOP = Collections.unmodifiableList(Arrays.asList("wool", "end_stone", "plank",
                "stone_sword", "iron_sword", "chainmail", "iron_boots", "diamond_boots", "pickaxe", "ender_pearl",
                "fireball", "tnt"));
        static final EcoRules DEFAULT = new EcoRules(new Rounds(90, 150, 9), 4, 10, new int[] {32, 4, 0},
                new int[] {24, 3, 0}, new int[] {8, 1, 0}, new int[] {16, 2, 0}, 3, new int[] {4, 0, 0},
                new int[] {0, 2, 1}, new int[] {64, 8, 1}, DEFAULT_SHOP);

        final Rounds rounds;
        /** The rounds a team must win to win the game. */
        final int toWin;
        /** How long the shop is open before each round. */
        final int buySeconds;
        /** The bank of each player at the start. */
        final int[] start;
        /** What each player gets after each round. */
        final int[] perRound;
        /** What each player of the team that won the round gets on top. */
        final int[] win;
        /** What each player of a team that lost the round gets on top, times its rounds lost in a row. */
        final int[] loss;
        /** The most rounds lost in a row counted in the bonus of a loss. */
        final int lossStreak;
        /** What a kill gives its author. */
        final int[] kill;
        /** What a bed broken gives who broke it. */
        final int[] bed;
        /** Fixed Budget: the bank of each player at each round. */
        final int[] fixed;
        /** The ids of the shop sold. */
        final List<String> shop;

        EcoRules(Rounds rounds, int toWin, int buySeconds, int[] start, int[] perRound, int[] win, int[] loss,
                int lossStreak, int[] kill, int[] bed, int[] fixed, List<String> shop) {
            this.rounds = rounds;
            this.toWin = toWin;
            this.buySeconds = buySeconds;
            this.start = start;
            this.perRound = perRound;
            this.win = win;
            this.loss = loss;
            this.lossStreak = lossStreak;
            this.kill = kill;
            this.bed = bed;
            this.fixed = fixed;
            this.shop = shop;
        }
    }

    /** eco-rounds: see {@link EcoRules} ({@link EcoRules#DEFAULT} for each one missing). */
    static EcoRules eco(ConfigurationSection config) {
        EcoRules base = EcoRules.DEFAULT;
        String at = "eco-rounds";
        Rounds rounds = Rounds.of(config, at, base.rounds);
        List<String> shop = config.isSet(at + ".boutique") ? config.getStringList(at + ".boutique") : base.shop;
        if (shop.isEmpty()) {
            throw new IllegalArgumentException(at + ".boutique: a list of ids of the shop (wool, stone_sword...)");
        }
        return new EcoRules(rounds, bounded(config, at + ".manches-pour-gagner", base.toWin, 1, rounds.max),
                bounded(config, at + ".secondes-achat", base.buySeconds, 3, 60), coins(config, at + ".depart", base.start),
                coins(config, at + ".par-manche", base.perRound), coins(config, at + ".victoire", base.win),
                coins(config, at + ".defaite", base.loss), bounded(config, at + ".defaites-max", base.lossStreak, 1, 10),
                coins(config, at + ".kill", base.kill), coins(config, at + ".lit", base.bed),
                coins(config, at + ".budget-fixe", base.fixed), Collections.unmodifiableList(new ArrayList<>(shop)));
    }

    /** rising-void: the settings of Rising Void, times in seconds. */
    static final class RisingVoidRules {
        static final RisingVoidRules DEFAULT = new RisingVoidRules(30, 8, 3, 30, 64, 12, 40, 8, 360, 1, 2);

        /** The calm at the start, before the void rises. */
        final int calm;
        /** Then it rises by one block every this many seconds. */
        final int rise;
        /** The layer it eats next, and the strip the edge takes next, turn to red glass this long before. */
        final int warning;
        /** A supply chest every this many seconds, within reach above the void. */
        final int chest;
        /** The wool each player holds, always: topped up after each block placed. */
        final int wool;
        /** Nobody places a block more than this many blocks above the void. */
        final int height;
        /** After the calm, the edge of the arena comes in by 2 blocks every this many seconds (0: never)... */
        final int edgeEvery;
        /** ...down to this many blocks from the middle. */
        final int edgeMin;
        /** The end of the game: the team with the most players still in wins, then the most knock-offs. */
        final int duration;
        /** The ender pearls each player starts with (Abel, 13/12: « rajoute une perle »)... */
        final int pearls;
        /** ...and the Wind Boosts ({@link WindBoost}: « et des boosts de vent »). */
        final int windBoosts;

        RisingVoidRules(int calm, int rise, int warning, int chest, int wool, int height, int edgeEvery, int edgeMin,
                int duration, int pearls, int windBoosts) {
            this.calm = calm;
            this.rise = rise;
            this.warning = warning;
            this.chest = chest;
            this.wool = wool;
            this.height = height;
            this.edgeEvery = edgeEvery;
            this.edgeMin = edgeMin;
            this.duration = duration;
            this.pearls = pearls;
            this.windBoosts = windBoosts;
        }
    }

    /** rising-void: see {@link RisingVoidRules} ({@link RisingVoidRules#DEFAULT} for each one missing). */
    static RisingVoidRules risingVoid(ConfigurationSection config) {
        RisingVoidRules base = RisingVoidRules.DEFAULT;
        String at = "rising-void";
        int rise = bounded(config, at + ".montee-secondes", base.rise, 2, 60);
        return new RisingVoidRules(bounded(config, at + ".calme-secondes", base.calm, 0, 300), rise,
                bounded(config, at + ".alerte-secondes", base.warning, 0, rise - 1),
                bounded(config, at + ".coffre-secondes", base.chest, 5, 300),
                bounded(config, at + ".laine", base.wool, 16, 64),
                bounded(config, at + ".hauteur-max", base.height, 4, 64),
                bounded(config, at + ".bord-secondes", base.edgeEvery, 0, 300),
                bounded(config, at + ".bord-min", base.edgeMin, 3, RisingVoidMap.ARENA),
                bounded(config, at + ".duree-secondes", base.duration, 60, 3600),
                bounded(config, at + ".perles", base.pearls, 0, 16),
                bounded(config, at + ".vents", base.windBoosts, 0, 16));
    }

    /** emerald-rush: the settings of Emerald Rush+, times in seconds. */
    static final class EmeraldRushRules {
        /** The shop of Emerald Rush+: ids of the shop, and their price in lives. */
        static final Map<String, Integer> DEFAULT_SHOP;

        static {
            Map<String, Integer> shop = new LinkedHashMap<>();
            String[] ids = {"wool", "end_stone", "plank", "glass", "stone_sword", "iron_sword", "chainmail", "iron_boots",
                "pickaxe", "ender_pearl", "fireball", "tnt", "jump"};
            int[] lives = {1, 1, 1, 1, 1, 2, 1, 2, 1, 2, 1, 2, 1};
            for (int i = 0; i < ids.length; i++) {
                shop.put(ids[i], lives[i]);
            }
            DEFAULT_SHOP = Collections.unmodifiableMap(shop);
        }

        static final EmeraldRushRules DEFAULT = new EmeraldRushRules(5, 2, 10, 20, 20, 600, 900, 64, DEFAULT_SHOP);

        /** The lives of each team at the start. */
        final int startLives;
        /** The emeralds brought back for one life. */
        final int emeraldsPerLife;
        /** An emerald every this many seconds at each generator of the middle (the Quarry's)... */
        final int midSeconds;
        /** ...and at each generator of a diamond island (a Geode's). */
        final int sideSeconds;
        /** A broken emerald block comes back (bare) after this long. */
        final int blockBack;
        /** Overtime from then: no more buying, an emerald block broken costs two lives. */
        final int overtime;
        /** The end: the team with the most lives wins. */
        final int end;
        /** The wool each life of a player starts with, in the kit (Abel, 13/12: 64). */
        final int startWool;
        /** The shop: ids of the shop and their price in lives, in this order. */
        final Map<String, Integer> shop;

        EmeraldRushRules(int startLives, int emeraldsPerLife, int midSeconds, int sideSeconds, int blockBack, int overtime,
                int end, int startWool, Map<String, Integer> shop) {
            this.startLives = startLives;
            this.emeraldsPerLife = emeraldsPerLife;
            this.midSeconds = midSeconds;
            this.sideSeconds = sideSeconds;
            this.blockBack = blockBack;
            this.overtime = overtime;
            this.end = end;
            this.startWool = startWool;
            this.shop = shop;
        }
    }

    /** emerald-rush: see {@link EmeraldRushRules} ({@link EmeraldRushRules#DEFAULT} for each one missing). */
    static EmeraldRushRules emeraldRush(ConfigurationSection config) {
        EmeraldRushRules base = EmeraldRushRules.DEFAULT;
        String at = "emerald-rush";
        int overtime = bounded(config, at + ".overtime-secondes", base.overtime, 60, 3600);
        Map<String, Integer> shop = base.shop;
        ConfigurationSection prices = config.getConfigurationSection(at + ".boutique");
        if (prices != null) {
            Map<String, Integer> read = new LinkedHashMap<>();
            for (String id : prices.getKeys(false)) {
                read.put(id, bounded(prices, id, 1, 0, 50));
            }
            if (read.isEmpty()) {
                throw new IllegalArgumentException(at + ".boutique: at least one item");
            }
            shop = Collections.unmodifiableMap(read);
        }
        return new EmeraldRushRules(bounded(config, at + ".vies-depart", base.startLives, 1, 50),
                bounded(config, at + ".emeraudes-par-vie", base.emeraldsPerLife, 1, 64),
                bounded(config, at + ".milieu-secondes", base.midSeconds, 1, 120),
                bounded(config, at + ".cote-secondes", base.sideSeconds, 1, 300),
                bounded(config, at + ".retour-bloc-secondes", base.blockBack, 5, 300), overtime,
                bounded(config, at + ".fin-secondes", base.end, overtime, 7200),
                bounded(config, at + ".laine-depart", base.startWool, 0, 64), shop);
    }

    /** rush-defense: the settings of Rush Defense, times in seconds. */
    static final class RushDefenseRules {
        /** The blocks of the defender, refilled between the waves: ids of the shop, and how many. */
        static final Map<String, Integer> DEFAULT_BLOCKS;

        static {
            Map<String, Integer> blocks = new LinkedHashMap<>();
            blocks.put("wool", 32);
            blocks.put("plank", 16);
            blocks.put("end_stone", 24);
            blocks.put("glass", 8);
            DEFAULT_BLOCKS = Collections.unmodifiableMap(blocks);
        }

        static final RushDefenseRules DEFAULT = new RushDefenseRules(30, 90, 10, 10, 6, DEFAULT_BLOCKS);

        /** The time to defend the bed before the first wave. */
        final int build;
        /** A wave the RagoBot has not won by then is held. */
        final int wave;
        /** The pause between two waves (the blocks refilled), the RagoBot back on its platform. */
        final int pause;
        /** The void between the edge of the island and the platform of the RagoBot, in blocks: its bridge. */
        final int gap;
        /** With the fireballs, the RagoBot throws one at most this often. */
        final int fireball;
        /** The blocks of the defender: ids of the shop and how many, in this order. */
        final Map<String, Integer> blocks;

        RushDefenseRules(int build, int wave, int pause, int gap, int fireball, Map<String, Integer> blocks) {
            this.build = build;
            this.wave = wave;
            this.pause = pause;
            this.gap = gap;
            this.fireball = fireball;
            this.blocks = blocks;
        }
    }

    /** rush-defense: see {@link RushDefenseRules} ({@link RushDefenseRules#DEFAULT} for each one missing). */
    static RushDefenseRules rushDefense(ConfigurationSection config) {
        RushDefenseRules base = RushDefenseRules.DEFAULT;
        String at = "rush-defense";
        Map<String, Integer> blocks = base.blocks;
        ConfigurationSection budget = config.getConfigurationSection(at + ".blocs");
        if (budget != null) {
            Map<String, Integer> read = new LinkedHashMap<>();
            for (String id : budget.getKeys(false)) {
                read.put(id, bounded(budget, id, 16, 1, 64));
            }
            if (read.isEmpty()) {
                throw new IllegalArgumentException(at + ".blocs: at least one block");
            }
            blocks = Collections.unmodifiableMap(read);
        }
        return new RushDefenseRules(bounded(config, at + ".defense-secondes", base.build, 5, 300),
                bounded(config, at + ".vague-secondes", base.wave, 20, 600),
                bounded(config, at + ".pause-secondes", base.pause, 3, 120),
                bounded(config, at + ".vide-blocs", base.gap, 2, 40),
                bounded(config, at + ".fireball-secondes", base.fireball, 2, 60), blocks);
    }

    /** Coins of the config: [iron, gold, emeralds], from 0 to 999 each; the default when missing. */
    static int[] coins(ConfigurationSection config, String path, int[] otherwise) {
        if (!config.isSet(path)) {
            return otherwise;
        }
        List<Integer> list = config.getIntegerList(path);
        if (list.size() != 3) {
            throw new IllegalArgumentException(path + ": [iron, gold, emeralds]");
        }
        int[] coins = new int[3];
        for (int i = 0; i < 3; i++) {
            if (list.get(i) < 0 || list.get(i) > 999) {
                throw new IllegalArgumentException(path + ": from 0 to 999 each");
            }
            coins[i] = list.get(i);
        }
        return coins;
    }

    /** chase: the settings of Chase ({@link Chase#DEFAULT} for each one missing). */
    static Chase chase(ConfigurationSection config) {
        Chase base = Chase.DEFAULT;
        int rounds = config.getInt("chase.manches", base.rounds.rounds);
        int alone = config.getInt("chase.points-seul", base.rounds.pointsAlone);
        int duo = config.getInt("chase.points-duo", base.rounds.pointsDuo);
        if (rounds < 1 || rounds > LoneRotation.MAX_ROUNDS) {
            throw new IllegalArgumentException("chase.manches: from 1 to " + LoneRotation.MAX_ROUNDS);
        }
        if (alone < 0 || alone > LoneRotation.MAX_POINTS) {
            throw new IllegalArgumentException("chase.points-seul: from 0 to " + LoneRotation.MAX_POINTS);
        }
        if (duo < 0 || duo > LoneRotation.MAX_POINTS) {
            throw new IllegalArgumentException("chase.points-duo: from 0 to " + LoneRotation.MAX_POINTS);
        }
        int seconds = range(config, "chase.secondes", base.seconds, 30, 1800);
        int lead = range(config, "chase.avance", base.lead, 0, 20);
        int lock = range(config, "chase.objets-bloques-secondes", base.lockSeconds, 0, 10);
        int armourAlone = range(config, "chase.armure-seul", base.armourAlone, 0, 3);
        int armourDuo = range(config, "chase.armure-duo", base.armourDuo, 0, 3);
        int protection = range(config, "chase.protection", base.protection, 0, 4);
        int sharpness = range(config, "chase.tranchant", base.sharpness, 0, 5);
        List<String> items = base.items;
        if (config.contains("chase.objets")) {
            if (!config.isList("chase.objets") || config.getStringList("chase.objets").isEmpty()) {
                throw new IllegalArgumentException("chase.objets: a list of the items of the shop, such as [iron_sword, \"wool 64\"]");
            }
            items = config.getStringList("chase.objets");
            if (items.size() > 36) {
                throw new IllegalArgumentException("chase.objets: 36 items at most");
            }
            ShopCatalog catalog = ShopCatalog.standard();
            for (String item : items) {
                RoundKit.entry(catalog, item, "chase.objets");
            }
        }
        return new Chase(new LoneRotation.Settings(rounds, alone, duo), seconds, lead, lock, armourAlone, armourDuo, protection,
                sharpness, items);
    }

    /** A whole number of config.yml, from min to max (the key and the range in the error). */
    private static int range(ConfigurationSection config, String key, int byDefault, int min, int max) {
        int value = config.getInt(key, byDefault);
        if (value < min || value > max) {
            throw new IllegalArgumentException(key + ": from " + min + " to " + max);
        }
        return value;
    }

    /** stuff-ameliore: the better stuff of the player alone of a Bed Fight 1v2 (iron, a stone sword, no Protection by default). */
    private static Stuff strongStuff(ConfigurationSection config) {
        int armour = config.getInt("stuff-ameliore.armure", 2);
        if (armour < 0 || armour > 3) {
            throw new IllegalArgumentException("stuff-ameliore.armure: from 0 (leather) to 3 (diamond)");
        }
        String name = config.getString("stuff-ameliore.epee", "STONE_SWORD");
        Material sword = Material.matchMaterial(name.trim());
        if (sword == null || !sword.name().endsWith("_SWORD")) {
            throw new IllegalArgumentException("stuff-ameliore.epee: a sword, such as STONE_SWORD or IRON_SWORD");
        }
        int protection = config.getInt("stuff-ameliore.protection", 0);
        if (protection < 0 || protection > 4) {
            throw new IllegalArgumentException("stuff-ameliore.protection: from 0 to 4");
        }
        return new Stuff(armour, sword, protection);
    }

    /** jeux: the modes that are not a classic game, each with its kind. */
    private static Map<String, Kind> kinds(ConfigurationSection config) {
        Map<String, Kind> kinds = new LinkedHashMap<>();
        if (!config.contains("jeux")) {
            return kinds;
        }
        if (!config.isConfigurationSection("jeux")) {
            throw new IllegalArgumentException("jeux: each mode with its kind of game, such as ffa: ffa");
        }
        ConfigurationSection section = config.getConfigurationSection("jeux");
        for (String key : section.getKeys(false)) {
            Kind kind = Kind.of(String.valueOf(section.get(key)));
            if (kind == null) {
                throw new IllegalArgumentException("jeux." + key + ": " + Kind.words());
            }
            kinds.put(modeId(key, "jeux"), kind);
        }
        return kinds;
    }

    /**
     * modes: each mode with its maps (a list of names, or toutes), or the list of the first version
     * (each mode on every map).
     */
    private static Map<String, List<String>> modes(ConfigurationSection config) {
        Map<String, List<String>> modes = new LinkedHashMap<>();
        if (!config.isConfigurationSection("modes")) {
            for (String mode : config.getStringList("modes")) {
                modes.put(modeId(mode, "modes"), new ArrayList<String>());
            }
            return modes;
        }
        ConfigurationSection section = config.getConfigurationSection("modes");
        for (String key : section.getKeys(false)) {
            String id = modeId(key, "modes");
            String path = "modes." + key;
            List<String> maps = new ArrayList<>();
            if (section.isList(key)) {
                for (String map : section.getStringList(key)) {
                    String name = map.trim();
                    if (!name.matches("[A-Za-z0-9_-]{1,64}")) {
                        throw new IllegalArgumentException(path + ": \"" + map + "\" is not a map (the name of its world folder)");
                    }
                    maps.add(name);
                }
                if (maps.isEmpty()) {
                    throw new IllegalArgumentException(path + ": at least one map, or " + EVERY_MAP);
                }
            } else if (!EVERY_MAP.equalsIgnoreCase(String.valueOf(section.get(key)).trim())) {
                throw new IllegalArgumentException(path + ": a list of maps, such as [Gelato, Nebuc], or " + EVERY_MAP);
            }
            modes.put(id, maps);
        }
        return modes;
    }

    private static String modeId(String mode, String path) {
        String id = mode.trim();
        if (!id.matches("[a-z0-9-]{1,32}")) {
            throw new IllegalArgumentException(path + ": \"" + mode + "\" is not a mode id of the lobby");
        }
        return id;
    }

    /** forge: the island forges; their speed on each map (lente, moyenne, rapide, or one for solo and one for teams). */
    private static Forge forge(ConfigurationSection config) {
        double nodeSeconds = number(config, "forge.fer-secondes-par-noeud", 2.0, 0.25, 600);
        double goldSeconds = number(config, "forge.or-secondes", 7.5, 0.25, 600);
        double fewTeamsGold = number(config, "forge.or-secondes-4-equipes", 5.0, 0.25, 600);
        int maxIron = (int) number(config, "forge.max-fer", 48, 1, 256);
        int maxGold = (int) number(config, "forge.max-or", 16, 1, 256);
        int fastStart = (int) number(config, "forge.debut-rapide-secondes", 30, 0, 600);
        Speed fallback = speed(config.getString("forge.vitesse-par-defaut", "rapide"), "forge.vitesse-par-defaut");
        Map<String, Speed[]> maps = new LinkedHashMap<>();
        if (!config.contains("forge.vitesses")) {
            maps.put("lighthouse", new Speed[] {Speed.SLOW, Speed.MEDIUM});
            maps.put("lotus", new Speed[] {Speed.SLOW, Speed.MEDIUM});
        } else if (config.isConfigurationSection("forge.vitesses")) {
            ConfigurationSection section = config.getConfigurationSection("forge.vitesses");
            for (String map : section.getKeys(false)) {
                String path = "forge.vitesses." + map;
                Speed[] speeds;
                if (section.isConfigurationSection(map)) {
                    speeds = new Speed[] {speed(section.getString(map + ".solo", ""), path + ".solo"),
                        speed(section.getString(map + ".equipes", ""), path + ".equipes")};
                } else {
                    Speed one = speed(String.valueOf(section.get(map)), path);
                    speeds = new Speed[] {one, one};
                }
                maps.put(map.toLowerCase(java.util.Locale.ROOT), speeds);
            }
        } else {
            throw new IllegalArgumentException("forge.vitesses: each map with its speed, such as Lotus: lente");
        }
        int[] batches = batches(config, "forge.fer-par-lot");
        Map<String, ModeForge> modes = new LinkedHashMap<>();
        if (config.isConfigurationSection("forge.modes")) {
            ConfigurationSection section = config.getConfigurationSection("forge.modes");
            for (String mode : section.getKeys(false)) {
                String path = "forge.modes." + mode;
                if (!section.isConfigurationSection(mode)) {
                    throw new IllegalArgumentException(path + ": vitesse, fer-secondes-par-noeud and or-secondes, such as"
                            + " {vitesse: moyenne, or-secondes: 7.5}");
                }
                String word = section.getString(mode + ".vitesse", "");
                Speed speed = word.trim().isEmpty() ? null : speed(word, path + ".vitesse");
                double iron = section.contains(mode + ".fer-secondes-par-noeud")
                        ? number(config, path + ".fer-secondes-par-noeud", 0, 0.25, 600) : 0;
                double gold = section.contains(mode + ".or-secondes") ? number(config, path + ".or-secondes", 0, 0.25, 600) : 0;
                modes.put(modeId(mode, path), new ModeForge(speed, iron, gold));
            }
        } else if (config.contains("forge.modes")) {
            throw new IllegalArgumentException("forge.modes: each mode with its forge, such as ranked-1v1: {vitesse: moyenne}");
        }
        return new Forge(nodeSeconds, goldSeconds, fewTeamsGold, maxIron, maxGold, fastStart, batches, fallback, maps, modes);
    }

    /** The sizes of the batches of iron (2 and 4 by default), each from 1 to 16. */
    private static int[] batches(ConfigurationSection config, String path) {
        if (!config.contains(path)) {
            return new int[] {2};
        }
        List<?> list = config.getList(path);
        if (list == null || list.isEmpty()) {
            throw new IllegalArgumentException(path + ": a list of how many ingots drop at once, such as [2, 4]");
        }
        int[] sizes = new int[list.size()];
        for (int i = 0; i < sizes.length; i++) {
            Object each = list.get(i);
            if (!(each instanceof Number) || ((Number) each).intValue() < 1 || ((Number) each).intValue() > 16) {
                throw new IllegalArgumentException(path + ": each from 1 to 16 ingots");
            }
            sizes[i] = ((Number) each).intValue();
        }
        return sizes;
    }

    private static Speed speed(String word, String path) {
        Speed speed = Speed.of(word);
        if (speed == null) {
            throw new IllegalArgumentException(path + ": lente, moyenne or rapide");
        }
        return speed;
    }

    private static double number(ConfigurationSection config, String path, double fallback, double min, double max) {
        double value = config.getDouble(path, fallback);
        if (value < min || value > max) {
            throw new IllegalArgumentException(path + ": from " + plain(min) + " to " + plain(max));
        }
        return value;
    }

    private static String plain(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static double damage(ConfigurationSection config, String path, double fallback) {
        double damage = config.getDouble(path, fallback);
        if (damage < 0 || damage > 20) {
            throw new IllegalArgumentException(path + ": in half hearts, from 0 to 20");
        }
        return damage;
    }

    private static List<Rate> tiers(ConfigurationSection config, String path, double[] seconds, int max) {
        List<Double> given = config.contains(path + ".secondes") ? config.getDoubleList(path + ".secondes") : null;
        if (given != null && given.size() != 3) {
            throw new IllegalArgumentException(path + ".secondes: three numbers, for tiers I, II and III");
        }
        int most = config.getInt(path + ".max", max);
        if (most < 1 || most > 256) {
            throw new IllegalArgumentException(path + ".max: from 1 to 256");
        }
        List<Rate> tiers = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            double every = given == null ? seconds[i] : given.get(i);
            if (every < 1 || every > 600) {
                throw new IllegalArgumentException(path + ".secondes: from 1 to 600 each");
            }
            tiers.add(new Rate((int) Math.round(every * 20), most));
        }
        return tiers;
    }

    /** The lobby modes this plugin plays. */
    List<String> modes() {
        return new ArrayList<>(modes.keySet());
    }

    /** The kind of game of this mode: a classic Bed Wars game unless jeux: says otherwise. */
    Kind kind(String modeId) {
        Kind kind = kinds.get(modeId);
        return kind == null ? Kind.CLASSIC : kind;
    }

    /** True if a mode lists this map by its name (in modes:). */
    boolean playsMap(String world) {
        for (List<String> maps : modes.values()) {
            for (String map : maps) {
                if (map.equalsIgnoreCase(world)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The names of this mode's maps, in the order given; empty for every map. */
    List<String> mapsOf(String modeId) {
        List<String> maps = modes.get(modeId);
        return maps == null ? Collections.<String>emptyList() : Collections.unmodifiableList(maps);
    }

    /** How many game worlds the server keeps at most, so how many games at once. */
    int maxGames() {
        return maxGames;
    }

    /** True to create the demo map when it does not exist. */
    boolean demo() {
        return demo;
    }

    int respawnSeconds() {
        return respawnSeconds;
    }

    /** The island forges. */
    Forge forge() {
        return forge;
    }

    /**
     * How far from its island forge (in blocks, across) a teammate stands to get as much as one
     * picks up there, as on Hypixel; 0: each keeps what they pick up.
     */
    double forgeShare() {
        return forgeShare;
    }

    /** Tier I, II and III. */
    List<Rate> diamond() {
        return diamond;
    }

    List<Rate> emerald() {
        return emerald;
    }

    int diamondII() {
        return diamondII;
    }

    int emeraldII() {
        return emeraldII;
    }

    int diamondIII() {
        return diamondIII;
    }

    int emeraldIII() {
        return emeraldIII;
    }

    int bedsGone() {
        return bedsGone;
    }

    int gameEnd() {
        return gameEnd;
    }

    Fireball fireball() {
        return fireball;
    }

    /** The new items: which modes hand them out, and their rules (objets-speciaux). */
    SpecialItems specialItems() {
        return specialItems;
    }

    /** True if the teams of this mode play on neighbouring islands (First Rush), not opposite ones. */
    boolean neighbours(String modeId) {
        return neighbourModes.contains(modeId);
    }

    /** True if the games of this mode keep every forge of the map going, the empty islands' too. */
    boolean allForges(String modeId) {
        return allForgeModes.contains(modeId);
    }

    /**
     * True for a mode played only on the maps of exactly as many teams as the mode has
     * (equipes-exactes: Bedwars Normal, its 4s on the maps of 4 teams, its 2s on those of 8).
     */
    boolean exactTeams(String modeId) {
        return exactTeamModes.contains(modeId);
    }

    /**
     * True for a mode whose private games the party leader sets ({@link PrivateRules}: Speed, Max
     * Diamond...), in the lobby before the game (reglages-prives: Bedwars Normal, its 4s and 2s).
     */
    boolean privateRules(String modeId) {
        return privateRuleModes.contains(modeId);
    }

    /**
     * How many minutes the FFA of a party lasts (FFA Archway in the Private games, the owner's
     * choice of 23/11: 30), before the kills leaderboard of the game (ffa-privee-minutes).
     */
    int privateFfaMinutes() {
        return privateFfaMinutes;
    }

    /**
     * The minutes of a free for all of the Rago Cup (a mode cup-... of kind ffa, as Top Bridge FFA):
     * its group alone, then the kills leaderboard, as the FFA of a party.
     */
    int cupFfaMinutes() {
        return cupFfaMinutes;
    }

    /**
     * How long a player gone from a game of Bed Wars (off the server, or back in the lobby with
     * /spawn) has to come back while their bed stands and no teammate plays on, before they are out
     * (retour-secondes; the owner's ask of 23/11: 3 minutes).
     */
    long returnMillis() {
        return returnSeconds * 1000L;
    }

    /**
     * The map whose waiting lobby (salle-attente: in its bedwars.yml) the party of a private game of
     * Bedwars Normal waits in, a copy of its own, when the map its leader chose has none of its own
     * (salle-attente-privee; the owner's ask of 25/11: the waiting lobby over the map chosen); "" for
     * none: the teams are chosen from the lobby.
     */
    String privateWaitingMap() {
        return privateWaitingMap;
    }

    /** True if the games of this mode have an item shop on every island of the map, the empty ones' too. */
    boolean allShops(String modeId) {
        return allShopModes.contains(modeId);
    }

    /** True if the games of this mode have a top bridge over the middle (see {@link TopBridge}). */
    boolean topBridge(String modeId) {
        return topBridgeModes.contains(modeId);
    }

    /** The kits of the attackers (attack: true) or of the defenders of Attack and Defense. */
    List<RoundKit> roundKits(boolean attack) {
        return attack ? attackKits : defenseKits;
    }

    /** The Protection level on the armour of both sides of Attack and Defense, from 0 (none) to 4. */
    int attackDefenseProtection() {
        return attackDefenseProtection;
    }

    /** The kits the attacker of the Bed Break Simulator chooses from. */
    List<RoundKit> bedBreakKits() {
        return bedBreakKits;
    }

    /** The Protection level on the armour of everyone in the Bed Break Simulator, from 0 (none) to 4. */
    int bedBreakProtection() {
        return bedBreakProtection;
    }

    /** The better stuff of the player alone of a Bed Fight 1v2. */
    Stuff strongStuff() {
        return strongStuff;
    }

    Ctf ctf() {
        return ctf;
    }

    Rotation rotation() {
        return rotation;
    }

    /** The seconds of a turn on the map in Swap Bed Fight, before the next one of the team takes over. */
    int swapSeconds() {
        return swapSeconds;
    }

    /** The seconds of the countdown of RBW Roles, where the players choose their roles. */
    int rolesChoiceSeconds() {
        return rolesChoiceSeconds;
    }

    /** The seconds of the countdown of Bed Wars Challenges, where the players choose their challenges. */
    int challengesChoiceSeconds() {
        return challengesChoiceSeconds;
    }

    /** The settings of Rush to Mid. */
    RushToMidRules rushToMid() {
        return rushToMid;
    }

    /** The settings of Tower Fast. */
    TowerFastRules towerFast() {
        return towerFast;
    }

    /** The settings of Fireball Royale. */
    FireballRoyaleRules fireballRoyale() {
        return fireballRoyale;
    }

    /** The settings of Pick & Ban Bed Fight. */
    PickBanRules pickBan() {
        return pickBan;
    }

    /** The settings of the Battle Royale and of its maps. */
    BattleRoyaleRules battleRoyale() {
        return battleRoyale;
    }

    /** The times of Bed Hunt. */
    BedHuntRules bedHunt() {
        return bedHunt;
    }

    /** The settings of Bridge Race. */
    BridgeRaceRules bridgeRace() {
        return bridgeRace;
    }

    /** The settings of Rail Rush. */
    RailRushRules railRush() {
        return railRush;
    }

    /** The settings of Breach. */
    BreachRules breach() {
        return breach;
    }

    /** The settings of Sky Claim. */
    SkyClaimRules skyClaim() {
        return skyClaim;
    }

    /** The settings of Living Bed. */
    LivingBedRules livingBed() {
        return livingBed;
    }

    /** The settings of Chained. */
    ChainedRules chained() {
        return chained;
    }

    /** The settings of Sky Heist. */
    SkyHeistRules skyHeist() {
        return skyHeist;
    }

    /** The settings of Bot Lanes. */
    BotLanesRules botLanes() {
        return botLanes;
    }

    /** The settings of Protect Our Base. */
    ProtectOurBaseRules protectOurBase() {
        return protectOurBase;
    }

    /** The settings of RBW Scenarios. */
    ScenarioRules scenarios() {
        return scenarios;
    }

    Chase chase() {
        return chase;
    }

    HandicapRules handicap() {
        return handicap;
    }

    EcoRules eco() {
        return eco;
    }

    RisingVoidRules risingVoid() {
        return risingVoid;
    }

    EmeraldRushRules emeraldRush() {
        return emeraldRush;
    }

    RushDefenseRules rushDefense() {
        return rushDefense;
    }

    /** The rounds of one life of a Top Bridge Rotation 2v2 (rotation-2v2.manches-top-bridge, 6 by default). */
    int topBridgePairRounds() {
        return topBridgePairRounds;
    }

    Fast fast() {
        return fast;
    }
}
