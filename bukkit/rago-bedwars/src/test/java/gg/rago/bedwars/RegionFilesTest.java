package gg.rago.bedwars;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RegionFilesTest {

    /**
     * A chunk of 1.8 at this place: a section of stone at y 64 (with a bed in it if asked), a chest,
     * a block update, an item frame, a leashed horse and a zombie riding a chicken.
     */
    static Nbt.Compound chunk(int x, int z, boolean blocks, boolean bed) {
        Nbt.Compound level = new Nbt.Compound();
        level.putInt("xPos", x);
        level.putInt("zPos", z);
        level.put("LastUpdate", Nbt.LONG, 1234L);
        level.put("TerrainPopulated", Nbt.BYTE, (byte) 1);
        level.put("Biomes", Nbt.BYTE_ARRAY, new byte[256]);
        level.put("HeightMap", Nbt.INT_ARRAY, new int[256]);
        List<Object> sections = new ArrayList<>();
        if (blocks) {
            Nbt.Compound section = new Nbt.Compound();
            section.put("Y", Nbt.BYTE, (byte) 4);
            byte[] ids = new byte[4096];
            byte[] data = new byte[2048];
            ids[0] = 1;
            if (bed) {
                // the two halves of a bed, at indexes 1 and 2, data 3 and 11 (head)
                ids[1] = (byte) RegionFiles.BED_ID;
                ids[2] = (byte) RegionFiles.BED_ID;
                data[0] = (byte) 0x30;
                data[1] = (byte) 0x0B;
            }
            section.put("Blocks", Nbt.BYTE_ARRAY, ids);
            section.put("Data", Nbt.BYTE_ARRAY, data);
            section.put("BlockLight", Nbt.BYTE_ARRAY, new byte[2048]);
            section.put("SkyLight", Nbt.BYTE_ARRAY, new byte[2048]);
            sections.add(section);
        }
        level.put("Sections", Nbt.LIST, new Nbt.NbtList(Nbt.COMPOUND, sections));
        int bx = x * 16;
        int bz = z * 16;
        Nbt.Compound chest = new Nbt.Compound();
        chest.put("id", Nbt.STRING, "Chest");
        chest.putInt("x", bx + 3);
        chest.putInt("y", 65);
        chest.putInt("z", bz + 4);
        chest.put("Items", Nbt.LIST, new Nbt.NbtList(Nbt.END, new ArrayList<>()));
        level.put("TileEntities", Nbt.LIST, new Nbt.NbtList(Nbt.COMPOUND, new ArrayList<>(Arrays.asList(chest))));
        Nbt.Compound tick = new Nbt.Compound();
        tick.putInt("i", 8);
        tick.putInt("t", 5);
        tick.putInt("x", bx + 1);
        tick.putInt("y", 64);
        tick.putInt("z", bz + 2);
        level.put("TileTicks", Nbt.LIST, new Nbt.NbtList(Nbt.COMPOUND, new ArrayList<>(Arrays.asList(tick))));
        Nbt.Compound frame = entity("ItemFrame", bx + 5.5, 66.5, bz + 0.03125);
        frame.putInt("TileX", bx + 5);
        frame.putInt("TileY", 66);
        frame.putInt("TileZ", bz);
        Nbt.Compound horse = entity("EntityHorse", bx + 8.5, 65, bz + 8.5);
        Nbt.Compound leash = new Nbt.Compound();
        leash.putInt("X", bx + 9);
        leash.putInt("Y", 65);
        leash.putInt("Z", bz + 10);
        horse.put("Leash", Nbt.COMPOUND, leash);
        Nbt.Compound zombie = entity("Zombie", bx + 12.5, 66, bz + 12.5);
        zombie.put("Riding", Nbt.COMPOUND, entity("Chicken", bx + 12.5, 65, bz + 12.5));
        Nbt.Compound arrow = entity("Arrow", bx + 2.5, 65, bz + 2.5);
        arrow.put("xTile", Nbt.SHORT, (short) (bx + 2));
        arrow.put("zTile", Nbt.SHORT, (short) (bz + 3));
        level.put("Entities", Nbt.LIST, new Nbt.NbtList(Nbt.COMPOUND,
                new ArrayList<>(Arrays.asList(frame, horse, zombie, arrow))));
        Nbt.Compound root = new Nbt.Compound();
        root.put("Level", Nbt.COMPOUND, level);
        return root;
    }

    private static Nbt.Compound entity(String id, double x, double y, double z) {
        Nbt.Compound entity = new Nbt.Compound();
        entity.put("id", Nbt.STRING, id);
        entity.put("Pos", Nbt.LIST, new Nbt.NbtList(Nbt.DOUBLE, new ArrayList<>(Arrays.asList(x, y, z))));
        entity.put("Rotation", Nbt.LIST, new Nbt.NbtList(Nbt.FLOAT, new ArrayList<>(Arrays.asList(90f, 0f))));
        return entity;
    }

    private static byte[] bytes(Nbt.Compound root) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Nbt.write(new DataOutputStream(bytes), root);
        return bytes.toByteArray();
    }

    private static Nbt.Compound read(byte[] bytes) throws IOException {
        return Nbt.read(new DataInputStream(new ByteArrayInputStream(bytes)));
    }

    /** Writes these chunks into the region files of a world folder. */
    static void world(File folder, Nbt.Compound... chunks) throws IOException {
        RegionFiles.Writer writer = new RegionFiles.Writer();
        for (Nbt.Compound chunk : chunks) {
            writer.put(chunk);
        }
        writer.write(new File(folder, "region"));
    }

    private static int intOf(Nbt.Compound compound, String name) {
        return (Integer) compound.get(name);
    }

    @Test
    void nbtIsWrittenBackByteForByteAsItWasRead() throws IOException {
        Nbt.Compound root = chunk(3, -2, true, true);
        Nbt.Compound every = new Nbt.Compound();
        every.put("short", Nbt.SHORT, (short) -7);
        every.put("float", Nbt.FLOAT, 1.5f);
        every.put("double", Nbt.DOUBLE, -2.25);
        every.put("string", Nbt.STRING, "Été");
        every.put("ints", Nbt.INT_ARRAY, new int[] {1, -1, Integer.MAX_VALUE});
        every.put("empty", Nbt.LIST, new Nbt.NbtList(Nbt.END, new ArrayList<>()));
        root.put("Every", Nbt.COMPOUND, every);
        byte[] first = bytes(root);
        Nbt.Compound again = read(first);
        assertArrayEquals(first, bytes(again));
        Nbt.Compound back = again.compound("Every");
        assertEquals((short) -7, back.get("short"));
        assertEquals("Été", back.get("string"));
        assertArrayEquals(new int[] {1, -1, Integer.MAX_VALUE}, (int[]) back.get("ints"));
        assertEquals(Nbt.END, back.list("empty").type);
    }

    @Test
    void nbtTooDeepOrOfAWrongLengthIsRefused() throws IOException {
        Nbt.Compound root = new Nbt.Compound();
        Nbt.Compound inner = root;
        for (int i = 0; i < Nbt.MAX_DEPTH + 2; i++) {
            Nbt.Compound next = new Nbt.Compound();
            inner.put("a", Nbt.COMPOUND, next);
            inner = next;
        }
        byte[] deep = bytes(root);
        assertThrows(IOException.class, () -> read(deep));
        Nbt.Compound array = new Nbt.Compound();
        array.put("blocks", Nbt.BYTE_ARRAY, new byte[4]);
        byte[] wrong = bytes(array);
        // the length of the array, after its type (1), its name ("blocks": 2 + 6) and the root's (1 + 2)
        int at = 3 + 1 + 2 + 6;
        wrong[at] = (byte) 0xFF;
        assertThrows(IOException.class, () -> read(wrong));
        byte[] notCompound = {Nbt.STRING, 0, 0};
        assertThrows(IOException.class, () -> read(notCompound));
    }

    @Test
    void chunksWrittenAreReadBackAtTheirPlace() throws IOException {
        RegionFiles.Writer writer = new RegionFiles.Writer();
        writer.put(chunk(0, 0, true, false));
        writer.put(chunk(31, 31, true, false));
        writer.put(chunk(-1, -1, true, false));
        writer.put(chunk(-33, 40, false, false));
        assertEquals(4, writer.count());
        assertThrows(IOException.class, () -> writer.put(chunk(31, 31, true, false)));
    }

    @Test
    void aWorldIsReadBackChunkByChunk(@TempDir File folder) throws IOException {
        world(folder, chunk(0, 0, true, false), chunk(31, 31, true, true), chunk(-1, -1, true, false), chunk(-33, 40, false, false));
        File[] files = new File(folder, "region").listFiles();
        List<String> names = new ArrayList<>();
        for (File file : files) {
            names.add(file.getName());
            assertEquals(0, file.length() % RegionFiles.SECTOR);
        }
        names.sort(null);
        assertEquals(Arrays.asList("r.-1.-1.mca", "r.-2.1.mca", "r.0.0.mca"), names);
        List<RegionFiles.Stored> chunks = RegionFiles.read(folder);
        assertEquals(4, chunks.size());
        int withBlocks = 0;
        for (RegionFiles.Stored stored : chunks) {
            Nbt.Compound root = stored.parse();
            Nbt.Compound level = RegionFiles.level(root);
            assertEquals(stored.x, intOf(level, "xPos"));
            assertEquals(stored.z, intOf(level, "zPos"));
            assertArrayEquals(bytes(chunk(stored.x, stored.z, stored.x != -33, stored.x == 31)), bytes(root));
            withBlocks += RegionFiles.hasBlocks(root) ? 1 : 0;
        }
        assertEquals(3, withBlocks);
    }

    @Test
    void aChunkCompressedWithGzipIsReadToo() throws IOException {
        ByteArrayOutputStream zipped = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(zipped))) {
            Nbt.write(out, chunk(1, 2, true, false));
        }
        byte[] file = region(1 + 2 * 32, zipped.toByteArray(), RegionFiles.GZIP);
        List<RegionFiles.Stored> chunks = RegionFiles.readRegion(file, 0, 0, "r.0.0.mca");
        assertEquals(1, chunks.size());
        assertEquals(1, chunks.get(0).x);
        assertEquals(2, chunks.get(0).z);
        assertTrue(RegionFiles.hasBlocks(chunks.get(0).parse()));
    }

    /** A region file of one chunk at this index, its data compressed so. */
    private static byte[] region(int index, byte[] data, byte compression) throws IOException {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(file);
        int sectors = RegionFiles.sectors(data.length);
        for (int i = 0; i < 1024; i++) {
            out.writeInt(i == index ? (2 << 8) | sectors : 0);
        }
        out.write(new byte[RegionFiles.SECTOR]);
        out.writeInt(data.length + 1);
        out.writeByte(compression);
        out.write(data);
        out.write(new byte[sectors * RegionFiles.SECTOR - 5 - data.length]);
        return file.toByteArray();
    }

    @Test
    void aRegionFileThatLiesIsRefused() throws IOException {
        byte[] data = {1, 2, 3};
        byte[] unknown = region(0, data, (byte) 7);
        assertThrows(IOException.class, () -> RegionFiles.readRegion(unknown, 0, 0, "r.0.0.mca"));
        byte[] outside = region(0, data, RegionFiles.ZLIB);
        // the chunk said to start far after the end of the file
        outside[0] = 0x7F;
        assertThrows(IOException.class, () -> RegionFiles.readRegion(outside, 0, 0, "r.0.0.mca"));
        byte[] tooLong = region(0, data, RegionFiles.ZLIB);
        // its length said longer than its sector
        tooLong[2 * RegionFiles.SECTOR] = 0x10;
        assertThrows(IOException.class, () -> RegionFiles.readRegion(tooLong, 0, 0, "r.0.0.mca"));
        assertTrue(RegionFiles.readRegion(new byte[100], 0, 0, "r.0.0.mca").isEmpty());
    }

    @Test
    void aChunkThatInflatesWithoutEndIsRefused() throws IOException {
        Nbt.Compound root = new Nbt.Compound();
        List<Object> arrays = new ArrayList<>();
        for (int i = 0; i < RegionFiles.MAX_CHUNK / Nbt.MAX_ARRAY + 1; i++) {
            arrays.add(new byte[Nbt.MAX_ARRAY]);
        }
        root.put("bomb", Nbt.LIST, new Nbt.NbtList(Nbt.BYTE_ARRAY, arrays));
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(compressed))) {
            Nbt.write(out, root);
        }
        RegionFiles.Stored stored = new RegionFiles.Stored(0, 0, RegionFiles.ZLIB, compressed.toByteArray());
        assertThrows(IOException.class, stored::parse);
    }

    @Test
    void aMovedChunkTakesEverythingInItAlong() throws IOException {
        Nbt.Compound root = chunk(2, -3, true, false);
        RegionFiles.move(root, 10, -4);
        Nbt.Compound level = RegionFiles.level(root);
        assertEquals(12, intOf(level, "xPos"));
        assertEquals(-7, intOf(level, "zPos"));
        Nbt.Compound chest = (Nbt.Compound) level.list("TileEntities").items.get(0);
        assertEquals(12 * 16 + 3, intOf(chest, "x"));
        assertEquals(65, intOf(chest, "y"));
        assertEquals(-7 * 16 + 4, intOf(chest, "z"));
        Nbt.Compound tick = (Nbt.Compound) level.list("TileTicks").items.get(0);
        assertEquals(12 * 16 + 1, intOf(tick, "x"));
        assertEquals(-7 * 16 + 2, intOf(tick, "z"));
        List<Object> entities = level.list("Entities").items;
        Nbt.Compound frame = (Nbt.Compound) entities.get(0);
        assertEquals(Arrays.asList(12 * 16 + 5.5, 66.5, -7 * 16 + 0.03125), frame.list("Pos").items);
        assertEquals(12 * 16 + 5, intOf(frame, "TileX"));
        assertEquals(66, intOf(frame, "TileY"));
        assertEquals(-7 * 16, intOf(frame, "TileZ"));
        Nbt.Compound leash = ((Nbt.Compound) entities.get(1)).compound("Leash");
        assertEquals(12 * 16 + 9, intOf(leash, "X"));
        assertEquals(-7 * 16 + 10, intOf(leash, "Z"));
        Nbt.Compound chicken = ((Nbt.Compound) entities.get(2)).compound("Riding");
        assertEquals(Arrays.asList(12 * 16 + 12.5, 65.0, -7 * 16 + 12.5), chicken.list("Pos").items);
        Nbt.Compound arrow = (Nbt.Compound) entities.get(3);
        assertEquals((short) (12 * 16 + 2), arrow.get("xTile"));
        assertEquals((short) (-7 * 16 + 3), arrow.get("zTile"));
        Nbt.Compound placeless = new Nbt.Compound();
        placeless.put("Level", Nbt.COMPOUND, new Nbt.Compound());
        assertThrows(IOException.class, () -> RegionFiles.move(placeless, 1, 1));
    }

    @Test
    void theBedsAreTakenOutAndNothingElse() {
        Nbt.Compound root = chunk(0, 0, true, true);
        assertEquals(2, RegionFiles.clear(root, RegionFiles.BED_ID));
        Nbt.Compound section = (Nbt.Compound) RegionFiles.level(root).list("Sections").items.get(0);
        byte[] ids = (byte[]) section.get("Blocks");
        byte[] data = (byte[]) section.get("Data");
        assertEquals(1, ids[0]);
        assertEquals(0, ids[1]);
        assertEquals(0, ids[2]);
        assertEquals(0, data[0]);
        assertEquals(0, data[1]);
        assertTrue(RegionFiles.hasBlocks(root));
        assertEquals(0, RegionFiles.clear(root, RegionFiles.BED_ID));
        assertEquals(0, RegionFiles.clear(chunk(0, 0, false, false), RegionFiles.BED_ID));
    }

    @Test
    void aChunkWithoutSectionsOrOfAirHasNoBlock() {
        assertFalse(RegionFiles.hasBlocks(chunk(0, 0, false, false)));
        Nbt.Compound air = chunk(0, 0, true, false);
        Nbt.Compound section = (Nbt.Compound) RegionFiles.level(air).list("Sections").items.get(0);
        ((byte[]) section.get("Blocks"))[0] = 0;
        assertFalse(RegionFiles.hasBlocks(air));
        assertFalse(RegionFiles.hasBlocks(new Nbt.Compound()));
        assertNull(RegionFiles.level(new Nbt.Compound()));
    }

    @Test
    void aChunkTakesTheSectorsItsLengthNeeds() {
        assertEquals(1, RegionFiles.sectors(1));
        assertEquals(1, RegionFiles.sectors(RegionFiles.SECTOR - 5));
        assertEquals(2, RegionFiles.sectors(RegionFiles.SECTOR - 4));
    }

    @Test
    void aWorldWithoutRegionsHasNoChunk(@TempDir File folder) throws IOException {
        assertTrue(RegionFiles.read(folder).isEmpty());
        File region = new File(folder, "region");
        assertTrue(region.mkdirs());
        Files.write(new File(region, "notes.txt").toPath(), new byte[] {1});
        Files.write(new File(region, "r.0.0.mca").toPath(), new byte[0]);
        assertTrue(RegionFiles.read(folder).isEmpty());
    }
}
