package rookieroute.app;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import rookieroute.app.Library.Member;
import rookieroute.sim.Compiler;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotSetup.Kind;
import rookieroute.sim.Session;
import rookieroute.sim.StudentProcess;
import rookieroute.sim.World;

@ResourceLock(Resources.GLOBAL)
class SuggestTest {
    /** A program with | where the cursor is. */
    private static String program(String body, String fields) {
        return """
                package team;

                import com.qualcomm.robotcore.hardware.DcMotor;

                @TeleOp(name = "Test")
                public class Test extends LinearOpMode {
                    %s
                    @Override
                    public void runOpMode() {
                        DcMotor leftDrive = hardwareMap.get(DcMotor.class, "left_drive");
                        double speed = 0.5;
                        %s""".formatted(fields, body);
    }
    private static String program(String body) { return program(body, ""); }
    private static List<Suggest.Suggestion> options(String code, boolean asked, Kind robot, String... others) {
        Suggest.Found found = Suggest.at(code.replace("|", ""), code.indexOf('|'), asked, RobotSetup.of(robot), List.of(others));
        return found == null ? List.of() : found.options();
    }
    private static List<String> labels(String code, boolean asked, Kind robot, String... others) { return options(code, asked, robot, others).stream().map(Suggest.Suggestion::label).toList(); }
    private static List<String> labels(String code) { return labels(code, false, Kind.TANK); }

    /** Every suggestion, on a robot that has every kind of part between them. */
    @Test void everythingItSuggestsCompilesAndRuns() throws Exception {
        Map<String, String> values = Map.ofEntries(Map.entry("LinearOpMode", "this"), Map.entry("OpMode", "this"), Map.entry("Gamepad", "gamepad1"), Map.entry("DcMotor", "motor"), Map.entry("DcMotorEx", "fast"), Map.entry("DcMotorSimple", "simple"),
                Map.entry("CRServo", "feeder"), Map.entry("Servo", "claw"), Map.entry("IMU", "imu"), Map.entry("YawPitchRollAngles", "angles"), Map.entry("HardwareMap", "hardwareMap"), Map.entry("Telemetry", "telemetry"), Map.entry("ElapsedTime", "timer"), Map.entry("PIDFCoefficients", "pidf"),
                Map.entry("DistanceSensor", "distance"), Map.entry("TouchSensor", "touch"), Map.entry("ColorSensor", "color"), Map.entry("NormalizedColorSensor", "normalized"), Map.entry("ColorRangeSensor", "range"), Map.entry("NormalizedRGBA", "rgba"),
                Map.entry("VisionPortal", "portal"), Map.entry("AprilTagProcessor", "aprilTag"), Map.entry("AprilTagDetection", "detection"), Map.entry("AprilTagSingleDetection", "single"), Map.entry("AprilTagMetadata", "single.metadata"),
                Map.entry("AprilTagPoseFtc", "single.ftcPose"), Map.entry("Pose3D", "single.robotPose"), Map.entry("Position", "single.robotPose.getPosition()"),
                Map.entry("ColorBlobLocatorProcessor", "finder"), Map.entry("ColorBlobLocatorProcessor.Blob", "blob"), Map.entry("RotatedRect", "blob.getBoxFit()"), Map.entry("Point", "blob.getBoxFit().center"), Map.entry("Circle", "blob.getCircle()"),
                Map.entry("PredominantColorProcessor", "middle"), Map.entry("PredominantColorProcessor.Result", "middle.getAnalysis()"));
        for (Kind robot : List.of(Kind.ARM, Kind.LAUNCHER)) {
            RobotSetup setup = RobotSetup.of(robot);
            for (RobotSetup.Type type : RobotSetup.Type.values()) if (type.isAdded()) setup = setup.add(type, setup.freePlaces(type).get(0));
            RobotSetup built = setup;
            List<String> lines = new ArrayList<>();
            Library.MEMBERS.forEach((type, members) -> {
                assertTrue(values.containsKey(type), type);
                if (robot == Kind.ARM ? !type.equals("CRServo") : !type.equals("Servo")) use(values.get(type), members, lines);
            });
            Library.STATICS.forEach((type, members) -> use(type, members, lines));
            Library.NEW.forEach((type, after) -> lines.add("use(new " + type + after.replaceFirst("\\)\\$\\{}$", ")").replace("${}", "1") + ");"));
            StringBuilder imports = new StringBuilder("import java.util.List;\nimport org.firstinspires.ftc.vision.apriltag.*;\nimport org.firstinspires.ftc.vision.opencv.*;\nimport org.opencv.core.*;\nimport org.firstinspires.ftc.robotcore.external.navigation.*;\n"); // for the types that are never suggested by themselves
            for (var some : List.of(Library.CLASSES, Library.ANNOTATIONS)) some.values().forEach(t -> { if (!t.from().isEmpty()) imports.append("import ").append(t.from()).append(";\n"); });
            String motor = setup.devices().stream().filter(d -> d.type() == RobotSetup.Type.MOTOR).map(built::name).findFirst().orElseThrow();
            String source = imports + """
                    @TeleOp(name = "Everything")
                    public class Everything extends LinearOpMode {
                        int used = 0;
                        void use(Object value) { if (value != null) used++; }
                        @Override public void runOpMode() {
                            DcMotor motor = hardwareMap.get(DcMotor.class, "MOTOR");
                            DcMotorEx fast = hardwareMap.get(DcMotorEx.class, "MOTOR");
                            DcMotorSimple simple = motor;
                            ElapsedTime timer = new ElapsedTime();
                            PIDFCoefficients pidf = new PIDFCoefficients(1, 2, 3, 4);
                            PART
                            IMU imu = hardwareMap.get(IMU.class, "imu");
                            DistanceSensor distance = hardwareMap.get(DistanceSensor.class, "sensor_distance");
                            TouchSensor touch = hardwareMap.get(TouchSensor.class, "sensor_touch");
                            ColorSensor color = hardwareMap.get(ColorSensor.class, "sensor_color");
                            NormalizedColorSensor normalized = hardwareMap.get(NormalizedColorSensor.class, "sensor_color");
                            ColorRangeSensor range = hardwareMap.get(ColorRangeSensor.class, "sensor_color");
                            NormalizedRGBA rgba = normalized.getNormalizedColors();
                            AprilTagProcessor aprilTag = AprilTagProcessor.easyCreateWithDefaults();
                            ColorBlobLocatorProcessor finder = new ColorBlobLocatorProcessor.Builder().setTargetColorRange(new ColorRange(ColorSpace.RGB, new Scalar(40, 40, 40), new Scalar(255, 255, 255)))
                                    .setContourMode(ColorBlobLocatorProcessor.ContourMode.EXTERNAL_ONLY).build();
                            PredominantColorProcessor middle = new PredominantColorProcessor.Builder().setRoi(ImageRegion.entireFrame()).setSwatches(PredominantColorProcessor.Swatch.values()).build();
                            VisionPortal portal = VisionPortal.easyCreateWithDefaults(hardwareMap.get(WebcamName.class, "Webcam 1"), aprilTag, finder, middle);
                            sleep(1000);
                            ColorBlobLocatorProcessor.Blob blob = finder.getBlobs().get(0);
                            AprilTagDetection detection = aprilTag.getDetections().get(0);
                            AprilTagSingleDetection single = (AprilTagSingleDetection) detection;
                            YawPitchRollAngles angles = imu.getRobotYawPitchRollAngles();
                            LINES
                            telemetry.addLine("used " + used);
                            telemetry.update();
                        }
                    }
                    """.replace("PART", robot == Kind.ARM ? "Servo claw = hardwareMap.get(Servo.class, \"claw_servo\");" : "CRServo feeder = hardwareMap.get(CRServo.class, \"" + setup.devices().stream().filter(d -> d.type() == RobotSetup.Type.SPINNING_SERVO).map(built::name).findFirst().orElseThrow() + "\");")
                    .replace("LINES", String.join("\n        ", lines)).replace("left_drive", "MOTOR").replace("MOTOR", motor);
            Compiler.Result program = new Compiler().compile(Map.of("Everything.java", source));
            assertTrue(program.ok(), () -> program.problems().toString());
            Session session = new Session(new World(robot), setup);
            CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
            StudentProcess process = new StudentProcess();
            process.run("Everything", program.classes(), setup, session, end::complete);
            session.start();
            for (long limit = System.nanoTime() + 20_000_000_000L; !end.isDone() && System.nanoTime() < limit; Thread.sleep(1)) session.tick(20);
            process.stop();
            assertEquals("", end.get(5, TimeUnit.SECONDS).message());
            assertTrue(session.telemetry().contains("used " + lines.stream().filter(l -> l.startsWith("use(")).count()), session.telemetry());
        }
    }

    private static void use(String on, Map<String, Member> members, List<String> lines) {
        members.forEach((name, m) -> {
            if (m.type().startsWith("static ")) return;
            if (m.params() != null && !m.params().isEmpty()) assertFalse(m.example().isEmpty(), on + "." + name + " needs an example");
            String code = on + "." + name + (m.params() == null ? "" : "(" + m.example() + ")");
            lines.add(m.type().equals("void") ? code + ";" : "use((" + m.type() + ") " + code + ");");
        });
    }

    @Test void aDotListsWhatThatThingCanDo() {
        assertEquals(List.copyOf(Library.MEMBERS.get("DcMotor").keySet()), labels(program("leftDrive.|")));
        assertTrue(labels(program("leftDrive.setPower(-gamepad1.le|")).contains("left_stick_y"));
        assertEquals(List.of("REVERSE", "FORWARD"), labels(program("leftDrive.setDirection(DcMotor.Direction.|")));
        assertTrue(labels(program("imu.getRobotYawPitchRollAngles().|", "IMU imu;")).contains("getYaw"));
        assertTrue(labels(program("double y = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.|", "IMU imu;")).contains("DEGREES"));
        assertTrue(labels(program("wheel.|", "DcMotorEx wheel;")).containsAll(List.of("setVelocity", "setPower")));
        assertTrue(labels(program("this.gamepad1.|")).contains("a"));
        assertTrue(labels(program("motors[0].|", "DcMotor[] motors = new DcMotor[4];")).contains("setPower"));
        assertEquals("abs", labels(program("double x = Math.max(speed, Math.a|")).get(0));
        assertEquals(List.of(), labels(program("unknown.|")));
        assertEquals(List.of(), labels(program("double x = 0.|")));
    }

    @Test void namesComeFromTheRobotsConfiguration() {
        assertEquals(List.of("left_drive", "right_drive"), labels(program("DcMotor r = hardwareMap.get(DcMotor.class, \"|")));
        assertEquals(List.of("claw_servo"), labels(program("Servo c = hardwareMap.get(Servo.class, \"|"), false, Kind.ARM));
        assertEquals(List.of(), labels(program("telemetry.addLine(\"left|")));
        RobotSetup setup = RobotSetup.of(Kind.LAUNCHER);
        Suggest.Found webcams = Suggest.at("class A { void b() { hardwareMap.get(WebcamName.class, \"Webcam ", "class A { void b() { hardwareMap.get(WebcamName.class, \"Webcam ".length(), false, RobotSetup.of(Kind.ARM).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT), List.of());
        assertEquals("Webcam 1", webcams.options().get(0).label());
        for (RobotSetup.Device d : setup.devices()) assertTrue(labels(program("x = hardwareMap.get(" + d.type().className + ".class, \"|"), false, Kind.LAUNCHER).contains(setup.name(d)), d.id());
        assertTrue(options(program("Servo claw = hardwareMap.|"), false, Kind.ARM).get(0).insert().contains("Servo.class"));
        assertTrue(options(program("imu = hardwareMap.|", "IMU imu;"), false, Kind.ARM).get(0).insert().contains("IMU.class"));
        assertTrue(options(program("DcMotorEx fly = hardwareMap.|"), false, Kind.LAUNCHER).get(0).insert().contains("DcMotorEx.class"));
    }

    @Test void variablesAreSuggestedOnlyWhereTheyExist() {
        assertEquals("speed", labels(program("sp|")).get(0));
        assertFalse(labels(program("if (gamepad1.a) { double inner = 1; } in|")).contains("inner"));
        assertEquals(List.of(), labels(program("double later|")));
        assertTrue(labels(program("|", "static final double MAX_SPEED = 0.8;"), true, Kind.TANK).contains("MAX_SPEED"));
        assertEquals(List.of(), labels(program("// leftDr|")));
        assertTrue(labels(program("/* it's */ sp|")).contains("speed"));
        List<String> values = labels(program("double x = s|"));
        assertTrue(values.contains("speed"));
        assertFalse(values.contains("sleep"), "sleep() gives nothing back");
        assertTrue(labels(program("sl|")).contains("sleep"));
    }

    @Test void itKnowsWhatTheStudentWrote() {
        String helper = "package team;\npublic class Lift {\n    public static final int TOP = 900;\n    private int secret;\n    public int height;\n    public void raise(double power) { int inside = 1; }\n    private void hidden() {}\n    static double half(double x) { return x / 2; }\n}\n";
        assertTrue(labels(program("dr|\n    }\n    void drive(double power) {\n    }\n}")).contains("drive"));
        assertEquals(List.of("height", "raise"), labels(program("lift.|", "Lift lift;"), false, Kind.TANK, helper));
        assertEquals(List.of("TOP", "half"), labels(program("Lift.|"), false, Kind.TANK, helper));
        assertTrue(labels(program("Lift lift = new Li|"), false, Kind.TANK, helper).contains("Lift"));
    }

    @Test void itStaysQuietUntilThereIsSomethingToComplete() {
        assertEquals(List.of(), labels(program("|")));
        assertTrue(labels(program("|"), true, Kind.TANK).contains("leftDrive"));
        assertEquals(List.of(), labels("import com.qual|"));
        assertFalse(labels(program("boolean go = true|")).contains("true"));
        assertEquals("setPower", labels(program("leftDrive.sP|")).get(0));
    }

    @Test void importsAreAddedOnce() {
        String code = program("");
        Suggest.Import add = Suggest.importFor(code, "com.qualcomm.robotcore.util.ElapsedTime");
        assertTrue((code.substring(0, add.at()) + add.line()).endsWith("hardware.DcMotor;\nimport com.qualcomm.robotcore.util.ElapsedTime;"));
        assertNull(Suggest.importFor(code, "com.qualcomm.robotcore.hardware.DcMotor"));
        assertNull(Suggest.importFor("import com.qualcomm.robotcore.util.*;", "com.qualcomm.robotcore.util.Range"));
        assertEquals(new Suggest.Import(13, "\n\nimport a.B;"), Suggest.importFor("package team;\nclass A {}", "a.B"));
    }

    @Test void maskingKeepsEveryCharacterInItsPlace() {
        for (String code : List.of(program("telemetry.addLine(\"a \\\" { b\"); /* } */ // {\nint x;"), "char c = '\"'; int y;", "/*/ not over */ int z;")) {
            Suggest.Masked masked = Suggest.mask(code);
            assertEquals(code.length(), masked.text().length());
            assertEquals(Suggest.Inside.CODE, masked.inside());
            assertTrue(masked.text().endsWith(code.substring(code.length() - 6)));
        }
    }

    @Test void itIsQuickInALongProgram() {
        String code = program("double turn = gamepad1.right_stick_x; if (gamepad1.a) { leftDrive.setPower(speed); }\n        ".repeat(1500) + "le|");
        for (int i = 0; i < 20; i++) labels(code);
        long from = System.nanoTime();
        for (int i = 0; i < 10; i++) assertFalse(labels(code).isEmpty());
        double ms = (System.nanoTime() - from) / 1e7;
        assertTrue(ms < 60, ms + " ms for 1500 lines");
    }

    @Test void soundsAreNotSilentAndNotTooLoud() {
        for (Sounds.Sound sound : Sounds.Sound.values()) {
            byte[] wave = Sounds.wave(sound);
            int most = 0;
            for (int i = 0; i < wave.length; i += 2) most = Math.max(most, Math.abs((wave[i] & 255) | wave[i + 1] << 8));
            assertTrue(most > 2000 && most < 20000, sound + " " + most);
        }
    }
}
