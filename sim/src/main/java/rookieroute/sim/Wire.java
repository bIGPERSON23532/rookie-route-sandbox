package rookieroute.sim;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The messages between the app and the process that runs student code. */
final class Wire {
    static final byte READY = 'R', POWER = 'P', TARGET = 'G', BRAKE = 'B', SERVO = 'S', SPIN = 'C', VELOCITY = 'V', PICTURE = 'M', RESET = 'Z', FRAME = 'F', TELEMETRY = 'T', PAUSE = 'W', END = 'E', PINPOINT = 'I', RUMBLE = 'U', GRAPH = 'H', DRAW = 'D', PATH = 'Q', TUNABLE = 'N';
    private static final int MOST_TEXT = 20_000;

    private Wire() {}

    static void writeText(DataOutputStream out, String text) throws IOException {
        byte[] bytes = (text.length() > MOST_TEXT ? text.substring(0, MOST_TEXT) : text).getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    static String readText(DataInputStream in) throws IOException {
        return new String(readBytes(in), StandardCharsets.UTF_8);
    }

    /** Texts, numbers and booleans. Anything else can't leave the program that made it, and is left out. */
    static void writeValues(DataOutputStream out, Map<String, Object> values) throws IOException {
        Map<String, Object> plain = new LinkedHashMap<>();
        values.forEach((name, value) -> { if (name != null && (value instanceof String || value instanceof Boolean || value instanceof Integer || value instanceof Long || value instanceof Float || value instanceof Double)) plain.put(name, value); });
        out.writeInt(plain.size());
        for (Map.Entry<String, Object> each : plain.entrySet()) {
            writeText(out, each.getKey());
            writeText(out, each.getValue().getClass().getSimpleName());
            writeText(out, each.getValue().toString());
        }
    }

    static Map<String, Object> readValues(DataInputStream in) throws IOException {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int left = in.readInt(); left > 0; left--) {
            String name = readText(in), type = readText(in), text = readText(in);
            values.put(name, switch (type) {
                case "Boolean" -> Boolean.valueOf(text);
                case "Integer" -> Integer.valueOf(text);
                case "Long" -> Long.valueOf(text);
                case "Float" -> Float.valueOf(text);
                case "Double" -> Double.valueOf(text);
                default -> text;
            });
        }
        return values;
    }

    static byte[] readBytes(DataInputStream in) throws IOException {
        byte[] bytes = new byte[in.readInt()];
        in.readFully(bytes);
        return bytes;
    }
}
