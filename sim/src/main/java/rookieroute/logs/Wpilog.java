package rookieroute.logs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** WPILib's data log, version 1.0: small records, each with the number of its entry, its size and a time in microseconds. */
final class Wpilog {
    private Wpilog() {}
    private record Entry(String name, String type) {}

    static void read(byte[] bytes, LogFile.Builder found) throws IOException {
        ByteBuffer in = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (in.getShort(6) != 0x0100) throw new IOException("This WPILOG file is a newer version than the app knows");
        Map<Integer, Entry> entries = new HashMap<>();
        long at = 12L + (in.getInt(8) & 0xFFFFFFFFL);
        while (at < bytes.length) {
            int bits = bytes[(int) at], ids = (bits & 3) + 1, sizes = (bits >> 2 & 3) + 1, times = (bits >> 4 & 7) + 1;
            long data = at + 1 + ids + sizes + times;
            if (data > bytes.length) break;
            int id = (int) number(bytes, (int) at + 1, ids);
            long size = number(bytes, (int) at + 1 + ids, sizes);
            double time = number(bytes, (int) at + 1 + ids + sizes, times) / 1e6;
            if (size < 0 || data + size > bytes.length) break;
            try {
                ByteBuffer value = in.slice((int) data, (int) size).order(ByteOrder.LITTLE_ENDIAN);
                if (id != 0) { Entry entry = entries.get(id); if (entry != null) Values.read(entry.name, entry.type, time, value, found); }
                else if (size > 0 && value.get() == 0) { int started = value.getInt(); entries.put(started, new Entry(text(value), text(value))); }
            } catch (RuntimeException broken) { found.cut = true; } // one broken record doesn't matter to the next one
            at = data + size;
        }
        if (at != bytes.length) found.cut = true;
    }
    private static long number(byte[] bytes, int at, int length) { long n = 0; for (int i = length - 1; i >= 0; i--) n = n << 8 | bytes[at + i] & 0xFF; return n; }
    private static String text(ByteBuffer in) { byte[] text = new byte[in.getInt()]; in.get(text); return new String(text, StandardCharsets.UTF_8); }

    /* ---- Writing ---- */

    static byte[] write(LogFile.Recording run) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(new byte[] {'W', 'P', 'I', 'L', 'O', 'G', 0, 1, 0, 0, 0, 0});
        int next = 1;
        if (!run.poses.isEmpty()) { // programs that read the file learn from these what a pose is made of
            next = schema(out, next, "Translation2d", "double x;double y");
            next = schema(out, next, "Rotation2d", "double value");
            next = schema(out, next, "Pose2d", "Translation2d translation;Rotation2d rotation");
        }
        Map<String, Integer> ids = new HashMap<>();
        for (String name : LogFile.names(run.poses)) { ids.put(name, next); start(out, next++, name, "struct:Pose2d"); }
        for (String name : LogFile.names(run.numbers)) { ids.put(name, next); start(out, next++, name, "double"); }
        for (String name : LogFile.names(run.texts)) { ids.put(name, next); start(out, next++, name, "string"); }
        for (int i = 0; i < run.times.length; i++) {
            long time = Math.round(run.times[i] * 1e6);
            for (Map.Entry<String, double[]> e : run.poses.entrySet()) { ByteBuffer pose = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN); for (int n = 0; n < 3; n++) pose.putDouble(e.getValue()[i * 3 + n]); record(out, ids.get(e.getKey()), time, pose.array()); }
            for (Map.Entry<String, double[]> e : run.numbers.entrySet()) if (i == 0 || e.getValue()[i] != e.getValue()[i - 1]) record(out, ids.get(e.getKey()), time, ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putDouble(e.getValue()[i]).array());
            for (Map.Entry<String, String[]> e : run.texts.entrySet()) if (i == 0 || !e.getValue()[i].equals(e.getValue()[i - 1])) record(out, ids.get(e.getKey()), time, e.getValue()[i].getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }
    private static int schema(ByteArrayOutputStream out, int id, String type, String parts) { start(out, id, "/.schema/struct:" + type, "structschema"); record(out, id, 0, parts.getBytes(StandardCharsets.UTF_8)); return id + 1; }
    private static void start(ByteArrayOutputStream out, int id, String name, String type) {
        byte[] n = name.getBytes(StandardCharsets.UTF_8), t = type.getBytes(StandardCharsets.UTF_8);
        record(out, 0, 0, ByteBuffer.allocate(17 + n.length + t.length).order(ByteOrder.LITTLE_ENDIAN).put((byte) 0).putInt(id).putInt(n.length).put(n).putInt(t.length).put(t).putInt(0).array());
    }
    private static void record(ByteArrayOutputStream out, int id, long time, byte[] data) {
        out.writeBytes(ByteBuffer.allocate(17).order(ByteOrder.LITTLE_ENDIAN).put((byte) 0x7F).putInt(id).putInt(data.length).putLong(time).array());
        out.writeBytes(data);
    }
}
