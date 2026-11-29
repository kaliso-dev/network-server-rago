package gg.rago.lobby;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * The mind of RagoBot, without Bukkit: each tick it gets what a player sees ({@link Sight}) and
 * gives what a player presses ({@link Controls}): forward, strafe, jump, sprint, where it looks,
 * its clicks, its hotbar slot, eating. Its body ({@link BotBody}) gives these to the server as a
 * client would, and the server moves it with the 1.8 physics of a player: nothing here moves it.
 *
 * <p>It fights the nearest player of the other team: it runs at them sprinting, strafes around them
 * once close, clicks at its CPS, its hits land when its aim is on them within its reach, as a
 * player's do. Where it goes and where it looks are two things, as for a player: it picks a way
 * in the world (straight at the other, round them, or its own way round the blocks between them,
 * {@link #findPath}), then presses the keys of a keyboard nearest to that way for where it looks;
 * it looks at the other only close and in sight, else where it goes, its head turning smoothly.
 * Stuck (its keys pressed, standing still), it jumps, then walks out to a side, then in a game
 * of blocks digs the block in its way. Its hits never land beyond 3 blocks (vanilla), fewer the
 * further, as in real fights; it sees the other its half ping and the client's smoothing late,
 * and its clicks reach the server its half ping after it made them. After a hit of its own it may
 * w-tap (lets go of forward a few ticks: its next hit is a sprint hit again); hit on the ground, it
 * may jump reset (jumps in the tick the knockback arrives). It steers towards where the other was its reaction time ago. On the ground, it never
 * walks off an edge on its own (the void, the water of the sumo). Low on health, away from the
 * other one or very low, it eats a golden apple if it has one, once its regeneration is over. One
 * skill, the same for every RagoBot ({@link Skill}): no levels.
 *
 * <p>In a game of blocks (the Block Placement, step 2 of the owner's order of 22/11), as a player
 * there: knocked off over the void, it clutches (a block of its kit under its feet, against the side
 * of the block beside it, looking at that side); the other standing over the void on one block of
 * theirs out of its hits, it breaks that block (its shears on the wool, its pickaxe on the end
 * stone, as long as a player's break takes), and they fall; it jumps up a step of one block on its
 * way. Its clicks on the blocks go where it looks, as a client's: it turns its head to the side it
 * clicks, at its turn a tick, and clicks once its look is on it, within a client's reach.
 *
 * <p>In the block edit (step 3 of the owner's order of 22/11, the choices by default of its
 * proposal, approved on 23/11), at the wall of wool between it and the other, with the rules of
 * the mode: the wall whole, nobody's point, it goes against the wall in front of the other, on its
 * side; once the other is in its hits through the block at the height of its head, it breaks that
 * block (its shears), hits them through the hole after its reaction time, and puts a block of wool
 * back in the hole against a block beside it: its point, if its hit was the last. The other out of
 * its hits again without its hit, it closes the hole all the same. Hit by the other (their point),
 * it hits back through the hole once they are in its hits, then closes; knocked away, it comes
 * back to the wall in front of the hole. A hole of the other's, it plays through it and breaks no
 * other block. Its hits there go only through a hole: never through a block.
 */
final class BotBrain {

    /** The skill of RagoBot (ragobot.skill of config.yml). Immutable. */
    static final class Skill {
        /**
         * The bundled skill: the "hard" level of the combo bot (its CPS, accuracy, reach, strafe,
         * w-tap, jump reset, reaction), a turn of 30 degrees a tick and a golden apple under 10
         * health, and a ping of 40 ms (the owner's ask of 23/11). To set in game.
         */
        static final Skill BUNDLED = new Skill(11, 0.88, 3.0, 0.8, 0.75, 0.45, 3, 30, 10, 6, 40);
        /**
         * The RagoBot of a player alone in Block Method 1v1, much weaker (the owner's ask of 28/11):
         * 7 CPS, less accurate, a little less reach, little strafe, w-tap or jump reset, twice the
         * reaction, a slower turn, no golden apple, 4 blocks a second, 80 ms of ping. To set in game.
         */
        static final Skill SOLO = new Skill(7, 0.65, 2.9, 0.35, 0.2, 0.15, 6, 18, 0, 4, 80);

        /** Clicks a second. */
        final double cps;
        /** The chance that a click with its aim on the other lands. */
        final double accuracy;
        /**
         * How far it hits, from its eyes to the box of the other (3 at most, as a fair player, never
         * beyond {@link BotBrain#MAX_REACH}): fewer the further, {@link BotBrain#REACH_LANDS}.
         */
        final double reach;
        /** The share of its runs round the other once close with a strafe, 0 to 1 ({@link BotBrain#STRAFE_RUNS}). */
        final double strafe;
        /** The chance of a w-tap after one of its hits. */
        final double wTap;
        /** The chance of a jump reset when it is hit on the ground. */
        final double jumpReset;
        /** How many ticks behind the other it steers. */
        final int reaction;
        /** Degrees it turns its head a tick at most. */
        final double turn;
        /** Under this health (20 is full), it eats a golden apple. */
        final double healAt;
        /**
         * Blocks it places a second at most (a clutch is one): to set in game with the owner, as
         * the rest.
         */
        final double blocksPerSecond;
        /**
         * Its ping, in milliseconds, in the tab list too: it sees the other half of it and the
         * client's smoothing late, its clicks reach the server half of it later, as a player's
         * (the owner's ask of 23/11: with none, it had the first hit every time).
         */
        final int ping;

        Skill(double cps, double accuracy, double reach, double strafe, double wTap, double jumpReset, int reaction,
                double turn, double healAt) {
            this(cps, accuracy, reach, strafe, wTap, jumpReset, reaction, turn, healAt, 6);
        }

        Skill(double cps, double accuracy, double reach, double strafe, double wTap, double jumpReset, int reaction,
                double turn, double healAt, double blocksPerSecond) {
            this(cps, accuracy, reach, strafe, wTap, jumpReset, reaction, turn, healAt, blocksPerSecond, 0);
        }

        Skill(double cps, double accuracy, double reach, double strafe, double wTap, double jumpReset, int reaction,
                double turn, double healAt, double blocksPerSecond, int ping) {
            this.cps = cps;
            this.accuracy = accuracy;
            this.reach = reach;
            this.strafe = strafe;
            this.wTap = wTap;
            this.jumpReset = jumpReset;
            this.reaction = reaction;
            this.turn = turn;
            this.healAt = healAt;
            this.blocksPerSecond = blocksPerSecond;
            this.ping = ping;
        }
    }

    /** The blocks around the bot: true where a block holds a player up (not air, not water). */
    interface Ground {
        boolean solid(int x, int y, int z);
    }

    /**
     * The blocks of the players it may break: the hotbar slot of its tool for the block there (its
     * shears for the wool of a kit), -1 for any other block, or one the game refused it before.
     */
    interface Breakable {
        int tool(int x, int y, int z);
    }

    /** What the bot knows this tick. */
    static final class Sight {
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
        boolean onGround;
        double health;
        /** It regenerates (the golden apple eaten before is still at work). */
        boolean regenerating;
        /** A knockback reached it this tick. */
        boolean knocked;
        /** In a game, with a player of the other team to fight (tx, ty, tz: their feet). */
        boolean fighting;
        double tx;
        double ty;
        double tz;
        /** The hotbar slot held, and those of its sword and golden apples (-1: none). */
        int held;
        int sword = -1;
        int gapple = -1;
        /** It eats (an item in use). */
        boolean eating;
        Ground ground;
        /** Its game is played with blocks (the Block Placement): it places and breaks them there. */
        boolean blocks;
        /** The hotbar slot of the blocks it places (the wool of its kit), -1: none. */
        int block = -1;
        /** The other one stands on the ground. */
        boolean targetOnGround;
        Breakable breakable;
        /**
         * Its game is a block edit (the Block edit 1v1, the Red Rover Block Edit): the wall of
         * wool between it and the other, the blocks it may break ({@link #breakable}).
         */
        boolean edit;
        /**
         * Its game is a Bed Fight against one player (Block Method 1v1): the void between its
         * island and theirs, it bridges to them, breaks the blocks of the players in its way and
         * gets out of a box ({@link #blocks} with it).
         */
        boolean bridge;
    }

    /** What the bot presses this tick. */
    static final class Controls {
        /** -1 to 1, as the keys of a client (forward, and strafe: to its left). */
        double forward;
        double strafe;
        boolean jump;
        boolean sprint;
        float yaw;
        float pitch;
        /** The hotbar slot to hold, -1: the same. */
        int slot = -1;
        /** It uses the item held (eats), or keeps eating. */
        boolean eat;
        /** Its clicks this tick (each one a swing of the arm). */
        int swings;
        /** The first click hits the other. */
        boolean hit;
        /**
         * A right click with the block held on this side of this block, {x, y, z, side} (the sides
         * as a client numbers them: {@link #FACES}); null: none. The new block goes beside it.
         */
        int[] place;
        /** Where its look meets that side, from the corner of the block (0 to 1 each way). */
        float[] cursor;
        /** The left button held on this block, {x, y, z, side}: it digs it; null: it digs nothing. */
        int[] dig;
        /** It sneaks (its keys count for {@link #SNEAK_INPUT} of themselves, as a client's). */
        boolean sneak;
    }

    /** The most ticks of reaction: the length of its memory of the other. */
    static final int MEMORY = 10;
    /** Further than this, it runs straight at the other. */
    static final double FAR = 3.4;
    /** Closer than this, it stops pressing forward: it would only push into the other. */
    static final double CLOSE = 1.6;
    /** Where its eyes are, above its feet. */
    static final double EYES = 1.62;
    /** Where it aims, above the other's feet. */
    static final double CHEST = 1.2;
    /** Its aim lands within this many degrees of the other. */
    static final double AIM = 30;
    /** Vanilla: no hit of a fair player lands further than this from the eyes to the box. */
    static final double MAX_REACH = 3.0;
    /**
     * The share of its clicks on the other that land, by reach, against those closer than 2.5:
     * from the real fights recorded on 7/11 (302 clicks within 6 blocks, 189 hits: 0.85 of the
     * clicks land within 2.5, 0.63 from 2.5 to 2.75, 0.50 to 2.9, 0.10 to 3, none further; of the
     * hits, the median at 1.88, 13 % beyond 2.5, 4 % beyond 2.8, the furthest at 2.905).
     */
    static final double[][] REACH_LANDS = {{2.5, 1}, {2.65, 0.75}, {2.85, 0.6}, {2.95, 0.12}, {MAX_REACH, 0}};
    /** It clicks once the other is this close (eyes to box), as a player starts before its reach. */
    static final double CLICK_FROM = 4.5;
    /**
     * A client draws the other players 2 ticks behind the last place the server sent (1.8 moves
     * them a third of the way left a tick): it sees them that late, after its half ping.
     */
    static final int VIEW_DELAY = 2;
    /** Within this distance, and in sight, it looks at the other; further, where it goes. */
    static final double LOOK_AT = 8;
    /** Looking where it goes, this far down (degrees), as a running player. */
    static final double WALK_PITCH = 10;
    /**
     * Its head turns this share of the way left a tick, at most its turn: a hand on a mouse, not
     * a snap (the real fights recorded: within 6 blocks, the median turn 1.4 degrees a tick, 9.8
     * at the 90th, 34 at the 99th).
     */
    static final double FOLLOW = 0.5;
    /** Turns smaller than this (degrees) are made at once. */
    static final double SNAP = 2;
    /** Its keys go at most this far (degrees) from the way it wants: else it stands. */
    static final double MAX_OFF = 70;
    /**
     * How long it strafes to one side (ticks), as the real fights: a quarter of the runs 4 ticks or
     * less, half 8, three quarters 13, nine tenths 20.
     */
    static final double[][] STRAFE_RUNS = {{0, 3}, {0.25, 4}, {0.5, 8}, {0.75, 13}, {0.9, 20}, {1, 30}};
    /** Moved less than this in a tick with its keys pressed: it stands still. */
    static final double STILL = 0.03;
    /** Ticks standing still with its keys pressed: stuck. */
    static final int STUCK_TICKS = 8;
    /** Ticks it walks out to a side once stuck. */
    static final int UNSTICK_TICKS = 14;
    /** Ticks walking freely after which it forgets it was stuck. */
    static final int FREE_TICKS = 60;
    /** Its way: the most cells it looks through, how far from it (blocks), and how often (ticks). */
    static final int PATH_NODES = 900;
    static final int PATH_RANGE = 24;
    static final int REPATH_TICKS = 10;
    /** Its way: how many of the next cells it may walk straight to. */
    static final int PATH_AHEAD = 5;
    /** Further than this, it does not look for a straight way at the other: its way only. */
    static final double STRAIGHT_MAX = 32;
    /** The other this many blocks above it, at most PILLAR_NEAR away: it pillars up after them. */
    static final double PILLAR_RISE = 2;
    static final double PILLAR_NEAR = 3.5;
    /** It looks this far down at least (degrees) before it jumps for a block of its pillar. */
    static final double PILLAR_PITCH = 80;
    static final int NO_PILLAR = Integer.MIN_VALUE;
    /** Eating, a client moves at this much of its input, and does not sprint. */
    static final double EATING_SPEED = 0.2;
    /** How far ahead it looks for the ground before a step (blocks), and how far down (blocks). */
    static final double[] AHEAD = {0.6, 1.2};
    static final int DROP = 3;
    /**
     * The sides of a block, as a client numbers them in its clicks: down, up, north (-z), south
     * (+z), west (-x), east (+x); each the way out of the block.
     */
    static final int[][] FACES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    static final int DOWN = 0;
    static final int UP = 1;
    /** A client reaches a block this far from its eyes, in survival. */
    static final double REACH_BLOCKS = 4.5;
    /**
     * Nothing this many blocks under it: the void (the fall line of the Block Placement is 10 under
     * its floor).
     */
    static final int VOID_DEPTH = 10;
    /** How many blocks under its feet it looks for a place to clutch, the first right under. */
    static final int CLUTCH_DEPTH = 3;
    /** Half the width of a player. */
    static final double HALF_WIDTH = 0.3;
    /** Further than this between two ticks, it was moved to its start: a new round of the block edit. */
    static final double MOVED = 1.5;
    /** Its place before the wall: this far from the middle of the wall, its body against it. */
    static final double AT_WALL = 0.5 + HALF_WIDTH + 0.02;
    /** How far around it (blocks) it looks for the wall of the block edit. */
    static final int WALL_SEARCH = 6;
    /** The points of the other it may hit through a hole, above their feet: their head, chest and legs. */
    static final double[] HIT_POINTS = {EYES, CHEST, 0.6};

    final Skill skill;
    private final Random random;

    /** Where the other was, the last MEMORY ticks (x, y, z each). */
    private final double[][] seen = new double[MEMORY][3];
    private int seenCount;
    private int seenAt;
    /** 1 or -1: the side it strafes to (1: its left as it faces the other), 0: none for now. */
    private int side = 1;
    /** The side of its last strafe, the other one next. */
    private int lastSide = 1;
    private int sideTicks;
    /** Its clicks on their way to the server: {ticks left, swings, 1 if the first hits}. */
    private final ArrayDeque<int[]> uplink = new ArrayDeque<>();
    /** Its way to the other: the cells it walks through {x, feet y, z}, the next first; null: to find. */
    private List<int[]> path;
    private int pathAge;
    private int[] pathGoal;
    /** It pressed keys to go somewhere last tick, from there. */
    private boolean pressed;
    private double fromX = Double.NaN;
    private double fromZ;
    /** Ticks in a row it stood still pressing its keys, times it got stuck, ticks since it moves. */
    private int stuckTicks;
    private int stuckTimes;
    private int freeTicks;
    /** Ticks left of its walk out of where it got stuck, and that way (x, z). */
    private int unstickTicks;
    private double[] unstick;
    /** The block in its way it digs since it got stuck, null: none. */
    private int[] clearing;
    /** The height of its feet when it jumped for its pillar's next block; {@link #NO_PILLAR}: none. */
    private int pillarBase = NO_PILLAR;
    /** Ticks left of a w-tap (forward let go). */
    private int wTapTicks;
    private double clicks;
    /** Ticks until its next block. */
    private int placeWait;

    /** The blocks of the wall of its block edit, {x, y, z} each; null until it saw it. */
    private int[][] wall;
    /** The axis across the wall (0: its blocks at one x, 2: at one z), and that x or z. */
    private int wallAxis;
    private int wallAt;
    /** The wall from one end to the other (along it), and from its bottom to its top. */
    private int wallLow;
    private int wallHigh;
    private int wallBottom;
    private int wallTop;
    /** Who hit last in its block edit: 1 it (its point), -1 the other (theirs), 0 nobody this round. */
    private int lastHit;
    /** The other was in its hits through a hole of the wall (or the block it opened for it). */
    private boolean hadInHits;
    /** Ticks in a row the other is in its hits through a hole. */
    private int inHitsTicks;
    /** Where it stood the tick before, in the block edit. */
    private double lastX = Double.NaN;
    private double lastZ;

    BotBrain(Skill skill, Random random) {
        this.skill = skill;
        this.random = random;
        this.sideTicks = nextSideTicks();
    }

    /**
     * Its ping in the tab list now: its skill's, a few milliseconds up or down as a player's (never
     * the 0 ms of a body without a client).
     */
    int tabPing() {
        int jitter = Math.max(2, skill.ping / 10);
        return Math.max(1, skill.ping - jitter + random.nextInt(2 * jitter + 1));
    }

    /** Its ping at most, in milliseconds: the ticks it remembers. */
    static final int MAX_PING = 300;

    /**
     * This tick's keys, from this tick's sight. In a fight, it decides by where it sees the other
     * ({@link #lagged}: its half ping and the client's smoothing late, its hits too, as a
     * player's), and remembers where they are now; its clicks reach the server its half ping later
     * ({@link #send}).
     */
    Controls think(Sight sight) {
        if (!sight.fighting) {
            uplink.clear();
            return decide(sight);
        }
        see(sight.tx, sight.ty, sight.tz);
        Controls controls;
        if (skill.ping <= 0) {
            controls = decide(sight);
        } else {
            double tx = sight.tx;
            double ty = sight.ty;
            double tz = sight.tz;
            double[] lagged = lagged();
            sight.tx = lagged[0];
            sight.ty = lagged[1];
            sight.tz = lagged[2];
            try {
                controls = decide(sight);
            } finally {
                sight.tx = tx;
                sight.ty = ty;
                sight.tz = tz;
            }
        }
        send(sight, controls);
        return controls;
    }

    /**
     * Its clicks of this tick leave for the server, which gets them its half ping later (a tick
     * or not, at random, for what is left of a tick): the swings and the hit given back are those
     * that arrive now. A hit lands only if the other is then within its reach of 3 at most where
     * the server has them (sight: as they are now), never further.
     */
    void send(Sight sight, Controls controls) {
        if (controls.swings > 0) {
            double ticks = skill.ping / 2.0 / 50.0;
            int delay = (int) Math.floor(ticks) + (random.nextDouble() < ticks - Math.floor(ticks) ? 1 : 0);
            uplink.add(new int[] {delay, controls.swings, controls.hit ? 1 : 0});
        }
        controls.swings = 0;
        controls.hit = false;
        for (Iterator<int[]> clicks = uplink.iterator(); clicks.hasNext();) {
            int[] click = clicks.next();
            if (click[0] > 0) {
                click[0]--;
                continue;
            }
            clicks.remove();
            controls.swings += click[1];
            if (click[2] == 1 && sight.fighting
                    && reach(sight.x, sight.y + EYES, sight.z, sight.tx, sight.ty, sight.tz) <= reachCap()) {
                controls.hit = true;
            }
        }
    }

    /** Its reach at most: its skill's, never beyond vanilla's 3. */
    double reachCap() {
        return Math.min(skill.reach, MAX_REACH);
    }

    /** The share of its clicks with its aim on the other that land at this reach ({@link #REACH_LANDS}). */
    static double lands(double reach) {
        return Math.max(0, between(REACH_LANDS, reach, 1));
    }

    /** The value of this table of {x, y} rows at x, between its rows; before the first: before. */
    static double between(double[][] table, double x, double before) {
        if (x <= table[0][0]) {
            return before;
        }
        for (int i = 1; i < table.length; i++) {
            if (x <= table[i][0]) {
                double part = (x - table[i - 1][0]) / (table[i][0] - table[i - 1][0]);
                return table[i - 1][1] + (table[i][1] - table[i - 1][1]) * part;
            }
        }
        return table[table.length - 1][1];
    }

    private Controls decide(Sight sight) {
        Controls controls = new Controls();
        controls.yaw = sight.yaw;
        controls.pitch = sight.pitch;
        if (placeWait > 0) {
            placeWait--;
        }
        boolean pressedBefore = pressed;
        pressed = false;
        if (!sight.fighting) {
            // nothing to fight (the lobby, a countdown, dead in a round): it stands, and forgets
            seenCount = 0;
            wTapTicks = 0;
            clicks = 0;
            forgetEdit();
            forgetWay();
            return controls;
        }
        double[] target = believed();
        if (sight.edit) {
            return edit(sight, controls, target);
        }
        double dx = target[0] - sight.x;
        double dz = target[2] - sight.z;
        double distance = Math.sqrt(dx * dx + dz * dz);

        boolean eating = sight.eating;
        if (eating) {
            controls.eat = true;
        } else if (sight.gapple >= 0 && !sight.regenerating && sight.health <= skill.healAt
                && (distance > FAR || sight.health <= skill.healAt / 2)) {
            controls.slot = sight.gapple;
            controls.eat = true;
            eating = true;
        } else if (sight.sword >= 0 && sight.held != sight.sword) {
            controls.slot = sight.sword;
        }
        // its hands on the blocks: a clutch first, else the block under the other
        boolean clutching = !eating && sight.blocks && sight.ground != null && clutch(sight, controls);
        boolean digging = !eating && !clutching && sight.blocks && sight.ground != null
                && undermine(sight, controls, target);
        boolean onBlocks = clutching || digging;
        if (!eating && !onBlocks && sight.bridge && sight.blocks && sight.ground != null
                && travel(sight, controls, target, distance)) {
            // its way to the other in a Bed Fight: out of a box, through a block in its way, a bridge
            return controls;
        }

        if (!eating && !onBlocks && sight.blocks && sight.ground != null && pillar(sight, controls, target, distance)) {
            // the other above it, right there: up after them on a pillar of its blocks
            return controls;
        }
        if (!eating && !onBlocks && clearing != null && sight.blocks && sight.ground != null) {
            // the block in its way since it got stuck: dug out, as a player does
            if (sight.ground.solid(clearing[0], clearing[1], clearing[2]) && breakBlock(sight, controls, clearing)) {
                return controls;
            }
            clearing = null;
        }

        if (--sideTicks <= 0) {
            side = nextSide();
            sideTicks = nextSideTicks();
        }
        boolean jumpReset = false;
        if (sight.knocked) {
            jumpReset = sight.onGround && random.nextDouble() < skill.jumpReset;
            if (side != 0 && random.nextDouble() < skill.strafe * 0.5) {
                side = -side;
                lastSide = side;
                sideTicks = nextSideTicks();
            }
        }
        watchStuck(sight, pressedBefore);
        Ground ground = sight.ground;
        int feet = (int) Math.floor(sight.y + 0.01);
        // the other in sight, and a straight walk at them on its feet: it fights in the open; else its way
        boolean inSight = ground == null || distance <= STRAIGHT_MAX
                && clear(ground, sight.x, sight.y + EYES, sight.z, target[0], target[1] + CHEST, target[2], null);
        boolean straight = ground == null || distance < 1e-6
                || inSight && walkable(ground, sight.x, sight.z, feet, target[0], target[2]);
        double[] go;
        if (straight) {
            path = null;
            go = distance < 1e-6 ? null : fightWay(dx / distance, dz / distance, distance);
        } else {
            go = follow(sight, target, feet);
        }
        boolean stuck = stuckTicks >= STUCK_TICKS;
        if (stuck) {
            // stuck: a jump first, then out to a side, then (a game of blocks) the block in its way dug
            stuckTicks = 0;
            stuckTimes++;
            path = null;
            int[] wall = ground == null || go == null ? null : inTheWay(sight, feet, go[0], go[1]);
            if (stuckTimes >= 3 && wall != null && sight.blocks && sight.breakable != null
                    && sight.breakable.tool(wall[0], wall[1], wall[2]) >= 0) {
                clearing = wall;
            } else if (stuckTimes >= 2 && ground != null) {
                unstick = escape(sight, go, feet);
                unstickTicks = unstick == null ? 0 : UNSTICK_TICKS;
            }
        }
        boolean unsticking = unstickTicks > 0;
        if (unsticking) {
            unstickTicks--;
            go = unstick;
        }

        if (!onBlocks) {
            // its look: at the other, close and in sight (or with nowhere to go); else where it goes
            boolean atThem = go == null || inSight && distance <= LOOK_AT && !unsticking
                    && (straight || Math.abs(wrap(yawTo(go[0], go[1]) - yawTo(dx, dz))) <= 60);
            if (atThem) {
                controls.yaw = ease(sight.yaw, yawTo(dx, dz), skill.turn);
                double rise = target[1] + CHEST - (sight.y + EYES);
                float pitch = (float) -Math.toDegrees(Math.atan2(rise, Math.max(distance, 0.05)));
                controls.pitch = (float) clamp(ease(sight.pitch, pitch, skill.turn), -90, 90);
            } else {
                controls.yaw = ease(sight.yaw, yawTo(go[0], go[1]), skill.turn);
                controls.pitch = (float) clamp(ease(sight.pitch, (float) WALK_PITCH, skill.turn), -90, 90);
            }
        }
        // its keys: those of a keyboard nearest to its way, for where it looks
        press(sight, controls, go, feet);
        if (go != null && controls.forward == 0 && controls.strafe == 0 && straight && !unsticking && side != 0
                && distance <= FAR) {
            // round the other the other way: that side goes off the ground or into a wall
            side = -side;
            lastSide = side;
            press(sight, controls, fightWay(dx / distance, dz / distance, distance), feet);
        }
        if (wTapTicks > 0) {
            // a w-tap: forward let go a few ticks, its strafe kept
            wTapTicks--;
            if (controls.forward > 0) {
                controls.forward = 0;
            }
        }
        controls.jump = jumpReset || stuck && sight.onGround;
        if (target[1] > sight.y + 0.6 && distance < 2.5 && sight.onGround) {
            // the other stands higher, right there: a step up
            controls.jump = true;
        }
        if (sight.onGround && ground != null && stepAhead(sight, controls.yaw, controls.forward, controls.strafe)) {
            // a step of one block on its way: a jump
            controls.jump = true;
        }
        if (eating) {
            controls.forward *= EATING_SPEED;
            controls.strafe *= EATING_SPEED;
        }
        if (digging && controls.dig != null) {
            // it stands while it breaks the block out of its hits, its look on it, as a player
            // does: a step on would take it into its hits or off the edge before the block goes
            controls.forward = 0;
            controls.strafe = 0;
            controls.jump = false;
        }
        pressed = !eating && !onBlocks && (controls.forward != 0 || controls.strafe != 0);
        controls.sprint = !eating && !onBlocks && controls.forward >= 0.8;

        double ex = sight.x;
        double ey = sight.y + EYES;
        double ez = sight.z;
        double real = reach(ex, ey, ez, sight.tx, sight.ty, sight.tz);
        if (!eating && !onBlocks && real <= CLICK_FROM) {
            int now = clicks();
            if (now > 0) {
                controls.swings = now;
                double off = Math.abs(wrap(controls.yaw - yawTo(sight.tx - sight.x, sight.tz - sight.z)));
                // in a Bed Fight, never through a block, as a player's hits
                boolean seen = !sight.bridge || ground == null
                        || clear(ground, ex, ey, ez, sight.tx, sight.ty + CHEST, sight.tz, null);
                // its reach: 3 at most, fewer hits the further (as the real fights)
                if (real <= reachCap() && off <= AIM && seen && random.nextDouble() < skill.accuracy * lands(real)) {
                    controls.hit = true;
                    if (random.nextDouble() < skill.wTap) {
                        wTapTicks = 2 + random.nextInt(3);
                    }
                }
            }
        }
        return controls;
    }

    // --- Its way ----------------------------------------------------------------------------------

    /**
     * Up a pillar of its blocks after the other above it ({@link #PILLAR_RISE} or more, within
     * {@link #PILLAR_NEAR}), as a player: its blocks in hand, it looks straight down, jumps, and at
     * the top of its jump (its feet a block up) places a block on the top of the one it stood on,
     * then lands on it; again until the other is no longer above it. True while it pillars.
     */
    private boolean pillar(Sight sight, Controls controls, double[] target, double distance) {
        Ground ground = sight.ground;
        int feet = (int) Math.floor(sight.y + 0.01);
        int bx = (int) Math.floor(sight.x);
        int bz = (int) Math.floor(sight.z);
        boolean wants = sight.block >= 0 && target[1] - sight.y >= PILLAR_RISE && distance <= PILLAR_NEAR
                && !ground.solid(bx, feet + 2, bz) && !ground.solid(bx, feet + 3, bz);
        if (sight.onGround) {
            pillarBase = wants && ground.solid(bx, feet - 1, bz) ? feet : NO_PILLAR;
        }
        if (pillarBase == NO_PILLAR) {
            return false;
        }
        controls.slot = sight.held == sight.block ? -1 : sight.block;
        controls.pitch = (float) clamp(turn(sight.pitch, 90, skill.turn), -90, 90);
        controls.forward = 0;
        controls.strafe = 0;
        controls.sprint = false;
        if (sight.onGround) {
            controls.jump = sight.pitch >= PILLAR_PITCH;
        } else if (sight.y >= pillarBase + 1.0 && placeWait == 0 && sight.held == sight.block) {
            // against the block it stood on, still under it (knocked aside: no block in the air)
            int[] under = {bx, pillarBase - 1, bz};
            double[] hit = ground.solid(under[0], under[1], under[2]) && !ground.solid(bx, pillarBase, bz)
                    ? rayHit(sight, controls.yaw, controls.pitch, under[0], under[1], under[2]) : null;
            if (hit != null && (int) hit[0] == UP) {
                controls.place = new int[] {under[0], under[1], under[2], UP};
                controls.cursor = new float[] {(float) (hit[1] - under[0]), (float) (hit[2] - under[1]),
                    (float) (hit[3] - under[2])};
                placeWait = (int) Math.ceil(20 / Math.max(0.1, skill.blocksPerSecond));
            }
        }
        return true;
    }

    /** Out of a fight: it forgets its way and that it was stuck. */
    private void forgetWay() {
        pillarBase = NO_PILLAR;
        path = null;
        pathGoal = null;
        fromX = Double.NaN;
        stuckTicks = 0;
        stuckTimes = 0;
        freeTicks = 0;
        unstickTicks = 0;
        clearing = null;
    }

    /**
     * Its way (x, z, a length of 1) in a fight in the open, the other at this distance along (ux,
     * uz): straight at them from afar; closer, round them to its side; too close for a sprint hit,
     * back a little to its side (a good player), or only to its side. Null: it stands.
     */
    private double[] fightWay(double ux, double uz, double distance) {
        // its side: 1 its left as it faces the other
        double lx = uz * side;
        double lz = -ux * side;
        double x;
        double z;
        if (distance > FAR) {
            x = ux;
            z = uz;
        } else if (distance > CLOSE) {
            x = ux + lx;
            z = uz + lz;
        } else if (skill.wTap > 0.5) {
            x = -0.5 * ux + lx;
            z = -0.5 * uz + lz;
        } else {
            x = lx;
            z = lz;
        }
        double length = Math.sqrt(x * x + z * z);
        return length < 1e-9 ? null : new double[] {x / length, z / length};
    }

    /**
     * Its way along its path to the other ({@link #findPath}, found again every {@link #REPATH_TICKS}
     * or when they moved off its end): at the furthest of its next cells it walks straight to. Null:
     * no way nearer to them (it stands).
     */
    private double[] follow(Sight sight, double[] target, int feet) {
        Ground ground = sight.ground;
        int gx = (int) Math.floor(target[0]);
        int gy = (int) Math.floor(target[1] + 0.01);
        int gz = (int) Math.floor(target[2]);
        int bx = (int) Math.floor(sight.x);
        int bz = (int) Math.floor(sight.z);
        if (path == null || --pathAge <= 0 || Math.abs(gx - pathGoal[0]) + Math.abs(gz - pathGoal[2]) > 1
                || Math.abs(gy - pathGoal[1]) > 1) {
            path = findPath(ground, bx, feet, bz, gx, gy, gz);
            pathAge = REPATH_TICKS;
            pathGoal = new int[] {gx, gy, gz};
        }
        // the cells it is in, and those before, are behind it
        for (int i = Math.min(path.size(), 2 * PATH_AHEAD) - 1; i >= 0; i--) {
            int[] cell = path.get(i);
            if (cell[0] == bx && cell[2] == bz && Math.abs(cell[1] - feet) <= 1) {
                path.subList(0, i + 1).clear();
                break;
            }
        }
        if (path.isEmpty()) {
            return null;
        }
        int[] aim = path.get(0);
        for (int i = 1; i < Math.min(path.size(), PATH_AHEAD); i++) {
            int[] cell = path.get(i);
            if (aim[1] != feet || cell[1] != feet || !walkable(ground, sight.x, sight.z, feet, cell[0] + 0.5, cell[2] + 0.5)) {
                break;
            }
            aim = cell;
        }
        double x = aim[0] + 0.5 - sight.x;
        double z = aim[2] + 0.5 - sight.z;
        double length = Math.sqrt(x * x + z * z);
        return length < 1e-6 ? null : new double[] {x / length, z / length};
    }

    /** The eight ways from a cell: its sides, then its corners. */
    private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    /** A cell of a search of its way: where it stands, the cost from the start, a guess of the rest. */
    private static final class Cell {
        final int x;
        final int y;
        final int z;
        final double cost;
        final double left;
        final Cell from;

        Cell(int x, int y, int z, double cost, double left, Cell from) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.cost = cost;
            this.left = left;
            this.from = from;
        }
    }

    /**
     * Its way on foot from the cell of its feet (sx, sy, sz) to the other's (gx, gy, gz), as a
     * player finds one: the cells it walks through {x, feet y, z}, the first the next one, to a cell
     * by the other's, or to the one nearest to them it can reach (an A* search of at most
     * {@link #PATH_NODES} cells, {@link #PATH_RANGE} blocks round it at most). A cell holds it: room
     * for its body, a block under it. From a cell to the next: along a side, round a corner only
     * with room at both sides of it, up a step of one block (a jump, room over its head), down a
     * drop of two blocks at most. Empty: no cell nearer to them.
     */
    static List<int[]> findPath(Ground ground, int sx, int sy, int sz, int gx, int gy, int gz) {
        PriorityQueue<Cell> open = new PriorityQueue<>(64, (a, b) -> Double.compare(a.cost + a.left, b.cost + b.left));
        Map<Long, Double> costs = new HashMap<>();
        Cell start = new Cell(sx, sy, sz, 0, left(sx, sy, sz, gx, gy, gz), null);
        open.add(start);
        costs.put(key(sx, sy, sz), 0.0);
        Cell best = start;
        int looked = 0;
        while (!open.isEmpty() && looked < PATH_NODES) {
            Cell cell = open.poll();
            if (cell.cost > costs.get(key(cell.x, cell.y, cell.z))) {
                continue;
            }
            looked++;
            if (cell.left < best.left || cell.left == best.left && cell.cost < best.cost) {
                best = cell;
            }
            if (Math.abs(cell.x - gx) <= 1 && Math.abs(cell.z - gz) <= 1 && Math.abs(cell.y - gy) <= 1) {
                best = cell;
                break;
            }
            for (int[] d : AROUND) {
                int nx = cell.x + d[0];
                int nz = cell.z + d[1];
                if (Math.abs(nx - sx) > PATH_RANGE || Math.abs(nz - sz) > PATH_RANGE) {
                    continue;
                }
                int y = cell.y;
                int ny;
                double step;
                if (d[0] != 0 && d[1] != 0) {
                    // round a corner: room at both its sides
                    if (!room(ground, cell.x + d[0], y, cell.z) || !room(ground, cell.x, y, cell.z + d[1])
                            || !standable(ground, nx, y, nz)) {
                        continue;
                    }
                    ny = y;
                    step = Math.sqrt(2);
                } else if (standable(ground, nx, y, nz)) {
                    ny = y;
                    step = 1;
                } else if (ground.solid(nx, y, nz)) {
                    // a step: jumped, with room over it and over its head
                    if (ground.solid(nx, y + 1, nz) || ground.solid(nx, y + 2, nz) || ground.solid(cell.x, y + 2, cell.z)) {
                        continue;
                    }
                    ny = y + 1;
                    step = 1.5;
                } else if (!ground.solid(nx, y + 1, nz)) {
                    // a drop of a block or two
                    ny = Integer.MIN_VALUE;
                    step = 0;
                    for (int down = 1; down < DROP; down++) {
                        if (ground.solid(nx, y - down - 1, nz)) {
                            ny = y - down;
                            step = 1 + 0.5 * down;
                            break;
                        }
                    }
                    if (ny == Integer.MIN_VALUE) {
                        continue;
                    }
                } else {
                    continue;
                }
                double cost = cell.cost + step;
                long key = key(nx, ny, nz);
                Double before = costs.get(key);
                if (before != null && before <= cost) {
                    continue;
                }
                costs.put(key, cost);
                open.add(new Cell(nx, ny, nz, cost, left(nx, ny, nz, gx, gy, gz), cell));
            }
        }
        List<int[]> way = new ArrayList<>();
        for (Cell cell = best; cell != null && cell.from != null; cell = cell.from) {
            way.add(new int[] {cell.x, cell.y, cell.z});
        }
        Collections.reverse(way);
        return way;
    }

    /** A guess of the way left from a cell to the other's: the walk on a grid, and the climb. */
    private static double left(int x, int y, int z, int gx, int gy, int gz) {
        int dx = Math.abs(x - gx);
        int dz = Math.abs(z - gz);
        return Math.max(dx, dz) + (Math.sqrt(2) - 1) * Math.min(dx, dz) + Math.abs(y - gy);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }

    /** Room for a player whose feet are in the cell (x, y, z). */
    static boolean room(Ground ground, int x, int y, int z) {
        return !ground.solid(x, y, z) && !ground.solid(x, y + 1, z);
    }

    /** A cell a player stands in: room for it, a block under it. */
    static boolean standable(Ground ground, int x, int y, int z) {
        return room(ground, x, y, z) && ground.solid(x, y - 1, z);
    }

    /**
     * True if it walks straight from (ax, az) to (bx, bz), its feet at feet: room for its body all
     * the way (its width too), ground under it (a drop of two blocks at most), no step up.
     */
    static boolean walkable(Ground ground, double ax, double az, int feet, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1e-6) {
            return true;
        }
        double px = -dz / length * HALF_WIDTH;
        double pz = dx / length * HALF_WIDTH;
        int steps = (int) Math.ceil(length / 0.25);
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double x = ax + dx * t;
            double z = az + dz * t;
            if (!groundBelow(ground, (int) Math.floor(x), feet, (int) Math.floor(z))) {
                return false;
            }
            for (int s = -1; s <= 1; s++) {
                if (!room(ground, (int) Math.floor(x + px * s), feet, (int) Math.floor(z + pz * s))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Each tick of a fight: it pressed its keys to go last tick and stands where it stood (not
     * knocked): a tick more stuck. Walking freely a while, it forgets it was stuck.
     */
    private void watchStuck(Sight sight, boolean pressedBefore) {
        boolean still = !Double.isNaN(fromX) && Math.hypot(sight.x - fromX, sight.z - fromZ) < STILL;
        if (pressedBefore && still && !sight.knocked) {
            stuckTicks++;
            freeTicks = 0;
        } else {
            stuckTicks = 0;
            if (!still && ++freeTicks >= FREE_TICKS) {
                stuckTimes = 0;
            }
        }
        fromX = sight.x;
        fromZ = sight.z;
    }

    /**
     * Its way out of where it got stuck (x, z): of the eight ways round it, one with ground on and
     * no wall, the most across the way it wanted, to one side then the other each time. Null: none.
     */
    private double[] escape(Sight sight, double[] go, int feet) {
        double[] best = null;
        double bestScore = -Double.MAX_VALUE;
        double prefer = stuckTimes % 2 == 0 ? 1 : -1;
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(i * 45);
            double x = -Math.sin(angle);
            double z = Math.cos(angle);
            if (!safeWay(sight, x, z) || inTheWay(sight, feet, x, z) != null) {
                continue;
            }
            double along = go == null ? 0 : x * go[0] + z * go[1];
            double across = go == null ? 0 : x * go[1] - z * go[0];
            double score = -Math.abs(along) + 0.2 * along + (across * prefer > 0 ? 0.3 : 0) + 0.1 * random.nextDouble();
            if (score > bestScore) {
                bestScore = score;
                best = new double[] {x, z};
            }
        }
        return best;
    }

    /**
     * Its keys: of the eight ways the keys of a keyboard go for its yaw this tick, the nearest to
     * go (x, z), within {@link #MAX_OFF}, that keeps it on the ground and out of a wall (on the
     * ground); forward first between two as near. None (or go null): it stands.
     */
    private static void press(Sight sight, Controls controls, double[] go, int feet) {
        controls.forward = 0;
        controls.strafe = 0;
        if (go == null) {
            return;
        }
        double want = yawTo(go[0], go[1]);
        double bestOff = MAX_OFF + 1e-3;
        boolean careful = sight.onGround && sight.ground != null;
        for (int forward = 1; forward >= -1; forward--) {
            for (int strafe = -1; strafe <= 1; strafe++) {
                if (forward == 0 && strafe == 0) {
                    continue;
                }
                double[] way = way(controls.yaw, forward, strafe);
                double off = Math.abs(wrap(yawTo(way[0], way[1]) - want));
                if (off >= bestOff - 1e-3) {
                    continue;
                }
                if (careful && (!safe(sight, controls.yaw, forward, strafe) || inTheWay(sight, feet, way[0], way[1]) != null)) {
                    continue;
                }
                bestOff = off;
                controls.forward = forward;
                controls.strafe = strafe;
            }
        }
    }

    // --- Blocks ---------------------------------------------------------------------------------

    /**
     * Over the void, a block of its kit under its feet: in the highest place under it it can reach
     * (its top at its feet at most), against the side of the block beside that place. It holds the
     * block, turns its head to that side, and clicks once its look is on it. True while it clutches.
     */
    private boolean clutch(Sight sight, Controls controls) {
        if (sight.block < 0 || !overVoid(sight.ground, sight.x, sight.y, sight.z)) {
            return false;
        }
        int[] against = clutchPlace(sight);
        if (against == null) {
            return false;
        }
        controls.slot = sight.held == sight.block ? -1 : sight.block;
        lookAt(sight, controls, faceCentre(against, against[3]));
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, against[0], against[1], against[2]);
        if (hit != null && (int) hit[0] == against[3] && placeWait == 0) {
            controls.place = against;
            controls.cursor = new float[] {(float) (hit[1] - against[0]), (float) (hit[2] - against[1]),
                (float) (hit[3] - against[2])};
            placeWait = (int) Math.ceil(20 / Math.max(0.1, skill.blocksPerSecond));
        }
        return true;
    }

    /**
     * Where it clutches: {x, y, z, side} of the block it clicks, the new block beside it under its
     * feet; null if no place under it touches a block it can reach.
     */
    static int[] clutchPlace(Sight sight) {
        int[][] columns = footprint(sight.x, sight.z);
        int top = (int) Math.floor(sight.y + 1e-6) - 1;
        double ex = sight.x;
        double ey = sight.y + EYES;
        double ez = sight.z;
        for (int cy = top; cy > top - CLUTCH_DEPTH; cy--) {
            for (int[] column : columns) {
                if (sight.ground.solid(column[0], cy, column[1])) {
                    continue;
                }
                for (int face = 2; face < FACES.length; face++) {
                    int nx = column[0] + FACES[face][0];
                    int ny = cy + FACES[face][1];
                    int nz = column[1] + FACES[face][2];
                    if (!sight.ground.solid(nx, ny, nz)) {
                        continue;
                    }
                    // the side of that block towards the place: the other way
                    int side = face ^ 1;
                    double[] centre = faceCentre(new int[] {nx, ny, nz}, side);
                    if (distance(ex, ey, ez, centre[0], centre[1], centre[2]) <= REACH_BLOCKS) {
                        return new int[] {nx, ny, nz, side};
                    }
                }
            }
        }
        return null;
    }

    /**
     * The other stands on one block over the void, a block of the players it can break, out of its
     * hits but within its reach: it holds its tool, turns its head to the side of that block towards
     * it, and digs it once its look is on it. True while it does.
     */
    private boolean undermine(Sight sight, Controls controls, double[] other) {
        if (!sight.targetOnGround || sight.breakable == null) {
            return false;
        }
        if (reach(sight.x, sight.y + EYES, sight.z, sight.tx, sight.ty, sight.tz) <= skill.reach) {
            // within its hits: it fights
            return false;
        }
        int[] under = holding(sight.ground, other[0], other[1], other[2]);
        if (under == null) {
            return false;
        }
        int tool = sight.breakable.tool(under[0], under[1], under[2]);
        if (tool < 0 || nearest(sight, under) > REACH_BLOCKS) {
            return false;
        }
        controls.slot = sight.held == tool ? -1 : tool;
        lookAt(sight, controls, faceCentre(under, sideTowards(sight, under)));
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, under[0], under[1], under[2]);
        if (hit != null) {
            controls.dig = new int[] {under[0], under[1], under[2], (int) hit[0]};
        }
        return true;
    }

    /**
     * The one block that holds up a player standing at (x, y, z), {x, y, z}, when nothing else
     * does and the void is under it; else null.
     */
    static int[] holding(Ground ground, double x, double y, double z) {
        int level = (int) Math.floor(y - 0.01);
        int[] found = null;
        for (int[] column : footprint(x, z)) {
            if (ground.solid(column[0], level, column[1])) {
                if (found != null && (found[0] != column[0] || found[2] != column[1])) {
                    return null;
                }
                found = new int[] {column[0], level, column[1]};
            }
        }
        if (found == null) {
            return null;
        }
        for (int[] column : footprint(x, z)) {
            for (int down = 1; down <= VOID_DEPTH; down++) {
                if (ground.solid(column[0], level - down, column[1])) {
                    return null;
                }
            }
        }
        return found;
    }

    /** True if no block is under a player at (x, y, z) for VOID_DEPTH blocks: it would fall into the void. */
    static boolean overVoid(Ground ground, double x, double y, double z) {
        int feet = (int) Math.floor(y - 0.01);
        for (int[] column : footprint(x, z)) {
            for (int down = 0; down < VOID_DEPTH; down++) {
                if (ground.solid(column[0], feet - down, column[1])) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The columns of blocks under a player at (x, z), {x, z} each, the one under its middle first. */
    static int[][] footprint(double x, double z) {
        int mx = (int) Math.floor(x);
        int mz = (int) Math.floor(z);
        int[][] all = new int[5][];
        int n = 0;
        all[n++] = new int[] {mx, mz};
        for (double cx : new double[] {x - HALF_WIDTH, x + HALF_WIDTH}) {
            for (double cz : new double[] {z - HALF_WIDTH, z + HALF_WIDTH}) {
                int bx = (int) Math.floor(cx);
                int bz = (int) Math.floor(cz);
                boolean known = false;
                for (int i = 0; i < n; i++) {
                    known |= all[i][0] == bx && all[i][1] == bz;
                }
                if (!known) {
                    all[n++] = new int[] {bx, bz};
                }
            }
        }
        int[][] columns = new int[n][];
        System.arraycopy(all, 0, columns, 0, n);
        return columns;
    }

    /** True if a step of one block stands where these keys take it on the ground, with room above. */
    boolean stepAhead(Sight sight, float yaw, double forward, double strafe) {
        if (forward == 0 && strafe == 0) {
            return false;
        }
        double[] way = way(yaw, forward, strafe);
        int feet = (int) Math.floor(sight.y + 0.01);
        int ax = (int) Math.floor(sight.x + way[0] * (HALF_WIDTH + 0.2));
        int az = (int) Math.floor(sight.z + way[1] * (HALF_WIDTH + 0.2));
        if (ax == (int) Math.floor(sight.x) && az == (int) Math.floor(sight.z)) {
            return false;
        }
        Ground ground = sight.ground;
        return ground.solid(ax, feet, az) && !ground.solid(ax, feet + 1, az) && !ground.solid(ax, feet + 2, az)
                && !ground.solid((int) Math.floor(sight.x), feet + 2, (int) Math.floor(sight.z));
    }

    /** It turns its head towards this point, at its turn a tick. */
    private void lookAt(Sight sight, Controls controls, double[] point) {
        double dx = point[0] - sight.x;
        double dy = point[1] - (sight.y + EYES);
        double dz = point[2] - sight.z;
        controls.yaw = turn(sight.yaw, yawTo(dx, dz), skill.turn);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.max(Math.sqrt(dx * dx + dz * dz), 1e-6)));
        controls.pitch = (float) clamp(turn(sight.pitch, pitch, skill.turn), -90, 90);
    }

    /** The middle of this side of the block {x, y, z}. */
    static double[] faceCentre(int[] block, int side) {
        return new double[] {block[0] + 0.5 + FACES[side][0] * 0.5, block[1] + 0.5 + FACES[side][1] * 0.5,
            block[2] + 0.5 + FACES[side][2] * 0.5};
    }

    /** The side of the block it sees best: the one towards its eyes along the way they are furthest from it. */
    static int sideTowards(Sight sight, int[] block) {
        double dx = sight.x - (block[0] + 0.5);
        double dy = sight.y + EYES - (block[1] + 0.5);
        double dz = sight.z - (block[2] + 0.5);
        if (Math.abs(dy) > Math.max(Math.abs(dx), Math.abs(dz))) {
            return dy > 0 ? UP : DOWN;
        }
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx > 0 ? 5 : 4;
        }
        return dz > 0 ? 3 : 2;
    }

    /**
     * Where the look of its eyes (yaw, pitch) enters the block {x, y, z} within a client's reach:
     * {side, x, y, z} of that point; null if it misses it.
     */
    static double[] rayHit(Sight sight, float yaw, float pitch, int bx, int by, int bz) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double[] from = {sight.x, sight.y + EYES, sight.z};
        double[] dir = {-Math.sin(yawRad) * Math.cos(pitchRad), -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad)};
        double[] low = {bx, by, bz};
        double enter = 0;
        double leave = REACH_BLOCKS;
        int side = -1;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1e-9) {
                if (from[axis] < low[axis] || from[axis] > low[axis] + 1) {
                    return null;
                }
                continue;
            }
            double t1 = (low[axis] - from[axis]) / dir[axis];
            double t2 = (low[axis] + 1 - from[axis]) / dir[axis];
            // entering through the low side (moving up the axis) or the high side
            int nearSide = dir[axis] > 0 ? 2 * axisFace(axis) : 2 * axisFace(axis) + 1;
            double near = Math.min(t1, t2);
            double far = Math.max(t1, t2);
            if (near > enter) {
                enter = near;
                side = nearSide;
            }
            leave = Math.min(leave, far);
            if (enter > leave) {
                return null;
            }
        }
        if (side < 0) {
            // its eyes inside the block
            return null;
        }
        return new double[] {side, from[0] + dir[0] * enter, from[1] + dir[1] * enter, from[2] + dir[2] * enter};
    }

    /**
     * The pair of sides of an axis in {@link #FACES}, as its first index halved: y is 0 (down, up),
     * z 1 (north, south), x 2 (west, east).
     */
    private static int axisFace(int axis) {
        return axis == 0 ? 2 : axis == 1 ? 0 : 1;
    }

    /** From its eyes to the nearest point of the block {x, y, z}. */
    static double nearest(Sight sight, int[] block) {
        double ex = sight.x;
        double ey = sight.y + EYES;
        double ez = sight.z;
        return distance(ex, ey, ez, clamp(ex, block[0], block[0] + 1), clamp(ey, block[1], block[1] + 1),
                clamp(ez, block[2], block[2] + 1));
    }

    private static double distance(double ax, double ay, double az, double bx, double by, double bz) {
        double x = ax - bx;
        double y = ay - by;
        double z = az - bz;
        return Math.sqrt(x * x + y * y + z * z);
    }

    // --- Block Method 1v1: its way to the other in a Bed Fight -----------------------------------

    /** A client's keys count for this much of themselves while it sneaks. */
    static final double SNEAK_INPUT = 0.3;
    /** Sneaking from this far before the edge of its last block (blocks), bridging. */
    static final double SNEAK_BEFORE = 0.5;
    /** Ticks it walks at the other as in a fight after its way ran into a block it cannot break. */
    static final int DETOUR_TICKS = 30;

    /** The axis of its way to the other: 0 x, 2 z, -1 none yet; and the way along it, 1 or -1. */
    private int axis = -1;
    private int along;
    /** Ticks left of a detour ({@link #DETOUR_TICKS}). */
    private int detour;

    /**
     * Its way to the other in a Bed Fight (Block Method 1v1), as a player's there. In a box of
     * blocks (no way out on foot, no jump out of it), it digs out, on the side away from the other
     * first. The other out of its hits, or a block between them, it goes at them along the axis they
     * are furthest along, straight down the middle of a block, as a player bridging: a block of the
     * players in its way, at its head or under a roof, it digs (its head first); one it can step up,
     * it jumps; over the void, it bridges ({@link #bridgeTick}). True while it does one of these;
     * false: it fights as everywhere (the other close and seen, or a detour round a block of the map).
     */
    private boolean travel(Sight sight, Controls controls, double[] target, double distance) {
        Ground ground = sight.ground;
        int feet = (int) Math.floor(sight.y + 0.01);
        int bx = (int) Math.floor(sight.x);
        int bz = (int) Math.floor(sight.z);
        if (sight.onGround) {
            int[] out = boxedOut(sight, feet, bx, bz, target);
            if (out != null) {
                axis = -1;
                return breakBlock(sight, controls, out);
            }
        }
        if (detour > 0) {
            detour--;
            axis = -1;
            return false;
        }
        boolean seen = clear(ground, sight.x, sight.y + EYES, sight.z, target[0], target[1] + CHEST, target[2], null);
        double dx = target[0] - sight.x;
        double dz = target[2] - sight.z;
        if (distance <= FAR) {
            axis = -1;
            if (seen || !sight.onGround || distance < 1e-6) {
                return false;
            }
            // a block between them, right there: it digs the one in its way at them
            int[] wall = inTheWay(sight, feet, dx / distance, dz / distance);
            return wall != null && breakBlock(sight, controls, wall);
        }
        chooseAxis(dx, dz);
        int wx = axis == 0 ? along : 0;
        int wz = axis == 2 ? along : 0;
        if (sight.onGround) {
            int[] wall = inTheWay(sight, feet, wx, wz);
            if (wall != null) {
                if (sight.breakable == null || sight.breakable.tool(wall[0], wall[1], wall[2]) < 0) {
                    // a block of the map: round it as in a fight, then the axis again
                    detour = DETOUR_TICKS;
                    axis = -1;
                    return false;
                }
                return breakBlock(sight, controls, wall);
            }
        }
        // the last block under it along the way, and the column after it
        int[] under = ground.solid(bx, feet - 1, bz) ? new int[] {bx, feet - 1, bz}
                : ground.solid(bx - wx, feet - 1, bz - wz) ? new int[] {bx - wx, feet - 1, bz - wz} : null;
        boolean voidAhead = under != null && !groundBelow(ground, under[0] + wx, feet, under[2] + wz);
        if (voidAhead && sight.onGround && sight.block >= 0) {
            return bridgeTick(sight, controls, under, wx, wz);
        }
        if (voidAhead || under == null && sight.onGround) {
            // no block to bridge with, or held up by something else than a block under it: as in a fight
            axis = -1;
            return false;
        }
        // on the ground (or a step's jump): along the axis, facing the way, sprinting
        controls.yaw = turn(sight.yaw, yawTo(wx, wz), skill.turn);
        controls.pitch = turn(sight.pitch, 0, skill.turn);
        keys(controls, sight, wx, wz, bx, bz);
        if (sight.sword >= 0 && sight.held != sight.sword) {
            controls.slot = sight.sword;
        }
        if (sight.onGround && stepAhead(sight, controls.yaw, controls.forward, controls.strafe)) {
            controls.jump = true;
        }
        controls.sprint = controls.forward >= 0.8;
        return true;
    }

    /**
     * The axis it goes along to the other: the one they are furthest along, kept while they are
     * still ahead on it and not much further along the other one.
     */
    void chooseAxis(double dx, double dz) {
        double on = axis == 0 ? dx * along : axis == 2 ? dz * along : 0;
        double across = axis == 0 ? Math.abs(dz) : Math.abs(dx);
        if (axis < 0 || on <= 0.5 || across > on + 3) {
            axis = Math.abs(dx) >= Math.abs(dz) ? 0 : 2;
            along = (axis == 0 ? dx : dz) >= 0 ? 1 : -1;
        }
    }

    int axis() {
        return axis;
    }

    int along() {
        return along;
    }

    /**
     * Its keys for a way along the axis (wx, wz), its body kept down the middle of its block across
     * it: the world's way turned into forward and strafe for the yaw it has this tick.
     */
    private static void keys(Controls controls, Sight sight, int wx, int wz, int bx, int bz) {
        double across = wx != 0 ? bz + 0.5 - sight.z : bx + 0.5 - sight.x;
        double mx = wx + (wx == 0 ? clamp(across * 2, -1, 1) : 0);
        double mz = wz + (wz == 0 ? clamp(across * 2, -1, 1) : 0);
        double radians = Math.toRadians(controls.yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        // forward is (-sin, cos), strafe to the left (cos, sin): see way()
        controls.forward = clamp(-mx * sin + mz * cos, -1, 1);
        controls.strafe = clamp(mx * cos + mz * sin, -1, 1);
    }

    /** True if a block holds a player up in the column (x, z), at most DROP blocks under feet. */
    static boolean groundBelow(Ground ground, int x, int feet, int z) {
        for (int down = 1; down <= DROP; down++) {
            if (ground.solid(x, feet - down, z)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A tick of its bridge, as a player makes one: its back to the other, it walks backwards along
     * the axis, sneaking from {@link #SNEAK_BEFORE} before the edge (the edge holds a sneaking
     * player), and, its eyes past the edge, places a block of its kit against the side of the last
     * block under it (under, the side along the way), its look on that side.
     */
    private boolean bridgeTick(Sight sight, Controls controls, int[] under, int wx, int wz) {
        int side = wx > 0 ? 5 : wx < 0 ? 4 : wz > 0 ? 3 : 2;
        controls.slot = sight.held == sight.block ? -1 : sight.block;
        double[] face = faceCentre(under, side);
        // its back to the other: the yaw of the way back, then down at the side of the block
        controls.yaw = turn(sight.yaw, yawTo(-wx, -wz), skill.turn);
        double dx = face[0] - sight.x;
        double dz = face[2] - sight.z;
        double dy = face[1] - (sight.y + EYES);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.max(Math.sqrt(dx * dx + dz * dz), 0.05)));
        controls.pitch = (float) clamp(turn(sight.pitch, pitch, skill.turn), -90, 90);
        keys(controls, sight, wx, wz, (int) Math.floor(sight.x), (int) Math.floor(sight.z));
        double at = wx != 0 ? sight.x : sight.z;
        double edge = (wx != 0 ? under[0] : under[2]) + (wx + wz > 0 ? 1 : 0);
        double left = (edge - at) * (wx + wz);
        controls.sneak = left < SNEAK_BEFORE;
        if (controls.sneak) {
            controls.forward *= SNEAK_INPUT;
            controls.strafe *= SNEAK_INPUT;
        }
        controls.sprint = false;
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, under[0], under[1], under[2]);
        if (hit != null && (int) hit[0] == side && placeWait == 0 && sight.held == sight.block) {
            controls.place = new int[] {under[0], under[1], under[2], side};
            controls.cursor = new float[] {(float) (hit[1] - under[0]), (float) (hit[2] - under[1]),
                (float) (hit[3] - under[2])};
            placeWait = (int) Math.ceil(20 / Math.max(0.1, skill.blocksPerSecond));
        }
        return true;
    }

    /**
     * In a box of blocks: no side to walk out of, none to step up on (a roof over it, or the side
     * two blocks high). The block it digs to get out, {x, y, z}: on the side away from the other
     * first (it flees the box), one with ground beyond before one over the void, the block at its
     * head first; null if it is not boxed, or no side is of blocks it can break.
     */
    int[] boxedOut(Sight sight, int feet, int bx, int bz, double[] target) {
        Ground ground = sight.ground;
        boolean roof = ground.solid(bx, feet + 2, bz);
        for (int face = 2; face < FACES.length; face++) {
            int nx = bx + FACES[face][0];
            int nz = bz + FACES[face][2];
            boolean low = ground.solid(nx, feet, nz);
            boolean high = ground.solid(nx, feet + 1, nz);
            if (!low && !high) {
                return null;
            }
            if (low && !high && !roof && !ground.solid(nx, feet + 2, nz)) {
                return null;
            }
        }
        if (sight.breakable == null) {
            return null;
        }
        double tx = target[0] - sight.x;
        double tz = target[2] - sight.z;
        double length = Math.max(1e-6, Math.sqrt(tx * tx + tz * tz));
        int[] best = null;
        double bestScore = Double.MAX_VALUE;
        for (int face = 2; face < FACES.length; face++) {
            int nx = bx + FACES[face][0];
            int nz = bz + FACES[face][2];
            boolean high = ground.solid(nx, feet + 1, nz);
            int[] block = high ? new int[] {nx, feet + 1, nz} : new int[] {nx, feet, nz};
            if (sight.breakable.tool(block[0], block[1], block[2]) < 0) {
                continue;
            }
            if (high && ground.solid(nx, feet, nz) && sight.breakable.tool(nx, feet, nz) < 0 && roof) {
                // the head block goes, the one at its feet stays under a roof: no way out there
                continue;
            }
            double towards = (FACES[face][0] * tx + FACES[face][2] * tz) / length;
            double score = towards + (ground.solid(nx, feet - 1, nz) ? 0 : 1.5);
            if (score < bestScore) {
                bestScore = score;
                best = block;
            }
        }
        return best;
    }

    /**
     * The block in its way along (fx, fz) it cannot just walk or step through: the one at its head,
     * or the one at its feet under a roof (it could not jump it); null if the way is free or a step.
     */
    static int[] inTheWay(Sight sight, int feet, double fx, double fz) {
        Ground ground = sight.ground;
        int bx = (int) Math.floor(sight.x);
        int bz = (int) Math.floor(sight.z);
        int ax = (int) Math.floor(sight.x + fx * (HALF_WIDTH + 0.35));
        int az = (int) Math.floor(sight.z + fz * (HALF_WIDTH + 0.35));
        if (ax == bx && az == bz) {
            return null;
        }
        if (ground.solid(ax, feet + 1, az)) {
            return new int[] {ax, feet + 1, az};
        }
        boolean roof = ground.solid(ax, feet + 2, az) || ground.solid(bx, feet + 2, bz);
        if (ground.solid(ax, feet, az) && roof) {
            return new int[] {ax, feet, az};
        }
        return null;
    }

    /**
     * It digs this block of the players, as a player does: its tool for it in hand, its look on the
     * side it sees best, the button held once its look is on the block; it stands still meanwhile.
     * False if it has no tool for it or cannot reach it.
     */
    private boolean breakBlock(Sight sight, Controls controls, int[] block) {
        int tool = sight.breakable == null ? -1 : sight.breakable.tool(block[0], block[1], block[2]);
        if (tool < 0 || nearest(sight, block) > REACH_BLOCKS) {
            return false;
        }
        controls.slot = sight.held == tool ? -1 : tool;
        lookAt(sight, controls, faceCentre(block, sideTowards(sight, block)));
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, block[0], block[1], block[2]);
        if (hit != null && sight.held == tool) {
            controls.dig = new int[] {block[0], block[1], block[2], (int) hit[0]};
        }
        controls.forward = 0;
        controls.strafe = 0;
        controls.jump = false;
        controls.sprint = false;
        return true;
    }

    // --- The block edit -------------------------------------------------------------------------

    /** A new round, or no game: it forgets the wall and who hit last. */
    private void forgetEdit() {
        wall = null;
        lastHit = 0;
        hadInHits = false;
        inHitsTicks = 0;
        lastX = Double.NaN;
    }

    /** Its tick in the block edit; believed: where it believes the other is. */
    private Controls edit(Sight sight, Controls controls, double[] believed) {
        if (!Double.isNaN(lastX) && Math.hypot(sight.x - lastX, sight.z - lastZ) > MOVED) {
            // moved to its start: a new round, the wall as built again
            forgetEdit();
        }
        lastX = sight.x;
        lastZ = sight.z;
        lookAt(sight, controls, new double[] {believed[0], believed[1] + CHEST, believed[2]});
        if (wall == null && sight.breakable != null && sight.ground != null) {
            findWall(sight);
        }
        if (wall == null) {
            // no wall in sight: it stands, and hits nothing
            return controls;
        }
        List<int[]> holes = holes(sight.ground);
        if (holes.isEmpty()) {
            hadInHits = false;
        } else if (sight.knocked) {
            // the other hit it through a hole: their point (the wall whole, a knock is the game's:
            // its speed set to nothing at the start of a round)
            lastHit = -1;
        }
        double point = hitPoint(sight, null);
        boolean inHits = !Double.isNaN(point);
        inHitsTicks = inHits ? inHitsTicks + 1 : 0;
        hadInHits |= inHits;

        // 1. its point: it closes the wall
        if (lastHit == 1 && !holes.isEmpty() && close(sight, controls, holes)) {
            return controls;
        }
        // 2. the other in its hits through a hole: it hits them, after its reaction time
        if (inHits && lastHit != 1) {
            hit(sight, controls, believed, point);
            return controls;
        }
        // 3. the other out of its hits again without its hit: it closes all the same (not their point)
        if (hadInHits && lastHit == 0 && !holes.isEmpty() && close(sight, controls, holes)) {
            return controls;
        }
        int head = (int) Math.floor(sight.y + 0.01) + 1;
        int lat = wallAxis == 0 ? 2 : 0;
        double[] other = {sight.tx, sight.ty, sight.tz};
        // 4. a hole to hit through, at the height of its head: it stands in front of it, for the other
        int[] usable = null;
        for (int[] hole : holes) {
            if (hole[1] == head && (usable == null
                    || Math.abs(hole[lat] + 0.5 - other[lat]) < Math.abs(usable[lat] + 0.5 - other[lat]))) {
                usable = hole;
            }
        }
        if (usable != null) {
            standBefore(sight, controls, usable[lat]);
            return controls;
        }
        // 5. none: it opens one, the block at the height of its head in front of the other
        int lane = (int) Math.max(wallLow, Math.min(wallHigh, Math.floor(other[lat])));
        int[] block = new int[3];
        block[wallAxis] = wallAt;
        block[lat] = lane;
        block[1] = Math.max(wallBottom, Math.min(wallTop, head));
        if (!standBefore(sight, controls, lane) || !sight.blocks) {
            return controls;
        }
        int tool = sight.breakable.tool(block[0], block[1], block[2]);
        if (tool < 0 || nearest(sight, block) > REACH_BLOCKS || Double.isNaN(hitPoint(sight, block))) {
            // out of its hits even through it: it waits for the other at the wall
            return controls;
        }
        hadInHits = true;
        controls.slot = sight.held == tool ? -1 : tool;
        lookAt(sight, controls, faceCentre(block, sideTowards(sight, block)));
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, block[0], block[1], block[2]);
        if (hit != null) {
            controls.dig = new int[] {block[0], block[1], block[2], (int) hit[0]};
        }
        return controls;
    }

    /**
     * The wall of the block edit: the blocks it may break around it (the wool of the wall, the
     * only blocks the mode lets break), in the plane holding most of them; the holes between them
     * are blocks of the wall too.
     */
    private void findWall(Sight sight) {
        int bx = (int) Math.floor(sight.x);
        int by = (int) Math.floor(sight.y + 0.01);
        int bz = (int) Math.floor(sight.z);
        List<int[]> found = new ArrayList<>();
        Map<Integer, Integer> atX = new HashMap<>();
        Map<Integer, Integer> atZ = new HashMap<>();
        for (int x = bx - WALL_SEARCH; x <= bx + WALL_SEARCH; x++) {
            for (int z = bz - WALL_SEARCH; z <= bz + WALL_SEARCH; z++) {
                for (int y = by - 1; y <= by + 3; y++) {
                    if (sight.breakable.tool(x, y, z) >= 0) {
                        found.add(new int[] {x, y, z});
                        atX.merge(x, 1, Integer::sum);
                        atZ.merge(z, 1, Integer::sum);
                    }
                }
            }
        }
        int[] bestX = most(atX);
        int[] bestZ = most(atZ);
        if (Math.max(bestX[1], bestZ[1]) < 3) {
            return;
        }
        wallAxis = bestX[1] >= bestZ[1] ? 0 : 2;
        wallAt = wallAxis == 0 ? bestX[0] : bestZ[0];
        int lat = wallAxis == 0 ? 2 : 0;
        wallLow = Integer.MAX_VALUE;
        wallHigh = Integer.MIN_VALUE;
        wallBottom = Integer.MAX_VALUE;
        wallTop = Integer.MIN_VALUE;
        for (int[] block : found) {
            if (block[wallAxis] == wallAt) {
                wallLow = Math.min(wallLow, block[lat]);
                wallHigh = Math.max(wallHigh, block[lat]);
                wallBottom = Math.min(wallBottom, block[1]);
                wallTop = Math.max(wallTop, block[1]);
            }
        }
        int[][] blocks = new int[(wallHigh - wallLow + 1) * (wallTop - wallBottom + 1)][];
        int n = 0;
        for (int along = wallLow; along <= wallHigh; along++) {
            for (int y = wallBottom; y <= wallTop; y++) {
                int[] block = new int[3];
                block[wallAxis] = wallAt;
                block[lat] = along;
                block[1] = y;
                blocks[n++] = block;
            }
        }
        wall = blocks;
    }

    /** The key counted most, {key, count}; {0, 0} for none. */
    private static int[] most(Map<Integer, Integer> counts) {
        int[] best = {0, 0};
        for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > best[1]) {
                best = new int[] {entry.getKey(), entry.getValue()};
            }
        }
        return best;
    }

    /** The blocks of the wall missing now. */
    private List<int[]> holes(Ground ground) {
        List<int[]> holes = new ArrayList<>();
        for (int[] block : wall) {
            if (!ground.solid(block[0], block[1], block[2])) {
                holes.add(block);
            }
        }
        return holes;
    }

    /**
     * The other in its hits through the wall: the height above their feet of a point of theirs
     * within its reach with nothing solid between its eyes and it (open: a block counted as gone,
     * or null); NaN if none.
     */
    double hitPoint(Sight sight, int[] open) {
        double ex = sight.x;
        double ey = sight.y + EYES;
        double ez = sight.z;
        if (reach(ex, ey, ez, sight.tx, sight.ty, sight.tz) > skill.reach) {
            return Double.NaN;
        }
        for (double height : HIT_POINTS) {
            if (clear(sight.ground, ex, ey, ez, sight.tx, sight.ty + height, sight.tz, open)) {
                return height;
            }
        }
        return Double.NaN;
    }

    /** True if no solid block is between these two points (open: a block counted as gone, or null). */
    static boolean clear(Ground ground, double ax, double ay, double az, double bx, double by, double bz, int[] open) {
        double length = distance(ax, ay, az, bx, by, bz);
        int steps = Math.max(1, (int) Math.ceil(length / 0.05));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.floor(ax + (bx - ax) * t);
            int y = (int) Math.floor(ay + (by - ay) * t);
            int z = (int) Math.floor(az + (bz - az) * t);
            if (open != null && x == open[0] && y == open[1] && z == open[2]) {
                continue;
            }
            if (ground.solid(x, y, z)) {
                return false;
            }
        }
        return true;
    }

    /**
     * It hits the other through the hole, its sword in hand, its look on the point it sees of them
     * (height: above their feet), after its reaction time: a hit lands when its look meets their
     * box within its reach, with nothing solid before.
     */
    private void hit(Sight sight, Controls controls, double[] believed, double height) {
        if (sight.sword >= 0 && sight.held != sight.sword) {
            controls.slot = sight.sword;
        }
        lookAt(sight, controls, new double[] {believed[0], believed[1] + height, believed[2]});
        int now = clicks();
        if (now <= 0) {
            return;
        }
        controls.swings = now;
        if (inHitsTicks > skill.reaction && looksAtTheOther(sight, controls.yaw, controls.pitch)
                && random.nextDouble() < skill.accuracy * lands(reach(sight.x, sight.y + EYES, sight.z, sight.tx, sight.ty,
                        sight.tz))) {
            controls.hit = true;
            lastHit = 1;
        }
    }

    /** True if its look (yaw, pitch) meets the box of the other within its reach, nothing solid before. */
    boolean looksAtTheOther(Sight sight, float yaw, float pitch) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double[] from = {sight.x, sight.y + EYES, sight.z};
        double[] dir = {-Math.sin(yawRad) * Math.cos(pitchRad), -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad)};
        double[] low = {sight.tx - 0.4, sight.ty - 0.1, sight.tz - 0.4};
        double[] high = {sight.tx + 0.4, sight.ty + 1.9, sight.tz + 0.4};
        double enter = 0;
        double leave = skill.reach;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(dir[axis]) < 1e-9) {
                if (from[axis] < low[axis] || from[axis] > high[axis]) {
                    return false;
                }
                continue;
            }
            double t1 = (low[axis] - from[axis]) / dir[axis];
            double t2 = (high[axis] - from[axis]) / dir[axis];
            enter = Math.max(enter, Math.min(t1, t2));
            leave = Math.min(leave, Math.max(t1, t2));
            if (enter > leave) {
                return false;
            }
        }
        return clear(sight.ground, from[0], from[1], from[2], from[0] + dir[0] * enter, from[1] + dir[1] * enter,
                from[2] + dir[2] * enter, null);
    }

    /**
     * It puts a block of wool in a hole of the wall: against the side of a block beside the hole
     * (the wall around it, the ground under it, the beam over it), the nearest to its eyes within a
     * client's reach, its look on that side. Out of reach of every hole, it goes in front of the
     * nearest. True while it does either.
     */
    private boolean close(Sight sight, Controls controls, List<int[]> holes) {
        if (sight.block < 0 || !sight.blocks) {
            return false;
        }
        double ex = sight.x;
        double ey = sight.y + EYES;
        double ez = sight.z;
        int[] against = null;
        double best = Double.MAX_VALUE;
        int[] nearestHole = null;
        double nearestDistance = Double.MAX_VALUE;
        for (int[] hole : holes) {
            double distance = nearest(sight, hole);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestHole = hole;
            }
            for (int face = 0; face < FACES.length; face++) {
                int nx = hole[0] + FACES[face][0];
                int ny = hole[1] + FACES[face][1];
                int nz = hole[2] + FACES[face][2];
                if (!sight.ground.solid(nx, ny, nz)) {
                    continue;
                }
                // the side of that block towards the hole: the other way
                int side = face ^ 1;
                double[] centre = faceCentre(new int[] {nx, ny, nz}, side);
                double away = distance(ex, ey, ez, centre[0], centre[1], centre[2]);
                if (away <= REACH_BLOCKS && away < best) {
                    best = away;
                    against = new int[] {nx, ny, nz, side};
                }
            }
        }
        if (against == null) {
            if (nearestHole == null) {
                return false;
            }
            standBefore(sight, controls, nearestHole[wallAxis == 0 ? 2 : 0]);
            return true;
        }
        controls.slot = sight.held == sight.block ? -1 : sight.block;
        lookAt(sight, controls, faceCentre(against, against[3]));
        double[] hit = rayHit(sight, controls.yaw, controls.pitch, against[0], against[1], against[2]);
        if (hit != null && (int) hit[0] == against[3] && placeWait == 0) {
            controls.place = against;
            controls.cursor = new float[] {(float) (hit[1] - against[0]), (float) (hit[2] - against[1]),
                (float) (hit[3] - against[2])};
            placeWait = (int) Math.ceil(20 / Math.max(0.1, skill.blocksPerSecond));
            // its point made if its hit was the last; either way, nobody's now as far as it knows
            lastHit = 0;
            hadInHits = false;
        }
        return true;
    }

    /**
     * It walks to its place against the wall, on its side, in front of the blocks of the wall at
     * along (along the wall), and stands there. True once there.
     */
    private boolean standBefore(Sight sight, Controls controls, int along) {
        int lat = wallAxis == 0 ? 2 : 0;
        double[] me = {sight.x, sight.y, sight.z};
        int side = me[wallAxis] > wallAt + 0.5 ? 1 : -1;
        double[] spot = new double[3];
        spot[wallAxis] = wallAt + 0.5 + side * AT_WALL;
        spot[lat] = along + 0.5;
        double across = spot[wallAxis] - me[wallAxis];
        double sideways = spot[lat] - me[lat];
        if (Math.abs(across) <= 0.15 && Math.abs(sideways) <= 0.2) {
            return true;
        }
        double dx = spot[0] - me[0];
        double dz = spot[2] - me[2];
        double length = Math.sqrt(dx * dx + dz * dz);
        double speed = length > 0.5 ? 1 : Math.max(0.3, length * 2);
        double radians = Math.toRadians(controls.yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        // the keys that take it that way, facing where it looks (the inverse of way())
        controls.forward = (-dx * sin + dz * cos) / length * speed;
        controls.strafe = (dx * cos + dz * sin) / length * speed;
        return false;
    }

    // --- The other, as it saw them ------------------------------------------------------------

    private void see(double x, double y, double z) {
        seenAt = (seenAt + 1) % MEMORY;
        seen[seenAt][0] = x;
        seen[seenAt][1] = y;
        seen[seenAt][2] = z;
        seenCount = Math.min(MEMORY, seenCount + 1);
    }

    /**
     * Where it sees the other: where they were {@link #lagTicks} ago, between where they were at
     * the ticks around then.
     */
    double[] lagged() {
        double back = lagTicks();
        int whole = (int) Math.floor(back);
        double part = back - whole;
        double[] newer = seenBack(whole);
        double[] older = seenBack(whole + 1);
        return new double[] {newer[0] + (older[0] - newer[0]) * part, newer[1] + (older[1] - newer[1]) * part,
            newer[2] + (older[2] - newer[2]) * part};
    }

    /**
     * How late it sees the other (ticks): half its ping (the server's news on its way to a client)
     * and the client's smoothing of the others' moves ({@link #VIEW_DELAY}); none with no ping.
     */
    double lagTicks() {
        return skill.ping <= 0 ? 0 : skill.ping / 2.0 / 50.0 + VIEW_DELAY;
    }

    /** Where the other was this many ticks ago, or the furthest back it saw them. */
    private double[] seenBack(int ticks) {
        int back = Math.max(0, Math.min(ticks, seenCount - 1));
        return seen[((seenAt - back) % MEMORY + MEMORY) % MEMORY];
    }

    /** Where it believes the other is: where they were its reaction time ago. */
    double[] believed() {
        int back = Math.min(skill.reaction, seenCount - 1);
        if (back < 0) {
            return new double[3];
        }
        return seen[((seenAt - back) % MEMORY + MEMORY) % MEMORY].clone();
    }

    // --- Edges ----------------------------------------------------------------------------------

    /** True if the ground goes on where these keys take it. */
    static boolean safe(Sight sight, float yaw, double forward, double strafe) {
        double[] way = way(yaw, forward, strafe);
        return safeWay(sight, way[0], way[1]);
    }

    /** True if the ground goes on along the way (x, z) of a length of 1. */
    static boolean safeWay(Sight sight, double x, double z) {
        for (double ahead : AHEAD) {
            if (!groundUnder(sight, sight.x + x * ahead, sight.z + z * ahead)) {
                return false;
            }
        }
        return true;
    }

    /** True if a block holds a player up under (x, z), at most DROP blocks under its feet. */
    static boolean groundUnder(Sight sight, double x, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int feet = (int) Math.floor(sight.y - 0.01);
        for (int down = 0; down < DROP; down++) {
            if (sight.ground.solid(bx, feet - down, bz)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The way (x, z) these keys move a player facing yaw, as the client's movement does: forward
     * is (-sin, cos) of the yaw, strafe (to the left) (cos, sin).
     */
    static double[] way(float yaw, double forward, double strafe) {
        double radians = Math.toRadians(yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        double x = strafe * cos - forward * sin;
        double z = forward * cos + strafe * sin;
        double length = Math.sqrt(x * x + z * z);
        return length < 1e-9 ? new double[2] : new double[] {x / length, z / length};
    }

    // --- Aim, clicks -----------------------------------------------------------------------------

    /** The yaw that faces the way (dx, dz): 0 faces +z, 90 faces -x. */
    static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** From this angle towards that one, by at most step degrees. */
    static float turn(float from, float to, double step) {
        double change = clamp(wrap(to - from), -step, step);
        return (float) (from + change);
    }

    /**
     * From this angle towards that one, a share of the way left ({@link #FOLLOW}, the last
     * {@link #SNAP} degrees at once), by at most max degrees: a hand on a mouse.
     */
    static float ease(float from, float to, double max) {
        double change = wrap(to - from);
        double size = Math.abs(change);
        double step = size <= SNAP ? size : Math.min(max, Math.max(SNAP, size * FOLLOW));
        return (float) (from + Math.signum(change) * step);
    }

    /** The angle in -180 to 180. */
    static double wrap(double degrees) {
        double angle = degrees % 360;
        if (angle >= 180) {
            angle -= 360;
        } else if (angle < -180) {
            angle += 360;
        }
        return angle;
    }

    /** How many clicks it makes this tick, at its CPS with some unevenness. */
    private int clicks() {
        clicks += skill.cps / 20.0 * (0.6 + 0.8 * random.nextDouble());
        int now = (int) clicks;
        clicks -= now;
        return now;
    }

    /** How long its next strafe (or its walk straight at the other) lasts: {@link #STRAFE_RUNS}. */
    private int nextSideTicks() {
        return (int) Math.round(between(STRAFE_RUNS, random.nextDouble(), STRAFE_RUNS[0][1]));
    }

    /**
     * Its side for its next run: the other side than its last strafe, or (its skill's strafe the
     * share of its runs with one) none, straight at the other.
     */
    private int nextSide() {
        if (random.nextDouble() < skill.strafe) {
            lastSide = -lastSide;
            return lastSide;
        }
        return 0;
    }

    /**
     * The distance from the eyes (ex, ey, ez) to the hit box of a player standing at (px, py, pz):
     * a box 0.6 wide and 1.8 high, with the 0.1 the server adds on each side.
     */
    static double reach(double ex, double ey, double ez, double px, double py, double pz) {
        double x = ex - clamp(ex, px - 0.4, px + 0.4);
        double y = ey - clamp(ey, py - 0.1, py + 1.9);
        double z = ez - clamp(ez, pz - 0.4, pz + 0.4);
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
