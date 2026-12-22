package gg.rago.bedwars;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;

/**
 * The Bed Wars maps of the server: every folder of the world folder that holds a
 * {@value BedwarsMap#FILE_NAME}, read when the plugin starts. A change made with /bw is written at
 * once, away from the main thread. Main thread only.
 */
final class MapStore {

    private final File container;
    private final Executor io;
    private final Logger logger;
    private final Map<String, BedwarsMap> maps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    MapStore(File container, Executor io, Logger logger) {
        this.container = container;
        this.io = io;
        this.logger = logger;
    }

    /** Reads the maps of the world folder. A file that cannot be read is reported and skipped. */
    void loadAll() {
        maps.clear();
        File[] folders = container.listFiles(File::isDirectory);
        if (folders == null) {
            return;
        }
        for (File folder : folders) {
            File file = new File(folder, BedwarsMap.FILE_NAME);
            if (!file.isFile() || Instances.isCopy(folder)) {
                continue;
            }
            try {
                maps.put(folder.getName(), BedwarsMap.fromYaml(folder.getName(), Disk.read(file)));
            } catch (IOException | InvalidConfigurationException | IllegalArgumentException e) {
                logger.log(Level.WARNING, "The Bed Wars map " + folder.getName() + " is not read: "
                        + e.getMessage() + " (in " + file + ")");
            }
        }
    }

    /** The map of this world, or null. */
    BedwarsMap get(String world) {
        return maps.get(world);
    }

    /** The map of this world, new and empty if it was not one yet. */
    BedwarsMap getOrCreate(String world) {
        return maps.computeIfAbsent(world, BedwarsMap::new);
    }

    /** A new map, set up with /bw: from now on a map of the server. */
    void add(BedwarsMap map) {
        maps.put(map.world(), map);
    }

    Collection<BedwarsMap> all() {
        return Collections.unmodifiableCollection(maps.values());
    }

    /** The maps a game of this many teams can be played on: see {@link #choose}. */
    List<BedwarsMap> playable(int teams) {
        return choose(maps.values(), teams);
    }

    /** The maps of these names (empty: every map) a game of this many teams can be played on: see {@link #named}. */
    List<BedwarsMap> playable(int teams, List<String> names) {
        return named(maps.values(), teams, names);
    }

    /**
     * True for a map made for its own modes (Capture the Flag, Rising Void, Tower Fast, with no bed,
     * the Battle Royale, Bed Hunt, Bridge Race, Rail Rush, Emerald Rush+, Fireball Royale, Breach, Pick &amp; Ban
     * Bed Fight, Sky Claim, Living Bed, Chained, Sky Heist, Bot Lanes and Protect Our Base, and the maps of the redo
     * of 21/12: five of Bed Fight, a second map for Fireball Royale, Rising Void, Emerald Rush+, Living Bed, Tower
     * Fast and Capture the Flag on the bridge): only the modes that name it play on it, never a game of Bed Wars.
     */
    static boolean ownModesOnly(String world) {
        return CtfMaps.isCtfMap(world) || RisingVoidMap.WORLD.equalsIgnoreCase(world)
                || TowerFastMap.WORLD.equalsIgnoreCase(world) || BattleRoyaleMap.isBattleRoyaleMap(world)
                || BedHuntMap.WORLD.equalsIgnoreCase(world) || BridgeRaceMap.isBridgeRaceMap(world)
                || RailRushMap.WORLD.equalsIgnoreCase(world) || EmeraldRushMap.WORLD.equalsIgnoreCase(world)
                || RagoBlazeMap.WORLD.equalsIgnoreCase(world)
                || BreachMap.WORLD.equalsIgnoreCase(world)
                || RagoArsenalMap.WORLD.equalsIgnoreCase(world) || RagoReefMap.WORLD.equalsIgnoreCase(world)
                || SkyClaimMap.WORLD.equalsIgnoreCase(world)
                || LivingBedMap.WORLD.equalsIgnoreCase(world)
                || ChainedMap.WORLD.equalsIgnoreCase(world)
                || SkyHeistMap.WORLD.equalsIgnoreCase(world)
                || BotLanesMap.WORLD.equalsIgnoreCase(world)
                || BastionMap.WORLD.equalsIgnoreCase(world)
                || RagoSakuraMap.WORLD.equalsIgnoreCase(world) || RagoMesaMap.WORLD.equalsIgnoreCase(world)
                || RagoTundraMap.WORLD.equalsIgnoreCase(world) || RagoJungleMap.WORLD.equalsIgnoreCase(world)
                || RagoInfernoMap.WORLD.equalsIgnoreCase(world)
                || RagoOlympusMap.WORLD.equalsIgnoreCase(world) || RagoGroveMap.WORLD.equalsIgnoreCase(world)
                || RagoSkyportMap.WORLD.equalsIgnoreCase(world) || RagoFoundryMap.WORLD.equalsIgnoreCase(world)
                || RagoAtlantisMap.WORLD.equalsIgnoreCase(world) || RagoMoonbaseMap.WORLD.equalsIgnoreCase(world)
                || RagoGalleonsMap.WORLD.equalsIgnoreCase(world);
    }

    /**
     * Among these maps, those of these names (in their order; empty: all of them but the maps of
     * Capture the Flag) that a game of this many teams can be played on (see {@link #choose}). The
     * demo map stands in when none of them can.
     */
    static List<BedwarsMap> named(Collection<BedwarsMap> maps, int teams, List<String> names) {
        if (names.isEmpty()) {
            // every map, but those of Capture the Flag (no bed): only the modes that name them play them
            List<BedwarsMap> every = new ArrayList<>();
            for (BedwarsMap map : maps) {
                if (!ownModesOnly(map.world())) {
                    every.add(map);
                }
            }
            return choose(every, teams);
        }
        List<BedwarsMap> chosen = new ArrayList<>();
        for (String name : names) {
            for (BedwarsMap map : maps) {
                if (map.world().equalsIgnoreCase(name) && !chosen.contains(map)) {
                    chosen.add(map);
                }
            }
        }
        for (BedwarsMap map : maps) {
            if (DemoMap.WORLD.equals(map.world()) && !chosen.contains(map)) {
                chosen.add(map);
            }
        }
        return choose(chosen, teams);
    }

    /**
     * The maps among these that a game of this many teams can be played on: enabled, with at least
     * that many complete teams (a duel on a map of four islands plays on two opposite islands). A
     * map with exactly that many teams does not shut out the others: Antenna, of two teams, is one
     * of the 20 maps of the ranked duels, not the only one. The demo map is only played when no
     * other map can be.
     */
    static List<BedwarsMap> choose(Collection<BedwarsMap> maps, int teams) {
        List<BedwarsMap> real = new ArrayList<>();
        List<BedwarsMap> demo = new ArrayList<>();
        for (BedwarsMap map : maps) {
            (DemoMap.WORLD.equals(map.world()) ? demo : real).add(map);
        }
        List<BedwarsMap> chosen = fitting(real, teams);
        return chosen.isEmpty() ? fitting(demo, teams) : chosen;
    }

    /**
     * These playable maps without the demo map, unless it is the only one: the maps a copy is made
     * of before anyone asks for a game. The maps of Capture the Flag ({@link CtfMaps}) only when
     * there is no other: they serve their own modes, the copy made in advance is for Bed Wars.
     */
    static List<BedwarsMap> inAdvance(Collection<BedwarsMap> playable) {
        List<BedwarsMap> real = new ArrayList<>();
        List<BedwarsMap> bedWars = new ArrayList<>();
        for (BedwarsMap map : playable) {
            if (ownModesOnly(map.world())) {
                continue;
            }
            bedWars.add(map);
            if (!DemoMap.WORLD.equals(map.world())) {
                real.add(map);
            }
        }
        return !real.isEmpty() ? real : !bedWars.isEmpty() ? bedWars : new ArrayList<>(playable);
    }

    private static List<BedwarsMap> fitting(Collection<BedwarsMap> maps, int teams) {
        List<BedwarsMap> fitting = new ArrayList<>();
        for (BedwarsMap map : maps) {
            if (map.playable() && map.sides() >= teams) {
                fitting.add(map);
            }
        }
        return fitting;
    }

    /** Writes the map's file in its world folder, away from the main thread. */
    void save(BedwarsMap map) {
        final File file = new File(new File(container, map.world()), BedwarsMap.FILE_NAME);
        final String text = map.toYaml();
        io.execute(() -> {
            try {
                Disk.write(file, text);
            } catch (IOException e) {
                logger.log(Level.WARNING, "Cannot write " + file, e);
            }
        });
    }
}
