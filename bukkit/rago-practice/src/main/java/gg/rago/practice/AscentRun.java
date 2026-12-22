package gg.rago.practice;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The plan of a climb of Ascent, without Bukkit: the ten floors of the RagoSpire (which drill, how
 * hard), the three offers between two floors, what the picks do to a floor, and the score. A plan
 * comes from its seed alone, so that everyone who climbs the same seed meets the same floors and is
 * offered the same choices: the tower of the day has the seed of the day (Paris), for its board;
 * any other seed is a practice climb, off the boards.
 */
final class AscentRun {

    /** The floors of a climb. */
    static final int FLOORS = 10;
    /** Offers between two floors. */
    static final int OFFERS = 3;
    /** Points of a floor cleared, and of each second left on its clock. */
    static final int FLOOR_POINTS = 1000;
    static final int SECOND_POINTS = 10;
    /** Points of each RagoBot knocked off on a bed defense (a floor held, not raced). */
    static final int KNOCK_POINTS = 50;
    /** Points of the summit, and of each life left there. */
    static final int SUMMIT_POINTS = 2000;
    static final int LIFE_POINTS = 500;
    /** The multiplier of the score, in percent: 100 at the start, never under this. */
    static final int LEAST_MULTIPLIER = 50;
    /** How many times Extra Life is offered in a climb, at most. */
    static final int MOST_EXTRA_LIVES = 3;
    /** The chance, in percent, that the third offer is a curse (while one is left). */
    static final int CURSE_CHANCE = 60;
    /**
     * The prefix of the boards of the day: "ascent-day.2026-12-17.solo". Each is kept for good, as
     * every stat (a rule of the project: never delete stats).
     */
    static final String DAILY_PREFIX = "ascent-day.";
    /** A seed is written with this many characters of 0-9 and A-Z ("K3J9Q"). */
    static final int SEED_LENGTH = 5;
    /** How many seeds there are: 36 to the power 5. */
    static final int SEEDS = 60466176;
    /** The jumps of Extend practice (ExtendTraining.JUMPS), the techniques of Block Method (BlockPatterns). */
    static final int EXTEND_JUMPS = 6;
    static final int TECHNIQUES = 10;
    /** The most a clutch throw turns off the straight way, in radians: within the clutch training's random side (75°). */
    static final double TURN = 0.5;
    /** Wool more on a floor with wool, for each Wool Cache. */
    static final int CACHE_WOOL = 8;
    /** Seconds more on a timed floor, for each Overtime. */
    static final int OVERTIME_SECONDS = 10;
    /** Tight Clock: this many percent of the time of a timed floor are left. */
    static final int TIGHT_PERCENT = 80;

    /** The drills of the floors, each a short challenge from a training of the Practice, with a clear goal and a clock. */
    enum Kind {
        BRIDGE("Sky bridge", "Bridge across the gap to the gold pad before the clock runs out."),
        CLUTCH("Clutch drop", "Hits throw you off the ledge: clutch with your wool, every time."),
        EXTEND("Extend run", "Pad to pad: extend over each gap with the few blocks it allows, then jump."),
        BLOCK_IN("Bed breach", "Dig through the defense and break the bed before the clock runs out."),
        BLOCK_METHOD("Block Method", "Place the technique (blue dust), then hit RagoBot first."),
        DUEL("RagoBot sumo", "Knock RagoBot off the platform before it knocks you off."),
        FIREBALL("Fireball leap", "No blocks: fireball-jump from pad to pad up to the gold pad."),
        BED_DEFENSE("Bed defense", "RagoBots rush your bed along the bridges: hold it until the clock runs out.");

        final String label;
        final String help;

        Kind(String label, String help) {
            this.label = label;
            this.help = help;
        }
    }

    /** The blessings and curses offered between two floors. */
    enum Boon {
        EXTRA_LIFE("Extra Life", "+1 life.", -10, false, true),
        WOOL_CACHE("Wool Cache", "+" + CACHE_WOOL + " wool on the floors with wool.", -10, false, true),
        PEARL("Ender Pearl", "An ender pearl each, kept until thrown.", -5, false, true),
        OVERTIME("Overtime", "+" + OVERTIME_SECONDS + " seconds on the timed floors.", -10, false, true),
        SAFETY_NET("Safety Net", "The next life you would lose is kept.", -5, false, true),
        SWIFT("Swift", "Speed I on every floor.", -10, false, false),
        KB_STICK("Knockback Stick", "A stick of Knockback I against RagoBot.", -5, false, false),
        GLASS_CANNON("Glass Cannon", "-1 life (never the last one).", 50, true, false),
        TIGHT_CLOCK("Tight Clock", "-" + (100 - TIGHT_PERCENT) + "% time on the timed floors.", 30, true, false),
        SCARCE_WOOL("Scarce Wool", "A quarter less wool.", 30, true, false),
        HEAVY_HITS("Heavy Hits", "Harder clutch hits, a sharper RagoBot, rushers hit back.", 40, true, false);

        final String label;
        final String help;
        /** What it adds to the multiplier of the score, in percent (a blessing takes some, a curse gives). */
        final int multiplier;
        final boolean curse;
        /** True if picking it again adds to it (a blessing that does not, and every curse, is offered once). */
        final boolean stacks;

        Boon(String label, String help, int multiplier, boolean curse, boolean stacks) {
            this.label = label;
            this.help = help;
            this.multiplier = multiplier;
            this.curse = curse;
            this.stacks = stacks;
        }

        static List<Boon> blessings() {
            List<Boon> list = new ArrayList<>();
            for (Boon boon : values()) {
                if (!boon.curse) {
                    list.add(boon);
                }
            }
            return list;
        }

        static List<Boon> curses() {
            List<Boon> list = new ArrayList<>();
            for (Boon boon : values()) {
                if (boon.curse) {
                    list.add(boon);
                }
            }
            return list;
        }
    }

    /** One floor of the plan: its drill, its tier (0 the first floor to 9 the last) and what the tier makes of it. */
    static final class Floor {
        final int number;
        final Kind kind;
        final int tier;
        /** Bridge: the gap; extend: the indexes of the jumps (ExtendTraining.JUMPS); fireball: the void of each jump (0: a climb). */
        final int[] gaps;
        /** Bridge, fireball: how much higher the next pad is, for each gap. */
        final int[] rises;
        /** Clutch: how many clutches, the knockback (3 a fight's, 5 a sprint hit's), the hits each, a stick. */
        final int clutches;
        final int knockback;
        final int hits;
        final boolean stick;
        /** Clutch: the turn of each throw, in radians, off the straight way. */
        final double[] turns;
        /** Bed breach: the layers of the defense. */
        final int layers;
        /** Block Method: the index of the technique (BlockPatterns.TECHNIQUES). */
        final int technique;
        /** Sumo: the radius of the platform and the level of RagoBot (ComboAi.LEVELS). */
        final int radius;
        final int level;
        /** Bed defense: the bridges RagoBot comes along, how many at once, and whether they hit back. */
        final int bridges;
        final int rushers;
        final boolean hitsBack;
        /** Seconds on the clock (a bed defense: the seconds to hold). */
        final int seconds;

        Floor(int number, Kind kind, int tier, int[] gaps, int[] rises, int clutches, int knockback, int hits, boolean stick,
                double[] turns, int layers, int technique, int radius, int level, int bridges, int rushers, boolean hitsBack,
                int seconds) {
            this.number = number;
            this.kind = kind;
            this.tier = tier;
            this.gaps = gaps;
            this.rises = rises;
            this.clutches = clutches;
            this.knockback = knockback;
            this.hits = hits;
            this.stick = stick;
            this.turns = turns;
            this.layers = layers;
            this.technique = technique;
            this.radius = radius;
            this.level = level;
            this.bridges = bridges;
            this.rushers = rushers;
            this.hitsBack = hitsBack;
            this.seconds = seconds;
        }

        /** True for a floor held until its clock runs out, not beaten before it. */
        boolean survival() {
            return kind == Kind.BED_DEFENSE;
        }

        /** "Floor 3: Clutch drop". */
        String title() {
            return "Floor " + number + ": " + kind.label;
        }

        /** What the tier made of it, in a few words ("24 blocks, uphill"). */
        String detail() {
            switch (kind) {
                case BRIDGE:
                    return gaps[0] + " blocks" + (rises[0] > 0 ? ", " + rises[0] + " up" : "");
                case CLUTCH:
                    return clutches + " clutches, KB " + knockback + ", " + hits + (hits == 1 ? " hit" : " hits")
                            + (stick ? ", stick" : "");
                case EXTEND:
                    return gaps.length + " jumps";
                case BLOCK_IN:
                    return layers + " layers";
                case BLOCK_METHOD:
                    return "technique #" + (technique + 1);
                case DUEL:
                    return "radius " + radius + ", level " + (level + 1);
                case FIREBALL:
                    return gaps.length + (gaps.length == 1 ? " jump" : " jumps");
                case BED_DEFENSE:
                    return bridges + " bridges, " + rushers + (rushers == 1 ? " rusher" : " rushers") + (hitsBack ? ", they hit" : "");
                default:
                    return "";
            }
        }
    }

    /** The plan of a climb: its seed, its day (null off the boards), its floors and the offers between them. */
    static final class Plan {
        final int seed;
        final LocalDate day;
        final List<Floor> floors;
        final List<List<Boon>> offers;

        Plan(int seed, LocalDate day, List<Floor> floors, List<List<Boon>> offers) {
            this.seed = seed;
            this.day = day;
            this.floors = Collections.unmodifiableList(floors);
            this.offers = Collections.unmodifiableList(offers);
        }

        Floor floor(int number) {
            return floors.get(number - 1);
        }

        /** The offers after this floor (1 to 9). */
        List<Boon> offersAfter(int number) {
            return offers.get(number - 1);
        }

        /** True for the tower of a day: its score goes on the boards. */
        boolean ranked() {
            return day != null;
        }
    }

    private AscentRun() {
    }

    // --- Seeds ----------------------------------------------------------------------------------

    /** The seed of a day's tower: the same on every server (only arithmetic). */
    static int dailySeed(LocalDate day) {
        long mixed = day.toEpochDay() * 2862933555777941757L + 3037000493L;
        mixed ^= mixed >>> 29;
        return (int) Math.floorMod(mixed, (long) SEEDS);
    }

    /** "K3J9Q": the seed as players read and type it. */
    static String code(int seed) {
        String text = Integer.toString(Math.floorMod(seed, SEEDS), 36).toUpperCase(Locale.ROOT);
        StringBuilder code = new StringBuilder();
        for (int i = text.length(); i < SEED_LENGTH; i++) {
            code.append('0');
        }
        return code.append(text).toString();
    }

    /** The seed of a code ("k3j9q" too), or -1 if it is not one. */
    static int parse(String code) {
        if (code == null || code.isEmpty() || code.length() > SEED_LENGTH) {
            return -1;
        }
        int seed = 0;
        for (char c : code.toUpperCase(Locale.ROOT).toCharArray()) {
            int digit = Character.digit(c, 36);
            if (digit < 0) {
                return -1;
            }
            seed = seed * 36 + digit;
        }
        return seed;
    }

    /** A seed drawn at random, for a practice climb. */
    static int randomSeed(Random random) {
        return random.nextInt(SEEDS);
    }

    // --- The plan -------------------------------------------------------------------------------

    /** The tower of this day, on its board. */
    static Plan daily(LocalDate day) {
        return plan(dailySeed(day), day);
    }

    /** The tower of this seed; day: the day it is the tower of (on its board), or null (a practice climb). */
    static Plan plan(int seed, LocalDate day) {
        // java.util.Random is fully specified: the same seed gives the same tower on every Java
        Random random = new Random(seed * 6364136223846793005L + 1442695040888963407L);
        List<Kind> kinds = kinds(random);
        List<Floor> floors = new ArrayList<>();
        for (int i = 0; i < FLOORS; i++) {
            floors.add(floor(i + 1, kinds.get(i), i, random));
        }
        return new Plan(seed, day, floors, offers(random));
    }

    /**
     * The drills of the ten floors: an opener first (bridge, extend or clutch), a boss last (sumo or
     * bed defense), every drill at least once, never the same twice in a row.
     */
    static List<Kind> kinds(Random random) {
        Kind[] openers = {Kind.BRIDGE, Kind.EXTEND, Kind.CLUTCH};
        Kind[] bosses = {Kind.DUEL, Kind.BED_DEFENSE};
        Kind first = openers[random.nextInt(openers.length)];
        Kind last = bosses[random.nextInt(bosses.length)];
        List<Kind> middle = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind != first && kind != last) {
                middle.add(kind);
            }
        }
        // two more drills, any but the boss's own
        List<Kind> extra = new ArrayList<>(Arrays.asList(Kind.values()));
        extra.remove(last);
        while (middle.size() < FLOORS - 2) {
            middle.add(extra.get(random.nextInt(extra.size())));
        }
        for (int attempt = 0; attempt < 1000; attempt++) {
            Collections.shuffle(middle, random);
            List<Kind> all = new ArrayList<>();
            all.add(first);
            all.addAll(middle);
            all.add(last);
            if (noRepeat(all)) {
                return all;
            }
        }
        // never reached in practice: the middle sorted apart, which keeps the rules
        List<Kind> all = new ArrayList<>();
        all.add(first);
        List<Kind> left = new ArrayList<>(middle);
        while (!left.isEmpty()) {
            Kind before = all.get(all.size() - 1);
            int pick = 0;
            while (pick < left.size() - 1 && left.get(pick) == before) {
                pick++;
            }
            all.add(left.remove(pick));
        }
        all.add(last);
        return all;
    }

    static boolean noRepeat(List<Kind> kinds) {
        for (int i = 1; i < kinds.size(); i++) {
            if (kinds.get(i) == kinds.get(i - 1)) {
                return false;
            }
        }
        return true;
    }

    /** A floor of this drill at this tier (0 the first floor, 9 the last): the curve of the difficulty. */
    static Floor floor(int number, Kind kind, int tier, Random random) {
        int[] gaps = new int[0];
        int[] rises = new int[0];
        int clutches = 0;
        int knockback = 0;
        int hits = 0;
        boolean stick = false;
        double[] turns = new double[0];
        int layers = 0;
        int technique = 0;
        int radius = 0;
        int level = 0;
        int bridges = 0;
        int rushers = 0;
        boolean hitsBack = false;
        int seconds;
        switch (kind) {
            case BRIDGE: {
                // 14 to 32 blocks, the lengths of the timed bridge; uphill by a quarter of the length from floor 5
                int gap = clamp(14 + tier * 16 / 9 + random.nextInt(3) - 1, 12, 32);
                int rise = tier >= 4 && random.nextBoolean() ? gap / 4 : 0;
                gaps = new int[] {gap};
                rises = new int[] {rise};
                seconds = 8 + (int) Math.ceil(gap * (1.3 - 0.05 * tier)) + 2 * rise;
                break;
            }
            case CLUTCH: {
                // the settings of the clutch training: knockback 3 (a fight's hit) to 5 (a sprint hit), 1 to 3 hits, the stick
                clutches = 2 + (tier >= 4 ? 1 : 0) + (tier >= 8 ? 1 : 0);
                knockback = Math.min(5, 3 + tier / 4);
                hits = Math.min(3, 1 + tier / 4);
                stick = tier >= 7;
                turns = new double[clutches];
                for (int i = 0; i < clutches; i++) {
                    turns[i] = tier >= 2 ? (random.nextDouble() * 2 - 1) * TURN : 0;
                }
                seconds = 12 * clutches;
                break;
            }
            case EXTEND: {
                int jumps = 2 + (tier >= 5 ? 1 : 0);
                // the jumps of Extend practice, the harder ones as the floors go up
                int pool = Math.min(EXTEND_JUMPS, 2 + tier / 2);
                gaps = new int[jumps];
                for (int i = 0; i < jumps; i++) {
                    gaps[i] = random.nextInt(pool);
                }
                seconds = 10 + 8 * jumps;
                break;
            }
            case BLOCK_IN:
                layers = tier < 4 ? 2 : 3;
                seconds = 30 + 5 * layers;
                break;
            case BLOCK_METHOD:
                technique = clamp(tier + random.nextInt(2) - 1, 0, TECHNIQUES - 1);
                seconds = 30;
                break;
            case DUEL:
                radius = Math.max(4, 6 - tier / 4);
                level = Math.min(3, tier / 3);
                seconds = 60;
                break;
            case FIREBALL: {
                // the jumps of the fireball practice (MapFinder): over a broken bridge, 7 to 9 blocks of void
                // (HOLES: 8 to 10 from the start to the far side); up onto an island, 3 or 4 blocks over the feet
                int jumps = tier >= 7 ? 3 : tier >= 3 ? 2 : 1;
                gaps = new int[jumps];
                rises = new int[jumps];
                for (int i = 0; i < jumps; i++) {
                    if (i % 2 == 1) {
                        gaps[i] = 0;
                        rises[i] = tier >= 6 ? 4 : 3;
                    } else {
                        int hole = MapFinder.HOLES[clamp(tier / 3 + random.nextInt(2) - 1, 0, MapFinder.HOLES.length - 1)];
                        gaps[i] = hole - 1;
                        rises[i] = 0;
                    }
                }
                seconds = 15 + 12 * jumps;
                break;
            }
            case BED_DEFENSE:
                bridges = tier >= 5 ? 3 : 2;
                rushers = tier >= 6 ? 2 : 1;
                hitsBack = tier >= 4;
                seconds = 30 + 2 * tier;
                break;
            default:
                throw new IllegalArgumentException(String.valueOf(kind));
        }
        return new Floor(number, kind, tier, gaps, rises, clutches, knockback, hits, stick, turns, layers, technique,
                radius, level, bridges, rushers, hitsBack, seconds);
    }

    /**
     * The three offers between each two floors: two blessings, and a third that is a curse more
     * often than not. A curse, and a blessing that does not add up, are offered once in a climb at
     * most; Extra Life {@value #MOST_EXTRA_LIVES} times.
     */
    static List<List<Boon>> offers(Random random) {
        List<List<Boon>> offers = new ArrayList<>();
        Map<Boon, Integer> offered = new EnumMap<>(Boon.class);
        for (int gap = 0; gap < FLOORS - 1; gap++) {
            List<Boon> blessings = new ArrayList<>();
            for (Boon boon : Boon.blessings()) {
                if (mayOffer(boon, offered)) {
                    blessings.add(boon);
                }
            }
            Collections.shuffle(blessings, random);
            List<Boon> offer = new ArrayList<>();
            offer.add(blessings.get(0));
            offer.add(blessings.get(1));
            List<Boon> curses = new ArrayList<>();
            for (Boon boon : Boon.curses()) {
                if (mayOffer(boon, offered)) {
                    curses.add(boon);
                }
            }
            if (!curses.isEmpty() && random.nextInt(100) < CURSE_CHANCE) {
                offer.add(curses.get(random.nextInt(curses.size())));
            } else {
                offer.add(blessings.get(2));
            }
            for (Boon boon : offer) {
                Integer times = offered.get(boon);
                offered.put(boon, times == null ? 1 : times + 1);
            }
            offers.add(Collections.unmodifiableList(offer));
        }
        return offers;
    }

    private static boolean mayOffer(Boon boon, Map<Boon, Integer> offered) {
        Integer times = offered.get(boon);
        int n = times == null ? 0 : times;
        if (boon == Boon.EXTRA_LIFE) {
            return n < MOST_EXTRA_LIVES;
        }
        return boon.stacks || n == 0;
    }

    // --- What the picks do ----------------------------------------------------------------------

    /** How many times this boon was picked. */
    static int count(List<Boon> picks, Boon boon) {
        int n = 0;
        for (Boon pick : picks) {
            if (pick == boon) {
                n++;
            }
        }
        return n;
    }

    /** The seconds on the clock of this floor with these picks (a floor held keeps its own). */
    static int seconds(Floor floor, List<Boon> picks) {
        if (floor.survival()) {
            return floor.seconds;
        }
        int seconds = floor.seconds + OVERTIME_SECONDS * count(picks, Boon.OVERTIME);
        if (picks.contains(Boon.TIGHT_CLOCK)) {
            seconds = (seconds * TIGHT_PERCENT + 99) / 100;
        }
        return seconds;
    }

    /** The wool of this floor with these picks; 0 on a floor without (sumo, fireball). */
    static int wool(Floor floor, List<Boon> picks) {
        int base;
        int least;
        switch (floor.kind) {
            case BRIDGE:
                base = floor.gaps[0] + 2 * floor.rises[0] + 12;
                least = floor.gaps[0] + floor.rises[0] + 2;
                break;
            case EXTEND: {
                // the blocks each jump allows, a few spare (the jumps' limits hold anyway)
                int allowed = 0;
                for (int jump : floor.gaps) {
                    allowed += ExtendTraining.JUMPS[jump].blocks;
                }
                base = allowed + 4;
                least = allowed;
                break;
            }
            case CLUTCH:
            case BLOCK_METHOD:
            case BED_DEFENSE:
                base = 64;
                least = 16;
                break;
            case BLOCK_IN:
                base = 16;
                least = 8;
                break;
            default:
                return 0;
        }
        int wool = picks.contains(Boon.SCARCE_WOOL) ? Math.max(least, base * 3 / 4) : base;
        return wool + CACHE_WOOL * count(picks, Boon.WOOL_CACHE);
    }

    /** The knockback of the clutch hits with these picks: Heavy Hits one more, 5 at most (the clutch training's range). */
    static int knockback(Floor floor, List<Boon> picks) {
        return picks.contains(Boon.HEAVY_HITS) ? Math.min(5, floor.knockback + 1) : floor.knockback;
    }

    /** The level of RagoBot on a sumo with these picks: Heavy Hits one more, expert at most. */
    static int level(Floor floor, List<Boon> picks) {
        return picks.contains(Boon.HEAVY_HITS) ? Math.min(ComboAi.LEVELS.length - 1, floor.level + 1) : floor.level;
    }

    /** True if the rushers of a bed defense hit back with these picks. */
    static boolean hitsBack(Floor floor, List<Boon> picks) {
        return floor.hitsBack || picks.contains(Boon.HEAVY_HITS);
    }

    /** The lives after one more pick of this: Extra Life one more, Glass Cannon one less but never the last. */
    static int livesAfter(int lives, Boon pick) {
        if (pick == Boon.EXTRA_LIFE) {
            return lives + 1;
        }
        if (pick == Boon.GLASS_CANNON) {
            return Math.max(1, lives - 1);
        }
        return lives;
    }

    // --- The score ------------------------------------------------------------------------------

    /** The multiplier after these picks, in percent, never under {@value #LEAST_MULTIPLIER}. */
    static int multiplier(List<Boon> picks) {
        int percent = 100;
        for (Boon boon : picks) {
            percent += boon.multiplier;
        }
        return Math.max(LEAST_MULTIPLIER, percent);
    }

    /** The points of a floor cleared with this many seconds left on its clock. */
    static int floorPoints(int secondsLeft) {
        return FLOOR_POINTS + SECOND_POINTS * Math.max(0, secondsLeft);
    }

    /** The points of a bed held, with this many RagoBots knocked off. */
    static int defensePoints(int knocked) {
        return FLOOR_POINTS + KNOCK_POINTS * Math.max(0, knocked);
    }

    /**
     * The score of a climb: the points of its floors, the summit's and those of its lives left if it
     * got there, times the multiplier.
     */
    static long score(long floorPoints, boolean summit, int livesLeft, int multiplierPercent) {
        long base = floorPoints + (summit ? SUMMIT_POINTS + (long) LIFE_POINTS * Math.max(0, livesLeft) : 0);
        return base * Math.max(LEAST_MULTIPLIER, multiplierPercent) / 100;
    }

    /** "x1.25" for 125. */
    static String multiplierText(int percent) {
        return "x" + (percent / 100) + "." + (percent % 100 < 10 ? "0" : "") + (percent % 100);
    }

    /** "12,345". */
    static String points(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    // --- The boards -----------------------------------------------------------------------------

    /** The mode of a climb alone, and of a climb two by two. */
    static final String SOLO = "ascent";
    static final String DUO = "ascent-duo";

    /**
     * The board of the best scores of all time: "ascent.score" or "ascent.duo-score" (the records of
     * both sizes are those of one mode, Ascent's: one page of /records).
     */
    static String board(boolean duo) {
        return SOLO + "." + (duo ? "duo-" : "") + "score";
    }

    /** The board of the fastest climbs to the summit, in milliseconds: "ascent.summit" or "ascent.duo-summit". */
    static String summitBoard(boolean duo) {
        return SOLO + "." + (duo ? "duo-" : "") + "summit";
    }

    /** The board of this day: "ascent-day.2026-12-17.solo". */
    static String dailyBoard(LocalDate day, boolean duo) {
        return DAILY_PREFIX + day + "." + (duo ? "duo" : "solo");
    }

    static int clamp(int value, int low, int high) {
        return Math.max(low, Math.min(high, value));
    }
}
