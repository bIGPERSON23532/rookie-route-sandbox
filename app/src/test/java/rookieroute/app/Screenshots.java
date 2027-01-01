package rookieroute.app;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Transform;
import javax.imageio.ImageIO;
import rookieroute.sim.FieldState;
import rookieroute.sim.RobotState;
import rookieroute.sim.StarterCode;
import rookieroute.sim.World;

/** Opens the real window, works through it, and saves a picture of each step. */
public final class Screenshots {
    private record Step(Runnable action, double seconds, BooleanSupplier ready, String picture) {}
    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();

    public static void main(String[] args) throws IOException {
        File folder = new File(args[0]);
        folder.mkdirs();
        String only = args.length > 1 ? args[1] : "";
        SandboxApp.afterStart = window -> {
            if (only.isEmpty()) plan(window);
            if (only.isEmpty() || only.equals("launcher")) planLauncher(window);
            if (only.isEmpty() || only.equals("camera")) planCamera(window);
            if (only.isEmpty() || only.equals("sharing")) planSharing(window);
            if (only.isEmpty() || only.equals("suite")) planSuite(window);
            run(window, folder);
        };
        Path projects = Files.createTempDirectory("rookie-route-pictures").resolve("projects");
        fill(new Projects(projects, new Settings(projects.resolve("settings.properties"))));
        Files.createDirectory(projects.resolve("From a friend"));
        Files.writeString(projects.resolve("From a friend/TankDrive.java"), StarterCode.TANK.files().get("TankDrive.java"));
        Application.launch(SandboxApp.class, "--projects=" + projects);
    }

    /** Some projects, as a student might have them. */
    private static void fill(Projects projects) throws IOException {
        String[] names = {"Old tank bot", "Parking", "Square dance", "Team practice", "Arm Robot"};
        for (int i = 0; i < names.length; i++) {
            StarterCode.Start start = i == 0 ? StarterCode.TANK : StarterCode.ARM;
            Projects.Project p = projects.create(names[i], start);
            if (names[i].equals("Arm Robot")) continue;
            FieldState field = World.start(start.robot());
            double x = World.START.x(), y = World.START.y(), heading = World.START.heading();
            java.util.Set<Integer> dots = new java.util.LinkedHashSet<>();
            for (int step = 0; step < 60 + 45 * i; step++) {
                heading -= i == 1 ? 0 : i == 2 ? (step % 60 > 45 ? 0.1 : 0) : 0.05 * Math.sin(step / 20.0 + i);
                x = Math.max(0.35, Math.min(3.3, x + 0.014 * Math.cos(heading)));
                y = Math.max(0.35, Math.min(3.3, y + 0.014 * Math.sin(heading)));
                for (int r = -1; r <= 1; r++) for (int c = -1; c <= 1; c++) {
                    int column = (int) (x / World.FIELD_SIZE * 36) + c, row = (int) ((World.FIELD_SIZE - y) / World.FIELD_SIZE * 36) + r;
                    if (Math.abs(r) + Math.abs(c) < 2 && column >= 0 && column < 36 && row >= 0 && row < 36) dots.add(row * 36 + column);
                }
            }
            projects.remember(p, new FieldState(new RobotState(x, y, heading, 0, 0, 0, 0, -0.2 + i * 0.25, 0.4), field.blocks()), dots.stream().mapToInt(n -> n).toArray());
        }
    }

    private static Button button(SandboxWindow w, String name) {
        return w.root.lookupAll(".button").stream().filter(n -> n instanceof Button b && (name.equals(b.getText()) || name.equals(b.getAccessibleText()))).map(n -> (Button) n).findFirst().orElseThrow();
    }

    private static double[] pad(double x, double y, double turn, int buttons) { return new double[] {x, y, turn, 0, 0, 0, buttons}; }

    private static void plan(SandboxWindow w) {
        step(() -> {}, 2, () -> true, "home-dark");
        step(() -> w.setLook(Look.LIGHT), 2, () -> true, "home-light");
        step(() -> button(w, "New project").fire(), 0.5, () -> true, "new-light");
        step(() -> { button(w, "Cancel").fire(); w.setLook(Look.DARK); button(w, "Open Arm Robot").fire(); }, 1.2, () -> w.driver.isLoaded(), "code-dark");
        step(() -> button(w, "New file").fire(), 0.5, () -> true, "new-file-dark");
        step(() -> { button(w, "Cancel").fire(); w.files.editor().caretToEndOfLine(23); w.files.editor().type("\n        int speed = 1"); }, 1.5, () -> true, "mistake-dark");
        step(() -> { w.files.editor().type(";"); w.setLook(Look.LIGHT); }, 1.2, () -> true, "code-light");
        step(() -> w.open(SandboxWindow.Mode.DRIVE), 1, () -> true, "init-light");
        step(() -> button(w, "Autonomous").fire(), 0.3, () -> true, "list-light");
        step(() -> { button(w, "Stack a Block").fire(); w.setLook(Look.DARK); w.driver.init(); }, 0.6, () -> w.driver.state() == Driver.State.READY, "ready-dark");
        step(() -> w.driver.start(), 1.9, () -> true, "grab-dark");
        step(() -> w.field.setCamera(FieldView.Camera.FOLLOW), 2.6, () -> true, "carry-dark");
        step(() -> w.setLook(Look.LIGHT), 1, () -> w.driver.state() == Driver.State.STOPPED, "stacked-light");
        step(() -> { w.driver.init(); }, 0.6, () -> w.driver.state() == Driver.State.READY && !w.driver.telemetry().isEmpty(), "ready-light");
        step(() -> { w.driver.start(); w.setLook(Look.DARK); w.field.setCamera(FieldView.Camera.FREE); w.gamepad = () -> pad(-0.6, -0.2, 0.25, 1 << 4); }, 1.6, () -> true, "running-dark");
        step(() -> { w.gamepad = w.pad::state; w.driver.stop(); }, 0.6, () -> w.driver.state() == Driver.State.STOPPED, "stopped-dark");
        step(() -> { button(w, "Configuration").fire(); w.root.lookupAll(".text-field").stream().filter(n -> "DcMotor on port 0".equals(n.getAccessibleText())).findFirst().orElseThrow().requestFocus(); }, 0.6, () -> true, "configuration-dark");
        step(() -> { w.setLook(Look.LIGHT); javafx.scene.control.TextField f = (javafx.scene.control.TextField) w.root.lookupAll(".text-field").stream().filter(n -> "Servo on port 0".equals(n.getAccessibleText())).findFirst().orElseThrow(); f.requestFocus(); f.setText("gripper"); f.fireEvent(new javafx.event.ActionEvent()); }, 0.6, () -> true, "renamed-light");
        step(() -> { button(w, "Back to Driver Station").fire(); w.driver.init(); }, 0.6, () -> w.driver.error() != null, "error-light");
        step(() -> { w.setLook(Look.DARK); w.field.setCamera(FieldView.Camera.ABOVE); }, 1.2, () -> true, "above-dark");
        step(() -> { w.field.setLook(Look.DARK, RobotModel.biggest(Look.DARK)); w.field.setCamera(FieldView.Camera.FOLLOW); }, 1.5, () -> true, "biggest-dark");
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); }, 1.5, () -> true, "home-again-dark");
        step(() -> button(w, "Open Old tank bot").fire(), 1.2, () -> w.driver.isLoaded(), "tank-dark");
    }

    /** The launcher robot, from making a project to a goal that tips. */
    private static void planLauncher(SandboxWindow w) {
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); button(w, "New project").fire(); }, 1, () -> true, "launcher-new-dark");
        step(() -> { button(w, "Create").fire(); }, 1.5, () -> w.driver.isLoaded(), "launcher-code-dark");
        step(() -> w.open(SandboxWindow.Mode.DRIVE), 0.6, () -> true, "launcher-drive-dark");
        step(() -> button(w, "Autonomous").fire(), 0.3, () -> true, "launcher-list-dark");
        step(() -> { button(w, "Launch Four").fire(); w.driver.init(); w.field.setCamera(FieldView.Camera.FOLLOW); }, 1.5, () -> w.driver.state() == Driver.State.READY, "launcher-close-dark");
        step(() -> { w.driver.start(); w.field.setCamera(FieldView.Camera.FREE); }, 2.7, () -> true, "launching-dark");
        step(() -> w.setLook(Look.LIGHT), 1, () -> w.driver.state() == Driver.State.STOPPED, "launched-light");
        step(() -> { w.field.setCamera(FieldView.Camera.FOLLOW); }, 1.2, () -> true, "launcher-close-light");
        step(() -> { w.field.setCamera(FieldView.Camera.DRIVER); w.setLook(Look.DARK); }, 1.2, () -> true, "launcher-driver-dark");
        step(() -> w.open(SandboxWindow.Mode.HOME), 1.5, () -> true, "launcher-home-dark");
    }

    /** Every workspace on the BIOBUZZ field: debugging, a MATCH, many runs and a log. */
    private static void planSuite(SandboxWindow w) {
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); button(w, "New project").fire(); button(w, "Create").fire(); }, 2, () -> w.driver.isLoaded(), "suite-code-dark");
        step(() -> w.setLook(Look.LIGHT), 0.5, () -> true, "suite-code-light");
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.ROBOT); }, 1.5, () -> true, "suite-robot-dark");
        step(() -> { w.open(SandboxWindow.Mode.DRIVE); w.root.applyCss(); w.root.layout(); combo(w, "Field", rookieroute.sim.Field.BIOBUZZ); w.driveTools.show("Score"); }, 1.5, () -> true, "suite-drive-dark");
        step(() -> { button(w, "Autonomous").fire(); button(w, "Launch Four").fire(); w.driver.init(); }, 1, () -> w.driver.state() == Driver.State.READY, "suite-ready-dark");
        step(() -> w.driver.start(), 5, () -> true, "suite-auto-dark");
        step(() -> { w.setLook(Look.LIGHT); w.driveTools.show("Graph"); }, 2, () -> w.driver.state() == Driver.State.STOPPED, "suite-graph-light");
        step(() -> { w.timeline.lookAt(4); w.setLook(Look.DARK); }, 1, () -> true, "suite-back-dark");
        step(() -> { w.open(SandboxWindow.Mode.CODE); w.files.openFile("LaunchFour.java"); w.files.editor().toggleBreakpoint(41); w.open(SandboxWindow.Mode.DRIVE); w.driver.resetField(); w.driver.select(w.driver.opModes().stream().filter(m -> m.name().equals("Launch Four")).findFirst().orElseThrow()); w.driver.init(); }, 1, () -> w.driver.state() == Driver.State.READY, "suite-breakpoint-dark");
        step(() -> w.driver.start(), 1, () -> w.driver.stopped() != null, "suite-stopped-dark");
        step(() -> w.setLook(Look.LIGHT), 0.5, () -> true, "suite-stopped-light");
        step(() -> { w.files.editor("LaunchFour.java").toggleBreakpoint(41); w.driver.pause(false); w.driver.stop(); w.open(SandboxWindow.Mode.RUNS); }, 1.5, () -> w.driver.state() == Driver.State.STOPPED, "suite-runs-light");
        step(() -> button(w, "Run").fire(), 2, () -> !w.runs.isRunning(), "suite-many-light");
        step(() -> w.setLook(Look.DARK), 0.5, () -> true, "suite-many-dark");
        step(() -> w.open(SandboxWindow.Mode.LOGS), 1, () -> true, "suite-logs-dark");
        step(() -> { w.open(SandboxWindow.Mode.HOME); button(w, "New project").fire(); }, 0.8, () -> true, "suite-new-dark");
        step(() -> { pickChoice(w, "Launcher and lift robot"); button(w, "Create").fire(); }, 1.5, () -> w.driver.isLoaded() && w.driver.setup().kind() == rookieroute.sim.RobotSetup.Kind.FORAGER, "suite-lift-code-dark");
        step(() -> w.open(SandboxWindow.Mode.ROBOT), 1.5, () -> true, "suite-lift-robot-dark");
        step(() -> { w.open(SandboxWindow.Mode.DRIVE); w.driver.select(w.driver.opModes().stream().filter(m -> m.name().equals("Launcher And Lift")).findFirst().orElseThrow()); w.field.setCamera(FieldView.Camera.FOLLOW); w.driver.init(); }, 1, () -> w.driver.state() == Driver.State.READY, "suite-lift-ready-dark");
        step(() -> { w.driver.start(); w.gamepad = () -> pad(0, 0, 0, 1 << 4); }, 4, () -> true, "suite-lift-up-dark");
        step(() -> w.setLook(Look.LIGHT), 0.5, () -> true, "suite-lift-up-light");
        step(() -> { w.gamepad = w.pad::state; w.driver.stop(); w.field.setCamera(FieldView.Camera.FREE); }, 0.5, () -> w.driver.state() == Driver.State.STOPPED, "suite-lift-stopped-light");
        step(() -> { try { w.driver.past().save(java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "suite-run.wpilog")); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } w.open(SandboxWindow.Mode.LOGS); w.logs.open(new java.io.File(System.getProperty("java.io.tmpdir"), "suite-run.wpilog")); }, 1, () -> w.logs.log() != null, "suite-log-light");
        step(() -> w.setLook(Look.DARK), 0.5, () -> true, "suite-log-dark");
        step(() -> w.open(SandboxWindow.Mode.HOME), 1.5, () -> true, "suite-home-dark");
        step(() -> w.setLook(Look.LIGHT), 1.5, () -> true, "suite-home-light");
    }
    @SuppressWarnings("unchecked") private static <T> void combo(SandboxWindow w, String name, T value) { w.root.lookupAll(".combo-box").stream().filter(n -> name.equals(n.getAccessibleText())).map(n -> (javafx.scene.control.ComboBox<T>) n).findFirst().orElseThrow().setValue(value); }

    /** A camera, the tags around the field, and driving to one. */
    private static void planCamera(SandboxWindow w) {
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); button(w, "Open Arm Robot").fire(); }, 1.2, () -> w.driver.isLoaded(), "camera-before-dark");
        step(() -> { w.open(SandboxWindow.Mode.CODE); button(w, "Add a sensor").fire(); pickChoice(w, "Camera"); }, 0.6, () -> true, "camera-add-dark");
        step(() -> { button(w, "Add sensor").fire(); button(w, "New file").fire(); pickChoice(w, "Drive to a tag"); }, 0.6, () -> true, "camera-new-file-dark");
        step(() -> button(w, "Create").fire(), 1.5, () -> w.driver.isLoaded(), "camera-code-dark");
        step(() -> button(w, "Send to robot").fire(), 1, () -> w.mode() == SandboxWindow.Mode.DRIVE, "camera-drive-dark");
        step(() -> w.field.setCamera(FieldView.Camera.FOLLOW), 1.5, () -> true, "camera-follow-dark");
        step(() -> { button(w, "TeleOp").fire(); button(w, "Drive To Tag").fire(); w.driver.init(); w.field.setCamera(FieldView.Camera.DRIVER); }, 1, () -> w.driver.state() == Driver.State.READY, "camera-ready-dark");
        step(() -> { w.driver.start(); w.gamepad = () -> pad(0, 0, 0, 1 << 8); }, 5, () -> true, "camera-there-dark");
        step(() -> { w.gamepad = w.pad::state; w.setLook(Look.LIGHT); w.field.setCamera(FieldView.Camera.FREE); }, 1, () -> true, "camera-there-light");
        step(() -> { w.driver.stop(); w.field.setCamera(FieldView.Camera.ABOVE); }, 1.2, () -> w.driver.state() == Driver.State.STOPPED, "camera-above-light");
        step(() -> { w.driver.resetField(); w.open(SandboxWindow.Mode.CODE); w.files.editor().setText(COLORS); }, 1.5, () -> true, "camera-colors-code-light");
        step(() -> { button(w, "Send to robot").fire(); w.field.setCamera(FieldView.Camera.FREE); }, 1, () -> w.mode() == SandboxWindow.Mode.DRIVE, "camera-off-light");
        step(() -> { button(w, "TeleOp").fire(); button(w, "Colors").fire(); w.driver.init(); }, 2, () -> w.driver.view() != null, "camera-colors-light");
        step(() -> { w.driver.start(); w.setLook(Look.DARK); w.gamepad = () -> pad(0.5, -0.2, 0, 0); }, 1.2, () -> true, "camera-colors-dark");
        step(() -> button(w, "Hide").fire(), 0.3, () -> true, "camera-hidden-dark");
        step(() -> { button(w, "Show camera").fire(); w.gamepad = w.pad::state; w.driver.stop(); w.open(SandboxWindow.Mode.HOME); }, 1, () -> true, "camera-home-dark");
    }

    private static final String COLORS = """
            import com.qualcomm.robotcore.eventloop.opmode.*;
            import com.qualcomm.robotcore.hardware.*;
            import android.graphics.Color;
            import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
            import org.firstinspires.ftc.vision.VisionPortal;
            import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
            import org.firstinspires.ftc.vision.opencv.*;

            @TeleOp(name = "Colors")
            public class DriveToTag extends LinearOpMode {
                ColorBlobLocatorProcessor find(ColorRange color) {
                    return new ColorBlobLocatorProcessor.Builder().setTargetColorRange(color).setDrawContours(true)
                            .setContourMode(ColorBlobLocatorProcessor.ContourMode.EXTERNAL_ONLY).build();
                }
                @Override public void runOpMode() {
                    ColorBlobLocatorProcessor red = find(ColorRange.RED), blue = find(ColorRange.BLUE), yellow = find(ColorRange.YELLOW);
                    PredominantColorProcessor middle = new PredominantColorProcessor.Builder().setRoi(ImageRegion.asUnityCenterCoordinates(-0.1, 0.1, 0.1, -0.1))
                            .setSwatches(PredominantColorProcessor.Swatch.values()).build();
                    VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), red, blue, yellow, middle, AprilTagProcessor.easyCreateWithDefaults());
                    DcMotor leftFront = hardwareMap.get(DcMotor.class, "front_left_drive"), leftBack = hardwareMap.get(DcMotor.class, "back_left_drive");
                    DcMotor rightFront = hardwareMap.get(DcMotor.class, "front_right_drive"), rightBack = hardwareMap.get(DcMotor.class, "back_right_drive");
                    leftFront.setDirection(DcMotor.Direction.REVERSE);
                    leftBack.setDirection(DcMotor.Direction.REVERSE);
                    while (opModeInInit() || opModeIsActive()) {
                        double y = -gamepad1.left_stick_y, x = gamepad1.left_stick_x;
                        if (isStarted()) { leftFront.setPower(y + x); leftBack.setPower(y - x); rightFront.setPower(y - x); rightBack.setPower(y + x); }
                        for (ColorBlobLocatorProcessor.Blob blob : red.getBlobs()) telemetry.addData("red", "%.0f, %.0f, area %d", blob.getBoxFit().center.x, blob.getBoxFit().center.y, blob.getContourArea());
                        telemetry.addData("Middle", middle.getAnalysis().closestSwatch);
                        telemetry.update();
                    }
                }
            }
            """;

    private static void pickChoice(SandboxWindow w, String title) {
        w.root.lookupAll(".start-choice").stream().map(n -> (javafx.scene.control.ToggleButton) n).filter(b -> title.equals(b.getAccessibleText())).findFirst().orElseThrow().fire();
    }

    /** Suggestions in the editor, and the question before someone else's code runs. */
    private static void planSharing(SandboxWindow w) {
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); button(w, "Open Arm Robot").fire(); }, 1.2, () -> w.driver.isLoaded(), "suggest-code-dark");
        step(() -> { w.files.editor().focus(); w.files.editor().caretToEndOfLine(21); w.files.editor().type("\n        gamepad1.le"); }, 0.6, () -> true, "suggest-dark");
        step(() -> { w.setLook(Look.LIGHT); w.files.editor().type("ft_stick_y;\n        s"); }, 0.6, () -> true, "suggest-light");
        step(() -> { w.files.editor().type("leep(1);\n        Servo hand = hardwareMap.get(Servo.class, \""); }, 0.6, () -> true, "suggest-name-light");
        step(() -> { w.files.editor().type("claw_servo\");"); int last = w.files.editor().text().split("\n").length; w.files.editor().caretToEndOfLine(last - 2); w.files.editor().type("\n        i"); }, 0.6, () -> true, "suggest-above-light");
        step(() -> { w.setLook(Look.DARK); w.open(SandboxWindow.Mode.HOME); button(w, "Open From a friend").fire(); }, 1.2, () -> w.driver.isLoaded(), "friend-code-dark");
        step(() -> { w.open(SandboxWindow.Mode.DRIVE); }, 0.6, () -> true, "friend-drive-dark");
        step(() -> button(w, "INIT").fire(), 0.6, () -> true, "warning-dark");
        step(() -> w.setLook(Look.LIGHT), 0.6, () -> true, "warning-light");
    }

    private static void run(SandboxWindow w, File folder) {
        new AnimationTimer() {
            long from;
            boolean acted;
            @Override public void handle(long now) {
                if (STEPS.isEmpty()) { stop(); Platform.exit(); return; }
                Step step = STEPS.peek();
                if (!acted) {
                    try { step.action.run(); } catch (RuntimeException e) { System.out.println("stuck before " + step.picture + ": " + e); System.exit(1); }
                    acted = true; from = now; return; }
                if ((now - from) / 1e9 < step.seconds || !step.ready.getAsBoolean()) {
                    if ((now - from) / 1e9 > step.seconds + 30) { System.out.println("waited too long for " + step.picture); System.exit(1); }
                    return;
                }
                save(w.root, new File(folder, step.picture + ".png"));
                STEPS.remove();
                acted = false;
            }
        }.start();
    }

    private static void step(Runnable action, double seconds, BooleanSupplier ready, String picture) { STEPS.add(new Step(action, seconds, ready, picture)); }

    private static void save(Node node, File file) {
        SnapshotParameters sharp = new SnapshotParameters();
        double scale = node.getScene().getWindow().getOutputScaleX();
        sharp.setTransform(Transform.scale(scale, scale));
        try { ImageIO.write(copy(node.snapshot(sharp, null)), "png", file); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        System.out.println(file.getName());
    }

    static BufferedImage copy(WritableImage image) {
        int width = (int) image.getWidth(), height = (int) image.getHeight();
        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) copy.setRGB(x, y, image.getPixelReader().getArgb(x, y));
        return copy;
    }
}
