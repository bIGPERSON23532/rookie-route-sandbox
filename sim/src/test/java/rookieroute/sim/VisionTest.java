package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import rookieroute.game.Alliance;
import rookieroute.game.Sizes;

/** Programs that work on real pictures with OpenCV, in a process of their own as in the app. */
class VisionTest {
    private static final String IMPORTS = """
            import com.qualcomm.robotcore.eventloop.opmode.*;
            import java.util.*;
            import org.firstinspires.ftc.robotcore.external.hardware.camera.*;
            import org.firstinspires.ftc.robotcore.external.navigation.*;
            import org.firstinspires.ftc.robotcore.internal.camera.calibration.CameraCalibration;
            import org.firstinspires.ftc.vision.*;
            import org.firstinspires.ftc.vision.apriltag.*;
            import org.opencv.core.*;
            import org.opencv.imgproc.Imgproc;
            import org.openftc.easyopencv.*;
            """;

    private record Seen(String telemetry, CameraView view) {}
    private static Seen run(String body, RobotSetup setup, World world) throws Exception {
        Compiler.Result program = new Compiler().compile(Map.of("Test.java", IMPORTS + "@TeleOp public class Test extends LinearOpMode {\n" + body + "\n}"));
        assertTrue(program.ok(), program.problems().toString());
        Session session = new Session(world, setup);
        StudentProcess process = new StudentProcess();
        CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
        process.run("Test", program.classes(), setup, session, end::complete);
        session.start();
        AtomicReference<CameraView> view = new AtomicReference<>();
        long limit = System.nanoTime() + 25_000_000_000L;
        while (!end.isDone()) { assertTrue(System.nanoTime() < limit, "took too long"); session.tick(20); if (session.view() != null) view.set(session.view()); Thread.sleep(1); }
        assertEquals("", end.get().message());
        return new Seen(session.telemetry(), view.get());
    }

    private static double[] numbers(String text) { return java.util.Arrays.stream(text.trim().split("\\s+")).mapToDouble(Double::parseDouble).toArray(); }

    /** In front of blue's raised CELL, looking up at its tags. */
    private static final RobotSetup LOOKS_UP = RobotSetup.of(RobotSetup.Kind.LAUNCHER).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT_UP);
    private static World biobuzz(double inchesX, double inchesY, double degrees) {
        double half = Sizes.INSIDE / 2;
        return new World(RobotSetup.Kind.LAUNCHER, Setting.biobuzz(Alliance.BLUE, rookieroute.game.Staging.Start.BY_THE_HIVE, false).at(RobotState.at((inchesX + half) * Sizes.INCH, (inchesY + half) * Sizes.INCH, Math.toRadians(degrees))), Variation.NONE);
    }

    @Test void theSdksTagsAreFoundInThePicture() throws Exception {
        World world = biobuzz(12.76 - 6, 62, -90); // the camera is 6 inches left of the robot's middle
        Seen seen = run("""
                public void runOpMode() {
                    AprilTagProcessor tags = AprilTagProcessor.easyCreateWithDefaults();
                    VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), tags);
                    waitForStart();
                    sleep(1500);
                    for (AprilTagDetection d : tags.getDetections()) {
                        AprilTagClusterDetection c = (AprilTagClusterDetection) d;
                        telemetry.addLine(String.format(Locale.US, "%s;%d;%.2f %.2f %.2f %.2f %.2f", c.metadata.name, c.percentClusterFound, c.ftcPose.x, c.ftcPose.y, c.ftcPose.z, c.ftcPose.yaw, c.ftcPose.range));
                    }
                    telemetry.update();
                }""", LOOKS_UP, world);
        String line = seen.telemetry().lines().filter(l -> l.startsWith("BLUE SCORING")).findFirst().orElseThrow(() -> new AssertionError("nothing found: " + seen.telemetry()));
        String[] parts = line.split(";");
        assertEquals("100", parts[1], line);
        double[] at = numbers(parts[2]);

        // The library measures from the middle of the CELL's opening. Camera: 7 inches in front of the robot's middle and 8 up.
        double tags = java.util.Arrays.stream(rookieroute.game.Tags.corners(1, 0, 1)).mapToDouble(c -> c[2]).average().orElseThrow(), up = tags + 5.622, tilt = Math.toRadians(30);
        double y = Sizes.CELL_MOUTH * Math.cos(tilt) - up * Math.sin(tilt), z = Sizes.PIVOT_Z + up * Math.cos(tilt) + Sizes.CELL_MOUTH * Math.sin(tilt);
        
        double away = 55 - y, higher = z - 8, looks = Math.toRadians(35);
        assertEquals(0, at[0], 0.3, line);
        assertEquals(away * Math.cos(looks) + higher * Math.sin(looks), at[1], 1, line);
        assertEquals(higher * Math.cos(looks) - away * Math.sin(looks), at[2], 0.5, line);
        assertEquals(0, at[3], 1.5, line);
        assertTrue(seen.view().marks().size() >= 4);
    }


    @Test void aProcessorOfYourOwnGetsPixels() throws Exception {
        World world = biobuzz(12.76, -40, 90);
        Seen seen = run("""
                static class Yellow implements VisionProcessor {
                    volatile double part; Mat mask = new Mat(), hsv = new Mat();
                    public void init(int width, int height, CameraCalibration calibration) { if (calibration.focalLengthX < 500) throw new RuntimeException("no lens"); }
                    public Object processFrame(Mat frame, long time) {
                        Imgproc.cvtColor(frame, hsv, Imgproc.COLOR_RGB2HSV);
                        Core.inRange(hsv, new Scalar(15, 120, 120), new Scalar(35, 255, 255), mask);
                        part = Core.countNonZero(mask) / (double) frame.total();
                        Imgproc.rectangle(frame, new Point(0, 0), new Point(100, 100), new Scalar(255, 0, 0, 255), -1);
                        return 7;
                    }
                    public void onDrawFrame(android.graphics.Canvas canvas, int w, int h, float scale, float density, Object context) { canvas.drawCircle(w / 2f, h / 2f, 10 * (Integer) context, new android.graphics.Paint()); }
                }
                public void runOpMode() {
                    Yellow yellow = new Yellow();
                    VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), yellow);
                    waitForStart();
                    sleep(1500);
                    telemetry.addLine(String.format(Locale.US, "%.5f", yellow.part));
                    telemetry.update();
                }""", RobotSetup.of(RobotSetup.Kind.LAUNCHER).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT), world);
        assertTrue(numbers(seen.telemetry())[0] > 0.0002, seen.telemetry());
        CameraView.Frame frame = seen.view().frame();
        assertEquals(240, frame.height());
        assertEquals(255, frame.pixels()[3 * (320 * 20 + 20)] & 255, "what the code drew is shown");
        assertEquals(0, frame.pixels()[3 * (320 * 20 + 20) + 1] & 255);
        assertEquals(1, seen.view().marks().size());
    }

    @Test void easyOpenCvPipelinesRun() throws Exception {
        World world = new World(RobotSetup.Kind.ARM);
        Seen seen = run("""
                static class Count extends OpenCvPipeline {
                    int pictures; Mat grey = new Mat();
                    public Mat processFrame(Mat input) { pictures++; Imgproc.cvtColor(input, grey, Imgproc.COLOR_RGBA2GRAY); return grey; }
                }
                public void runOpMode() {
                    Count count = new Count();
                    OpenCvWebcam camera = OpenCvCameraFactory.getInstance().createWebcam(hardwareMap.get(WebcamName.class, "Webcam 1"));
                    camera.setPipeline(count);
                    camera.openCameraDeviceAsync(new OpenCvCamera.AsyncCameraOpenListener() {
                        public void onOpened() { camera.startStreaming(320, 240, OpenCvCameraRotation.UPRIGHT); }
                        public void onError(int code) {}
                    });
                    waitForStart();
                    sleep(2000);
                    telemetry.addLine(count.pictures + " " + count.grey.width());
                    telemetry.update();
                }""", RobotSetup.of(RobotSetup.Kind.ARM).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT), world);
        double[] n = numbers(seen.telemetry());
        assertTrue(n[0] >= 30 && n[0] <= 45, String.format(Locale.US, "%f pictures", n[0]));
        assertEquals(320, n[1]);
        assertNotNull(seen.view().frame());
    }
}
