package rookieroute.logs;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LogTest {
    @TempDir Path folder;
    private LogFile read(String name, byte[] bytes) throws IOException { Path file = folder.resolve(name); Files.write(file, bytes); return LogFile.read(file); }
    private LogFile csv(String text) throws IOException { return read("a.csv", text.getBytes(StandardCharsets.UTF_8)); }

    private static LogFile.Recording run() {
        return new LogFile.Recording(new double[] {0, 0.1, 0.2}).pose("Robot/Pose", new double[] {1, 2, 0, 1.1, 2, 0.1, 1.2, 2, 0.2})
                .number("left_drive/power", new double[] {0, 0.5, 0.5}).text("Telemetry", new String[] {"a, \"b\"\nc", "a, \"b\"\nc", "d"});
    }
    @Test void whatIsSavedOpensAgain() throws IOException {
        for (String name : new String[] {"run.wpilog", "run.csv"}) {
            Path file = folder.resolve(name);
            run().save(file);
            LogFile log = LogFile.read(file);
            assertEquals(0.2, log.seconds(), 1e-6);
            assertEquals(1.1, log.column("Robot/Pose/x").valueAt(0.15), 1e-6);
            assertEquals(0.5, log.column("left_drive/power").valueAt(0.2));
            assertEquals("a, \"b\"\nc", log.column("Telemetry").textAt(0.1));
            assertEquals("d", log.column("Telemetry").textAt(9));
            LogFile.Reading r = log.guess();
            assertEquals(new LogFile.Reading("Robot/Pose/x", "Robot/Pose/y", "Robot/Pose/heading", 1, false, 0, false), r);
            assertFalse(log.wasCut());
        }
    }
    /** The two examples from WPILib's own description of the format. */
    @Test void theOfficialExampleIsRead() throws IOException {
        LogFile log = read("x.wpilog", HexFormat.of().parseHex("5750494c4f47000100000000" + "20001a40420f" + "0001000000" + "0400000074657374" + "05000000696e743634" + "00000000" + "20010840420f0300000000000000"));
        assertEquals(3, log.column("test").valueAt(0));
    }
    @Test void aFileThatWasCutOffStillOpens() throws IOException {
        Path file = folder.resolve("run.wpilog");
        run().save(file);
        byte[] all = Files.readAllBytes(file);
        LogFile log = read("cut.wpilog", Arrays.copyOf(all, all.length - 30));
        assertTrue(log.wasCut());
        assertEquals(1, log.column("Robot/Pose/x").valueAt(0));
    }
    @Test void bothKindsOfRlogAreRead() throws IOException {
        for (int version = 1; version <= 2; version++) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.write(version);
            out.write(0); out.writeDouble(5);
            out.write(1); out.writeShort(7); out.writeUTF("/Drive/Pose");
            if (version == 2) out.writeUTF("double[]");
            for (int i = 0; i < 2; i++) {
                out.write(0); out.writeDouble(5 + i);
                out.write(2); out.writeShort(7);
                if (version == 2) out.writeShort(24); else { out.write(6); out.writeShort(3); }
                out.writeDouble(-20 + i); out.writeDouble(40); out.writeDouble(90);
            }
            LogFile log = read("x.rlog", bytes.toByteArray());
            assertEquals(-19, log.column("Drive/Pose[0]").valueAt(1));
            LogFile.Reading r = log.guess();
            assertEquals(new LogFile.Reading("Drive/Pose[0]", "Drive/Pose[1]", "Drive/Pose[2]", 0.0254, true, 0, true), r);
            double[] at = log.placeAt(r, 0, 3.6);
            assertArrayEquals(new double[] {1.8 - 20 * 0.0254, 1.8 + 40 * 0.0254, Math.PI / 2}, at, 1e-9);
        }
    }
    @Test void tablesAreRead() throws IOException {
        LogFile log = csv("time (ms),x,y,heading,state\n1000,72,10,350,Driving\n1100,74,10,10,Driving\n");
        LogFile.Reading r = log.guess();
        assertEquals("x", r.x());
        assertTrue(r.degrees() && !r.fromMiddle());
        assertEquals(0, Math.sin(log.placeAt(r, 0.05, 3.6)[2]), 1e-6); // from 350 to 10 degrees goes through 0
        assertEquals(0.1, log.firstMove(r), 1e-9);
        assertEquals("Driving", log.column("state").textAt(0));
        LogFile list = csv("Timestamp,Key,Value\n0,Arm,true\n1,Arm,false\n1,List,[1; 2]\n");
        assertEquals(1, list.column("Arm").valueAt(0.5));
        assertEquals(2, list.column("List[1]").valueAt(1));
        assertEquals(1.5, csv("t;a\n0;1,5\n").column("a").valueAt(0));
        LogFile late = csv("t,a\n2,20\n1,10\n");
        assertEquals(10, late.column("a").valueAt(0));
    }
    @Test void otherFilesSayWhatIsWrong() {
        assertThrows(IOException.class, () -> csv("hello"));
        assertThrows(IOException.class, () -> csv("1,2\n3,4\n"));
        assertThrows(IOException.class, () -> read("e.rlog", new byte[0]));
        assertThrows(IOException.class, () -> read("e.rlog", new byte[] {9, 9, 9}));
    }
}
