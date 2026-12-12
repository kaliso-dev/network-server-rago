package gg.rago.bedwars;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * The maps of the Battle Royale (Abel, 12/12: « Créé un MOD BATTLE ROYALE SUR MINECRAFT … mais en mod
 * minecraft »): worlds the plugin makes again at each start, BattleRoyale-1, BattleRoyale-2..., each
 * of maps of Ranked Bedwars drawn again each time (battle-royale.cartes, cartes-par-melange of them,
 * four by default), side by side two by two with ecart-chunks chunks of void between them: a new
 * land to drop on at each start, always of our maps. The chunks of the maps are moved into the
 * region files of the new world away from the server ({@link RegionFiles}), their beds taken out
 * (each team places its own in the Battle Royale). Its points ({@link #layout}): the teams wait on a
 * platform high over the middle of the world (the game builds it), and the points of the maps it is
 * made of, moved with them, are its loot: the forges of their islands ({@value #BASES}), their
 * diamond and emerald generators, their middles ({@value #MIDDLES}, where the zone may close) and
 * their spawns ({@value #SPAWNS}, where a player who glides off the land is put down). A map of the
 * Battle Royale is only played by the modes that name it, and is disabled while it is being made.
 */
final class BattleRoyaleMaps {

    static final String PREFIX = "BattleRoyale-";
    /** The points (apparitions:) of the forges of the islands: the chests of tier 1. */
    static final String BASES = "Bases";
    /** The middles of the maps, one each: where the zone may close, where a supply drop may fall. */
    static final String MIDDLES = "Middles";
    /** The spawns of the islands: where a player who glides off the land is put down. */
    static final String SPAWNS = "Spawns";
    /** The platform of the start floats this many blocks above the highest build limit of the maps. */
    static final int SKY_ABOVE = 30;
    /** And never higher than this (its floor). */
    static final int SKY_MAX = 245;
    /** The teams wait this far from the middle of the platform. */
    static final int SKY_RING = 4;
    /** The spectators look from this high above the platform. */
    static final int SPECTATORS_ABOVE = 12;
    private static final Pattern NAME = Pattern.compile(Pattern.quote(PREFIX) + "\\d+", Pattern.CASE_INSENSITIVE);

    private final Plugin plugin;
    private final MapStore maps;
    private final Executor io;
    private final File container;

    BattleRoyaleMaps(Plugin plugin, MapStore maps, Executor io, File container) {
        this.plugin = plugin;
        this.maps = maps;
        this.io = io;
        this.container = container;
    }

    /** The name of the world of the Battle Royale of this number (from 1). */
    static String world(int number) {
        return PREFIX + number;
    }

    /** True for a map of the Battle Royale (BattleRoyale-1...), made by the plugin. */
    static boolean isBattleRoyaleMap(String world) {
        return NAME.matcher(world).matches();
    }

    // --- At the start ------------------------------------------------------------------------------

    /**
     * Makes the maps of the Battle Royale again, those a mode plays ({@code played}): count of them,
     * of perMix maps of the pool each. Until one is made, it is disabled; if it cannot be made, the
     * one of the last start is played again when it is still there.
     */
    void makeAll(List<String> pool, int count, int perMix, int gap, Predicate<String> played) {
        List<String> before = new ArrayList<>();
        for (BedwarsMap map : maps.all()) {
            if (isBattleRoyaleMap(map.world()) && map.enabled()) {
                before.add(map.world());
                map.setEnabled(false);
            }
        }
        List<String> sources = new ArrayList<>();
        for (String name : pool) {
            BedwarsMap map = maps.get(name);
            if (map == null || isBattleRoyaleMap(name) || MapStore.ownModesOnly(name)) {
                plugin.getLogger().warning("Battle Royale: the map " + name + " of battle-royale.cartes is not a Bed Wars map"
                        + " of the server: left out");
                continue;
            }
            if (!containsIgnoreCase(sources, map.world())) {
                sources.add(map.world());
            }
        }
        List<List<String>> mixes = mixes(sources, count, perMix, new Random());
        if (count > 0 && mixes.isEmpty()) {
            plugin.getLogger().warning("Battle Royale: " + sources.size() + " maps in battle-royale.cartes, " + perMix
                    + " needed for each of its maps: none is made");
        }
        for (int i = 0; i < mixes.size(); i++) {
            final String world = world(i + 1);
            if (!played.test(world)) {
                continue;
            }
            final List<BedwarsMap> snapshots = new ArrayList<>();
            for (String name : mixes.get(i)) {
                snapshots.add(maps.get(name).copy());
            }
            final boolean fallback = containsIgnoreCase(before, world);
            io.execute(() -> make(world, snapshots, gap, fallback));
        }
    }

    /** Away from the main thread: makes the world, then registers its map on the main thread. */
    private void make(String world, List<BedwarsMap> sources, int gap, boolean fallback) {
        long start = System.currentTimeMillis();
        File part = new File(container, world + ".part");
        Made made;
        try {
            made = assemble(container, part, world, sources, gap);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Battle Royale: the map " + world + " is not made: " + e.getMessage()
                    + (fallback ? " (the one of the last start is played)" : ""), e instanceof IOException ? null : e);
            deleteQuietly(part);
            if (fallback && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> enableAgain(world));
            }
            return;
        }
        File target = new File(container, world);
        try {
            Disk.delete(target);
            Files.move(part.toPath(), target.toPath());
            Disk.write(new File(target, BedwarsMap.FILE_NAME), made.map.toYaml());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Battle Royale: the map " + world + " is not put in place: " + e, e);
            return;
        }
        long took = System.currentTimeMillis() - start;
        if (!plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            maps.add(made.map);
            plugin.getLogger().info("Battle Royale map " + world + " made of " + String.join(", ", made.names) + " ("
                    + made.chunks + " chunks, " + made.beds + " bed blocks taken out, " + took + " ms)");
        });
    }

    private void enableAgain(String world) {
        BedwarsMap old = maps.get(world);
        if (old != null && new File(new File(container, world), "region").isDirectory()) {
            old.setEnabled(true);
        }
    }

    private void deleteQuietly(File folder) {
        try {
            Disk.delete(folder);
        } catch (IOException e) {
            plugin.getLogger().warning("Battle Royale: cannot delete " + folder + ": " + e);
        }
    }

    /** A world made: its map, the maps it is made of, its chunks and the bed blocks taken out. */
    static final class Made {
        final BedwarsMap map;
        final List<String> names;
        final int chunks;
        final int beds;

        Made(BedwarsMap map, List<String> names, int chunks, int beds) {
            this.map = map;
            this.names = names;
            this.chunks = chunks;
            this.beds = beds;
        }
    }

    /**
     * Away from the main thread: the world of these maps made in the folder {@code part} (deleted
     * first), its map set up; the folder is then to be put in the place of the world's.
     */
    static Made assemble(File container, File part, String world, List<BedwarsMap> sources, int gap) throws IOException {
        List<List<RegionFiles.Stored>> kept = new ArrayList<>();
        int[][] boxes = new int[sources.size()][];
        for (int i = 0; i < sources.size(); i++) {
            List<RegionFiles.Stored> chunks = new ArrayList<>();
            int[] box = null;
            for (RegionFiles.Stored chunk : RegionFiles.read(new File(container, sources.get(i).world()))) {
                if (!RegionFiles.hasBlocks(chunk.parse())) {
                    continue;
                }
                chunks.add(chunk);
                box = box == null ? new int[] {chunk.x, chunk.z, chunk.x, chunk.z}
                        : new int[] {Math.min(box[0], chunk.x), Math.min(box[1], chunk.z),
                            Math.max(box[2], chunk.x), Math.max(box[3], chunk.z)};
            }
            if (box == null) {
                throw new IOException("the map " + sources.get(i).world() + " has no block");
            }
            kept.add(chunks);
            boxes[i] = box;
        }
        int[][] moves = grid(boxes, gap);
        Disk.delete(part);
        RegionFiles.Writer writer = new RegionFiles.Writer();
        int beds = 0;
        for (int i = 0; i < kept.size(); i++) {
            for (RegionFiles.Stored chunk : kept.get(i)) {
                Nbt.Compound root = chunk.parse();
                beds += RegionFiles.clear(root, RegionFiles.BED_ID);
                RegionFiles.move(root, moves[i][0], moves[i][1]);
                writer.put(root);
            }
        }
        writer.write(new File(part, "region"));
        File level = new File(new File(container, sources.get(0).world()), "level.dat");
        if (level.isFile()) {
            Files.copy(level.toPath(), new File(part, "level.dat").toPath());
        }
        List<String> names = new ArrayList<>();
        for (BedwarsMap source : sources) {
            names.add(source.world());
        }
        return new Made(layout(world, sources, moves, gap), names, writer.count(), beds);
    }

    // --- Pure ---------------------------------------------------------------------------------------

    /**
     * Draws count mixes of perMix maps each from the pool, the maps of a mix all different: each
     * map once before any comes again. None if the pool has fewer than perMix maps.
     */
    static List<List<String>> mixes(List<String> pool, int count, int perMix, Random random) {
        List<String> names = new ArrayList<>();
        for (String name : pool) {
            if (!containsIgnoreCase(names, name)) {
                names.add(name);
            }
        }
        List<List<String>> mixes = new ArrayList<>();
        if (perMix < 1 || names.size() < perMix) {
            return mixes;
        }
        List<String> deck = new ArrayList<>();
        for (int m = 0; m < count; m++) {
            List<String> mix = new ArrayList<>();
            while (mix.size() < perMix) {
                if (deck.isEmpty()) {
                    deck.addAll(names);
                    Collections.shuffle(deck, random);
                }
                String next = null;
                for (Iterator<String> cards = deck.iterator(); cards.hasNext();) {
                    String name = cards.next();
                    if (!containsIgnoreCase(mix, name)) {
                        next = name;
                        cards.remove();
                        break;
                    }
                }
                if (next == null) {
                    // what is left of the deck is in this mix already: a new deck
                    deck.clear();
                } else {
                    mix.add(next);
                }
            }
            mixes.add(mix);
        }
        return mixes;
    }

    /**
     * Where each map goes, as a move in chunks {east, south}, from the box of its chunks with
     * blocks {minX, minZ, maxX, maxZ}: in two columns (the first map north-west, then north-east,
     * south-west, south-east), each against the gap of {@code gap} chunks that crosses the world at
     * x and z from 0 to gap - 1; a row of one map alone is centred on the gap. One to four maps.
     */
    static int[][] grid(int[][] boxes, int gap) {
        int count = boxes.length;
        if (count < 1 || count > 4) {
            throw new IllegalArgumentException("from 1 to 4 maps, not " + count);
        }
        int columns = count == 1 ? 1 : 2;
        int rows = (count + columns - 1) / columns;
        int[][] moves = new int[count][];
        for (int i = 0; i < count; i++) {
            int[] box = boxes[i];
            moves[i] = new int[] {place(box[0], box[2], columns, i % columns, gap), place(box[1], box[3], rows, i / columns, gap)};
        }
        return moves;
    }

    /** The move along one axis of a box from min to max (in chunks): against the gap on its side, or centred on it if alone. */
    private static int place(int min, int max, int cells, int cell, int gap) {
        if (cells == 1) {
            return Math.floorDiv(gap - min - max - 1, 2);
        }
        return cell == 0 ? -1 - max : gap - min;
    }

    /** The middle of the world, in blocks (x and z): the middle of the gap between the maps. */
    static int middle(int gap) {
        return 8 * gap;
    }

    /**
     * The map of a Battle Royale world made of these maps moved so (in chunks): eight teams waiting
     * on the platform over the middle, the points of the maps moved with them, the highest build
     * limit of the maps and their lowest void.
     */
    static BedwarsMap layout(String world, List<BedwarsMap> sources, int[][] moves, int gap) {
        BedwarsMap map = new BedwarsMap(world);
        int buildLimit = 1;
        int voidY = Integer.MAX_VALUE;
        List<MapPoint> bases = new ArrayList<>();
        List<MapPoint> middles = new ArrayList<>();
        List<MapPoint> spawns = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            BedwarsMap source = sources.get(i);
            int bx = moves[i][0] * 16;
            int bz = moves[i][1] * 16;
            buildLimit = Math.max(buildLimit, source.buildLimit());
            voidY = Math.min(voidY, source.voidY());
            double x = 0;
            double y = 0;
            double z = 0;
            int count = 0;
            for (BedwarsMap.Team team : source.teams().values()) {
                if (team.generator != null) {
                    bases.add(moved(team.generator, bx, bz));
                }
                if (team.spawn != null) {
                    spawns.add(moved(team.spawn, bx, bz));
                    x += team.spawn.x();
                    y += team.spawn.y();
                    z += team.spawn.z();
                    count++;
                }
            }
            for (MapPoint diamond : source.diamonds()) {
                map.diamonds().add(moved(diamond, bx, bz));
            }
            double emeraldY = 0;
            for (MapPoint emerald : source.emeralds()) {
                map.emeralds().add(moved(emerald, bx, bz));
                emeraldY += emerald.y();
            }
            if (count > 0) {
                double middleY = source.emeralds().isEmpty() ? y / count : emeraldY / source.emeralds().size();
                middles.add(new MapPoint(Math.floor(x / count) + 0.5 + bx, Math.floor(middleY), Math.floor(z / count) + 0.5 + bz,
                        0f, 0f));
            }
            for (BedwarsMap.Removal removal : source.removals()) {
                map.addRemoval(new BedwarsMap.Removal(removal.minX + bx, removal.minY, removal.minZ + bz, removal.maxX + bx,
                        removal.maxY, removal.maxZ + bz, removal.materials));
            }
        }
        map.setBuildLimit(Math.min(255, buildLimit));
        map.setVoidY(voidY == Integer.MAX_VALUE ? 0 : voidY);
        int floor = Math.min(SKY_MAX, map.buildLimit() + SKY_ABOVE);
        double centre = middle(gap) + 0.5;
        MapPoint platform = new MapPoint(centre, floor + 1, centre, 0f, 0f);
        TeamColor[] colours = TeamColor.values();
        for (int i = 0; i < colours.length; i++) {
            double angle = 2 * Math.PI * i / colours.length;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            BedwarsMap.Team team = map.team(colours[i]);
            // looking out, at the land
            float yaw = (float) ((Math.toDegrees(Math.atan2(-dx, dz)) + 360) % 360);
            team.spawn = new MapPoint(Math.floor(centre + SKY_RING * dx) + 0.5, floor + 1, Math.floor(centre + SKY_RING * dz) + 0.5,
                    Math.round(yaw), 0f);
            team.bed = platform;
            team.generator = platform;
            team.shop = platform;
        }
        map.setSpectators(new MapPoint(centre, floor + SPECTATORS_ABOVE, centre, 0f, 90f));
        if (!bases.isEmpty()) {
            map.putSpawnChoice(BASES, bases);
        }
        if (!middles.isEmpty()) {
            map.putSpawnChoice(MIDDLES, middles);
        }
        if (!spawns.isEmpty()) {
            map.putSpawnChoice(SPAWNS, spawns);
        }
        map.setEnabled(true);
        return map;
    }

    static MapPoint moved(MapPoint point, int bx, int bz) {
        return new MapPoint(point.x() + bx, point.y(), point.z() + bz, point.yaw(), point.pitch());
    }

    private static boolean containsIgnoreCase(List<String> names, String name) {
        for (String other : names) {
            if (other.toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
