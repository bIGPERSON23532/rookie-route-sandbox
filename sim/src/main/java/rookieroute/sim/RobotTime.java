package rookieroute.sim;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Makes compiled code ask for robot time instead of the computer's: System.nanoTime(), System.currentTimeMillis() and
 * Thread.sleep() go to Clock. Only names in the class file's list of constants change, so lines and variables stay as they were.
 */
final class RobotTime {
    private static final String CLOCK = "rookieroute/libs/Clock";
    private static final Map<String, String> CHANGED = Map.of("nanoTime()J", "java/lang/System", "currentTimeMillis()J", "java/lang/System", "sleep(J)V", "java/lang/Thread");
    private RobotTime() {}

    static byte[] in(byte[] code) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(code));
            in.skipBytes(8);
            int count = in.readUnsignedShort();
            String[] texts = new String[count];
            int[] kinds = new int[count], first = new int[count], second = new int[count], at = new int[count];
            for (int i = 1; i < count; i++) {
                at[i] = code.length - in.available();
                kinds[i] = in.readUnsignedByte();
                switch (kinds[i]) {
                    case 1 -> texts[i] = in.readUTF();
                    case 3, 4 -> in.skipBytes(4);
                    case 5, 6 -> { in.skipBytes(8); i++; } // these take two places
                    case 7, 8, 16, 19, 20 -> first[i] = in.readUnsignedShort();
                    case 15 -> in.skipBytes(3);
                    default -> { first[i] = in.readUnsignedShort(); second[i] = in.readUnsignedShort(); }
                }
            }
            int end = code.length - in.available();
            byte[] next = null;
            for (int i = 1; i < count; i++) {
                if (kinds[i] != 10) continue;
                int method = second[i];
                String owner = CHANGED.get(texts[first[method]] + texts[second[method]]);
                if (owner == null || !owner.equals(texts[first[first[i]]])) continue;
                if (next == null) next = code.clone();
                next[at[i] + 1] = (byte) ((count + 1) >> 8); // the class added below
                next[at[i] + 2] = (byte) (count + 1);
            }
            if (next == null || count > 65000) return code;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(code.length + 64);
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(next, 0, 8);
            out.writeShort(count + 2);
            out.write(next, 10, end - 10);
            out.writeByte(1);
            out.writeUTF(CLOCK);
            out.writeByte(7);
            out.writeShort(count);
            out.write(next, end, next.length - end);
            return bytes.toByteArray();
        } catch (IOException cannotHappen) { return code; }
    }
}
