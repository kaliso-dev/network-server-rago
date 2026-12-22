package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Writes the plan of every map the plugin makes, and its points, into files for the pictures of
 * {@code tools/map-render} (top view and isometric view, without a server). Nothing is written
 * unless the environment variable {@code RAGO_MAP_DUMP} names a folder:
 *
 * <pre>RAGO_MAP_DUMP=/tmp/maps ./gradlew :rago-bedwars:test --tests 'gg.rago.bedwars.MapDumpTest'
 * python3 tools/map-render/render_maps.py /tmp/maps out/</pre>
 *
 * Each map gives {@code <world>.blocks} (per block: x, y, z as shorts, the block id and its data as
 * bytes, big-endian) and {@code <world>.points} (one point a line: kind, label, x, y, z).
 */
class MapDumpTest {

    /** Every map the plugin makes, by world: its plan and its points. */
    static Map<String, Entry> maps() {
        Map<String, Entry> maps = new LinkedHashMap<>();
        maps.put(CtfMaps.BRIDGE, new Entry(CtfMaps::bridgePlan, CtfMaps::bridgeLayout));
        maps.put(CtfMaps.CASTLE, new Entry(CtfMaps::castlePlan, CtfMaps::castleLayout));
        maps.put(RisingVoidMap.WORLD, new Entry(RisingVoidMap::plan, RisingVoidMap::layout));
        maps.put(TowerFastMap.WORLD, new Entry(TowerFastMap::plan, TowerFastMap::layout));
        maps.put(BattleRoyaleMap.WORLD, new Entry(BattleRoyaleMap::plan, BattleRoyaleMap::layout));
        maps.put(BedHuntMap.WORLD, new Entry(BedHuntMap::plan, BedHuntMap::layout));
        maps.put(BridgeRaceMap.WORLD, new Entry(BridgeRaceMap::plan, BridgeRaceMap::layout));
        maps.put(RailRushMap.WORLD, new Entry(RailRushMap::plan, RailRushMap::layout));
        maps.put(RagoFrontierMap.WORLD, new Entry(RagoFrontierMap::plan, RagoFrontierMap::layout));
        maps.put(SkyClaimMap.WORLD, new Entry(SkyClaimMap::plan, SkyClaimMap::layout));
        maps.put(LivingBedMap.WORLD, new Entry(LivingBedMap::plan, LivingBedMap::layout));
        maps.put(EmeraldRushMap.WORLD, new Entry(EmeraldRushMap::plan, EmeraldRushMap::layout));
        maps.put(RagoBlazeMap.WORLD, new Entry(RagoBlazeMap::plan, RagoBlazeMap::layout));
        maps.put(BreachMap.WORLD, new Entry(BreachMap::plan, BreachMap::layout));
        maps.put(RagoArsenalMap.WORLD, new Entry(RagoArsenalMap::plan, RagoArsenalMap::layout));
        maps.put(RagoReefMap.WORLD, new Entry(RagoReefMap::plan, RagoReefMap::layout));
        maps.put(ChainedMap.WORLD, new Entry(ChainedMap::plan, ChainedMap::layout));
        maps.put(RagoSakuraMap.WORLD, new Entry(RagoSakuraMap::plan, RagoSakuraMap::layout));
        maps.put(RagoMesaMap.WORLD, new Entry(RagoMesaMap::plan, RagoMesaMap::layout));
        maps.put(RagoTundraMap.WORLD, new Entry(RagoTundraMap::plan, RagoTundraMap::layout));
        maps.put(RagoJungleMap.WORLD, new Entry(RagoJungleMap::plan, RagoJungleMap::layout));
        maps.put(RagoInfernoMap.WORLD, new Entry(RagoInfernoMap::plan, RagoInfernoMap::layout));
        maps.put(RagoOlympusMap.WORLD, new Entry(RagoOlympusMap::plan, RagoOlympusMap::layout));
        maps.put(RagoGroveMap.WORLD, new Entry(RagoGroveMap::plan, RagoGroveMap::layout));
        maps.put(RagoSkyportMap.WORLD, new Entry(RagoSkyportMap::plan, RagoSkyportMap::layout));
        maps.put(RagoFoundryMap.WORLD, new Entry(RagoFoundryMap::plan, RagoFoundryMap::layout));
        maps.put(RagoAtlantisMap.WORLD, new Entry(RagoAtlantisMap::plan, RagoAtlantisMap::layout));
        maps.put(RagoMoonbaseMap.WORLD, new Entry(RagoMoonbaseMap::plan, RagoMoonbaseMap::layout));
        return maps;
    }

    /** A map: its plan, and how its points are laid. */
    static final class Entry {
        final Supplier<CtfMaps.Plan> plan;
        final Consumer<BedwarsMap> layout;

        Entry(Supplier<CtfMaps.Plan> plan, Consumer<BedwarsMap> layout) {
            this.plan = plan;
            this.layout = layout;
        }
    }

    @Test
    void writesEveryMapWhenAsked() throws IOException {
        String folder = System.getenv("RAGO_MAP_DUMP");
        Assumptions.assumeTrue(folder != null && !folder.isEmpty(), "RAGO_MAP_DUMP not set: nothing to write");
        File dir = new File(folder);
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("cannot make " + dir);
        }
        for (Map.Entry<String, Entry> map : maps().entrySet()) {
            CtfMaps.Plan plan = map.getValue().plan.get();
            assertFalse(plan.blocks.isEmpty(), map.getKey());
            writeBlocks(new File(dir, map.getKey() + ".blocks"), plan);
            BedwarsMap points = new BedwarsMap(map.getKey());
            map.getValue().layout.accept(points);
            writePoints(new File(dir, map.getKey() + ".points"), points);
        }
    }

    @SuppressWarnings("deprecation") // Material#getId: the 1.8 id the pictures colour by
    static void writeBlocks(File file, CtfMaps.Plan plan) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            for (Map.Entry<Long, CtfMaps.Piece> entry : plan.blocks.entrySet()) {
                long key = entry.getKey();
                out.writeShort(Instance.xOf(key));
                out.writeShort(Instance.yOf(key));
                out.writeShort(Instance.zOf(key));
                out.writeByte(entry.getValue().material.getId());
                out.writeByte(entry.getValue().data);
            }
        }
    }

    static void writePoints(File file, BedwarsMap map) throws IOException {
        try (Writer out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            for (Map.Entry<TeamColor, BedwarsMap.Team> team : map.teams().entrySet()) {
                String label = team.getKey().name().toLowerCase(Locale.ROOT);
                point(out, "spawn", label, team.getValue().spawn);
                point(out, "bed", label, team.getValue().bed);
                point(out, "generator", label, team.getValue().generator);
            }
            points(out, "diamond", map.diamonds());
            points(out, "emerald", map.emeralds());
            point(out, "spectators", "-", map.spectators());
            if (map.hasBuildLimit()) {
                out.write("limit build 0 " + map.buildLimit() + " 0\n");
            }
            if (map.hasVoidY()) {
                out.write("limit void 0 " + map.voidY() + " 0\n");
            }
        }
    }

    private static void points(Writer out, String kind, List<MapPoint> points) throws IOException {
        for (int i = 0; i < points.size(); i++) {
            point(out, kind, String.valueOf(i + 1), points.get(i));
        }
    }

    private static void point(Writer out, String kind, String label, MapPoint point) throws IOException {
        if (point != null) {
            out.write(String.format(Locale.ROOT, "%s %s %.1f %.1f %.1f%n", kind, label, point.x(), point.y(), point.z()));
        }
    }
}
