package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ftcsim.FieldTag;
import ftcsim.RobotBridge;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import rookieroute.sim.RobotSetup.Kind;
import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Sensor;
import rookieroute.sim.RobotSetup.Type;

/** What a camera on the robot sees, checked against where the robot really is. */
class CameraTest {
    private static final Compiler COMPILER = new Compiler();
    private static final double INCH = 0.0254, MIDDLE = World.FIELD_SIZE / 2;
    private static final int GAMEPAD_LEFT_BUMPER = 1 << 8;

    private static RobotSetup with(Kind kind, Place... places) {
        RobotSetup setup = RobotSetup.of(kind);
        for (Place place : places) setup = setup.add(Type.CAMERA, place);
        return setup;
    }

    private static List<Integer> tags(Kind kind, RobotState at, Place place) { return tags(new World(kind, at), with(kind, place).sensors().get(0)); }
    private static List<Integer> tags(World world, Sensor camera) {
        double[] seen = world.read(camera);
        List<Integer> ids = new ArrayList<>();
        for (int i = 1; i < RobotBridge.CAMERA_SHAPES && seen[i] != 0; i += RobotBridge.CAMERA_TAG_LENGTH) ids.add((int) seen[i]);
        return ids;
    }

    /** Runs a program to its end and gives back its telemetry. */
    private static String run(String source, RobotSetup setup, World world, int buttons, double seconds, Consumer<Session> each) throws Exception {
        Compiler.Result program;
        synchronized (COMPILER) { program = COMPILER.compile(Map.of("Test.java", source.replaceFirst("class \\w+ extends", "class Test extends"))); }
        assertTrue(program.ok(), program.problems().toString());
        Session session = new Session(world, setup);
        StudentProcess process = new StudentProcess();
        double[] pad = new double[7];
        pad[6] = buttons;
        process.setGamepads(pad, new double[7]);
        CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
        process.run("Test", program.classes(), setup, session, end::complete);
        session.start();
        long limit = System.nanoTime() + 25_000_000_000L;
        while (!end.isDone() && session.secondsSinceStart() < seconds) {
            assertTrue(System.nanoTime() < limit, "took too long");
            session.tick(20);
            synchronized (session) { each.accept(session); } // the robot moves on another thread
            Thread.sleep(1);
        }
        process.stop();
        assertEquals("", end.get(5, java.util.concurrent.TimeUnit.SECONDS).message());
        return session.telemetry();
    }

    private static String program(String body) {
        return """
                import com.qualcomm.robotcore.eventloop.opmode.*;
                import com.qualcomm.robotcore.hardware.*;
                import java.util.*;
                import org.firstinspires.ftc.robotcore.external.hardware.camera.*;
                import org.firstinspires.ftc.robotcore.external.navigation.*;
                import org.firstinspires.ftc.vision.*;
                import org.firstinspires.ftc.vision.apriltag.*;
                import org.firstinspires.ftc.vision.opencv.*;
                @TeleOp(name = "Test")
                public class Test extends LinearOpMode {
                    @Override public void runOpMode() {
                """ + body + "\n    }\n}\n";
    }

    @Test void itSeesOnlyWhatIsInFrontOfIt() {
        assertEquals(List.of(585), tags(Kind.TANK, World.START, Place.FRONT));
        assertEquals(List.of(583), tags(Kind.TANK, RobotState.at(MIDDLE, 1.2, Math.PI / 2), Place.BACK));
        assertEquals(List.of(586), tags(Kind.TANK, RobotState.at(MIDDLE, MIDDLE, 0), Place.FRONT));
        assertEquals(List.of(584), tags(Kind.TANK, RobotState.at(MIDDLE, MIDDLE, Math.PI), Place.FRONT));
        assertEquals(List.of(), tags(Kind.TANK, RobotState.at(MIDDLE, MIDDLE, Math.PI / 4), Place.FRONT), "a corner has no tag");
        assertEquals(List.of(), tags(Kind.TANK, RobotState.at(0.6, 3.25, Math.atan2(-1.42, -0.6)), Place.FRONT), "too slanted to read");
        assertEquals(List.of(), tags(Kind.TANK, RobotState.at(MIDDLE, 3.35, Math.PI / 2), Place.FRONT), "too near to fit in the picture");
    }

    @Test void somethingInFrontHidesATag() {
        RobotState at = RobotState.at(MIDDLE, 2, Math.PI / 2);
        World world = new World(Kind.TANK, at);
        Sensor camera = with(Kind.TANK, Place.FRONT).sensors().get(0);
        assertEquals(List.of(585), tags(world, camera));
        world.pieces.get(0).setPosition(MIDDLE + 0.03, 2.8, 0.21);
        assertEquals(List.of(), tags(world, camera));
    }

    @Test void theGoalDoesNotHideTheFarTag() { assertEquals(List.of(585), tags(Kind.LAUNCHER, World.LAUNCH_START, Place.FRONT)); }

    /** From many places, with the camera's real place on the robot, the tag has to say where the robot is. */
    @Test void tagsTellWhereTheRobotIs() throws Exception {
        String code = program("""
                AprilTagProcessor.Builder builder = new AprilTagProcessor.Builder()
                        .setCameraPose(new Position(DistanceUnit.INCH, SIDE, AHEAD, 8, 0), new YawPitchRollAngles(AngleUnit.DEGREES, TURNED, -90, 0, 0));
                AprilTagProcessor tags = builder.build();
                VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), tags);
                double x = 0, y = 0, z = 0, yaw = 0, range = 0, bearing = 0, tagYaw = 0;
                int count = 0;
                while (count < 40 && !isStopRequested()) {
                    List<AprilTagDetection> found = tags.getFreshDetections();
                    if (found != null && !found.isEmpty()) {
                        AprilTagDetection tag = found.get(0);
                        x += tag.robotPose.getPosition().x; y += tag.robotPose.getPosition().y; z += tag.robotPose.getPosition().z; yaw += tag.robotPose.getOrientation().getYaw();
                        range += tag.ftcPose.range; bearing += tag.ftcPose.bearing; tagYaw += tag.ftcPose.yaw;
                        count++;
                    }
                    sleep(10);
                }
                telemetry.addLine(x / count + " " + y / count + " " + z / count + " " + yaw / count + " " + range / count + " " + bearing / count + " " + tagYaw / count);
                telemetry.update();
                """);
        record Spot(Kind kind, Place place, double x, double y, double degrees, int tag) {}
        for (Spot s : List.of(new Spot(Kind.ARM, Place.FRONT, 1.5, 1.6, 80, 585), new Spot(Kind.ARM, Place.FRONT, 2.3, 2.0, 115, 585), new Spot(Kind.ARM, Place.BACK, 1.9, 2.1, -70, 585),
                new Spot(Kind.LAUNCHER, Place.BACK, 1.9, 0.95, 100, 583), new Spot(Kind.TANK, Place.FRONT, 1.9, 1.4, 10, 586), new Spot(Kind.TANK, Place.FRONT, 1.7, 2.2, -170, 584))) {
            RobotSetup setup = with(s.kind, s.place);
            RobotState at = RobotState.at(s.x, s.y, Math.toRadians(s.degrees));
            SensorShape shape = SensorShape.of(s.kind, Type.CAMERA, s.place);
            assertEquals(List.of(s.tag), tags(s.kind, at, s.place), s.toString());
            String source = code.replace("SIDE", "" + Math.round(-shape.left() / INCH)).replace("AHEAD", "" + Math.round(shape.forward() / INCH)).replace("TURNED", "" + shape.turned());
            World world = new World(s.kind, at);
            if (!s.kind.launches) for (int i = 0; i < world.pieces.size(); i++) world.pieces.get(i).setPosition(0.2 + 0.2 * i, 0.1, 0.04); // so none is under the robot and turns it
            double[] told = java.util.Arrays.stream(run(source, setup, world, 0, 10, x -> {}).split(" ")).mapToDouble(Double::parseDouble).toArray();
            assertEquals((s.x - MIDDLE) / INCH, told[0], 0.8, s + " x");
            assertEquals((s.y - MIDDLE) / INCH, told[1], 0.8, s + " y");
            assertEquals(0, told[2], 0.8, s + " z");
            assertEquals(0, Math.IEEEremainder(s.degrees - 90 - told[3], 360), 0.8, s + " yaw");

            // The same three numbers from plain geometry on the floor
            FieldTag tag = FieldTag.find(s.tag);
            double facing = Math.toRadians(s.degrees), look = facing + Math.toRadians(shape.turned());
            double cameraX = s.x + shape.forward() * Math.cos(facing) - shape.left() * Math.sin(facing), cameraY = s.y + shape.forward() * Math.sin(facing) + shape.left() * Math.cos(facing);
            double dx = tag.x + MIDDLE - cameraX, dy = tag.y + MIDDLE - cameraY;
            assertEquals(Math.hypot(dx, dy) / INCH, told[4], 0.3, s + " range");
            assertEquals(0, Math.IEEEremainder(Math.toDegrees(Math.atan2(dy, dx) - look) - told[5], 360), 0.1, s + " bearing");
            assertEquals(0, Math.IEEEremainder(180 + Math.toDegrees(look) - tag.facing + told[6], 360), 0.5, s + " tag yaw");
        }
    }

    @Test void theStreamStartsStopsAndResumes() throws Exception {
        String told = run(program("""
                AprilTagProcessor tags = AprilTagProcessor.easyCreateWithDefaults();
                VisionPortal portal = new VisionPortal.Builder().setCamera(hardwareMap.get(WebcamName.class, "Webcam 1")).addProcessor(tags).build();
                String all = portal.getCameraState() + " " + tags.getDetections().size();
                while (portal.getCameraState() != VisionPortal.CameraState.STREAMING) { }
                sleep(100);
                all += "\\n" + portal.getCameraState() + " " + tags.getDetections().size() + " " + Math.round(portal.getFps());
                portal.stopStreaming();
                all += "\\n" + portal.getCameraState();
                sleep(200);
                long kept = tags.getDetections().get(0).frameAcquisitionNanoTime;
                sleep(200);
                all += "\\n" + portal.getCameraState() + " " + (tags.getDetections().get(0).frameAcquisitionNanoTime == kept) + " " + Math.round(portal.getFps());
                portal.resumeStreaming();
                sleep(500);
                all += "\\n" + portal.getCameraState() + " " + (tags.getDetections().get(0).frameAcquisitionNanoTime > kept);
                portal.setProcessorEnabled(tags, false);
                long last = tags.getDetections().get(0).frameAcquisitionNanoTime;
                sleep(200);
                all += "\\n" + (tags.getDetections().get(0).frameAcquisitionNanoTime == last);
                portal.setProcessorEnabled(tags, true);
                int pictures = 0;
                tags.getFreshDetections();
                for (int i = 0; i < 100; i++) { sleep(10); if (tags.getFreshDetections() != null) pictures++; }
                all += "\\n" + pictures;
                portal.close();
                sleep(200);
                all += "\\n" + portal.getCameraState();
                telemetry.addLine(all);
                telemetry.update();
                """), with(Kind.TANK, Place.FRONT), new World(Kind.TANK), 0, 10, x -> {});
        assertEquals("OPENING_CAMERA_DEVICE 0\nSTREAMING 1 30\nSTOPPING_STREAM\nCAMERA_DEVICE_READY true 0\nSTREAMING true\ntrue\n30\nCAMERA_DEVICE_CLOSED", told);
    }

    @Test void smallTagsNeedLessDecimation() throws Exception {
        // Tag 583 is 2 inches wide, and this camera is about 5 feet away.
        String told = run(program("""
                AprilTagProcessor tags = AprilTagProcessor.easyCreateWithDefaults();
                VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), tags);
                sleep(1000);
                String all = "" + tags.getDetections().size();
                tags.setDecimation(2);
                sleep(100);
                telemetry.addLine(all + " " + tags.getDetections().size());
                telemetry.update();
                """), with(Kind.TANK, Place.BACK), new World(Kind.TANK, RobotState.at(MIDDLE, 1.7, Math.PI / 2)), 0, 5, x -> {});
        assertEquals("0 1", told);
    }

    @Test void twoRunsSeeTheSame() throws Exception {
        String code = program("""
                AprilTagProcessor tags = AprilTagProcessor.easyCreateWithDefaults();
                VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), tags);
                sleep(1000);
                telemetry.addLine("" + tags.getDetections().get(0).ftcPose.range);
                telemetry.update();
                """);
        String first = run(code, with(Kind.TANK, Place.FRONT), new World(Kind.TANK), 0, 5, x -> {});
        // Someone watching the hardware list must not change what the program gets.
        String second = run(code, with(Kind.TANK, Place.FRONT), new World(Kind.TANK), 0, 5, s -> s.reading(with(Kind.TANK, Place.FRONT).sensors().get(0)));
        assertEquals(first, second);
    }

    private static String sample(String name) throws IOException { return Files.readString(Path.of("../ftc-sim/samples", name + ".java")).replaceFirst("(?m)^package .*$", ""); }

    @Test void theEasySampleRuns() throws Exception {
        String told = run(sample("ConceptAprilTagEasy"), with(Kind.ARM, Place.FRONT), new World(Kind.ARM), 0, 3, x -> {});
        assertTrue(told.contains("(ID 585) C3PO"), told);
    }

    /** The first purple and green balls that aren't in the robot at the start. */
    private static final int PURPLE = 5, GREEN = 4;

    /** Puts every piece out of sight behind the robot, and then these where they should be: number, x, y and z of each. */
    private static World only(Kind kind, double[]... shown) {
        World world = new World(kind, kind.launches ? World.LAUNCH_START : World.START);
        for (int i = 0; i < world.pieces.size(); i++) if (i >= (kind.launches ? World.ROOM : 0)) world.pieces.get(i).setPosition(0.1 + 0.17 * (i % 20), 0.1, 0.05);
        for (double[] piece : shown) { world.pieces.get((int) piece[0]).setPosition(piece[1], piece[2], piece[3]); world.pieces.get((int) piece[0]).setQuaternion(new org.ode4j.math.DQuaternion(1, 0, 0, 0)); }
        return world;
    }

    /** Where a point on the field is in a picture 640 wide, for a robot that faces up the field. */
    private static double[] pixel(World world, Kind kind, double x, double y, double z) {
        SensorShape at = SensorShape.of(kind, Type.CAMERA, Place.FRONT);
        RobotState robot = world.state().robot();
        double far = y - robot.y() - at.forward(), right = x - robot.x() + at.left();
        return new double[] {320 + 622 * right / far, 240 + 622 * (at.up() - z) / far};
    }

    private static String blobs(String range, String more) {
        return program("""
                ColorBlobLocatorProcessor finder = new ColorBlobLocatorProcessor.Builder().setTargetColorRange(ColorRange.RANGE)
                        .setContourMode(ColorBlobLocatorProcessor.ContourMode.EXTERNAL_ONLY).build();
                VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), finder);
                waitForStart();
                while (opModeIsActive()) {
                    String all = "";
                    for (ColorBlobLocatorProcessor.Blob b : finder.getBlobs()) all += String.format("%.1f %.1f %.1f %.1f %d %.2f;", b.getBoxFit().center.x, b.getBoxFit().center.y, b.getBoxFit().size.width, b.getBoxFit().size.height, b.getContourArea(), b.getCircularity());
                    telemetry.addLine(all);
                    telemetry.update();
                    MORE
                }
                """.replace("RANGE", range).replace("MORE", more));
    }
    private static double[][] numbers(String told) { return told.isBlank() ? new double[0][] : java.util.Arrays.stream(told.strip().split(";")).map(b -> java.util.Arrays.stream(b.split(" ")).mapToDouble(Double::parseDouble).toArray()).toArray(double[][]::new); }

    @Test void aBlobIsWhereTheBlockIs() throws Exception {
        World world = only(Kind.TANK, new double[] {0, MIDDLE + 0.1, 1.6, 0.04}, new double[] {1, MIDDLE - 0.1, 1.6, 0.04}, new double[] {3, MIDDLE - 0.3, 2.4, 0.04});
        double[][] red = numbers(run(blobs("RED", ""), with(Kind.TANK, Place.FRONT), world, 0, 1.5, x -> {}));
        assertEquals(2, red.length, "the red ones, and not the blue one");
        double[] left = pixel(world, Kind.TANK, MIDDLE + 0.06, 1.56, 0), top = pixel(world, Kind.TANK, MIDDLE + 0.1, 1.64, 0.08), right = pixel(world, Kind.TANK, MIDDLE + 0.14, 1.56, 0);
        assertEquals((left[0] + right[0]) / 2, red[0][0], 6, "the nearest is the biggest, and comes first");
        assertEquals((top[1] + left[1]) / 2, red[0][1], 6);
        assertTrue(red[1][4] < red[0][4] && red[1][0] < 320);
        double[][] blue = numbers(run(blobs("BLUE", ""), with(Kind.TANK, Place.FRONT), world, 0, 1.5, x -> {}));
        assertEquals(1, blue.length);
        assertTrue(blue[0][0] < 320);
    }

    @Test void aBallLooksRoundAndHasTheRightSize() throws Exception {
        World world = only(Kind.LAUNCHER, new double[] {PURPLE, GoalShape.OPEN_X, 1.2, World.BALL});
        double[][] found = numbers(run(blobs("ARTIFACT_PURPLE", ""), with(Kind.LAUNCHER, Place.FRONT), world, 0, 1.5, x -> {}));
        assertEquals(1, found.length, "balls in the robot don't count");
        double[] middle = pixel(world, Kind.LAUNCHER, GoalShape.OPEN_X, 1.2, World.BALL);
        double wide = 2 * 622 * World.BALL / (1.2 - 0.42 - 7 * INCH);
        assertEquals(middle[0], found[0][0], 3);
        assertEquals(middle[1], found[0][1], 3);
        assertEquals(wide, found[0][2], 5);
        assertEquals(1, found[0][2] / found[0][3], 0.08);
        assertTrue(found[0][5] > 0.8, "circularity " + found[0][5]);
    }

    @Test void aBlockInFrontHidesPartOfAnother() throws Exception {
        double[][] whole = numbers(run(blobs("RED", ""), with(Kind.TANK, Place.FRONT), only(Kind.TANK, new double[] {0, MIDDLE, 1.9, 0.04}), 0, 1.5, x -> {}));
        double[][] part = numbers(run(blobs("RED", ""), with(Kind.TANK, Place.FRONT), only(Kind.TANK, new double[] {0, MIDDLE, 1.9, 0.04}, new double[] {1, MIDDLE + 0.03, 1.6, 0.04}), 0, 1.5, x -> {}));
        assertEquals(1, part.length);
        assertTrue(part[0][4] < 0.8 * whole[0][4] && part[0][4] > 100, part[0][4] + " of " + whole[0][4]);
    }

    /** Every color has to be in the SDK's range for it, and in none of the others we could mix it up with. */
    @Test void eachColorIsFoundByItsOwnRange() throws Exception {
        Map<String, PieceColor> ranges = Map.of("RED", PieceColor.RED, "YELLOW", PieceColor.YELLOW, "BLUE", PieceColor.BLUE);
        for (var range : ranges.entrySet()) {
            World world = only(Kind.TANK, new double[] {0, MIDDLE - 0.15, 1.6, 0.04}, new double[] {1, MIDDLE, 1.6, 0.04}, new double[] {2, MIDDLE + 0.15, 1.6, 0.04});
            double[][] found = numbers(run(blobs(range.getKey(), ""), with(Kind.TANK, Place.FRONT), world, 0, 1.2, x -> {}));
            assertEquals(1, found.length, range.getKey());
            assertEquals(pixel(world, Kind.TANK, MIDDLE + (range.getValue().ordinal() == 0 ? -0.15 : range.getValue() == PieceColor.BLUE ? 0 : 0.15), 1.6, 0)[0], found[0][0], 8, range.getKey());
        }
        double left = GoalShape.OPEN_X - 0.3;
        World world = only(Kind.LAUNCHER, new double[] {PURPLE, left, 1.2, World.BALL}, new double[] {GREEN, left + 0.2, 1.2, World.BALL});
        for (String range : List.of("ARTIFACT_GREEN", "GREEN", "ARTIFACT_PURPLE")) {
            double[][] found = numbers(run(blobs(range, ""), with(Kind.LAUNCHER, Place.FRONT), world, 0, 1.2, x -> {}));
            assertEquals(1, found.length, range);
            assertEquals(pixel(world, Kind.LAUNCHER, range.contains("GREEN") ? left + 0.2 : left, 1.2, 0)[0], found[0][0], 6, range);
        }
    }

    @Test void theColorSamplesRun() throws Exception {
        RobotSetup setup = with(Kind.LAUNCHER, Place.FRONT);
        double x = GoalShape.OPEN_X - SensorShape.of(Kind.LAUNCHER, Type.CAMERA, Place.FRONT).left(); // straight in front of the camera
        World world = only(Kind.LAUNCHER, new double[] {PURPLE, x, 1.2, World.BALL}, new double[] {GREEN, x + 0.25, 1.2, World.BALL});
        double[] middle = pixel(world, Kind.LAUNCHER, x, 1.2, World.BALL);
        String round = run(sample("ConceptVisionColorLocator_Circle"), setup, world, 0, 1.5, s -> {}), box = run(sample("ConceptVisionColorLocator_Rectangle"), setup, world, 0, 1.5, s -> {});
        java.util.regex.Matcher circle = java.util.regex.Pattern.compile("(?m)^([\\d.]+) +(\\d+) +\\( *(\\d+), *(\\d+)\\)$").matcher(round), rectangle = java.util.regex.Pattern.compile("(?m)^\\( *(\\d+), *(\\d+)\\)").matcher(box);
        assertTrue(circle.find() && rectangle.find(), round + box);
        assertEquals(middle[0] / 2, Integer.parseInt(circle.group(3)), 3);
        assertEquals(middle[1] / 2, Integer.parseInt(circle.group(4)), 3);
        assertEquals(middle[0] / 2, Integer.parseInt(rectangle.group(1)), 3);
        assertTrue(!circle.find() && !rectangle.find(), "only the purple one");

        for (int piece : new int[] {PURPLE, GREEN}) {
            World near = only(Kind.LAUNCHER);
            String told = run(sample("ConceptVisionColorSensor"), setup, near, 0, 1.2, s -> { near.pieces.get(piece).setPosition(x, 0.85, 8 * INCH); near.pieces.get(piece).setLinearVel(0, 0, 0); }); // held in front of the lens
            assertTrue(told.contains(piece == PURPLE ? "Best Match : ARTIFACT_PURPLE" : "Best Match : ARTIFACT_GREEN"), told);
        }
        assertTrue(run(sample("ConceptVisionColorSensor"), setup, only(Kind.LAUNCHER), 0, 1, s -> {}).contains("Best Match : BLACK"), "only the floor");
    }

    @Test void theAppGetsThePictureAndWhatWasFound() throws Exception {
        World world = only(Kind.TANK, new double[] {0, MIDDLE, 1.6, 0.04});
        List<CameraView> views = new ArrayList<>();
        java.util.Set<FieldState> pictures = new java.util.HashSet<>();
        String code = blobs("RED", "hardwareMap.dcMotor.get(\"left_drive\").setPower(-0.12); hardwareMap.dcMotor.get(\"right_drive\").setPower(0.1); sleep(1700); portal.stopStreaming(); sleep(200); telemetry.addLine(\"off\"); telemetry.update(); sleep(5000);");
        boolean[] off = {false};
        run(code, with(Kind.TANK, Place.FRONT), world, 0, 3, session -> {
            CameraView view = session.view();
            if (view != null) { views.add(view); if (session.isStarted()) pictures.add(view.field()); }
            if (session.telemetry().contains("off")) off[0] |= view == null;
        });
        assertTrue(off[0], "nothing to show once the stream has stopped");
        assertTrue(pictures.size() > 15, "a long sleep doesn't hold the picture up: " + pictures.size());
        CameraView last = views.get(views.size() - 1);
        assertEquals("Webcam 1", last.name());
        assertEquals("red", last.marks().get(0).label());
        // The outline is around the block at the time of its own picture
        double[] corners = last.marks().get(0).corners();
        RobotState at = last.field().robot();
        BlockState block = last.field().blocks().get(0);
        SensorShape lens = SensorShape.of(Kind.TANK, Type.CAMERA, Place.FRONT);
        double dx = block.x() - at.x(), dy = block.y() - at.y(), far = dx * Math.cos(at.heading()) + dy * Math.sin(at.heading()) - lens.forward(), right = dx * Math.sin(at.heading()) - dy * Math.cos(at.heading());
        assertEquals(320 + 622 * right / far, (corners[0] + corners[4]) / 2, 8);
    }

    /** How far the camera is from the far tag along the floor, in inches. */
    private static double range(World world, Kind kind) {
        SensorShape shape = SensorShape.of(kind, Type.CAMERA, Place.FRONT);
        RobotState at = world.state().robot();
        double x = at.x() + shape.forward() * Math.cos(at.heading()) - shape.left() * Math.sin(at.heading()), y = at.y() + shape.forward() * Math.sin(at.heading()) + shape.left() * Math.cos(at.heading());
        return Math.hypot(MIDDLE - x, World.FIELD_SIZE - y) / INCH;
    }

    @Test void theDriveToTagSampleStopsWhereItShould() throws Exception {
        World world = new World(Kind.ARM, RobotState.at(1.2, 1.9, Math.toRadians(70)));
        for (var block : world.pieces) block.setPosition(0.2, 0.2, 0.04);
        run(sample("RobotAutoDriveToAprilTagOmni"), with(Kind.ARM, Place.FRONT), world, GAMEPAD_LEFT_BUMPER, 12, x -> {});
        assertEquals(30, range(world, Kind.ARM), 1.5);
        assertEquals(90, Math.toDegrees(world.heading()), 4);
    }

    @Test void ourExampleDrivesToATag() throws Exception {
        for (Kind kind : List.of(Kind.ARM, Kind.LAUNCHER)) {
            RobotSetup setup = with(kind, Place.FRONT);
            setup = setup.rename(setup.sensors().get(0).device(), "front camera");
            World world = new World(kind, RobotState.at(1.35, 2.6, Math.toRadians(65)));
            String told = run(StarterCode.driveToATag("DriveToTag", "Drive To Tag", setup), setup, world, GAMEPAD_LEFT_BUMPER, 8, x -> {});
            assertTrue(told.contains("Tag : 585"), told);
            assertEquals(20, range(world, kind), 1.5, kind.label);
            assertEquals(90, Math.toDegrees(world.heading()), 4, kind.label);
        }
    }

    @Test void cameraNamesAndPortsAreTheirOwn() {
        RobotSetup setup = RobotSetup.of(Kind.ARM).add(Type.DISTANCE, Place.FRONT).add(Type.CAMERA, Place.FRONT).add(Type.CAMERA, Place.BACK).add(Type.COLOR, Place.CLAW);
        assertEquals(List.of("sensor_distance 0:1", "Webcam 1 0:1", "Webcam 2 0:2", "sensor_color 0:2"), setup.sensors().stream().map(s -> setup.name(s.device()) + " " + s.device().hub() + ":" + s.device().port()).toList());
        assertEquals(List.of(), setup.freePlaces(Type.CAMERA));
        assertTrue(setup.hasCamera() && !RobotSetup.of(Kind.ARM).hasCamera());
        assertEquals(setup.saved(), RobotSetup.of(Kind.ARM).withSaved(setup.saved()).saved());
    }
}
