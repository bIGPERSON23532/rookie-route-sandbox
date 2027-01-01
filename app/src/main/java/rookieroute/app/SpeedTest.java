package rookieroute.app;

import java.nio.file.Files;
import java.nio.file.Path;
import javafx.geometry.Pos;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;

/**
 * Draws more than the app will ever need to and counts how many frames made it to the screen. First the biggest robot on a
 * full window, then a robot on the match field with every ball rolling, then a camera and its picture, then typing in the editor
 * while the robot runs. Takes a minute.
 */
final class SpeedTest {
    private static final double SETTLE_MS = 3000, DRIVE_MS = 12000, BALLS_MS = 14000, CAMERA_MS = 14000, TYPE_MS = 12000;
    private static final double PASS_PERCENT = 95;
    private static final String TYPED = "\n        // checking how fast typing is while the robot drives\n        double speed = 0.5 * Math.max(1, 2);\n        telemetry.addData(\"speed\", speed);";

    /** Drives, and looks for tags and two colors, so the picture has as much drawn on it as it ever will. */
    private static final String FINDER = """
            import com.qualcomm.robotcore.eventloop.opmode.*;
            import com.qualcomm.robotcore.hardware.*;
            import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
            import org.firstinspires.ftc.vision.VisionPortal;
            import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
            import org.firstinspires.ftc.vision.opencv.*;

            @TeleOp(name = "Finder")
            public class Finder extends LinearOpMode {
                private ColorBlobLocatorProcessor find(ColorRange color) {
                    return new ColorBlobLocatorProcessor.Builder().setTargetColorRange(color).setDrawContours(true)
                            .setContourMode(ColorBlobLocatorProcessor.ContourMode.EXTERNAL_ONLY).build();
                }

                @Override public void runOpMode() {
                    ColorBlobLocatorProcessor purple = find(ColorRange.ARTIFACT_PURPLE), green = find(ColorRange.ARTIFACT_GREEN);
                    VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), purple, green, AprilTagProcessor.easyCreateWithDefaults());
                    DcMotor[] motors = {hardwareMap.dcMotor.get("left_front_drive"), hardwareMap.dcMotor.get("left_back_drive"), hardwareMap.dcMotor.get("right_front_drive"), hardwareMap.dcMotor.get("right_back_drive")};
                    motors[0].setDirection(DcMotor.Direction.REVERSE);
                    motors[1].setDirection(DcMotor.Direction.REVERSE);
                    waitForStart();
                    while (opModeIsActive()) {
                        for (int i = 0; i < 4; i++) motors[i].setPower(-gamepad1.left_stick_y + (i < 2 ? 1 : -1) * gamepad1.right_stick_x);
                        telemetry.addData("Purple", purple.getBlobs().size());
                        telemetry.addData("Green", green.getBlobs().size());
                        telemetry.update();
                    }
                }
            }
            """;

    private final SandboxWindow window;
    private final Stage stage;
    private final String reportFile;
    private final FrameTimes driving = new FrameTimes(), rolling = new FrameTimes(), filming = new FrameTimes(), typing = new FrameTimes();
    private double time;
    private int letters;
    private boolean ballsNow, cameraNow, typingNow, done;
    private double nextKick, nextLook;

    SpeedTest(SandboxWindow window, Stage stage, String reportFile) { this.window = window; this.stage = stage; this.reportFile = reportFile; }

    void start() {
        stage.setMaximized(true);
        window.field.setLook(window.look(), RobotModel.biggest(window.look()));
        window.gamepad = () -> new double[] {0, -0.75, 0.32 + 0.3 * Math.sin(time / 900), 0, 0, 0, time % 4000 < 2000 ? 1 << 4 : 1 << 5}; // the arm goes up and down too
        window.open(SandboxWindow.Mode.DRIVE);
        window.eachFrame = this::frame;
    }

    private void frame(double ms) {
        if (done) return;
        time += ms;
        window.field.model().swingArms(time / 1000);
        // Keep the program running, whatever state the switch between views left it in.
        if (window.driver.state() == Driver.State.STOPPED && window.driver.isLoaded()) window.driver.init();
        else if (window.driver.state() == Driver.State.READY) window.driver.start();
        if (time < SETTLE_MS) return;
        if (time < SETTLE_MS + DRIVE_MS) { driving.add(ms); return; }
        double balls = time - SETTLE_MS - DRIVE_MS;
        if (!ballsNow) {
            ballsNow = true;
            window.openStarter(StarterCode.FORAGER);
            window.gamepad = () -> new double[] {0, -0.5, 0.4 * Math.sin(time / 900), 0, 0, 1, 1 << 9}; // takes in balls and launches them
        }
        if (balls < BALLS_MS) {
            if (balls > nextKick) { window.driver.kickBalls(); nextKick = balls + 1500; }
            if (balls > 2000) rolling.add(ms); // the first two seconds are for loading the program
            return;
        }
        balls -= BALLS_MS;
        if (!cameraNow) {
            cameraNow = true;
            window.openProgram(RobotSetup.of(RobotSetup.Kind.FORAGER).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT), java.util.Map.of("Finder.java", FINDER), "Finder.java");
            window.gamepad = () -> new double[] {0, -0.4, 0.5 * Math.sin(time / 900), 0, 0, 0, 0};
        }
        if (balls < CAMERA_MS) {
            if (balls > nextLook) { window.driver.kickBalls(); nextLook = balls + 1500; }
            if (balls > 2500 && window.driver.view() != null) filming.add(ms);
            return;
        }
        balls -= CAMERA_MS;
        if (!typingNow) {
            typingNow = true;
            window.open(SandboxWindow.Mode.CODE);
            window.files.editor().caretToEndOfLine(26);
        }
        double typed = balls - 1500; // time for the switch to settle
        if (typed < 0) return;
        if (typed > TYPE_MS) { finish(); return; }
        typing.add(ms);
        if (typed / 80 > letters) window.files.editor().type(String.valueOf(TYPED.charAt(letters++ % TYPED.length()))); // about 12 letters a second
    }

    private void finish() {
        done = true;
        window.driver.stop();
        double worst = Math.min(driving.shownPercent(), Math.min(filming.shownPercent(), Math.min(rolling.shownPercent(), typing.shownPercent())));
        String result = worst >= PASS_PERCENT ? "Pass" : "Too slow";
        String report = String.format("""
                %s
                Driving: %s
                Balls:   %s
                Camera:  %s
                Typing:  %s
                Window %.0f x %.0f at %.0f%%, %d meshes, %s, JavaFX %s, %d processors
                """, result, line(driving), line(rolling), line(filming), line(typing), stage.getWidth(), stage.getHeight(), stage.getRenderScaleX() * 100, window.field.model().meshes(), pipeline(), SelfCheck.javaFxVersion(), Runtime.getRuntime().availableProcessors());
        if (reportFile != null) {
            try { Files.writeString(Path.of(reportFile), report); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
            stage.close();
            return;
        }
        showResult(window, stage, result, report);
    }

    static void showResult(SandboxWindow window, Stage stage, String result, String report) {
        HBox buttons = new HBox(12, Ui.button("Copy result", () -> { ClipboardContent text = new ClipboardContent(); text.putString(report); Clipboard.getSystemClipboard().setContent(text); }, "primary"), Ui.button("Close", stage::close, "glass"));
        buttons.setAlignment(Pos.CENTER_LEFT);
        new Popup(window.root).show(buttons.getChildren().get(0), Ui.label(result, "title"), Ui.label(report.substring(report.indexOf('\n') + 1).strip(), "mono"), buttons);
    }

    private static String line(FrameTimes t) {
        return String.format("%.1f%% of screen refreshes had a new frame, %.1f a second, freezes over 50 ms: %d, longest gap %.0f ms", t.shownPercent(), t.perSecond(), t.freezes(), t.longest());
    }

    private static String pipeline() { return com.sun.prism.GraphicsPipeline.getPipeline().getClass().getSimpleName(); }
}
