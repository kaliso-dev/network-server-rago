package gg.rago.bedwars;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * The region files of a world of Minecraft 1.8 (region/r.X.Z.mca, the Anvil format: 32 by 32
 * chunks each, a chunk being its NBT compressed), read and written away from the server, for the
 * maps of the Battle Royale ({@link BattleRoyaleMaps}): the chunks of several maps are moved side
 * by side into the files of one world, before the server loads it. A map is a world from elsewhere:
 * its files are only read as data (sizes checked, nothing of it runs), and one that does not read
 * stops the whole world. Away from the main thread.
 */
final class RegionFiles {

    static final int SECTOR = 4096;
    /** A chunk takes 255 sectors at most (one byte counts them in the header of its file). */
    static final int MAX_SECTORS = 255;
    /** A chunk that reads longer than this is refused: a chunk of a map holds a few hundred KB. */
    static final int MAX_CHUNK = 8 << 20;
    /** More region files than this in one world are refused: a map of 512 by 512 blocks has 4. */
    static final int MAX_FILES = 1024;
    static final byte GZIP = 1;
    static final byte ZLIB = 2;
    /** The id of the bed block in 1.8 (Material.BED_BLOCK). */
    static final int BED_ID = 26;
    private static final Pattern NAME = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    private RegionFiles() {
    }

    /** A chunk as its region file keeps it: its place (in chunks) and its NBT, compressed as it was. */
    static final class Stored {
        final int x;
        final int z;
        final byte compression;
        final byte[] data;

        Stored(int x, int z, byte compression, byte[] data) {
            this.x = x;
            this.z = z;
            this.compression = compression;
            this.data = data;
        }

        /** Its NBT. */
        Nbt.Compound parse() throws IOException {
            InputStream raw = new ByteArrayInputStream(data);
            InputStream inflated = compression == GZIP ? new GZIPInputStream(raw) : new InflaterInputStream(raw);
            try (DataInputStream in = new DataInputStream(new Capped(inflated, MAX_CHUNK))) {
                return Nbt.read(in);
            }
        }
    }

    /** The chunks of the world's region files, none but those stored. */
    static List<Stored> read(File world) throws IOException {
        File[] files = new File(world, "region").listFiles();
        List<Stored> chunks = new ArrayList<>();
        if (files == null) {
            return chunks;
        }
        int count = 0;
        for (File file : files) {
            Matcher name = NAME.matcher(file.getName());
            if (!file.isFile() || !name.matches()) {
                continue;
            }
            if (++count > MAX_FILES) {
                throw new IOException(world + ": more than " + MAX_FILES + " region files");
            }
            chunks.addAll(readRegion(Files.readAllBytes(file.toPath()), Integer.parseInt(name.group(1)),
                    Integer.parseInt(name.group(2)), file.getName()));
        }
        return chunks;
    }

    /** The chunks of one region file, whose bytes are these. */
    static List<Stored> readRegion(byte[] file, int regionX, int regionZ, String name) throws IOException {
        List<Stored> chunks = new ArrayList<>();
        if (file.length < 2 * SECTOR) {
            // a file the server created and never filled: no chunk
            return chunks;
        }
        DataInputStream header = new DataInputStream(new ByteArrayInputStream(file, 0, SECTOR));
        for (int index = 0; index < 1024; index++) {
            int location = header.readInt();
            if (location == 0) {
                continue;
            }
            long start = (long) (location >>> 8) * SECTOR;
            int sectors = location & 0xFF;
            if (start < 2 * SECTOR || sectors == 0 || start + 5 > file.length) {
                throw new IOException(name + ": chunk " + index + " out of the file");
            }
            int at = (int) start;
            int length = ((file[at] & 0xFF) << 24) | ((file[at + 1] & 0xFF) << 16) | ((file[at + 2] & 0xFF) << 8)
                    | (file[at + 3] & 0xFF);
            if (length < 1 || length > sectors * SECTOR || at + 4L + length > file.length) {
                throw new IOException(name + ": chunk " + index + " of a wrong length (" + length + ")");
            }
            byte compression = file[at + 4];
            if (compression != GZIP && compression != ZLIB) {
                throw new IOException(name + ": chunk " + index + " compressed in an unknown way (" + compression + ")");
            }
            byte[] data = new byte[length - 1];
            System.arraycopy(file, at + 5, data, 0, length - 1);
            chunks.add(new Stored(regionX * 32 + (index & 31), regionZ * 32 + (index >> 5), compression, data));
        }
        return chunks;
    }

    /** The level of a chunk (its compound "Level"), or null for a chunk that has none. */
    static Nbt.Compound level(Nbt.Compound root) {
        return root.compound("Level");
    }

    /** True if a block of the chunk is not air. */
    static boolean hasBlocks(Nbt.Compound root) {
        Nbt.Compound level = level(root);
        Nbt.NbtList sections = level == null ? null : level.list("Sections");
        if (sections == null) {
            return false;
        }
        for (Object item : sections.items) {
            if (!(item instanceof Nbt.Compound)) {
                continue;
            }
            Nbt.Compound section = (Nbt.Compound) item;
            if (anyBut0(section.get("Blocks")) || anyBut0(section.get("Add"))) {
                return true;
            }
        }
        return false;
    }

    private static boolean anyBut0(Object array) {
        if (array instanceof byte[]) {
            for (byte b : (byte[]) array) {
                if (b != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Turns the blocks of this id into air in the chunk (their data to 0); returns how many. Only
     * ids under 256 (no Add): those of 1.8.
     */
    static int clear(Nbt.Compound root, int id) {
        Nbt.Compound level = level(root);
        Nbt.NbtList sections = level == null ? null : level.list("Sections");
        if (sections == null) {
            return 0;
        }
        int cleared = 0;
        for (Object item : sections.items) {
            if (!(item instanceof Nbt.Compound)) {
                continue;
            }
            Nbt.Compound section = (Nbt.Compound) item;
            Object blocks = section.get("Blocks");
            Object add = section.get("Add");
            Object data = section.get("Data");
            if (!(blocks instanceof byte[]) || ((byte[]) blocks).length != 4096) {
                continue;
            }
            byte[] ids = (byte[]) blocks;
            byte[] high = add instanceof byte[] && ((byte[]) add).length == 2048 ? (byte[]) add : null;
            byte[] nibbles = data instanceof byte[] && ((byte[]) data).length == 2048 ? (byte[]) data : null;
            for (int i = 0; i < 4096; i++) {
                if ((ids[i] & 0xFF) != id || (high != null && nibble(high, i) != 0)) {
                    continue;
                }
                ids[i] = 0;
                if (nibbles != null) {
                    nibbles[i >> 1] &= (i & 1) == 0 ? 0xF0 : 0x0F;
                }
                cleared++;
            }
        }
        return cleared;
    }

    private static int nibble(byte[] nibbles, int index) {
        return (nibbles[index >> 1] >> ((index & 1) * 4)) & 0xF;
    }

    /**
     * Moves the chunk so many chunks east (dx) and south (dz): its place, and the place of what is
     * in it, its block entities (chests, signs...), its block updates to come and its entities
     * (item frames, paintings, armour stands, and what they ride or are leashed to).
     */
    static void move(Nbt.Compound root, int dx, int dz) throws IOException {
        Nbt.Compound level = level(root);
        if (level == null || !(level.get("xPos") instanceof Integer) || !(level.get("zPos") instanceof Integer)) {
            throw new IOException("a chunk without its place (Level.xPos, Level.zPos)");
        }
        level.putInt("xPos", (Integer) level.get("xPos") + dx);
        level.putInt("zPos", (Integer) level.get("zPos") + dz);
        int bx = dx * 16;
        int bz = dz * 16;
        for (Nbt.Compound tile : compounds(level.list("TileEntities"))) {
            shift(tile, "x", bx);
            shift(tile, "z", bz);
        }
        for (Nbt.Compound tick : compounds(level.list("TileTicks"))) {
            shift(tick, "x", bx);
            shift(tick, "z", bz);
        }
        for (Nbt.Compound entity : compounds(level.list("Entities"))) {
            moveEntity(entity, bx, bz, 0);
        }
    }

    private static void moveEntity(Nbt.Compound entity, int bx, int bz, int depth) {
        Nbt.NbtList pos = entity.list("Pos");
        if (pos != null && pos.type == Nbt.DOUBLE && pos.items.size() == 3) {
            pos.items.set(0, (Double) pos.items.get(0) + bx);
            pos.items.set(2, (Double) pos.items.get(2) + bz);
        }
        // the block an item frame or a painting hangs on, the block an arrow is stuck in
        shift(entity, "TileX", bx);
        shift(entity, "TileZ", bz);
        shift(entity, "xTile", bx);
        shift(entity, "zTile", bz);
        Nbt.Compound leash = entity.compound("Leash");
        if (leash != null) {
            shift(leash, "X", bx);
            shift(leash, "Z", bz);
        }
        Nbt.Compound riding = entity.compound("Riding");
        if (riding != null && depth < 16) {
            moveEntity(riding, bx, bz, depth + 1);
        }
    }

    /** Adds this to the number of this name, an int or a short (as it was). */
    private static void shift(Nbt.Compound compound, String name, int by) {
        Object value = compound.get(name);
        if (value instanceof Integer) {
            compound.putInt(name, (Integer) value + by);
        } else if (value instanceof Short) {
            compound.put(name, Nbt.SHORT, (short) ((Short) value + by));
        }
    }

    private static List<Nbt.Compound> compounds(Nbt.NbtList list) {
        List<Nbt.Compound> compounds = new ArrayList<>();
        if (list != null) {
            for (Object item : list.items) {
                if (item instanceof Nbt.Compound) {
                    compounds.add((Nbt.Compound) item);
                }
            }
        }
        return compounds;
    }

    /**
     * The chunks of a new world, gathered (compressed with zlib as they come) and then written into
     * its region folder. Two chunks at the same place are refused.
     */
    static final class Writer {
        /** By region (x, z), the compressed chunks of its 1024 places. */
        private final Map<Long, byte[][]> regions = new TreeMap<>();
        private int count;

        /** Adds the chunk at its place (Level.xPos, Level.zPos). */
        void put(Nbt.Compound root) throws IOException {
            Nbt.Compound level = level(root);
            if (level == null || !(level.get("xPos") instanceof Integer) || !(level.get("zPos") instanceof Integer)) {
                throw new IOException("a chunk without its place (Level.xPos, Level.zPos)");
            }
            int x = (Integer) level.get("xPos");
            int z = (Integer) level.get("zPos");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(bytes))) {
                Nbt.write(out, root);
            }
            byte[] data = bytes.toByteArray();
            if (sectors(data.length) > MAX_SECTORS) {
                throw new IOException("the chunk " + x + ", " + z + " is too big for a region file");
            }
            byte[][] region = regions.computeIfAbsent(key(x >> 5, z >> 5), k -> new byte[1024][]);
            int index = (x & 31) + (z & 31) * 32;
            if (region[index] != null) {
                throw new IOException("two chunks at " + x + ", " + z);
            }
            region[index] = data;
            count++;
        }

        /** How many chunks it has. */
        int count() {
            return count;
        }

        /** Writes the region files into this folder (created if needed). */
        void write(File regionFolder) throws IOException {
            if (!regionFolder.isDirectory() && !regionFolder.mkdirs()) {
                throw new IOException("cannot create " + regionFolder);
            }
            int now = (int) (System.currentTimeMillis() / 1000L);
            for (Map.Entry<Long, byte[][]> region : regions.entrySet()) {
                int rx = (int) (region.getKey() >> 32);
                int rz = (int) (long) region.getKey();
                Files.write(new File(regionFolder, "r." + rx + "." + rz + ".mca").toPath(), file(region.getValue(), now));
            }
        }

        /** The bytes of a region file holding these compressed chunks (null: none at that place). */
        static byte[] file(byte[][] chunks, int timestamp) throws IOException {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            int[] locations = new int[1024];
            int sector = 2;
            for (int index = 0; index < 1024; index++) {
                byte[] data = chunks[index];
                if (data == null) {
                    continue;
                }
                int sectors = sectors(data.length);
                locations[index] = (sector << 8) | sectors;
                DataOutputStream out = new DataOutputStream(body);
                out.writeInt(data.length + 1);
                out.writeByte(ZLIB);
                out.write(data);
                // the chunk fills its sectors
                out.write(new byte[sectors * SECTOR - 5 - data.length]);
                sector += sectors;
            }
            ByteArrayOutputStream file = new ByteArrayOutputStream(2 * SECTOR + body.size());
            DataOutputStream out = new DataOutputStream(file);
            for (int location : locations) {
                out.writeInt(location);
            }
            for (int location : locations) {
                out.writeInt(location == 0 ? 0 : timestamp);
            }
            body.writeTo(file);
            return file.toByteArray();
        }

        private static long key(int rx, int rz) {
            return ((long) rx << 32) | (rz & 0xFFFFFFFFL);
        }
    }

    /** The sectors a chunk of so many compressed bytes takes, with its 5 bytes ahead (length and compression). */
    static int sectors(int compressed) {
        return (compressed + 5 + SECTOR - 1) / SECTOR;
    }

    /** A stream that refuses to give more than so many bytes: a chunk inflated without end. */
    private static final class Capped extends FilterInputStream {
        private long left;

        Capped(InputStream in, long cap) {
            super(in);
            this.left = cap;
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0 && --left < 0) {
                throw new IOException("a chunk longer than " + MAX_CHUNK + " bytes");
            }
            return b;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int read = super.read(buffer, offset, length);
            if (read > 0) {
                left -= read;
                if (left < 0) {
                    throw new IOException("a chunk longer than " + MAX_CHUNK + " bytes");
                }
            }
            return read;
        }
    }
}
