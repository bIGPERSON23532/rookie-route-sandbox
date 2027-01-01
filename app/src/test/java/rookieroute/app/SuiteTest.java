package rookieroute.app;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rookieroute.sim.Build;
import rookieroute.sim.Field;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;
import rookieroute.sim.Tuned;

/** What is new in the second version, in a window of its own: zips, checks, the debugger, a match, many runs, logs and the field's window. */
class SuiteTest {
    private static SandboxWindow window;
    private static Stage stage;
    private static Projects projects;
    @TempDir static Path folder;

    @BeforeAll static void open() throws Exception {
        Platform.startup(() -> {});
        Platform.setImplicitExit(false);
        projects = new Projects(folder.resolve("projects"), new Settings(folder.resolve("settings.properties")));
        for (String name : new String[] {"Debug", "Match", "Runs", "Logs", "Screen"}) { projects.create(name, StarterCode.LAUNCHER); }
        on(() -> { stage = new Stage(); window = new SandboxWindow(projects); window.show(stage); return null; });
    }
    @AfterAll static void close() throws Exception { on(() -> { window.close(); stage.close(); return null; }); }

    /* ---- Zips ---- */

    @Test void aZipKeepsTheWholeProject() throws Exception {
        for (RobotSetup.Kind kind : RobotSetup.Kind.values()) {
            RobotSetup setup = RobotSetup.of(kind).add(RobotSetup.Type.PINPOINT, RobotSetup.Place.INSIDE).with(Build.USUAL.withWheel(104));
            RobotSetup.Device first = setup.devices().get(0);
            setup = setup.rename(first, "my <\"left\"> & motor".replace("\"", "'"));
            Place place = Place.of(kind).on(Field.BIOBUZZ).side(rookieroute.game.Alliance.RED);
            Map<String, String> files = Map.of("Main.java", "class Main {}\n", "org/team/Arm.java", "package org.team;\nclass Arm { String s = \"é\"; }\n");
            Path zip = folder.resolve(kind + ".zip");
            Exchange.save(zip, "My robot", setup, place, files);
            Exchange.Found back = Exchange.open(zip);
            assertEquals("My robot", back.name());
            assertEquals(files, Map.copyOf(back.files()));
            assertEquals(setup, back.setup());
            assertEquals(place, back.place());
            assertEquals(List.of(), back.skipped());
            try (ZipFile in = new ZipFile(zip.toFile())) { assertNotNull(in.getEntry("TeamCode/src/main/java/org/team/Arm.java")); assertNotNull(in.getEntry("My robot.xml")); }
        }
    }

    @Test void aTeamsOwnCodeOpens() throws Exception {
        Path zip = zip("team.zip", Map.of(
                "Robot-main/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Drive.java", "package org.firstinspires.ftc.teamcode;\r\npublic class Drive {}",
                "Robot-main/FtcRobotController/src/main/java/org/firstinspires/ftc/robotcontroller/external/samples/Sample.java", "class Sample {}",
                "../../Evil.java", "package ..;\nclass Evil {}",
                "config.xml", "<?xml version='1.0'?><Robot><LynxUsbDevice name=\"Portal\" serialNumber=\"x\" parentModuleAddress=\"173\"><LynxModule name=\"Control Hub\" port=\"173\">"
                        + "<goBILDA5202SeriesMotor name=\"fl\" port=\"0\" /><goBILDA5202SeriesMotor name=\"bl\" port=\"1\" /><goBILDA5202SeriesMotor name=\"fr\" port=\"2\" /><goBILDA5202SeriesMotor name=\"br\" port=\"3\" />"
                        + "<Servo name=\"grabber\" port=\"0\" /><goBILDAPinpoint name=\"odo\" port=\"0\" bus=\"1\" /><Blinkin name=\"lights\" port=\"4\" /></LynxModule></LynxUsbDevice></Robot>"));
        Exchange.Found found = Exchange.open(zip);
        assertEquals(List.of("Evil.java", "org/firstinspires/ftc/teamcode/Drive.java"), List.copyOf(found.files().keySet()));
        assertFalse(found.files().get("org/firstinspires/ftc/teamcode/Drive.java").contains("\r"));
        assertEquals(RobotSetup.Kind.ARM, found.setup().kind());
        for (String name : new String[] {"fl", "bl", "fr", "br", "grabber", "odo"}) assertNotNull(found.setup().find(name), name + " in " + found.setup().names());
        assertEquals(1, found.skipped().size(), found.skipped().toString());
        assertThrows(IOException.class, () -> Exchange.open(zip("empty.zip", Map.of("a.txt", "a"))));
        Files.writeString(folder.resolve("bad.zip"), "not a zip");
        assertThrows(IOException.class, () -> Exchange.open(folder.resolve("bad.zip")));
        assertEquals(1, Exchange.open(zip("odd.zip", Map.of("A.java", "class A {}", "rookie-route.json", "{\"name\": [[[[", "c.xml", "<Robot><"))).files().size());
    }

    @Test void aZipBecomesAProjectThatAsksBeforeItRuns() throws Exception {
        Path zip = folder.resolve("given.zip");
        Exchange.save(zip, "Given", StarterCode.TANK.setup(), Place.of(RobotSetup.Kind.TANK), StarterCode.TANK.files());
        on(() -> { window.open(SandboxWindow.Mode.HOME); ((HomeView) window.root.lookup(".home-scroll")).openZip(zip); return null; });
        until("its card", () -> button("Open Given") != null);
        Projects.Project given = projects.list().stream().filter(p -> p.name().equals("Given")).findFirst().orElseThrow();
        assertFalse(projects.isTrusted(given));
        assertEquals(RobotSetup.Kind.TANK, given.setup().kind());
    }

    private static Path zip(String name, Map<String, String> files) throws IOException {
        Path zip = folder.resolve(name);
        try (OutputStream to = Files.newOutputStream(zip); ZipOutputStream out = new ZipOutputStream(to)) { for (var f : files.entrySet()) { out.putNextEntry(new ZipEntry(f.getKey())); out.write(f.getValue().getBytes(StandardCharsets.UTF_8)); } }
        return zip;
    }

    /* ---- Without the window ---- */

    @Test void savedChecksRunWithoutAWindow() throws Exception {
        Projects.Project p = projects.create("Checked", StarterCode.LAUNCHER);
        assertEquals(2, Checks.tryAll(p.folder(), 4));
        Checks.Check can = new Checks.Check("LaunchFour", Checks.What.FINISHES, 0, 100), cannot = new Checks.Check("LaunchFour", Checks.What.POINTS, 5000, 1);
        assertEquals(List.of(can, cannot), Checks.read(Checks.save(List.of(can, cannot)) + "\nnonsense\na\tb\tc\td"));
        projects.setNote(p, "checks", Checks.save(List.of(can)));
        assertEquals(0, Checks.tryAll(p.folder(), 4));
        projects.setNote(p, "checks", Checks.save(List.of(can, cannot)));
        assertEquals(1, Checks.tryAll(p.folder(), 4));
        projects.setNote(p, "checks", Checks.save(List.of(new Checks.Check("Gone", Checks.What.FINISHES, 0, 1))));
        assertEquals(1, Checks.tryAll(p.folder(), 4));
        assertEquals(2, Checks.tryAll(folder.resolve("nowhere"), 4));
    }

    @Test void aTunedValueGoesBackIntoTheCode() {
        String code = "// static double kP = 9;\n@Config\npublic class Arm {\n    public static double kP = 0.5, kI = max(1, 2);\n    public static int TOP;\n    public static Mode mode = Mode.SLOW;\n}";
        assertEquals(code.replace("kP = 0.5", "kP = 2.0"), TuneBack.apply(code, value("Arm.kP", "double"), "2"));
        assertEquals(code.replace("max(1, 2)", "0.25"), TuneBack.apply(code, value("team.Arm.kI", "double"), "0.25"));
        assertEquals(code.replace("TOP;", "TOP = 7;"), TuneBack.apply(code, value("Arm.TOP", "int"), "7"));
        assertEquals(code.replace("Mode.SLOW", "Mode.FAST"), TuneBack.apply(code, value("Arm.mode", "enum"), "FAST"));
        assertNull(TuneBack.apply(code, value("Arm.gone", "int"), "1"));
        assertNull(TuneBack.apply(code, value("Other.kP", "double"), "1"));
    }
    private static Tuned.Value value(String name, String type) { return new Tuned.Value(name, type, "", List.of()); }

    /* ---- In the window ---- */

    @Test void aBreakpointStopsTheMatch() throws Exception {
        openOn("Debug", Field.BIOBUZZ);
        on(() -> { window.files.openFile("LaunchFour.java"); window.files.editor().toggleBreakpoint(41); return null; });
        play("Launch Four");
        until("it stops", () -> window.driver.stopped() != null && window.mode() == SandboxWindow.Mode.CODE);
        until("the variables", () -> labels().anyMatch(t -> t.contains("launcher")));
        double clock = on(() -> window.driver.field().match().time());
        Thread.sleep(700);
        assertEquals(clock, on(() -> window.driver.field().match().time()), 1e-9, "the match stands still");
        key(KeyCode.F9);
        until("it goes on", () -> window.driver.stopped() == null);
        until("it ends", () -> window.driver.state() == Driver.State.STOPPED);
        on(() -> { window.files.editor("LaunchFour.java").toggleBreakpoint(41); return null; });
    }

    @Test void aRunIsScoredLookedBackAtAndOpenedAsALog() throws Exception {
        openOn("Logs", Field.BIOBUZZ);
        play("Launch Four");
        until("it ends", () -> window.driver.state() == Driver.State.STOPPED);
        until("four balls tip the HIVE", () -> window.driver.field().match().blue().total() >= 24);
        on(() -> { window.timeline.lookAt(1); return null; });
        for (String kind : new String[] {"wpilog", "csv"}) {
            Path log = folder.resolve("run." + kind);
            on(() -> { window.driver.past().save(log); window.open(SandboxWindow.Mode.LOGS); window.logs.open(log.toFile()); return null; });
            until("the log is read", () -> window.logs.log() != null && window.logs.log().name().equals("run." + kind));
            assertTrue(window.logs.log().columns().size() > 5, window.logs.log().columns().keySet().toString());
            assertNotNull(window.logs.log().guess(), "where the robot was");
        }
        Files.writeString(folder.resolve("broken.wpilog"), "WPILOGnonsense");
        on(() -> { window.logs.open(folder.resolve("broken.wpilog").toFile()); return null; });
        until("it says so", () -> labels().anyMatch(t -> t.startsWith("broken.wpilog could not be read")));
    }

    @Test void manyRunsShowWhatHappens() throws Exception {
        openOn("Runs", Field.BIOBUZZ);
        on(() -> { window.open(SandboxWindow.Mode.RUNS); return null; });
        press("Run");
        until("they end", () -> !window.runs.isRunning() && labels().anyMatch(t -> t.endsWith("points on average")));
        until("all of them are listed", () -> runsList().getItems().size() == 100);
        on(() -> { runsList().getSelectionModel().select(0); return null; });
        press("Watch this run");
        until("it plays again", () -> window.mode() == SandboxWindow.Mode.DRIVE && window.driver.state() == Driver.State.RUNNING);
        on(() -> { window.driver.stop(); return null; });
        until("it stops", () -> window.driver.state() == Driver.State.STOPPED);
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
    }

    @Test void theFieldHasAWindowOfItsOwn() throws Exception {
        openOn("Screen", Field.BIOBUZZ);
        int before = on(() -> Window.getWindows().size());
        press("Show the field in its own window");
        until("a second window", () -> Window.getWindows().size() == before + 1);
        press("Put the field back");
        until("one window", () -> Window.getWindows().size() == before);
        assertTrue(on(() -> window.field.getScene() == stage.getScene()));
    }

    @Test void theWholeWindowWorksInEveryLookAndOnEveryField() throws Exception {
        openOn("Match", Field.BALLS);
        for (Look look : Look.values()) for (Field field : new Field[] {Field.BLOCKS, Field.BALLS, Field.BIOBUZZ}) {
            on(() -> { window.setLook(look); window.open(SandboxWindow.Mode.DRIVE); window.root.applyCss(); window.root.layout(); pick("Field", field); return null; });
            for (SandboxWindow.Mode mode : SandboxWindow.Mode.values()) on(() -> { window.open(mode); window.root.applyCss(); window.root.layout(); return null; });
            on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
            press("Open Match");
            until("it is open", () -> window.driver.isLoaded());
            assertEquals(field, on(() -> window.driver.place().field()), "the project remembers its field");
        }
    }

    private static javafx.scene.control.ListView<?> runsList() { return window.runs.list; }
    private static void openOn(String project, Field field) throws Exception {
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
        press("Open " + project);
        until("it opens", () -> window.mode() == SandboxWindow.Mode.CODE && window.driver.isLoaded());
        on(() -> { window.open(SandboxWindow.Mode.DRIVE); window.root.applyCss(); window.root.layout(); pick("Field", field); return null; });
    }
    private static void play(String opMode) throws Exception {
        on(() -> { window.open(SandboxWindow.Mode.DRIVE); window.driver.resetField(); window.driver.select(window.driver.opModes().stream().filter(m -> m.name().equals(opMode)).findFirst().orElseThrow()); window.driver.init(); return null; });
        until("it is ready", () -> window.driver.state() == Driver.State.READY);
        on(() -> { window.driver.start(); return null; });
    }

    private static java.util.stream.Stream<String> labels() { return window.root.lookupAll(".label").stream().filter(n -> n instanceof Label).map(n -> ((Label) n).getText()).filter(t -> t != null); }
    private static Button button(String name) {
        for (Node n : window.root.lookupAll(".button")) if (n instanceof Button b && (name.equals(b.getText()) || name.equals(b.getAccessibleText()))) return b;
        for (Node n : window.root.lookupAll(".button")) if (n instanceof Button b && (b.getText() != null && b.getText().startsWith(name) || b.getAccessibleText() != null && b.getAccessibleText().startsWith(name))) return b;
        return null;
    }
    @SuppressWarnings("unchecked") private static <T> void pick(String name, T value) { window.root.lookupAll(".combo-box").stream().filter(n -> name.equals(n.getAccessibleText())).map(n -> (ComboBox<T>) n).findFirst().orElseThrow().setValue(value); }
    private static <T> T on(Callable<T> work) throws Exception { FutureTask<T> task = new FutureTask<>(work); Platform.runLater(task); return task.get(); }
    private static void until(String what, Callable<Boolean> condition) throws Exception {
        long limit = System.nanoTime() + 20_000_000_000L;
        while (!on(condition)) { assertTrue(System.nanoTime() < limit, "waited too long for: " + what); Thread.sleep(20); }
    }
    private static void press(String name) throws Exception { until("button " + name, () -> { ButtonBase b = button(name); if (b == null || b.isDisabled()) return false; b.fire(); return true; }); }
    private static void key(KeyCode key) throws Exception { on(() -> { stage.getScene().getRoot().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false)); return null; }); }
}
