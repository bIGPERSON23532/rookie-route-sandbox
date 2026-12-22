package rookieroute.sim;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** The messages between the app and the process that runs student code. */
final class Wire {
    static final byte READY = 'R', POWER = 'P', TARGET = 'G', BRAKE = 'B', SERVO = 'S', SPIN = 'C', VELOCITY = 'V', RESET = 'Z', TELEMETRY = 'T', PAUSE = 'W', END = 'E';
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

    static byte[] readBytes(DataInputStream in) throws IOException {
        byte[] bytes = new byte[in.readInt()];
        in.readFully(bytes);
        return bytes;
    }
}
