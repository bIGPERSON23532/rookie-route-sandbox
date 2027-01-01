package rookieroute.app;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.stream.Collectors;
import rookieroute.sim.BlockState;
import rookieroute.sim.Field;
import rookieroute.sim.FieldState;
import rookieroute.sim.GoalState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.StarterCode;
import rookieroute.sim.World;

/**
 * The student's projects on disk. Each one is a folder named after the project, with its .java files, which can be
 * copied to Android Studio, and project.properties, which remembers the robot, its names, and how the field looked.
 */
final class Projects {
    private static final String DETAILS = "project.properties";
    private static final int LONGEST_NAME = 40, MOST_FILES = 400;

    static final class Project {
        private Path folder;
        private String file;
        private long opened;
        private RobotSetup setup = RobotSetup.of(RobotSetup.Kind.TANK);
        /** How the field looked at the end and which dots were lit, for the picture on the home screen. Null before the first run. */
        private FieldState field;
        private int[] trail = {};
        private Place place = Place.of(RobotSetup.Kind.TANK);
        /** Whatever else the window wants to remember, such as breakpoints and checks. */
        private final Map<String, String> notes = new TreeMap<>();

        String name() { return folder.getFileName().toString(); }
        Path folder() { return folder; }
        /** The file that was open last. */
        String file() { return file; }
        RobotSetup setup() { return setup; }
        long opened() { return opened; }
        /** The field, the alliance, and where the robot starts. */
        Place place() { return place; }
        String note(String key) { return notes.getOrDefault(key, ""); }
        Map<String, String> notes() { return notes; }
        FieldState field() {
            FieldState start = field != null && place.field() != Field.BIOBUZZ ? null : World.start(setup, place.setting());
            return field == null ? start : start == null ? field : new FieldState(field.robot(), field.blocks().size() == start.blocks().size() ? field.blocks() : start.blocks(), null, 0, start.match());
        }
        int[] trail() { return trail; }
    }

    private final Path home;
    private final Settings settings;

    /** Remembers no settings. */
    Projects(Path home) { this(home, new Settings(null)); }
    Projects(Path home, Settings settings) { this.home = home; this.settings = settings; }

    Settings settings() { return settings; }

    /** False for a project that wasn't made here, until the student says its code may run. */
    boolean isTrusted(Project project) { return settings.trusts(project.folder); }
    void trust(Project project) { settings.trust(project.folder); }

    /** The projects folder in Documents, wherever Windows or OneDrive keeps that. */
    static Path defaultHome() { return javax.swing.filechooser.FileSystemView.getFileSystemView().getDefaultDirectory().toPath().resolve("Rookie Route Sandbox"); }

    /** True until the first project is made. */
    boolean isNew() { return !Files.exists(home); }

    /** Every project, the one opened last first. */
    List<Project> list() throws IOException {
        List<Project> found = new ArrayList<>();
        if (isNew()) return found;
        try (DirectoryStream<Path> folders = Files.newDirectoryStream(home, Files::isDirectory)) {
            for (Path folder : folders) {
                Project project = read(folder);
                if (project != null) found.add(project);
            }
        }
        found.sort(Comparator.comparingLong(Project::opened).reversed().thenComparing(Project::name));
        return found;
    }

    /** The project in this folder, or null. */
    static Project at(Path folder) throws IOException { return Files.isDirectory(folder) ? read(folder) : null; }

    /** Null if the folder has no Java file, so it isn't a project. */
    private static Project read(Path folder) throws IOException {
        Properties details = new Properties();
        if (Files.exists(folder.resolve(DETAILS))) {
            try (Reader in = Files.newBufferedReader(folder.resolve(DETAILS))) { details.load(in); } catch (IOException | IllegalArgumentException damaged) { details.clear(); }
        }
        Project project = new Project();
        project.folder = folder;
        project.file = details.getProperty("file", "");
        List<Path> code = javaFiles(folder);
        if (code.isEmpty()) return null;
        String wanted = project.file;
        project.file = code.stream().map(f -> nameIn(folder, f)).filter(wanted::equals).findFirst().orElse(nameIn(folder, code.get(0)));
        try {
            project.opened = Long.parseLong(details.getProperty("opened", "0"));
            Map<String, String> names = new HashMap<>(), sensors = new HashMap<>();
            for (String key : details.stringPropertyNames()) {
                if (key.startsWith("name.")) names.put(key.substring(5), details.getProperty(key));
                if (key.startsWith("note.")) project.notes.put(key.substring(5), details.getProperty(key));
                if (key.startsWith("sensor.")) sensors.put(key.substring(7), details.getProperty(key));
            }
            project.setup = new RobotSetup(kind(details.getProperty("kind", "TANK")), names, List.of()).withSaved(sensors).with(rookieroute.sim.Build.read(details.getProperty("build", ""), kind(details.getProperty("kind", "TANK"))));
            project.place = Place.read(details.getProperty("place", ""), project.setup.kind());
            double[] at = numbers(details.getProperty("robot", ""));
            if (at.length >= 3) {
                List<BlockState> blocks = new ArrayList<>();
                double[] b = numbers(details.getProperty("blocks", ""));
                for (int i = 0; i + 7 <= b.length; i += 7) blocks.add(new BlockState(b[i], b[i + 1], b[i + 2], b[i + 3], b[i + 4], b[i + 5], b[i + 6]));
                RobotState rest = RobotState.at(at[0], at[1], at[2]);
                double[] g = numbers(details.getProperty("goal", ""));
                boolean needsGoal = project.place.field() == Field.BALLS;
                if (!needsGoal || g.length == 3) project.field = new FieldState(at.length < 5 ? rest : new RobotState(at[0], at[1], at[2], 0, 0, 0, 0, at[3], at[4]), blocks, needsGoal ? new GoalState(g[0], (int) g[1], (int) g[2]) : null);
            }
            String trail = details.getProperty("trail", "");
            if (!trail.isBlank()) project.trail = Arrays.stream(trail.split(" ")).mapToInt(Integer::parseInt).toArray();
        } catch (NumberFormatException damaged) { /* only the picture is lost */ }
        return project;
    }

    /** Projects from before there was a choice have a tank robot. */
    private static RobotSetup.Kind kind(String name) { return Arrays.stream(RobotSetup.Kind.values()).filter(k -> k.name().equals(name)).findFirst().orElse(RobotSetup.Kind.TANK); }

    private static double[] numbers(String text) { return text.isBlank() ? new double[0] : Arrays.stream(text.strip().split(" ")).mapToDouble(Double::parseDouble).toArray(); }

    /** What is wrong with a name for a new or renamed project, or null if it is fine. */
    String problemWith(String name, Project renamed) {
        if (name.isEmpty()) return "Type a name.";
        if (name.length() > LONGEST_NAME) return "Use " + LONGEST_NAME + " characters or fewer.";
        if (name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*")) return "A name can't contain \\ / : * ? \" < > |";
        if (name.startsWith(".") || name.endsWith(".")) return "A name can't start or end with a dot.";
        if (name.matches("(?i)(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?")) return "Windows doesn't allow that name.";
        if (Files.exists(home.resolve(name)) && !(renamed != null && renamed.name().equalsIgnoreCase(name))) return "You already have a project with that name.";
        return null;
    }

    Project create(String name, StarterCode.Start start) throws IOException {
        Project project = create(name, start.setup(), Place.of(start.robot()), start.first(), start.files());
        trust(project);
        return project;
    }

    /** A project from a zip or from another one. Whether it is trusted is for the caller to say. */
    Project create(String name, RobotSetup setup, Place place, String file, Map<String, String> files) throws IOException {
        Project project = new Project();
        project.place = place;
        project.folder = home.resolve(name);
        project.setup = setup;
        project.file = file;
        project.opened = System.currentTimeMillis();
        Files.createDirectories(home);
        Files.createDirectory(project.folder); // fails instead of writing over a project
        for (Map.Entry<String, String> f : files.entrySet()) save(project, f.getKey(), f.getValue());
        saveDetails(project);
        return project;
    }

    /** Every .java file in the project and its text, by name. */
    Map<String, String> files(Project project) throws IOException {
        Map<String, String> found = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Path file : javaFiles(project.folder)) found.put(nameIn(project.folder, file), new String(Files.readAllBytes(file), StandardCharsets.UTF_8).replace("\r\n", "\n"));
        if (found.isEmpty()) throw new IOException("The project has no .java file.");
        return found;
    }

    /** A file's name in the project, with its packages: org/firstinspires/ftc/teamcode/Drive.java. */
    private static String nameIn(Path folder, Path file) { return folder.relativize(file).toString().replace('\\', '/'); }

    /** The project's code, also in packages. Folders that start with a dot and the history are not code. */
    private static List<Path> javaFiles(Path folder) throws IOException {
        List<Path> found = new ArrayList<>();
        Files.walkFileTree(folder, java.util.Set.of(), 16, new java.nio.file.SimpleFileVisitor<>() {
            @Override public java.nio.file.FileVisitResult preVisitDirectory(Path dir, java.nio.file.attribute.BasicFileAttributes a) {
                String name = dir.getFileName().toString();
                return !dir.equals(folder) && (name.startsWith(".") || name.equals("build") || dir.equals(folder.resolve(History.FOLDER))) ? java.nio.file.FileVisitResult.SKIP_SUBTREE : java.nio.file.FileVisitResult.CONTINUE;
            }
            @Override public java.nio.file.FileVisitResult visitFile(Path file, java.nio.file.attribute.BasicFileAttributes a) {
                if (a.isRegularFile() && file.getFileName().toString().endsWith(".java") && found.size() < MOST_FILES) found.add(file);
                return java.nio.file.FileVisitResult.CONTINUE;
            }
            @Override public java.nio.file.FileVisitResult visitFileFailed(Path file, IOException e) { return java.nio.file.FileVisitResult.CONTINUE; }
        });
        found.sort(Comparator.comparing(f -> nameIn(folder, f), String.CASE_INSENSITIVE_ORDER));
        return found;
    }

    /** The file with this name, which can't be outside the project. */
    private static Path inside(Project project, String file) throws IOException {
        Path at = project.folder.resolve(file).normalize();
        if (!at.startsWith(project.folder.normalize())) throw new IOException("That isn't in the project.");
        return at;
    }

    void save(Project project, String file, String code) throws IOException {
        Path at = inside(project, file);
        if (!Files.isDirectory(project.folder)) throw new IOException("The project's folder is gone."); // or a package would make it again
        Files.createDirectories(at.getParent());
        write(at, code);
    }

    /** Renames a file to match its class, as Java wants. False if another file already has that name. */
    boolean nameFile(Project project, String file, String next) throws IOException {
        Path to = inside(project, next);
        Files.createDirectories(to.getParent());
        if (Files.exists(to) && !next.equalsIgnoreCase(file)) return false;
        Files.move(project.folder.resolve(file), to);
        if (file.equals(project.file)) setFile(project, next);
        return true;
    }

    /** Remembers which file is open. */
    void setFile(Project project, String file) throws IOException { project.file = file; saveDetails(project); }

    void setSetup(Project project, RobotSetup setup) throws IOException { project.setup = setup; saveDetails(project); }

    void setPlace(Project project, Place place) throws IOException { project.place = place; project.field = null; project.trail = new int[0]; saveDetails(project); }
    /** An empty text takes the note away. */
    void setNote(Project project, String key, String text) throws IOException { if (text.equals(project.note(key))) return; if (text.isEmpty()) project.notes.remove(key); else project.notes.put(key, text); saveDetails(project); }

    /** Takes a file away for good. Only for one that is in the project's history. */
    void removeFile(Project project, String file) throws IOException { Files.deleteIfExists(inside(project, file)); }

    /** Moves one file to the Recycle Bin. */
    void deleteFile(Project project, String file) throws IOException { trash(inside(project, file)); }

    void markOpened(Project project) throws IOException { project.opened = System.currentTimeMillis(); saveDetails(project); }

    void remember(Project project, FieldState field, int[] trail) throws IOException {
        project.field = field;
        project.trail = trail;
        saveDetails(project);
    }

    void rename(Project project, String name) throws IOException {
        boolean trusted = isTrusted(project);
        settings.forget(project.folder);
        project.folder = Files.move(project.folder, home.resolve(name));
        if (trusted) trust(project);
    }

    Project copy(Project project) throws IOException {
        String base = project.name().length() > LONGEST_NAME - 8 ? project.name().substring(0, LONGEST_NAME - 8).strip() : project.name();
        String name = base + " copy";
        for (int i = 2; Files.exists(home.resolve(name)); i++) name = base + " copy " + i;
        Project copy = create(name, project.setup, project.place, project.file, files(project));
        copy.notes.putAll(project.notes);
        remember(copy, project.field, project.trail);
        if (isTrusted(project)) trust(copy); else settings.forget(copy.folder);
        return copy;
    }

    /** Moves the project to the Recycle Bin. */
    void delete(Project project) throws IOException { trash(project.folder); settings.forget(project.folder); }

    private static void trash(Path what) throws IOException {
        if (!java.awt.Desktop.getDesktop().moveToTrash(what.toFile())) throw new IOException("Windows could not move it to the Recycle Bin.");
    }

    private void saveDetails(Project project) throws IOException {
        Properties details = new Properties();
        details.setProperty("file", project.file);
        details.setProperty("opened", Long.toString(project.opened));
        details.setProperty("kind", project.setup.kind().name());
        if (!project.setup.build().equals(rookieroute.sim.Build.USUAL)) details.setProperty("build", project.setup.build().saved());
        details.setProperty("place", project.place.saved());
        project.notes.forEach((key, text) -> details.setProperty("note." + key, text));
        project.setup.names().forEach((device, name) -> details.setProperty("name." + device, name));
        project.setup.saved().forEach((sensor, what) -> details.setProperty("sensor." + sensor, what));
        if (project.field != null) {
            RobotState r = project.field.robot();
            details.setProperty("robot", line(r.x(), r.y(), r.heading(), r.arm(), r.claw()));
            details.setProperty("blocks", project.field.blocks().stream().map(b -> line(b.x(), b.y(), b.z(), b.qw(), b.qx(), b.qy(), b.qz())).collect(Collectors.joining(" ")));
            GoalState g = project.field.goal();
            if (g != null) details.setProperty("goal", line(g.tilt(), g.inside(), g.tips()));
            details.setProperty("trail", Arrays.stream(project.trail).mapToObj(Integer::toString).collect(Collectors.joining(" ")));
        }
        StringWriter text = new StringWriter();
        details.store(text, null);
        write(project.folder.resolve(DETAILS), text.toString());
    }

    private static String line(double... numbers) { return Arrays.stream(numbers).mapToObj(n -> String.format(Locale.ROOT, "%.4f", n)).collect(Collectors.joining(" ")); }

    /** Writes beside the file first, so a crash or full disk never leaves half a program. */
    static void write(Path file, String text) throws IOException {
        Path half = file.resolveSibling(file.getFileName() + ".saving");
        try (Writer out = Files.newBufferedWriter(half)) { out.write(text); }
        try { Files.move(half, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(half, file, StandardCopyOption.REPLACE_EXISTING); }
    }
}
