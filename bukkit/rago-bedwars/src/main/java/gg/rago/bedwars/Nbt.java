package gg.rago.bedwars;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The NBT of Minecraft 1.8 (the format of its saves: the chunks of the region files), read into
 * plain values and written back as it was read, for {@link RegionFiles}: a compound is a
 * {@link Compound}, a list a {@link NbtList}, a byte a {@link Byte}, a short a {@link Short}, an int
 * an {@link Integer}, a long a {@link Long}, a float a {@link Float}, a double a {@link Double},
 * a byte array a {@code byte[]}, a string a {@link String} and an int array an {@code int[]}.
 * Nothing of the data runs: it is only numbers and names.
 */
final class Nbt {

    static final byte END = 0;
    static final byte BYTE = 1;
    static final byte SHORT = 2;
    static final byte INT = 3;
    static final byte LONG = 4;
    static final byte FLOAT = 5;
    static final byte DOUBLE = 6;
    static final byte BYTE_ARRAY = 7;
    static final byte STRING = 8;
    static final byte LIST = 9;
    static final byte COMPOUND = 10;
    static final byte INT_ARRAY = 11;
    /** Deeper than this, the data is refused: no chunk of a map nests so far. */
    static final int MAX_DEPTH = 512;
    /** A longer array is refused: a chunk's longest is 4096 bytes (the blocks of a section). */
    static final int MAX_ARRAY = 1 << 20;

    private Nbt() {
    }

    /** A compound tag: its named tags, in their order, each with its type. */
    static final class Compound {
        final Map<String, Object> values = new LinkedHashMap<>();
        final Map<String, Byte> types = new LinkedHashMap<>();

        Object get(String name) {
            return values.get(name);
        }

        Compound compound(String name) {
            Object value = values.get(name);
            return value instanceof Compound ? (Compound) value : null;
        }

        NbtList list(String name) {
            Object value = values.get(name);
            return value instanceof NbtList ? (NbtList) value : null;
        }

        /** The int (or byte or short) of this name, else the default. */
        int intOr(String name, int otherwise) {
            Object value = values.get(name);
            return value instanceof Integer || value instanceof Short || value instanceof Byte
                    ? ((Number) value).intValue() : otherwise;
        }

        void put(String name, byte type, Object value) {
            values.put(name, value);
            types.put(name, type);
        }

        void putInt(String name, int value) {
            put(name, INT, value);
        }

        void putDouble(String name, double value) {
            put(name, DOUBLE, value);
        }
    }

    /** A list tag: its items, all of one type. */
    static final class NbtList {
        final byte type;
        final List<Object> items;

        NbtList(byte type, List<Object> items) {
            this.type = type;
            this.items = items;
        }
    }

    /** The root compound of a stream (a chunk), and its name. */
    static Compound read(DataInput in) throws IOException {
        byte type = in.readByte();
        if (type != COMPOUND) {
            throw new IOException("NBT: a compound was expected at the root, not the type " + type);
        }
        in.readUTF();
        return (Compound) payload(in, COMPOUND, 0);
    }

    /** Writes a root compound, nameless (as Minecraft writes its chunks). */
    static void write(DataOutput out, Compound root) throws IOException {
        out.writeByte(COMPOUND);
        out.writeUTF("");
        write(out, COMPOUND, root);
    }

    private static Object payload(DataInput in, byte type, int depth) throws IOException {
        if (depth > MAX_DEPTH) {
            throw new IOException("NBT: nested too deep");
        }
        switch (type) {
            case BYTE:
                return in.readByte();
            case SHORT:
                return in.readShort();
            case INT:
                return in.readInt();
            case LONG:
                return in.readLong();
            case FLOAT:
                return in.readFloat();
            case DOUBLE:
                return in.readDouble();
            case BYTE_ARRAY: {
                byte[] bytes = new byte[length(in.readInt())];
                in.readFully(bytes);
                return bytes;
            }
            case STRING:
                return in.readUTF();
            case LIST: {
                byte itemType = in.readByte();
                int count = length(in.readInt());
                List<Object> items = new ArrayList<>(Math.min(count, 1024));
                for (int i = 0; i < count; i++) {
                    items.add(payload(in, itemType, depth + 1));
                }
                return new NbtList(itemType, items);
            }
            case COMPOUND: {
                Compound compound = new Compound();
                while (true) {
                    byte tag = in.readByte();
                    if (tag == END) {
                        return compound;
                    }
                    String name = in.readUTF();
                    compound.put(name, tag, payload(in, tag, depth + 1));
                }
            }
            case INT_ARRAY: {
                int[] ints = new int[length(in.readInt())];
                for (int i = 0; i < ints.length; i++) {
                    ints[i] = in.readInt();
                }
                return ints;
            }
            default:
                throw new IOException("NBT: unknown type " + type);
        }
    }

    private static int length(int length) throws IOException {
        if (length < 0 || length > MAX_ARRAY) {
            throw new IOException("NBT: a length of " + length);
        }
        return length;
    }

    private static void write(DataOutput out, byte type, Object value) throws IOException {
        switch (type) {
            case BYTE:
                out.writeByte((Byte) value);
                return;
            case SHORT:
                out.writeShort((Short) value);
                return;
            case INT:
                out.writeInt((Integer) value);
                return;
            case LONG:
                out.writeLong((Long) value);
                return;
            case FLOAT:
                out.writeFloat((Float) value);
                return;
            case DOUBLE:
                out.writeDouble((Double) value);
                return;
            case BYTE_ARRAY: {
                byte[] bytes = (byte[]) value;
                out.writeInt(bytes.length);
                out.write(bytes);
                return;
            }
            case STRING:
                out.writeUTF((String) value);
                return;
            case LIST: {
                NbtList list = (NbtList) value;
                // an empty list keeps its type, as Minecraft writes it (END for a list never filled)
                out.writeByte(list.type);
                out.writeInt(list.items.size());
                for (Object item : list.items) {
                    write(out, list.type, item);
                }
                return;
            }
            case COMPOUND: {
                Compound compound = (Compound) value;
                for (Map.Entry<String, Object> entry : compound.values.entrySet()) {
                    byte tag = compound.types.get(entry.getKey());
                    out.writeByte(tag);
                    out.writeUTF(entry.getKey());
                    write(out, tag, entry.getValue());
                }
                out.writeByte(END);
                return;
            }
            case INT_ARRAY: {
                int[] ints = (int[]) value;
                out.writeInt(ints.length);
                for (int i : ints) {
                    out.writeInt(i);
                }
                return;
            }
            default:
                throw new IOException("NBT: unknown type " + type);
        }
    }
}
