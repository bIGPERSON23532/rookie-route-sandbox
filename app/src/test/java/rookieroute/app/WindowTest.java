package rookieroute.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rookieroute.sim.CameraView;
import rookieroute.sim.StarterCode;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.World;

/** Works the real window with its buttons and keys, the way a student would. */
class WindowTest {
    private static SandboxWindow window;
    private static Stage stage;
    private static final String CODE = StarterCode.TANK.files().get("TankDrive.java");
    @TempDir static Path folder;

    @BeforeAll static void open() throws Exception {
        Platform.startup(() -> {});
        Projects projects = new Projects(folder.resolve("projects"), new Settings(folder.resolve("settings.properties")));
        projects.create("Tank Drive", new StarterCode.Start("", "", RobotSetup.Kind.TANK, Map.of("TankDrive.java", CODE)));
        projects.create("Arm", StarterCode.ARM);
        projects.create("Names", StarterCode.ARM);
        projects.create("Sensors", StarterCode.ARM);
        projects.create("Camera", StarterCode.ARM);
        projects.create("Older", StarterCode.ARM);
        on(() -> { stage = new Stage(); window = new SandboxWindow(projects); window.show(stage); return null; });
    }
    @AfterAll static void close() throws Exception { on(() -> { window.close(); stage.close(); return null; }); }

    @BeforeEach void fresh() throws Exception {
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
        press("Open Tank Drive");
        on(() -> { window.files.editor().setText(CODE); return null; });
    }

    @Test void usesOurJavaFx() { assertTrue(SelfCheck.javaFxVersion().startsWith("21."), SelfCheck.javaFxVersion()); }

    @Test void robotMovesOnlyBetweenStartAndStop() throws Exception {
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        press("INIT");
        until("telemetry from init", () -> hasLabel("Status : Initialized"));
        key(KeyCode.W, true);
        Thread.sleep(300);
        assertEquals(World.START.y(), on(() -> window.driver.field().robot().y()), 1e-9, "moved before START");
        assertTrue(on(() -> button("Autonomous").isDisabled()), "the lists are locked while an OpMode is ready");
        press("Start");
        until("robot drives", () -> window.driver.field().robot().y() > World.START.y() + 0.2);
        assertTrue(on(() -> window.driver.power(window.driver.setup().find("left_drive"))) > 0.9);
        press("Stop");
        until("stopped", () -> window.driver.state() == Driver.State.STOPPED);
        Thread.sleep(3500); // motors that were not told to brake let it roll on
        double y = on(() -> window.driver.field().robot().y());
        Thread.sleep(300);
        assertEquals(y, on(() -> window.driver.field().robot().y()), 0.002, "moved after STOP");
        key(KeyCode.W, false);
        press("Reset field");
        assertEquals(World.START.y(), on(() -> window.driver.field().robot().y()), 1e-9);
    }

    @Test void suggestionsFillInTheCode() throws Exception {
        String start = CODE.substring(0, CODE.indexOf("        waitForStart();"));
        int line = start.split("\n", -1).length - 1;
        on(() -> { window.files.editor().setText(CODE); window.files.editor().caretToEndOfLine(line); window.files.editor().focus(); return null; });
        tap(KeyCode.ENTER);
        write("leftDrive.setDir");
        until("the list", () -> window.files.editor().isSuggesting() && window.files.editor().suggestions().get(0).label().equals("setDirection"));
        tap(KeyCode.ENTER);
        until("the next list by itself", () -> window.files.editor().isSuggesting() && window.files.editor().suggestions().get(0).label().equals("REVERSE"));
        tap(KeyCode.TAB);
        assertTrue(text().contains("        leftDrive.setDirection(DcMotor.Direction.REVERSE)\n"), text());
        write(");"); // over the bracket that is there already
        assertTrue(text().contains("setDirection(DcMotor.Direction.REVERSE);\n"), text());
        assertFalse(on(() -> window.files.editor().isSuggesting()));
        tap(KeyCode.ENTER);
        write("if");
        until("if", () -> window.files.editor().isSuggesting());
        tap(KeyCode.ENTER);
        write("gamepad1.a)"); // on to the lines inside
        write("Elapsed");
        until("ElapsedTime", () -> window.files.editor().isSuggesting());
        tap(KeyCode.ENTER);
        assertTrue(text().contains("        if (gamepad1.a) {\n            ElapsedTime\n        }\n"), text());
        assertEquals(1, text().split("import com.qualcomm.robotcore.util.ElapsedTime;", -1).length - 1);
        write(" ");
        tap(KeyCode.ESCAPE);
        assertFalse(on(() -> window.files.editor().isSuggesting()));
    }

    @Test void escapeClosesTheListAndEnterThenStartsALine() throws Exception {
        on(() -> { window.files.editor().setText(CODE); window.files.editor().caretToEndOfLine(CODE.split("\n").length - 2); window.files.editor().focus(); return null; });
        tap(KeyCode.ENTER);
        write("sle");
        until("the list", () -> window.files.editor().isSuggesting());
        tap(KeyCode.ESCAPE);
        tap(KeyCode.ENTER);
        assertTrue(text().contains("sle\n"), text());
        assertFalse(text().contains("sleep("));
    }

    @Test void codeFromSomeoneElseAsksBeforeItRuns() throws Exception {
        press("Projects");
        Path theirs = folder.resolve("projects/From a friend");
        Files.createDirectory(theirs);
        Files.writeString(theirs.resolve("TankDrive.java"), CODE);
        Files.writeString(theirs.resolve("project.properties"), "file=TankDrive.java\nkind=TANK\ntrusted=true\n");
        on(() -> { window.open(SandboxWindow.Mode.CODE); window.open(SandboxWindow.Mode.HOME); return null; }); // reads the folder again
        press("Open From a friend");
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        press("INIT");
        assertTrue(on(() -> hasLabel("Do you trust this code?")));
        assertEquals(Driver.State.STOPPED, on(() -> window.driver.state()));
        press("Don't run it");
        assertEquals(Driver.State.STOPPED, on(() -> window.driver.state()));
        press("INIT");
        press("Run it");
        until("it runs", () -> hasLabel("Status : Initialized"));
        press("Stop");
        until("stopped", () -> window.driver.state() == Driver.State.STOPPED);
        press("INIT");
        assertFalse(on(() -> hasLabel("Do you trust this code?")), "asked twice");
        until("it runs again", () -> hasLabel("Status : Initialized"));
    }

    @Test void settingsCountAtOnceAndAreRemembered() throws Exception {
        Path file = folder.resolve("settings.properties");
        assertFalse(new Settings(file).sound(), "sounds start off");
        press("Settings");
        press("Light");
        assertEquals(Look.LIGHT, on(() -> window.look()));
        on(() -> { box("Sounds").fire(); box("Close brackets and quotes for me").fire(); box("Red trail behind the robot").fire(); slider("Text size").setValue(18); slider("Volume").setValue(30); slider("Dead zone").setValue(20); return null; });
        press("Follow");
        press("Done");
        Settings saved = new Settings(file);
        assertEquals(Look.LIGHT, saved.look());
        assertEquals(FieldView.Camera.FOLLOW, saved.camera());
        assertTrue(saved.sound() && !saved.closesBrackets() && !saved.showsTrail());
        assertEquals(java.util.List.of(18, 30, 20), java.util.List.of(saved.codeSize(), saved.volume(), saved.deadZone()));
        assertTrue(on(() -> area().getStyle()).contains("18px"));
        on(() -> { SandboxWindow next = new SandboxWindow(new Projects(folder.resolve("projects"), new Settings(file))); assertEquals(Look.LIGHT, next.look()); assertTrue(next.root.getStyleClass().contains("light")); next.close(); return null; });
        press("Settings");
        press("Put everything back");
        assertTrue(on(() -> !box("Sounds").isSelected() && box("Red trail behind the robot").isSelected() && slider("Text size").getValue() == Settings.USUAL_SIZE));
        press("Done");
        assertEquals(Look.DARK, on(() -> window.look()));
        assertEquals(FieldView.Camera.FREE, new Settings(file).camera());
    }

    @Test void aKeyCanBeChanged() throws Exception {
        press("Settings");
        press("Key for Button A");
        on(() -> { button("Key for Button A").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false, false, false, false)); return null; });
        press("Key for Left stick up");
        on(() -> { button("Key for Left stick up").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.S, false, false, false, false)); return null; });
        assertEquals("Space", on(() -> button("Key for Button A").getText()));
        assertEquals("W", on(() -> button("Key for Left stick down").getText()), "the two swap");
        press("Key for Button B");
        on(() -> { button("Key for Button B").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false)); return null; });
        assertEquals("X", on(() -> button("Key for Button B").getText()), "Escape changes nothing and leaves the panel open");
        press("Done");
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        key(KeyCode.S, true);
        assertEquals(-1, on(() -> window.pad.state()[1]));
        key(KeyCode.S, false);
        key(KeyCode.SPACE, true);
        assertEquals(1, on(() -> window.pad.state()[6]));
        key(KeyCode.SPACE, false);
        press("Settings");
        press("Put everything back");
        press("Done");
        key(KeyCode.W, true);
        assertEquals(-1, on(() -> window.pad.state()[1]));
        key(KeyCode.W, false);
    }

    @Test void damagedSettingsAreIgnored() throws Exception {
        Path file = folder.resolve("damaged.properties");
        Files.writeString(file, "theme=purple\ncode-size=huge\nvolume=900\ncamera=\nkey.A=NOPE\nhardware=7\n");
        Settings settings = new Settings(file);
        assertEquals(Look.DARK, settings.look());
        assertEquals(Settings.USUAL_SIZE, settings.codeSize());
        assertEquals(100, settings.volume());
        assertEquals(FieldView.Camera.FREE, settings.camera());
        assertEquals(KeyCode.Z, settings.keys().get(Pad.Input.A));
        assertEquals(Settings.Hardware.OPEN, settings.hardware());
    }

    @Test void bracketsClose() throws Exception {
        on(() -> { window.files.editor().setText("class A {\n    void a() {\n    }\n}\n"); window.files.editor().caretToEndOfLine(2); window.files.editor().focus(); return null; });
        tap(KeyCode.ENTER);
        write("int[] n = {b(\"c(\")};");
        assertTrue(text().contains("\n        int[] n = {b(\"c(\")};\n    }"), text());
        tap(KeyCode.ENTER);
        write("b(");
        assertTrue(text().contains("        b()\n"), text());
        tap(KeyCode.BACK_SPACE);
        assertTrue(text().contains("        b\n"), text());
        write(" {");
        tap(KeyCode.ESCAPE);
        tap(KeyCode.ENTER);
        assertTrue(text().contains("        b {\n            \n        }\n    }\n}"), text());
    }

    @Test void theHardwareListFoldsAndPopsOut() throws Exception {
        Path file = folder.resolve("settings.properties");
        press("Hide the hardware list");
        assertFalse(on(() -> hasLabel("Hardware")));
        assertEquals(Settings.Hardware.CLOSED, new Settings(file).hardware());
        press("Show the hardware list");
        assertTrue(on(() -> hasLabel("Hardware") && hasLabel("left_drive")));
        press("Open the hardware list in its own window");
        assertFalse(on(() -> hasLabel("left_drive")), "it is in one place only");
        Stage list = on(() -> (Stage) window.motors.getScene().getWindow());
        assertTrue(list != stage && on(list::isShowing));
        on(() -> { window.open(SandboxWindow.Mode.DRIVE); list.getScene().getRoot().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.W, false, false, false, false)); return null; });
        assertEquals(-1, on(() -> window.pad.state()[1]), "driving works from there too");
        on(() -> { window.pad.releaseAll(); window.open(SandboxWindow.Mode.HOME); return null; });
        assertFalse(on(list::isShowing), "the home page has no robot");
        press("Open Tank Drive");
        Stage again = on(() -> (Stage) window.motors.getScene().getWindow());
        assertTrue(again != stage && on(again::isShowing));
        on(() -> { again.fireEvent(new javafx.stage.WindowEvent(again, javafx.stage.WindowEvent.WINDOW_CLOSE_REQUEST)); return null; });
        assertTrue(on(() -> hasLabel("left_drive") && window.motors.getScene() == stage.getScene()), "closing it puts the list back");
    }

    @Test void aMotorIsRenamedInTheList() throws Exception {
        openArm("Names");
        rename("arm_motor", "claw_servo");
        assertTrue(on(() -> hasLabel("is used twice")) || on(() -> text("New name for arm_motor") != null), "a name that is taken isn't kept");
        on(() -> { text("New name for arm_motor").setText("W lift"); text("New name for arm_motor").fireEvent(new javafx.event.ActionEvent()); return null; });
        assertEquals("W lift", on(() -> window.driver.setup().name(window.driver.setup().find("W lift"))));
        press("Change the code");
        until("the code follows", () -> window.files.editor().text().contains("\"W lift\"") && !window.files.editor().text().contains("\"arm_motor\""));
        until("nothing is left to offer", () -> button("Change the code") == null);
        rename("W lift", "arm_motor");
        press("Change the code");
        until("the code is back", () -> window.files.editor().text().contains("\"arm_motor\""));
        assertEquals("DcMotor leftFrontDrive = hardwareMap.get(DcMotor.class, \"left_front-drive\");", MotorList.codeFor(RobotSetup.Type.MOTOR, "left_front-drive"));
        assertEquals("Servo my2 = hardwareMap.get(Servo.class, \"2\");", MotorList.codeFor(RobotSetup.Type.SERVO, "2"));
    }

    @Test void aSensorIsAddedMovedAndRemoved() throws Exception {
        openArm("Sensors");
        press("Add a sensor");
        on(() -> { choose("Touch"); choose("Under the arm"); return null; });
        press("Add sensor");
        assertTrue(on(() -> hasLabel("sensor_touch") && hasLabel("Under the arm")));
        press("Add a sensor");
        on(() -> { choose("Color"); return null; });
        press("Add sensor");
        press("Add a sensor");
        press("Add sensor");
        Path saved = folder.resolve("projects/Sensors/project.properties");
        assertTrue(Files.readString(saved).contains("sensor.sensor_distance=DISTANCE FRONT"), Files.readString(saved));
        pick("More for sensor_distance", "Move: back");
        assertTrue(Files.readString(saved).contains("sensor.sensor_distance=DISTANCE BACK"));
        on(() -> { window.files.editor().setText("""
                import com.qualcomm.robotcore.eventloop.opmode.*;
                import com.qualcomm.robotcore.hardware.*;
                import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
                @TeleOp(name = "Look")
                public class ArmRobot extends LinearOpMode {
                    @Override public void runOpMode() {
                        DistanceSensor eye = hardwareMap.get(DistanceSensor.class, "sensor_distance");
                        TouchSensor low = hardwareMap.get(TouchSensor.class, "sensor_touch");
                        telemetry.addLine(Math.round(eye.getDistance(DistanceUnit.CM)) + " " + low.isPressed());
                        telemetry.update();
                        waitForStart();
                    }
                }
                """); return null; });
        press("Send to robot");
        until("the numbers are in the list", () -> hasLabel("37.5 cm") && hasLabel("pressed") && hasLabel("red 40  green 40  blue 40"));
        press("INIT");
        until("the code reads them", () -> window.driver.telemetry().matches("3[78] true"));
        on(() -> { window.driver.stop(); return null; });
        until("stopped", () -> window.driver.state() == Driver.State.STOPPED);
        press("Projects");
        press("Open Sensors");
        assertTrue(on(() -> hasLabel("sensor_distance") && hasLabel("Back") && hasLabel("In the claw")));
        for (String name : new String[] {"sensor_distance", "sensor_touch", "sensor_color"}) pick("More for " + name, "Remove");
        assertFalse(on(() -> hasLabel("sensor_distance") || hasLabel("sensor_color")));
        assertFalse(Files.readString(saved).contains("sensor."));
    }

    @Test void aCameraFindsTagsAndTheExampleUsesIt() throws Exception {
        openArm("Camera");
        press("New file");
        assertFalse(on(() -> hasLabel("Drive to a tag")), "no camera, no example");
        press("Cancel");
        press("Add a sensor");
        on(() -> { choose("Camera"); return null; });
        press("Add sensor");
        assertTrue(Files.readString(folder.resolve("projects/Camera/project.properties")).contains("CAMERA FRONT"));
        press("New file");
        on(() -> { choose("Drive to a tag"); return null; });
        press("Create");
        assertTrue(on(() -> button("DriveToTag.java") != null), "the example names itself");
        press("Send to robot");
        until("the tag is in the list", () -> hasLabel("Webcam 1") && hasLabel("tag 585 in view"));
        press("TeleOp");
        press("Drive To Tag");
        press("INIT");
        press("Start");
        until("the code sees the tag", () -> window.driver.telemetry().contains("Tag : 585"));
        until("the picture is on the field, with the tag marked", () -> window.camera.shown() != null && isMarked("tag 585"));
        press("Hide");
        CameraView hidden = on(() -> window.camera.shown());
        until("more pictures were taken", () -> window.driver.view() != hidden);
        assertTrue(on(() -> window.camera.shown() == hidden && !isMarked("tag 585")), "hidden, it draws nothing");
        press("Show camera");
        until("it is back", () -> window.camera.shown() != hidden && isMarked("tag 585"));
        on(() -> { window.driver.stop(); return null; });
        until("stopped", () -> window.driver.state() == Driver.State.STOPPED);
        until("the picture is gone", () -> window.camera.shown() == null && hasLabel("Off. The picture is here while your code uses the camera."));
        press("Projects");
    }

    @Test void anOlderVersionComesBack() throws Exception {
        openArm("Older");
        Path files = folder.resolve("projects/Older");
        String arm = Files.readString(files.resolve("ArmRobot.java"));
        press("Send to robot");
        until("it is on the robot", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        on(() -> { window.open(SandboxWindow.Mode.CODE); window.files.editor().setText("public class ArmRobot { oops }"); return null; });
        until("saved", () -> Files.readString(files.resolve("ArmRobot.java")).contains("oops"));
        press("History");
        until("the versions", () -> hasLabel("Today") && hasLabel("Sent to robot"));
        press("Go back to this version");
        until("the old code is back", () -> window.files.editor().text().equals(arm) && window.root.getChildren().size() == 1);
        assertEquals(arm, Files.readString(files.resolve("ArmRobot.java")));
        press("History");
        until("the version from before", () -> hasLabel("Before you went back"));
        assertTrue(on(() -> !button("Go back to this version").isDisabled()), "it shows one that is different");
        press("Go back to this version");
        until("going back can be undone", () -> window.files.editor().text().contains("oops"));
        on(() -> { window.files.editor().focus(); return null; });
        chord(KeyCode.Z, false, true, false);
        until("with Ctrl + Z too", () -> window.files.editor().text().equals(arm));
    }

    /** Chooses something from a row's menu. */
    private static void pick(String row, String what) throws Exception {
        press(row);
        until(what, () -> {
            for (javafx.stage.Window w : javafx.stage.Window.getWindows()) if (w instanceof javafx.scene.control.ContextMenu menu) for (var item : menu.getItems()) if (what.equals(item.getText())) { menu.hide(); item.fire(); return true; }
            return false;
        });
        on(() -> null); // the action waits for the menu to close
    }

    /** Double-clicks a name in the list and types another. */
    private static void rename(String now, String next) throws Exception {
        until(now, () -> window.motors.lookupAll(".label").stream().anyMatch(n -> now.equals(((Label) n).getText())));
        on(() -> {
            Node row = window.motors.lookupAll(".label").stream().filter(n -> now.equals(((Label) n).getText())).findFirst().orElseThrow().getParent();
            row.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 2, false, false, false, false, false, false, false, true, false, true, null));
            text("New name for " + now).setText(next);
            text("New name for " + now).fireEvent(new javafx.event.ActionEvent());
            return null;
        });
    }
    private static javafx.scene.control.CheckBox box(String name) { return (javafx.scene.control.CheckBox) named(".check-box", name); }
    private static javafx.scene.control.Slider slider(String name) { return (javafx.scene.control.Slider) named(".slider", name); }
    private static Node named(String style, String name) { return window.root.lookupAll(style).stream().filter(n -> name.equals(n.getAccessibleText())).findFirst().orElseThrow(); }

    @Test void shortcutsChangeWholeLines() throws Exception {
        on(() -> { window.files.editor().setText("a\n    b\n        c\nd"); window.files.editor().focus(); return null; });
        select(1, 0, 2, 9);
        chord(KeyCode.SLASH, false, true, false);
        assertEquals("a\n    // b\n    //     c\nd", text());
        chord(KeyCode.SLASH, false, true, false);
        assertEquals("a\n    b\n        c\nd", text());
        tap(KeyCode.TAB);
        assertEquals("a\n        b\n            c\nd", text());
        chord(KeyCode.TAB, true, false, false);
        chord(KeyCode.UP, true, false, true);
        assertEquals("    b\n        c\na\nd", text());
        chord(KeyCode.UP, true, false, true);
        chord(KeyCode.DOWN, true, false, true);
        chord(KeyCode.DOWN, true, false, true);
        chord(KeyCode.DOWN, true, false, true);
        assertEquals("a\nd\n    b\n        c", text());
        select(1, 1, 1, 1);
        chord(KeyCode.D, false, true, false);
        assertEquals("a\nd\nd\n    b\n        c", text());
        assertEquals(3, on(() -> window.files.editor().line()));
        chord(KeyCode.SLASH, false, true, false);
        assertEquals("a\nd\n// d\n    b\n        c", text());
        assertEquals(4, on(() -> window.files.editor().line()), "ready for the next line");
        chord(KeyCode.Z, false, true, false);
        assertEquals("a\nd\nd\n    b\n        c", text(), "one step is undone at a time");
        on(() -> { window.files.editor().setText("class A{\nint  x=1;\n}"); return null; });
        select(1, 5, 1, 5);
        chord(KeyCode.L, false, true, true);
        assertEquals("class A {\n    int  x = 1;\n}", text());
        on(() -> { window.files.editor().type("y"); return null; });
        assertTrue(text().contains("int  xy = 1") || text().contains("inty") || text().contains("int y"), text());
        chord(KeyCode.Z, false, true, false);
        chord(KeyCode.Z, false, true, false);
        assertEquals("class A{\nint  x=1;\n}", text());
    }

    @Test void findAndReplace() throws Exception {
        on(() -> { window.files.editor().setText("Motor a;\nmotor b;\nmotor(motor);"); window.files.editor().focus(); return null; });
        chord(KeyCode.F, false, true, false);
        on(() -> { text("Find").setText("motor"); return null; });
        until("four are found", () -> hasLabel("1 of 4"));
        on(() -> { text("Find").setText("motors"); return null; });
        until("none", () -> hasLabel("No matches"));
        on(() -> { window.files.find(true); assertEquals("motors", text("Find").getText(), "what was typed stays"); text("Find").setText("motor"); return null; });
        until("four again", () -> hasLabel("1 of 4"));
        press("Previous match");
        until("round to the last one", () -> hasLabel("4 of 4"));
        press("Next match");
        until("and back", () -> hasLabel("1 of 4"));
        on(() -> { ((javafx.scene.control.ToggleButton) named(".find-button", "Match capital letters")).fire(); return null; });
        until("three with a small letter", () -> hasLabel("1 of 3"));
        chord(KeyCode.R, false, true, false);
        on(() -> { text("Replace with").setText("$1 lift"); return null; });
        press("Replace");
        assertEquals("Motor a;\n$1 lift b;\nmotor(motor);", text());
        until("on to the next", () -> hasLabel("1 of 2"));
        press("Replace all");
        assertEquals("Motor a;\n$1 lift b;\n$1 lift($1 lift);", text());
        until("none left", () -> hasLabel("No matches"));
        assertTrue(on(() -> button("Replace all").isDisabled()));
        chord(KeyCode.Z, false, true, false);
        assertEquals("Motor a;\n$1 lift b;\nmotor(motor);", text(), "undone in one step");
        on(() -> { text("Find").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false)); return null; });
        assertFalse(on(() -> window.root.lookup(".find-bar").isVisible()));
        // Every new project starts without it, and the shortcuts can be read.
        on(() -> { window.files.find(true); window.open(SandboxWindow.Mode.HOME); return null; });
        press("Open Arm");
        assertFalse(on(() -> window.root.lookup(".find-bar").isVisible()));
    }

    /** Presses a key together with others in the editor. */
    private static void chord(KeyCode key, boolean shift, boolean ctrl, boolean alt) throws Exception {
        on(() -> { area().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, shift, ctrl, alt, false)); return null; });
        on(() -> null);
    }
    private static void select(int line, int column, int toLine, int toColumn) throws Exception {
        on(() -> { ((org.fxmisc.richtext.CodeArea) area()).selectRange(line, column, toLine, toColumn); return null; });
    }

    @Test void wrongNameShowsTheErrorAndItsLine() throws Exception {
        load(CODE.replace("\"left_drive\"", "\"left\""));
        press("INIT");
        until("error", () -> hasLabel("Unable to find a hardware device with name \"left\" and type DcMotor"));
        press("TankDrive.java, line 12");
        assertEquals(SandboxWindow.Mode.CODE, on(window::mode));
        until("line 12 is selected", () -> window.files.editor().line() == 12 || window.files.editor().line() == 13);
    }

    @Test void codeThatDoesNotCompileCannotBeStarted() throws Exception {
        on(() -> { window.files.editor().setText(CODE.replace("waitForStart();", "waitForStart()")); window.open(SandboxWindow.Mode.DRIVE); return null; });
        until("compile error", () -> hasLabel("';' expected"));
        assertTrue(on(() -> button("INIT").isDisabled()));
    }

    @Test void autonomousStopsAfterThirtySeconds() throws Exception {
        load(CODE.replace("@TeleOp(name = \"Tank Drive\")", "@com.qualcomm.robotcore.eventloop.opmode.Autonomous(name = \"Wait\")"));
        assertTrue(on(() -> hasLabel("0:30")));
        press("INIT");
        until("ready", () -> hasLabel("Status : Initialized"));
        press("Start");
        on(() -> { window.eachFrame = ms -> window.driver.tick(400, new double[7], new double[7]); return null; }); // hurry the robot's clock
        try { until("the end of Autonomous", () -> window.driver.state() == Driver.State.STOPPED); }
        finally { on(() -> { window.eachFrame = ms -> {}; return null; }); }
        assertEquals(30, on(() -> window.driver.seconds()), 1.0);
        assertNull(on(() -> window.driver.error()));
    }

    @Test void stopEndsALoopThatNeverWaits() throws Exception {
        load(CODE.replace("while (opModeIsActive()) {", "while (true) {"));
        press("INIT");
        until("ready", () -> hasLabel("Status : Initialized"));
        press("Start");
        until("the warning", () -> hasLabel("Your code is in a loop that never waits. STOP will end it."));
        press("Stop");
        until("stopped", () -> window.driver.state() == Driver.State.STOPPED);
        press("INIT");
        until("it can run again", () -> hasLabel("Status : Initialized"));
    }

    @Test void editorHasNoWarningsLeftAfterAFix() throws Exception {
        on(() -> { window.files.editor().setText("class A {"); return null; });
        until("a problem", () -> button("Line 1") != null);
        on(() -> { window.files.editor().setText(CODE); return null; });
        until("no problems", () -> hasLabel("None. Your code is ready to run."));
        assertFalse(on(() -> button("Line 1") != null));
    }

    @Test void codeIsSavedAndComesBack() throws Exception {
        Path project = folder.resolve("projects/Tank Drive");
        String mine = CODE.replace("class TankDrive", "class MyDrive");
        on(() -> { window.files.editor().setText(mine); return null; });
        until("the file is saved and named after its class", () -> Files.exists(project.resolve("MyDrive.java")) && !Files.exists(project.resolve("TankDrive.java")));
        assertEquals(mine, Files.readString(project.resolve("MyDrive.java")));
        on(() -> { window.files.editor().setText(mine + "// last"); return null; });
        press("Projects"); // at once, before it saves by itself
        press("Open Tank Drive");
        assertEquals(mine + "// last", on(() -> window.files.editor().text()));
    }

    @Test void newProjectStartsWithTheChosenProgram() throws Exception {
        press("Projects");
        press("New project");
        on(() -> { name().setText("Tank Drive"); return null; });
        assertTrue(on(() -> button("Create").isDisabled() && hasLabel("You already have a project with that name.")));
        on(() -> { name().setText("Parking"); ((javafx.scene.control.ToggleButton) window.root.lookupAll(".start-choice").stream().filter(n -> "Tank robot".equals(n.getAccessibleText())).findFirst().orElseThrow()).fire(); return null; });
        press("Create");
        until("the project opens", () -> window.mode() == SandboxWindow.Mode.CODE && window.files.editor().text().contains("class TankDrive"));
        press("Send to robot");
        press("Autonomous");
        press("Drive Forward");
        press("INIT");
        press("Start");
        until("it drives by itself", () -> window.driver.field().robot().y() > World.START.y() + 0.3);
        press("Projects");
        until("its card", () -> button("Open Parking") != null);
        assertEquals(Driver.State.STOPPED, on(() -> window.driver.state()));
        assertTrue(Files.readString(folder.resolve("projects/Parking/project.properties")).contains("trail="));
    }

    @Test void leavingWarnsWhenSavingFails() throws Exception {
        Path project = folder.resolve("projects/Tank Drive"), away = folder.resolve("away");
        Files.move(project, away);
        try {
            on(() -> { window.files.editor().setText(CODE + "// new"); return null; });
            press("Projects");
            until("the warning", () -> hasLabel("Your code could not be saved"));
            assertEquals(SandboxWindow.Mode.CODE, on(window::mode));
        } finally { Files.move(away, project); }
        press("Stay");
        press("Projects");
        until("home", () -> window.mode() == SandboxWindow.Mode.HOME);
        assertTrue(Files.readString(project.resolve("TankDrive.java")).endsWith("// new"));
    }

    @Test void armRobotRunsItsAutonomousThenLinesUpTheTeleOp() throws Exception {
        openArm();
        press("Send to robot");
        press("Autonomous");
        press("Stack a Block");
        press("INIT");
        press("Start");
        on(() -> { window.eachFrame = ms -> window.driver.tick(100, new double[7], new double[7]); return null; }); // hurry
        try { until("the end", () -> window.driver.state() == Driver.State.STOPPED); } finally { on(() -> { window.eachFrame = ms -> {}; return null; }); }
        assertNull(on(() -> window.driver.error()));
        assertTrue(on(() -> window.driver.field().blocks().get(0).z()) > World.BLOCK, "the block is on top of the other one");
        assertEquals("Arm Robot", on(() -> window.driver.selected().name()));
        press("INIT");
        until("ready", () -> window.driver.telemetry().contains("Initialized"));
        assertTrue(on(() -> window.driver.field().blocks().get(0).z()) > World.BLOCK, "INIT doesn't clear the field");
        press("Start");
        key(KeyCode.I, true);
        until("the arm goes up", () -> window.driver.field().robot().arm() > 0.3);
        key(KeyCode.I, false);
        press("Reset field");
        assertEquals(World.start(RobotSetup.Kind.ARM), on(() -> window.driver.field()));
    }

    @Test void aWrongNameCanBeFixedFromTheDriverStation() throws Exception {
        openArm();
        String good = StarterCode.ARM.files().get("ArmRobot.java");
        on(() -> { window.files.editor().setText(good.replace("\"front_right_drive\"", "\"right_front_drive\"")); return null; });
        press("Send to robot");
        press("INIT");
        until("the error", () -> hasLabel("Unable to find a hardware device with name \"right_front_drive\""));
        press("Change it to \"front_right_drive\"");
        assertEquals(good, on(() -> window.files.editor().text()));
        until("ready to try again", () -> !hasLabel("Unable to find"));
        press("INIT");
        until("it works", () -> window.driver.telemetry().contains("Initialized"));
    }

    @Test void configurationRenamesAndOffersToChangeTheCode() throws Exception {
        openArm("Names");
        press("Send to robot");
        press("Configuration");
        assertTrue(on(() -> hasLabel("Control Hub") && hasLabel("Expansion Hub")));
        on(() -> { TextField f = text("DcMotor on port 1"); f.setText("claw_servo"); return null; });
        assertTrue(on(() -> hasLabel("\"claw_servo\" is already used.")));
        on(() -> { TextField f = text("DcMotor on port 1"); f.setText("rear_left"); f.fireEvent(new javafx.event.ActionEvent()); assertTrue(f.getScene() != null, "the box is still there"); return null; });
        until("the offer", () -> hasLabel("Your code still says \"back_left_drive\"."));
        assertTrue(Files.readString(folder.resolve("projects/Names/project.properties")).contains("rear_left"));
        press("Change the code");
        for (String file : new String[] {"ArmRobot.java", "StackABlock.java"}) until(file + " is changed", () -> Files.readString(folder.resolve("projects/Names/" + file)).contains("\"rear_left\""));
        press("Back to Driver Station");
        assertTrue(on(() -> button("Configuration").getHeight()) < 60);
        press("INIT");
        until("it still works", () -> window.driver.telemetry().contains("Initialized"));
        press("Projects");
        press("Open Names");
        until("the new name comes back", () -> hasLabel("rear_left"));
    }

    @Test void filesWorkTogether() throws Exception {
        openArm();
        press("New file");
        on(() -> { text("Name of the class").setText("lower"); return null; });
        assertTrue(on(() -> button("Create").isDisabled()));
        on(() -> { text("Name of the class").setText("Helper"); choose("Class"); return null; });
        press("Create");
        assertEquals("Helper", on(() -> window.files.editor().text()).substring(13, 19));
        on(() -> { window.files.editor().setText("public class Helper { static int two() { return 2 } }"); return null; });
        until("the problem names its file", () -> button("Helper.java, line 1") != null);
        press("ArmRobot.java");
        press("Helper.java, line 1");
        until("it opens", () -> window.files.editor().text().contains("class Helper"));
        on(() -> { window.files.editor().setText("public class Tools { static int two() { return 2; } }"); return null; });
        until("the file is renamed", () -> Files.exists(folder.resolve("projects/Arm/Tools.java")) && !Files.exists(folder.resolve("projects/Arm/Helper.java")) && button("Tools.java") != null);
        press("ArmRobot.java");
        on(() -> { window.files.editor().setText(StarterCode.ARM.files().get("ArmRobot.java").replace("\"Initialized\"", "Tools.two()")); return null; });
        press("Send to robot");
        press("INIT");
        until("one file calls the other", () -> window.driver.telemetry().contains("Status : 2"));
    }

    @Test void gamepadsArePlayersAsOnARealDriverStation() {
        Controllers.Players players = new Controllers.Players();
        players.update(0, true, false, false, false);
        players.update(1, true, false, false, false);
        assertEquals(0, players.holder(1));
        assertEquals(1, players.holder(2));
        players.update(1, true, true, true, false); // Start + A
        assertEquals(1, players.holder(1));
        assertEquals(0, players.holder(2));
        players.update(1, false, false, false, false);
        assertEquals(-1, players.holder(1));
        players.update(2, true, false, false, false);
        assertEquals(2, players.holder(1), "a new one takes the free place");
        double[] state = Controllers.layOut(0.05, -1, 0, 0.5, 0, 1, new boolean[] {true, false, false, true}, 0.08);
        assertEquals(0, state[0], "a stick at rest");
        assertEquals(-1, state[1], "up is negative");
        assertEquals(9, state[6]);
        assertEquals(-1, Controllers.join(state, new double[] {0, -1, 0, 0, 0, 0, 1})[1], "the keyboard and a gamepad together stay in range");
    }

    @Test void keysAreListedForTheButtonsTheCodeUses() {
        Pad.Hint a = Pad.HINTS[5], bumper = Pad.HINTS[9], dpad = Pad.HINTS[11];
        assertTrue(Pad.isUsed(a, "if (gamepad1.a) {") && Pad.isUsed(a, "gamepad1.aWasPressed()") && Pad.isUsed(bumper, "gamepad1.leftBumperWasPressed()") && Pad.isUsed(dpad, "gamepad1 . dpad_down"));
        assertFalse(Pad.isUsed(a, "gamepad1.atRest() gamepad2.a"));
    }

    @Test void commentsSayWhatTheKeysDo() {
        String code = "// Controls\n// Right stick: turn\n  // a: open the claw\n// right trigger: \n * left bumper : slow\ndouble x = gamepad1.left_stick_y;";
        assertEquals("open the claw", Pad.action(Pad.HINTS[5], code));
        assertEquals("turn", Pad.action(Pad.HINTS[1], code));
        assertEquals("slow", Pad.action(Pad.HINTS[9], code));
        assertNull(Pad.action(Pad.HINTS[4], code), "nothing after the colon");
        assertNull(Pad.action(Pad.HINTS[0], code));
        assertEquals(java.util.List.of("W", "S"), new Pad().keys(Pad.HINTS[0], code));
        assertEquals(4, new Pad().keys(Pad.HINTS[0], code + "gamepad1.left_stick_x").size());
    }

    @Test void manyProjectsScroll() throws Exception {
        Projects many = new Projects(folder.resolve("many"), new Settings(null));
        for (int i = 0; i < 14; i++) many.create("Robot " + i, StarterCode.TANK);
        on(() -> {
            SandboxWindow other = new SandboxWindow(many);
            Stage second = new Stage();
            try {
                other.show(second);
                other.root.applyCss();
                other.root.layout();
                HomeView home = (HomeView) other.root.lookup(".home-scroll");
                assertTrue(((javafx.scene.layout.Region) home.getContent()).getHeight() > home.getViewportBounds().getHeight() + 100, "the cards count for the height");
            } finally { other.close(); second.close(); }
            return null;
        });
    }

    @Test void longMistakesAndLongListsCanBeRead() throws Exception {
        on(() -> { window.files.editor().setText(CODE.replace("double turn = ", "int turn = ")); return null; });
        until("the whole message is shown", () -> { Button b = button("TankDrive.java, line"); if (b == null) b = button("Line "); return b != null && b.getText().contains("lossy conversion") && b.getHeight() > 20 && b.lookupAll(".text").stream().anyMatch(n -> n instanceof javafx.scene.text.Text t && t.getText().equals(((Button) n.getParent()).getText())); });
        String second = CODE.replace("Tank Drive", "Second").replace("class TankDrive", "class Second");
        on(() -> { window.files.editor().setText(CODE + second.substring(second.indexOf("@TeleOp")).replace("public class", "class")); return null; });
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        press("TeleOp");
        until("both rows", () -> button("Second") != null && button("Second").getHeight() > 0);
        assertTrue(on(() -> button("Second").getHeight()) < 90);
        press("Second");
    }

    @Test void theLauncherRobotScoresFromANewProject() throws Exception {
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
        press("New project");
        on(() -> { choose("Launcher robot"); name().setText("Launcher test"); return null; });
        press("Create");
        until("it opens", () -> window.mode() == SandboxWindow.Mode.CODE && window.driver.setup().kind() == RobotSetup.Kind.LAUNCHER);
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE && window.driver.isLoaded());
        until("the balls in the robot are counted", () -> hasLabel("In\u00a0the\u00a0robot:\u00a04\u00a0of\u00a04\u00a0(full)"));
        for (String action : new String[] {"pick up balls", "push balls out", "hold to launch"}) assertTrue(on(() -> hasLabel(action)), action);
        press("Autonomous");
        press("Launch Four");
        assertTrue(on(() -> hasLabel("pick up balls")), "the keys are for the TeleOp that comes next");
        try {
            on(() -> { stage.setWidth(1040); stage.setHeight(620); return null; });
            until("everything fits in the smallest window", () -> {
                window.root.layout();
                double height = window.root.getHeight();
                for (String name : new String[] {"Projects", "Drive", "Reset field", "Free"}) {
                    javafx.geometry.Bounds at = button(name).localToScene(button(name).getLayoutBounds());
                    if (at.getMinY() < 0 || at.getMaxY() > height) return false;
                }
                return height < 620;
            });
        } finally { on(() -> { stage.setWidth(1380); stage.setHeight(780); return null; }); }
        press("INIT");
        until("it is ready", () -> window.driver.state() == Driver.State.READY);
        on(() -> { window.driver.start(); return null; });
        until("the first ball is in the goal", () -> window.root.lookupAll(".score").stream().anyMatch(n -> ((javafx.scene.control.Label) n).getText().replace('\u00a0', ' ').contains("In the goal: 1, tips at 6")));
        on(() -> { window.driver.stop(); return null; });
        until("it stops", () -> window.driver.state() == Driver.State.STOPPED);
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
    }

    private static void openArm() throws Exception { openArm("Arm"); }
    private static void openArm(String project) throws Exception {
        on(() -> { window.open(SandboxWindow.Mode.HOME); return null; });
        press("Open " + project);
        until("the arm robot is open", () -> window.driver.setup().kind() == RobotSetup.Kind.ARM && window.mode() == SandboxWindow.Mode.CODE);
        if (on(() -> button("ArmRobot.java")) != null) press("ArmRobot.java");
        on(() -> { window.files.editor().setText(StarterCode.ARM.files().get("ArmRobot.java")); return null; });
    }
    private static TextField text(String name) { return (TextField) window.root.lookupAll(".text-field").stream().filter(n -> name.equals(n.getAccessibleText())).findFirst().orElseThrow(); }
    private static void choose(String name) { ((javafx.scene.control.ToggleButton) window.root.lookupAll(".start-choice").stream().filter(n -> name.equals(n.getAccessibleText())).findFirst().orElseThrow()).fire(); }

    private static TextField name() { return (TextField) window.root.lookupAll(".text-field").stream().filter(n -> "Project name".equals(n.getAccessibleText())).findFirst().orElseThrow(); }

    private static void load(String code) throws Exception {
        on(() -> { window.files.editor().setText(code); return null; });
        press("Send to robot");
        until("Drive opens", () -> window.mode() == SandboxWindow.Mode.DRIVE);
        until("INIT", () -> button("INIT") != null && !button("INIT").isDisabled());
    }

    /* Finding and pressing things */

    private static <T> T on(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get();
    }
    private static void until(String what, Callable<Boolean> condition) throws Exception {
        long limit = System.nanoTime() + 10_000_000_000L;
        while (!on(condition)) { assertTrue(System.nanoTime() < limit, "waited too long for: " + what); Thread.sleep(20); }
    }
    private static void press(String name) throws Exception { until("button " + name, () -> { Button b = button(name); if (b == null || b.isDisabled()) return false; b.fire(); return true; }); }
    private static void key(KeyCode key, boolean down) throws Exception {
        on(() -> { stage.getScene().getRoot().fireEvent(new KeyEvent(down ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, "", "", key, false, false, false, false)); return null; });
    }
    /** By its text, or by what a screen reader would say. */
    private static String text() throws Exception { return on(() -> window.files.editor().text()); }
    private static javafx.scene.Node area() { return window.files.editor().lookup(".styled-text-area"); }
    /** Presses a key in the editor. */
    private static void tap(KeyCode key) throws Exception {
        on(() -> { for (var type : java.util.List.of(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) area().fireEvent(new KeyEvent(type, "", "", key, false, false, false, false)); return null; });
        on(() -> null);
    }
    /** Types letters in the editor. */
    private static void write(String letters) throws Exception {
        for (char c : letters.toCharArray()) on(() -> { area().fireEvent(new KeyEvent(KeyEvent.KEY_TYPED, String.valueOf(c), "", KeyCode.UNDEFINED, false, false, false, false)); return null; });
        on(() -> null);
    }
    private static Button button(String name) {
        for (Node n : window.root.lookupAll(".button")) if (n instanceof Button b && ((b.getText() != null && b.getText().startsWith(name)) || name.equals(b.getAccessibleText()))) return b;
        return null;
    }
    private static boolean isMarked(String text) { return window.root.lookupAll(".mark-label").stream().anyMatch(n -> ((Label) n).getText().equals(text)); }
    private static boolean hasLabel(String text) {
        for (Node n : window.root.lookupAll(".label")) if (n instanceof Label l && l.getText() != null && l.getText().contains(text)) return true;
        return false;
    }
}
