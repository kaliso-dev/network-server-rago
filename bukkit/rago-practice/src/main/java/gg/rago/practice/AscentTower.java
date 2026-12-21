package gg.rago.practice;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * The RagoSpire, the map of Ascent, made by the plugin in a zone of the arenas (Rago's own: no
 * other server's map). A white quartz spire of eight faces with a red band at each storey, red
 * glass windows and sea lanterns, rising from a floating island of stone; a balcony on its east
 * side at each storey (twelve blocks apart), where the climbers choose between two floors; a crown
 * at its top, with a beacon whose beam goes up to the sky.
 *
 * <p>The spire stays. The stage of the floor being played floats east of its balcony, set for the
 * round only, from the metrics of the drills of the Practice: the lengths of the timed bridge, the
 * jumps and pads of Extend practice, a defense of Block in, the island and techniques of Block
 * Pattern Practice, a sumo platform, the fireball jumps of the fireball practice, the bed and the
 * bridges of a rush defense. One lane per climber; the two lanes of a duo are the same shape,
 * {@value #LANE} blocks either side of the middle.
 *
 * <p>Places are offsets from the zone's centre: x east, z south, y the height where the climbers of
 * floor 1 stand (the zone's floor is under it). No Bukkit here but the block types, for the tests.
 */
final class AscentTower {

    /** The name of the map, Rago's own. */
    static final String NAME = "RagoSpire";
    /** Blocks between two storeys. */
    static final int STOREY = 12;
    /** The half width of the spire's octagon. */
    static final int SPIRE = 5;
    /** The radius of the island under the spire. */
    static final int ISLAND = 10;
    /** The balconies run from the spire to this x; the stages start here, past them. */
    static final int BALCONY_END = 10;
    static final int STAGE_X = 12;
    /** The lanes of a duo, this far either side of the middle. */
    static final int LANE = 12;
    /** The summit is the storey over the tenth floor. */
    static final int SUMMIT = AscentRun.FLOORS + 1;
    /** Bed defense: the length of RagoBot's bridges. */
    static final int RUSH_BRIDGE = 14;
    /** A climber this far under the lowest floor of their stage has fallen. */
    static final int FALL = 8;

    /** A block of the map: where, and what. */
    static final class Piece {
        final int x;
        final int y;
        final int z;
        final Material type;
        final int data;

        Piece(int x, int y, int z, Material type, int data) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.data = data;
        }
    }

    /** What a lane of a stage is made of, for its climber. */
    static final class Lane {
        /** Its middle (z). */
        final int z;
        /** Where its climber starts: x, y, z, yaw, pitch. */
        double[] start;
        /** The pad to reach (x1, y1, z1, x2, y2, z2 of the feet), or null. */
        int[] goal;
        /** Where its climber may place blocks (x1, y1, z1, x2, y2, z2), or null for nowhere. */
        int[] place;
        /** The bed (foot x, y, z, then the head's step hx, hz), or null. */
        int[] bed;
        /** Its blocks that can be broken (the bed, a defense): set again when the lane starts again. */
        final List<Piece> puts = new ArrayList<>();
        /** Extend: each gap between two pads (x1, x2, the blocks it allows). */
        final List<int[]> limits = new ArrayList<>();
        /** Block Method: the origin of the technique's frame (x, y, z): the climber's start. */
        int[] frame;
        /** Sumo: where RagoBot starts (x, z). */
        double[] botStart;
        /** Bed defense: the ways of RagoBot, x, z each, from its pad along a bridge onto the island. */
        final List<double[][]> rushes = new ArrayList<>();

        Lane(int z) {
            this.z = z;
        }
    }

    /** The blocks of a floor's stage, for its round, and its lanes. */
    static final class Stage {
        /** Set for the round, neither broken nor blown up. */
        final List<Piece> marks = new ArrayList<>();
        /** Set for the round as if placed: they can be broken (beds, defenses); every lane's together. */
        final List<Piece> puts = new ArrayList<>();
        final List<Lane> lanes = new ArrayList<>();
        /** The height of the stage's lowest block. */
        int lowest;
        /** Under this height a climber has fallen. */
        int fall;
        /** The height the climbers stand at, on the pads of the start. */
        int height;
    }

    private AscentTower() {
    }

    /** The height the climbers stand at on this floor (1 to 10; 11 the summit). */
    static int height(int floor) {
        return STOREY * (floor - 1);
    }

    /** The middle (z) of a lane: one lane in the middle, or two either side. */
    static int laneZ(int lane, int lanes) {
        return lanes <= 1 ? 0 : lane == 0 ? -LANE : LANE;
    }

    // --- The spire ------------------------------------------------------------------------------

    /** True inside the octagon of the spire. */
    static boolean inSpire(int x, int z) {
        return Math.abs(x) <= SPIRE && Math.abs(z) <= SPIRE && Math.abs(x) + Math.abs(z) <= SPIRE + 2;
    }

    /** True on the shell of the spire: in it, beside a place out of it. */
    static boolean onShell(int x, int z) {
        return inSpire(x, z) && (!inSpire(x + 1, z) || !inSpire(x - 1, z) || !inSpire(x, z + 1) || !inSpire(x, z - 1));
    }

    /** The eight corners of the octagon: its columns. */
    static boolean corner(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return onShell(x, z) && (ax == SPIRE && az == 2 || ax == 2 && az == SPIRE);
    }

    /** The middle of a straight face of the octagon (three blocks wide): its windows. */
    static boolean faceMiddle(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return ax == SPIRE && az <= 1 || az == SPIRE && ax <= 1;
    }

    /** The middle of a slanted face: its lights. */
    static boolean slantMiddle(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return onShell(x, z) && ax + az == SPIRE + 2 && Math.abs(ax - az) <= 1;
    }

    /** The height of the crown's floor. */
    static int crownY() {
        return height(SUMMIT) - 1;
    }

    /** The whole spire: the island, the tower, the balconies and the crown, in the order they are built. */
    static List<Piece> spire() {
        List<Piece> pieces = new ArrayList<>();
        island(pieces);
        int top = crownY();
        for (int y = 0; y < top; y++) {
            int inStorey = y % STOREY;
            for (int x = -SPIRE; x <= SPIRE; x++) {
                for (int z = -SPIRE; z <= SPIRE; z++) {
                    if (onShell(x, z)) {
                        pieces.add(shell(x, y, z, inStorey));
                    }
                }
            }
            // the core: a column of quartz, lit at each storey, seen through the red glass
            pieces.add(inStorey == 4 ? new Piece(0, y, 0, Material.SEA_LANTERN, 0) : new Piece(0, y, 0, Material.QUARTZ_BLOCK, 2));
        }
        // floor 1 is played from the island itself; a balcony at each storey above
        for (int floor = 2; floor <= AscentRun.FLOORS; floor++) {
            balcony(pieces, height(floor));
        }
        crown(pieces, top);
        return pieces;
    }

    /** A block of the shell, by its place in its storey. */
    private static Piece shell(int x, int y, int z, int inStorey) {
        if (inStorey == STOREY - 1) {
            // the band at each storey, under its balcony: Rago red
            return new Piece(x, y, z, Material.STAINED_CLAY, Shapes.RED);
        }
        if (corner(x, z)) {
            return new Piece(x, y, z, Material.QUARTZ_BLOCK, 2);
        }
        if (inStorey >= 3 && inStorey <= 6 && faceMiddle(x, z)) {
            return new Piece(x, y, z, Material.STAINED_GLASS, Shapes.RED);
        }
        if (inStorey == 4 && slantMiddle(x, z)) {
            return new Piece(x, y, z, Material.SEA_LANTERN, 0);
        }
        if (inStorey == STOREY - 2 || inStorey == 0) {
            // chiselled quartz over and under the band
            return new Piece(x, y, z, Material.QUARTZ_BLOCK, 1);
        }
        return new Piece(x, y, z, Material.QUARTZ_BLOCK, 0);
    }

    /**
     * The floating island under the spire: a round top of polished andesite edged with stone bricks
     * (some mossy, some cracked), a cone of stone and andesite under it, cobblestone at its tip.
     */
    private static void island(List<Piece> pieces) {
        int radius = ISLAND;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d2 = x * x + z * z;
                if (d2 > radius * radius + radius) {
                    continue;
                }
                boolean rim = d2 > (radius - 2) * (radius - 2) + radius - 2;
                int mix = Math.floorMod(x * 7 + z * 13, 5);
                pieces.add(rim ? new Piece(x, -1, z, Material.SMOOTH_BRICK, mix == 0 ? 1 : mix == 1 ? 2 : 0)
                        : new Piece(x, -1, z, Material.STONE, 6));
            }
        }
        for (int depth = 2; depth <= radius + 1; depth++) {
            int r = radius + 1 - depth;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z > r * r + r) {
                        continue;
                    }
                    int mix = Math.floorMod(x * 31 + depth * 17 + z * 13, 4);
                    if (depth > radius - 2) {
                        pieces.add(new Piece(x, -depth, z, mix == 0 ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE, 0));
                    } else {
                        pieces.add(new Piece(x, -depth, z, Material.STONE, mix == 0 ? 5 : mix == 1 ? 6 : 0));
                    }
                }
            }
        }
    }

    /** The balcony of a storey, east of the spire: quartz edged with red, a rail, lights in its corners, corbels under it. */
    private static void balcony(List<Piece> pieces, int h) {
        int y = h - 1;
        for (int x = SPIRE + 1; x <= BALCONY_END; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean edge = x == BALCONY_END || Math.abs(z) == 4;
                boolean light = x == BALCONY_END && Math.abs(z) == 4;
                pieces.add(light ? new Piece(x, y, z, Material.SEA_LANTERN, 0)
                        : new Piece(x, y, z, edge ? Material.STAINED_CLAY : Material.QUARTZ_BLOCK, edge ? Shapes.RED : 0));
                if (edge) {
                    pieces.add(new Piece(x, h, z, Material.NETHER_FENCE, 0));
                }
                // upside-down quartz stairs under the edges, their full side against the balcony
                if (x == BALCONY_END) {
                    pieces.add(new Piece(x, y - 1, z, Material.QUARTZ_STAIRS, 1 | 4));
                } else if (z == -4) {
                    pieces.add(new Piece(x, y - 1, z, Material.QUARTZ_STAIRS, 2 | 4));
                } else if (z == 4) {
                    pieces.add(new Piece(x, y - 1, z, Material.QUARTZ_STAIRS, 3 | 4));
                }
            }
        }
    }

    /**
     * The crown: a round floor of quartz edged with red and a rail, four pinnacles lit at their
     * tops, and a beacon on three by three gold in the middle, its beam free to the sky.
     */
    private static void crown(List<Piece> pieces, int y) {
        int radius = 7;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d2 = x * x + z * z;
                if (d2 > radius * radius + radius) {
                    continue;
                }
                boolean rim = d2 > (radius - 1) * (radius - 1) + radius - 1;
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                    pieces.add(new Piece(x, y, z, Material.GOLD_BLOCK, 0));
                } else {
                    pieces.add(new Piece(x, y, z, rim ? Material.STAINED_CLAY : Material.QUARTZ_BLOCK, rim ? Shapes.RED : 0));
                }
                if (rim) {
                    pieces.add(new Piece(x, y + 1, z, Material.NETHER_FENCE, 0));
                    if (!inSpire(x, z)) {
                        // corbels under the crown's edge, all round
                        pieces.add(new Piece(x, y - 1, z, Material.STAINED_CLAY, Shapes.RED));
                    }
                }
            }
        }
        pieces.add(new Piece(0, y + 1, 0, Material.BEACON, 0));
        int[][] pinnacles = {{4, 4}, {4, -4}, {-4, 4}, {-4, -4}};
        for (int[] p : pinnacles) {
            for (int dy = 1; dy <= 3; dy++) {
                pieces.add(new Piece(p[0], y + dy, p[1], Material.QUARTZ_BLOCK, 2));
            }
            pieces.add(new Piece(p[0], y + 4, p[1], Material.SEA_LANTERN, 0));
        }
    }

    /** Where a climber waits on the balcony of a floor (floor 1: on the island), by their place in the climb. */
    static double[] landing(int floor, int index, int players) {
        double z = players <= 1 ? 0.5 : index == 0 ? -1.5 : 2.5;
        return new double[] {8.5, height(floor), z, -90, 0};
    }

    /**
     * Where those who watch a floor stand (x, y, z, yaw, pitch): north of its stages and above them,
     * looking south over both lanes of a duo.
     */
    static double[] view(int h) {
        return new double[] {STAGE_X + 12.5, h + 12, -38.5, 0, 20};
    }

    /** Where a climber stands on the crown at the end, facing the beacon. */
    static double[] summit(int index) {
        return new double[] {4.5, height(SUMMIT), index == 0 ? 0.5 : 2.5, 90, 0};
    }

    // --- The stages -----------------------------------------------------------------------------

    /** The stage of a floor for this many climbers, one lane each (two at most). */
    static Stage stage(AscentRun.Floor floor, int players) {
        Stage stage = new Stage();
        int h = height(floor.number);
        stage.height = h;
        int lanes = Math.max(1, Math.min(2, players));
        for (int i = 0; i < lanes; i++) {
            Lane lane = new Lane(laneZ(i, lanes));
            switch (floor.kind) {
                case BRIDGE:
                    bridge(stage, lane, h, floor.gaps[0], floor.rises[0]);
                    break;
                case CLUTCH:
                    clutch(stage, lane, h);
                    break;
                case EXTEND:
                    extend(stage, lane, h, floor.gaps);
                    break;
                case BLOCK_IN:
                    blockIn(stage, lane, h, floor.layers);
                    break;
                case BLOCK_METHOD:
                    blockMethod(stage, lane, h, floor.technique);
                    break;
                case DUEL:
                    sumo(stage, lane, h, floor.radius);
                    break;
                case FIREBALL:
                    fireball(stage, lane, h, floor.gaps, floor.rises);
                    break;
                case BED_DEFENSE:
                    bedDefense(stage, lane, h, floor.bridges);
                    break;
                default:
                    throw new IllegalArgumentException(String.valueOf(floor.kind));
            }
            stage.puts.addAll(lane.puts);
            stage.lanes.add(lane);
        }
        int lowest = h - 1;
        for (Piece piece : stage.marks) {
            lowest = Math.min(lowest, piece.y);
        }
        for (Piece piece : stage.puts) {
            lowest = Math.min(lowest, piece.y);
        }
        stage.lowest = lowest;
        stage.fall = Math.min(lowest, h - 2) - FALL + 1;
        return stage;
    }

    /**
     * A floating pad: its top (white edged with red, or gold edged with yellow for the goal), a
     * smaller layer of light grey clay under it.
     */
    static void pad(List<Piece> marks, int x1, int z1, int x2, int z2, int y, boolean goal) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean rim = x == x1 || x == x2 || z == z1 || z == z2;
                if (goal) {
                    marks.add(rim ? new Piece(x, y, z, Material.STAINED_CLAY, Shapes.YELLOW) : new Piece(x, y, z, Material.GOLD_BLOCK, 0));
                } else {
                    marks.add(new Piece(x, y, z, Material.STAINED_CLAY, rim ? Shapes.RED : Shapes.WHITE));
                }
                if (x > x1 && x < x2 && z > z1 && z < z2) {
                    marks.add(new Piece(x, y - 1, z, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                }
            }
        }
    }

    /** Sky bridge: a start pad, a gap of the timed bridge's lengths, a gold pad across, higher when uphill. */
    private static void bridge(Stage stage, Lane lane, int h, int gap, int rise) {
        int z = lane.z;
        int far = STAGE_X + 5 + gap;
        pad(stage.marks, STAGE_X, z - 2, STAGE_X + 4, z + 2, h - 1, false);
        pad(stage.marks, far, z - 2, far + 4, z + 2, h - 1 + rise, true);
        lane.start = new double[] {STAGE_X + 1.5, h, z + 0.5, -90, 0};
        lane.goal = new int[] {far, h + rise, z - 2, far + 4, h + rise + 1, z + 2};
        lane.place = new int[] {STAGE_X + 3, h - 6, z - 4, far + 4, h + rise + 4, z + 4};
    }

    /** Clutch drop: a three by three ledge over the void, its climber looking back at the spire, thrown east. */
    private static void clutch(Stage stage, Lane lane, int h) {
        int z = lane.z;
        int x = STAGE_X + 3;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                stage.marks.add(new Piece(x + dx, h - 1, z + dz, Material.STAINED_CLAY, dx == 0 && dz == 0 ? Shapes.WHITE : Shapes.RED));
            }
        }
        stage.marks.add(new Piece(x, h - 2, z, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
        lane.start = new double[] {x + 0.5, h, z + 0.5, 90, 0};
        lane.place = new int[] {STAGE_X, h - FALL, z - 8, STAGE_X + 22, h + 4, z + 8};
    }

    /** Extend run: Extend practice's pads (five by five) and jumps, one after the other, the last of gold. */
    private static void extend(Stage stage, Lane lane, int h, int[] jumps) {
        int z = lane.z;
        int pad = ExtendTraining.PAD;
        int x = STAGE_X;
        int top = 0;
        int lowest = 0;
        int highest = 0;
        pad(stage.marks, x, z - 2, x + pad - 1, z + 2, h - 1, false);
        for (int i = 0; i < jumps.length; i++) {
            ExtendTraining.Jump jump = ExtendTraining.JUMPS[jumps[i]];
            lane.limits.add(new int[] {x + pad, x + pad + jump.gap - 1, jump.blocks});
            x += pad + jump.gap;
            top += jump.rise;
            lowest = Math.min(lowest, top);
            highest = Math.max(highest, top);
            pad(stage.marks, x, z - 2, x + pad - 1, z + 2, h - 1 + top, i == jumps.length - 1);
        }
        lane.start = new double[] {STAGE_X + 1.5, h, z + 0.5, -90, 0};
        lane.goal = new int[] {x, h + top, z - 2, x + pad - 1, h + top + 1, z + 2};
        lane.place = new int[] {STAGE_X + 3, h - 1 + lowest - 4, z - 3, x + pad - 1, h + highest + 3, z + 3};
    }

    /** The bed of a stage: its foot here, its head one step west, as a player would break it (two pieces). */
    private static void bed(Lane lane, int x, int y, int z) {
        // Shapes.bed: direction 1 for a head to the west, the head's half with 8
        lane.puts.add(new Piece(x, y, z, Material.BED_BLOCK, 1));
        lane.puts.add(new Piece(x - 1, y, z, Material.BED_BLOCK, 1 | 8));
        lane.bed = new int[] {x, y, z, -1, 0};
    }

    /**
     * Bed breach: an island of sandstone over stone, a bed with its head west under a defense of
     * Block in (wool on the bed, end stone, then planks), the climber at the east edge facing it.
     */
    private static void blockIn(Stage stage, Lane lane, int h, int layers) {
        int z = lane.z;
        int cx = STAGE_X + 10;
        for (int x = cx - 6; x <= cx + 6; x++) {
            for (int dz = -6; dz <= 6; dz++) {
                boolean rim = Math.abs(x - cx) == 6 || Math.abs(dz) == 6;
                stage.marks.add(new Piece(x, h - 1, z + dz, Material.SANDSTONE, rim ? 2 : 0));
                if (Math.abs(x - cx) <= 5 && Math.abs(dz) <= 5) {
                    stage.marks.add(new Piece(x, h - 2, z + dz, Material.STONE, 0));
                }
                if (Math.abs(x - cx) <= 3 && Math.abs(dz) <= 3) {
                    stage.marks.add(new Piece(x, h - 3, z + dz, Material.STONE, 5));
                }
            }
        }
        bed(lane, cx, h, z);
        List<List<int[]>> defense = Shapes.defense(cx, h, z, -1, 0, layers);
        for (int i = 0; i < defense.size(); i++) {
            for (int[] place : defense.get(i)) {
                lane.puts.add(new Piece(place[0], place[1], place[2], layerType(i), layerData(i)));
            }
        }
        lane.start = new double[] {cx + 6.5, h, z + 0.5, 90, 0};
        lane.place = new int[] {cx - 7, h - 1, z - 7, cx + 7, h + 6, z + 7};
    }

    /** The block of a layer of the defense, from the bed out: wool, end stone, planks. */
    static Material layerType(int layer) {
        return layer == 0 ? Material.WOOL : layer == 1 ? Material.ENDER_STONE : Material.WOOD;
    }

    static int layerData(int layer) {
        return layer == 0 ? Shapes.RED : 0;
    }

    /**
     * Block Method: the island of Block Pattern Practice (x -6 to 6, z -5 to 15 around the climber,
     * who faces south), the technique's decor; RagoBot runs at the climber from the far end.
     */
    private static void blockMethod(Stage stage, Lane lane, int h, int technique) {
        int ox = STAGE_X + 8;
        int oz = lane.z - 5;
        for (int x = -6; x <= 6; x++) {
            for (int z = -5; z <= 15; z++) {
                boolean rim = Math.abs(x) == 6 || z == -5 || z == 15;
                stage.marks.add(new Piece(ox + x, h - 1, oz + z, Material.STAINED_CLAY, rim ? Shapes.RED : Shapes.WHITE));
                if (Math.abs(x) <= 5 && z >= -4 && z <= 14) {
                    stage.marks.add(new Piece(ox + x, h - 2, oz + z, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                }
            }
        }
        BlockPatterns.Technique t = BlockPatterns.TECHNIQUES[Math.min(technique, BlockPatterns.TECHNIQUES.length - 1)];
        for (int[] box : t.decor) {
            for (int x = Math.min(box[0], box[3]); x <= Math.max(box[0], box[3]); x++) {
                for (int y = Math.min(box[1], box[4]); y <= Math.max(box[1], box[4]); y++) {
                    for (int z = Math.min(box[2], box[5]); z <= Math.max(box[2], box[5]); z++) {
                        stage.marks.add(new Piece(ox + PatternBot.arenaX(x), h + y, oz + z, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                    }
                }
            }
        }
        lane.frame = new int[] {ox, h, oz};
        lane.start = new double[] {ox + 0.5, h, oz + 0.5, 0, 0};
        lane.place = new int[] {ox - 6, h, oz - 5, ox + 6, h + 5, oz + 15};
    }

    /** RagoBot sumo: a round platform of white clay edged with red, a gold mark in its middle. */
    private static void sumo(Stage stage, Lane lane, int h, int radius) {
        int z = lane.z;
        int cx = STAGE_X + 10;
        int r2 = radius * radius + radius;
        int inner = (radius - 1) * (radius - 1) + radius - 1;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) {
                    continue;
                }
                if (dx == 0 && dz == 0) {
                    stage.marks.add(new Piece(cx, h - 1, z, Material.GOLD_BLOCK, 0));
                } else {
                    stage.marks.add(new Piece(cx + dx, h - 1, z + dz, Material.STAINED_CLAY, d2 > inner ? Shapes.RED : Shapes.WHITE));
                }
                if (d2 <= (radius - 2) * (radius - 2) + radius - 2) {
                    stage.marks.add(new Piece(cx + dx, h - 2, z + dz, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                }
            }
        }
        lane.start = new double[] {cx - 2.5, h, z + 0.5, -90, 0};
        lane.botStart = new double[] {cx + 3.5, z + 0.5};
    }

    /**
     * Fireball leap: an orange pad, then pads farther (over a gap) or higher (a wall to climb, the
     * pad built down to the one before), the last of gold; no block to place.
     */
    private static void fireball(Stage stage, Lane lane, int h, int[] gaps, int[] rises) {
        int z = lane.z;
        int x = STAGE_X;
        int top = 0;
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean rim = dx == 0 || dx == 4 || Math.abs(dz) == 2;
                stage.marks.add(new Piece(x + dx, h - 1, z + dz, Material.STAINED_CLAY, rim ? Shapes.RED : Shapes.ORANGE));
                if (!rim) {
                    stage.marks.add(new Piece(x + dx, h - 2, z + dz, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                }
            }
        }
        for (int i = 0; i < gaps.length; i++) {
            int before = top;
            x += 5 + gaps[i];
            top += rises[i];
            pad(stage.marks, x, z - 2, x + 4, z + 2, h - 1 + top, i == gaps.length - 1);
            if (gaps[i] == 0) {
                // a climb: the pad stands on a block of clay from the level of the pad before, a wall
                // right at its edge (white faces, grey inside), only a fireball gets over it
                for (int y = h - 1 + before; y <= h - 2 + top; y++) {
                    for (int dx = 0; dx < 5; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            boolean side = dx == 0 || dx == 4 || Math.abs(dz) == 2;
                            if (!side && y == h - 2 + top) {
                                // the light grey under the pad, already there
                                continue;
                            }
                            stage.marks.add(new Piece(x + dx, y, z + dz, Material.STAINED_CLAY, side ? Shapes.WHITE : Shapes.LIGHT_GRAY));
                        }
                    }
                }
            }
        }
        lane.start = new double[] {STAGE_X + 1.5, h, z + 0.5, -90, 0};
        lane.goal = new int[] {x, h + top, z - 2, x + 4, h + top + 1, z + 2};
    }

    /**
     * Bed defense: an island of seven by seven with the bed (its head away from the bridges), and
     * RagoBot's bridges, one block wide, from its red pads {@value #RUSH_BRIDGE} blocks east.
     */
    private static void bedDefense(Stage stage, Lane lane, int h, int bridges) {
        int z = lane.z;
        int cx = STAGE_X + 6;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                stage.marks.add(new Piece(cx + dx, h - 1, z + dz, Material.STAINED_CLAY, rim ? Shapes.RED : Shapes.WHITE));
                if (!rim) {
                    stage.marks.add(new Piece(cx + dx, h - 2, z + dz, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
                }
            }
        }
        int[] offsets = bridges >= 3 ? new int[] {-3, 0, 3} : new int[] {-2, 2};
        int from = cx + 4;
        int padX = from + RUSH_BRIDGE;
        for (int b : offsets) {
            for (int x = from; x < padX; x++) {
                stage.marks.add(new Piece(x, h - 1, z + b, Material.STAINED_CLAY, Shapes.LIGHT_GRAY));
            }
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    stage.marks.add(new Piece(padX + dx, h - 1, z + b + dz, Material.STAINED_CLAY, dx == 1 && dz == 0 ? Shapes.BLACK : Shapes.RED));
                }
            }
            lane.rushes.add(new double[][] {{padX + 1.5, z + b + 0.5}, {from + 0.5, z + b + 0.5}, {cx + 2.5, z + b + 0.5}});
        }
        bed(lane, cx, h, z);
        lane.start = new double[] {cx + 1.5, h, z + 1.5, -90, 0};
        lane.place = new int[] {cx - 4, h - 1, z - 5, cx + 8, h + 4, z + 5};
    }
}
