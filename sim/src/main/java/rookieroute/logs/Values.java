package rookieroute.logs;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** One value of a WPILOG or RLOG file. Both use the same names for what a value is. */
final class Values {
    private Values() {}

    static void read(String name, String type, double time, ByteBuffer in, LogFile.Builder found) {
        int size = in.remaining();
        switch (type) {
            case "boolean" -> found.number(name, time, in.get() != 0 ? 1 : 0);
            case "int64", "int" -> found.number(name, time, in.getLong());
            case "float" -> found.number(name, time, in.getFloat());
            case "double" -> found.number(name, time, in.getDouble());
            case "string", "json" -> found.text(name, time, text(in, size));
            case "boolean[]" -> { double[] all = new double[size]; for (int i = 0; i < size; i++) all[i] = in.get() != 0 ? 1 : 0; found.numbers(name, time, all); }
            case "int64[]", "int[]" -> { double[] all = new double[size / 8]; for (int i = 0; i < all.length; i++) all[i] = in.getLong(); found.numbers(name, time, all); }
            case "float[]" -> { double[] all = new double[size / 4]; for (int i = 0; i < all.length; i++) all[i] = in.getFloat(); found.numbers(name, time, all); }
            case "double[]" -> { double[] all = new double[size / 8]; for (int i = 0; i < all.length; i++) all[i] = in.getDouble(); found.numbers(name, time, all); }
            case "string[]" -> { int count = in.getInt(); StringBuilder all = new StringBuilder(); for (int i = 0; i < count; i++) all.append(i == 0 ? "" : "\n").append(text(in, in.getInt())); found.text(name, time, all.toString()); }
            case "struct:Pose2d" -> { in.order(java.nio.ByteOrder.LITTLE_ENDIAN); part(name, "x", time, in, found); part(name, "y", time, in, found); part(name, "heading", time, in, found); }
            case "struct:Translation2d" -> { in.order(java.nio.ByteOrder.LITTLE_ENDIAN); part(name, "x", time, in, found); part(name, "y", time, in, found); }
            case "struct:Rotation2d" -> { in.order(java.nio.ByteOrder.LITTLE_ENDIAN); part(name, "heading", time, in, found); }
            case "struct:Pose3d" -> {
                in.order(java.nio.ByteOrder.LITTLE_ENDIAN);
                part(name, "x", time, in, found);
                part(name, "y", time, in, found);
                part(name, "z", time, in, found);
                double w = in.getDouble(), x = in.getDouble(), y = in.getDouble(), z = in.getDouble();
                found.number(name + "/heading", time, Math.atan2(2 * (w * z + x * y), 1 - 2 * (y * y + z * z)));
            }
            case "struct:ChassisSpeeds" -> { in.order(java.nio.ByteOrder.LITTLE_ENDIAN); part(name, "vx", time, in, found); part(name, "vy", time, in, found); part(name, "omega", time, in, found); }
            default -> { } // something only the program that wrote it understands
        }
    }
    private static void part(String name, String part, double time, ByteBuffer in, LogFile.Builder found) { found.number(name + "/" + part, time, in.getDouble()); }
    static String text(ByteBuffer in, int length) { byte[] text = new byte[length]; in.get(text); return new String(text, StandardCharsets.UTF_8); }
}
