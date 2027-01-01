package rookieroute.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rookieroute.app.History.Why;

class HistoryTest {
    @TempDir Path folder;
    private static final long MINUTE = 60_000;

    private static List<String> list(History history) throws IOException { return history.versions().stream().map(v -> v.time() + " " + v.why()).toList(); }
    private static Map<String, String> code(String text) { return Map.of("A.java", text); }

    @Test void versionsComeBackAndTheSameCodeIsKeptOnce() throws IOException {
        History history = new History(folder);
        Map<String, String> two = Map.of("A.java", "class A { } // ü\n", "B.java", "");
        history.keep(two, Why.OPENED, 1000);
        history.keep(two, Why.LEFT, 2000);
        history = new History(folder);
        history.keep(two, Why.OPENED, 3000);
        assertEquals(List.of("1000 OPENED"), list(history));
        assertEquals(two, history.read(history.versions().get(0)));
        history.keep(two, Why.SENT, 4000);
        assertEquals(List.of("4000 SENT"), list(history), "running on the robot is worth more");
        history.keep(code("b"), Why.WORKED, 50); // the computer's clock was put back
        assertEquals(List.of("4001 WORKED", "4000 SENT"), list(history));
    }

    @Test void aVersionIsKeptEveryFewMinutesOfWork() throws IOException {
        History history = new History(folder);
        history.keep(code("start"), Why.OPENED, MINUTE);
        history.changed(code("a"), 60 * MINUTE); // an hour later, but only just begun
        history.changed(code("ab"), 64 * MINUTE);
        assertEquals(1, history.versions().size());
        history.changed(code("abc"), 65 * MINUTE);
        assertEquals(2, history.versions().size());
        history.changed(code("abcd"), 66 * MINUTE);
        history.changed(code("abc"), 67 * MINUTE);
        history.changed(code("abcde"), 72 * MINUTE);
        assertEquals(2, history.versions().size(), "it was back to the kept code in between");
    }

    @Test void theOldestGoButWhatRanStaysLongest() throws IOException {
        History history = new History(folder);
        history.keep(code("ran"), Why.SENT, 1);
        for (int i = 2; i <= History.MOST + 3; i++) history.keep(code("" + i), Why.WORKED, i);
        List<String> all = list(history);
        assertEquals(History.MOST, all.size());
        assertEquals("1 SENT", all.get(all.size() - 1));
        assertEquals("5 WORKED", all.get(all.size() - 2));
        assertEquals((History.MOST + 3) + " WORKED", all.get(0));
    }

    @Test void damagedAndMadeUpFilesDoNoHarm() throws IOException {
        Path versions = Files.createDirectories(folder.resolve(History.FOLDER));
        Files.writeString(versions.resolve("5-SENT.zip"), "not a zip");
        Files.writeString(versions.resolve("6-NONSENSE.zip"), "");
        Files.writeString(versions.resolve("holiday.zip"), "");
        try (OutputStream out = Files.newOutputStream(versions.resolve("4-SENT.zip")); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String name : new String[] {"../Out.java", "C:\\Out.java", "a/Out.java", "In.java", "run.bat"}) { zip.putNextEntry(new ZipEntry(name)); zip.write('x'); }
        }
        History history = new History(folder);
        assertEquals(List.of("5 SENT", "4 SENT"), list(history));
        assertThrows(IOException.class, () -> history.read(history.versions().get(0)));
        assertEquals(Map.of("a/Out.java", "x", "In.java", "x"), history.read(history.versions().get(1)));
        history.keep(code("a"), Why.OPENED, 7);
        assertEquals(3, history.versions().size());
    }

    private static String diff(String before, String after) { return Diff.of(before, after).stream().map(l -> switch (l.sort()) { case SAME -> " "; case ADDED -> "+"; case REMOVED -> "-"; } + l.text()).collect(Collectors.joining("|")); }

    @Test void differencesAreFoundLineByLine() {
        assertEquals(" a| b", diff("a\nb", "a\nb"));
        assertEquals(" a|-b|+x| c", diff("a\nb\nc", "a\nx\nc"));
        assertEquals("+new| a|-b| c|+d", diff("a\nb\nc", "new\na\nc\nd"));
        assertEquals("+a|+b", diff("", "a\nb"));
        assertEquals("-a", diff("a", ""));
        assertEquals(" a| a|-a", diff("a\na\na", "a\na"), "one of them, not all");
        String many = "x\n".repeat(4000), other = "y\n".repeat(4000);
        assertTrue(Diff.of(many, other).size() > 8000);
    }
}
