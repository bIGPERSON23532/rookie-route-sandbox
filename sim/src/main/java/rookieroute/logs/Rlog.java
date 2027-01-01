package rookieroute.logs;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** AdvantageKit's log, versions 1 and 2: a time, then everything that changed at that time. Numbers start with their largest byte. */
final class Rlog {
    private Rlog() {}
    private record Key(String name, String type) {}

    static void read(byte[] bytes, LogFile.Builder found) throws IOException {
        int version = bytes[0];
        if (version != 1 && version != 2) throw new IOException("This RLOG file is a version the app doesn't know");
        ByteBuffer in = ByteBuffer.wrap(bytes);
        in.position(1);
        Map<Short, Key> keys = new HashMap<>();
        double time = 0;
        try {
            while (in.hasRemaining()) {
                switch (in.get()) {
                    case 0 -> time = Math.max(0, in.getDouble());
                    case 1 -> { short id = in.getShort(); String name = text(in); keys.put(id, new Key(name.startsWith("/") ? name.substring(1) : name, version == 2 ? text(in) : "")); }
                    case 2 -> {
                        Key key = keys.get(in.getShort());
                        if (version == 1) { old(key, time, in, found); break; }
                        int size = in.getShort() & 0xFFFF;
                        ByteBuffer value = in.slice(in.position(), size).order(ByteOrder.BIG_ENDIAN);
                        in.position(in.position() + size);
                        if (key != null) try { Values.read(key.name, key.type, time, value, found); } catch (RuntimeException broken) { found.cut = true; }
                    }
                    default -> { found.cut = true; return; }
                }
            }
        } catch (RuntimeException ended) { found.cut = true; } // the robot was switched off while it wrote
    }
    private static String text(ByteBuffer in) { byte[] text = new byte[in.getShort() & 0xFFFF]; in.get(text); return new String(text, StandardCharsets.UTF_8); }

    private static void old(Key key, double time, ByteBuffer in, LogFile.Builder found) {
        String name = key == null ? "?" : key.name;
        int type = in.get();
        switch (type) {
            case 0 -> { }
            case 1 -> found.number(name, time, in.get() != 0 ? 1 : 0);
            case 9 -> found.number(name, time, in.get());
            case 3 -> found.number(name, time, in.getInt());
            case 5 -> found.number(name, time, in.getDouble());
            case 7 -> found.text(name, time, text(in));
            case 2, 10, 4, 6 -> {
                double[] all = new double[in.getShort() & 0xFFFF];
                for (int i = 0; i < all.length; i++) all[i] = type == 4 ? in.getInt() : type == 6 ? in.getDouble() : in.get();
                found.numbers(name, time, all);
            }
            case 8 -> { int count = in.getShort() & 0xFFFF; StringBuilder all = new StringBuilder(); for (int i = 0; i < count; i++) all.append(i == 0 ? "" : "\n").append(text(in)); found.text(name, time, all.toString()); }
            default -> throw new IllegalArgumentException();
        }
    }
}
