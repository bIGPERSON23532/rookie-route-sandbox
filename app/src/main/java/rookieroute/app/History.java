package rookieroute.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Older versions of a project's code. Each one is a zip with all its .java files, in the project's "history" folder,
 * so they can also be opened without the app. The file's name says when it was kept and why.
 */
final class History {
    /** Why a version was kept. */
    enum Why {
        OPENED("When you opened it"), SENT("Sent to robot"), WORKED("While you worked"), LEFT("When you left"), DELETING("Before you deleted a file"), GOING_BACK("Before you went back");
        final String label;
        Why(String label) { this.label = label; }
    }

    record Version(Path file, long time, Why why) {}

    static final String FOLDER = "history";
    /** Code that keeps changing is kept this often. */
    static final long EVERY_MS = 5 * 60_000;
    static final int MOST = 200;
    private static final Pattern NAME = Pattern.compile("(\\d{1,18})-(\\w+)\\.zip");
    /** Far more than any program needs, so a damaged or made-up zip can't fill the memory. */
    private static final int LONGEST_FILE = 2_000_000, MOST_FILES = 200;

    private final Path folder;
    /** What the newest version has in it. Null if it couldn't be read. */
    private Map<String, String> newest;
    /** When the code first became different from the newest version, or 0. */
    private long changedSince;

    History(Path project) {
        folder = project.resolve(FOLDER);
        try {
            List<Version> all = versions();
            if (!all.isEmpty()) newest = read(all.get(0));
        } catch (IOException unreadable) { /* the next version is kept, whatever is in it */ }
    }

    /** The newest first. */
    List<Version> versions() throws IOException {
        List<Version> all = new ArrayList<>();
        if (!Files.isDirectory(folder)) return all;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.zip")) {
            for (Path file : files) {
                Matcher name = NAME.matcher(file.getFileName().toString());
                if (!name.matches()) continue;
                try { all.add(new Version(file, Long.parseLong(name.group(1)), Why.valueOf(name.group(2)))); } catch (IllegalArgumentException notOurs) { /* left out */ }
            }
        }
        all.sort(Comparator.comparingLong(Version::time).reversed());
        return all;
    }

    Map<String, String> read(Version version) throws IOException {
        Map<String, String> files = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        try (InputStream in = Files.newInputStream(version.file); ZipInputStream zip = new ZipInputStream(in, StandardCharsets.UTF_8)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.getName().matches("(?:[^\\\\/:*?\"<>|.]+/)*[^\\\\/:*?\"<>|]+\\.java")) continue; // it may only name a file in the project's own folder
                byte[] text = zip.readNBytes(LONGEST_FILE + 1);
                if (text.length > LONGEST_FILE || files.size() == MOST_FILES) throw new IOException("It is too large.");
                files.put(entry.getName(), new String(text, StandardCharsets.UTF_8));
            }
        } catch (IllegalArgumentException damaged) { throw new IOException("It is damaged.", damaged); }
        if (files.isEmpty()) throw new IOException("It is damaged.");
        return files;
    }

    /** Keeps this code as a version, unless it is the same as the newest one. */
    void keep(Map<String, String> files, Why why, long now) throws IOException {
        if (files.equals(newest)) {
            changedSince = 0;
            if (why == Why.SENT) markSent(now);
            return;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
            }
        }
        Files.createDirectories(folder);
        List<Version> all = versions();
        long time = all.isEmpty() ? now : Math.max(now, all.get(0).time + 1); // stays in order if the computer's clock was put back
        Path file = file(time, why), half = file.resolveSibling(file.getFileName() + ".saving");
        Files.write(half, bytes.toByteArray());
        Files.move(half, file, StandardCopyOption.REPLACE_EXISTING);
        newest = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        newest.putAll(files);
        changedSince = 0;
        tidy();
    }

    /** Call when the code has changed. Keeps a version every few minutes. */
    void changed(Map<String, String> files, long now) throws IOException {
        if (files.equals(newest)) changedSince = 0;
        else if (changedSince == 0) changedSince = now;
        else if (now - changedSince >= EVERY_MS) keep(files, Why.WORKED, now);
    }

    /** That a version ran on the robot says more than why it was kept before. */
    private void markSent(long now) throws IOException {
        Version last = versions().stream().findFirst().orElse(null);
        if (last != null && last.why != Why.SENT) Files.move(last.file, file(Math.max(now, last.time), Why.SENT));
    }

    private Path file(long time, Why why) { return folder.resolve(time + "-" + why + ".zip"); }

    /** When there are too many, the oldest go first, but the ones that were sent to the robot stay longest. */
    private void tidy() throws IOException {
        List<Version> all = versions();
        while (all.size() > MOST) {
            int drop = all.size() - 1;
            for (int i = all.size() - 1; i > 0; i--) if (all.get(i).why != Why.SENT) { drop = i; break; }
            Files.deleteIfExists(all.remove(drop).file);
        }
    }
}
