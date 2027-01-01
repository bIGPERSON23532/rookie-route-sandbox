package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Compiles real student programs and runs them in a real process. */
class RunTest {
    private static final Compiler COMPILER = new Compiler();

    /** A run that ticks the robot's clock as fast as the code allows. */
    private static final class Run {
        final RobotSetup setup;
        final Session session;
        final CompletableFuture<StudentProcess.Ending> ending = new CompletableFuture<>();
        final StudentProcess process;

        Run(String source) throws Exception { this(source, RobotSetup.of(RobotSetup.Kind.TANK)); }
        Run(String source, RobotSetup setup) throws Exception { this(Map.of("Test.java", source), setup, new World(setup.kind())); }
        Run(Map<String, String> source, RobotSetup setup, World world) throws Exception {
            this.setup = setup;
            session = new Session(world, setup);
            Compiler.Result result;
            synchronized (COMPILER) { result = COMPILER.compile(source); }
            assertTrue(result.ok(), () -> result.problems().toString());
            process = new StudentProcess();
            process.run(result.opModes().get(0).className(), result.classes(), setup, session, ending::complete);
        }

        void tickUntil(java.util.function.BooleanSupplier done) throws Exception {
            long limit = System.nanoTime() + 15_000_000_000L;
            while (!done.getAsBoolean()) {
                assertTrue(System.nanoTime() < limit, "took too long");
                session.tick(20);
                Thread.sleep(1);
            }
        }

        StudentProcess.Ending end() throws Exception {
            // No more ticks once the code has ended, or an arm would fall for as long as this computer happens to take
            boolean[] ran = {false};
            tickUntil(() -> { ran[0] |= session.isCodeRunning(); return ending.isDone() || ran[0] && !session.isCodeRunning(); });
            ending.get(5, TimeUnit.SECONDS);
            assertTrue(process.process().waitFor(5, TimeUnit.SECONDS), "the process is still running");
            return ending.get();
        }
    }

    @Test void theBlackboardLastsUntilTheFieldIsReset() throws Exception {
        RobotSetup setup = RobotSetup.of(RobotSetup.Kind.TANK);
        World world = new World(setup.kind());
        Map<String, String> count = Map.of("Test.java", teleOp("blackboard.put(\"runs\", (int) blackboard.getOrDefault(\"runs\", 0) + 1); telemetry.addLine(\"\" + blackboard); telemetry.update();"));
        for (int i = 1; i <= 2; i++) {
            Run run = new Run(count, setup, world);
            assertEquals("", run.end().message());
            assertEquals("{runs=" + i + "}", run.session.telemetry());
        }
        Run fresh = new Run(count, setup, new World(setup.kind()));
        fresh.end();
        assertEquals("{runs=1}", fresh.session.telemetry());
    }

    @Test void theImuTellsHowFastItTurns() throws Exception {
        Run run = new Run(teleOp("""
                IMU imu = hardwareMap.get(IMU.class, "imu");
                DcMotor right = hardwareMap.get(DcMotor.class, "front_right_drive");
                waitForStart();
                right.setPower(1);
                sleep(500);
                double before = imu.getRobotYawPitchRollAngles().getYaw();
                float rate = imu.getRobotAngularVelocity(org.firstinspires.ftc.robotcore.external.navigation.AngleUnit.DEGREES).zRotationRate;
                sleep(50);
                double real = (imu.getRobotYawPitchRollAngles().getYaw() - before) / 0.05;
                telemetry.addLine(rate > 5 && Math.abs(rate - real) < 0.2 * rate ? "same" : rate + " " + real);
                telemetry.update();
                requestOpModeStop();
                while (opModeIsActive()) { }
                """), RobotSetup.of(RobotSetup.Kind.ARM));
        run.session.start();
        assertEquals("", run.end().message());
        assertEquals("same", run.session.telemetry());
    }

    private static String teleOp(String body) {
        return """
                import com.qualcomm.robotcore.eventloop.opmode.*;
                import com.qualcomm.robotcore.hardware.*;
                import com.qualcomm.robotcore.util.ElapsedTime;
                @TeleOp(name = "Test")
                public class Test extends LinearOpMode {
                    @Override public void runOpMode() {
                """ + body + "\n    }\n}\n";
    }

    @Test void starterCodeDrives() throws Exception {
        Compiler.Result result;
        synchronized (COMPILER) { result = COMPILER.compile(StarterCode.TANK.files()); }
        assertEquals(List.of(new Compiler.OpModeInfo("TankDrive", "Tank Drive", Compiler.Kind.TELEOP, "TankDrive.java", ""), new Compiler.OpModeInfo("DriveForward", "Drive Forward", Compiler.Kind.AUTONOMOUS, "DriveForward.java", "Tank Drive")), result.opModes());
        Run run = new Run(StarterCode.TANK.files().get("TankDrive.java").replace("class TankDrive", "class Test"));
        run.process.setGamepads(new double[] {0, -1, 0, 0, 0, 0, 0}, new double[7]);
        run.tickUntil(() -> run.session.telemetry().equals("Status : Initialized"));
        for (int i = 0; i < 20; i++) { run.session.tick(20); Thread.sleep(1); }
        assertEquals(World.START.y(), run.session.state().y(), 1e-4, "nothing moves before START");
        run.session.start();
        run.tickUntil(() -> run.session.state().y() > 1.5);
        assertEquals(World.START.x(), run.session.state().x(), 0.02);
        assertEquals(1, run.session.power(run.setup.find("left_drive")));
        run.process.stop();
        assertEquals("", run.end().message());
        assertEquals(0, run.session.power(run.setup.find("left_drive")));
    }

    @Test void sameCodeEndsInTheSamePlace() throws Exception {
        String code = teleOp("""
                hardwareMap.get(DcMotor.class, "right_drive").setPower(0.7);
                waitForStart();
                sleep(700);
                """);
        Run a = new Run(code), b = new Run(code);
        for (Run run : new Run[] {a, b}) { run.session.start(); assertEquals("", run.end().message()); }
        assertEquals(a.session.secondsSinceStart(), b.session.secondsSinceStart(), 0.2);
        assertTrue(a.session.state().heading() > World.START.heading());
    }

    @Test void wrongNameGivesTheSdkMessageAndLine() throws Exception {
        StudentProcess.Ending ending = new Run(teleOp("DcMotor m = hardwareMap.get(DcMotor.class, \"lift\");")).end();
        assertEquals("Unable to find a hardware device with name \"lift\" and type DcMotor", ending.message());
        assertEquals(7, ending.line());
    }

    @Test void stopEndsALoopThatNeverWaits() throws Exception {
        Run run = new Run(teleOp("while (true) { }"));
        run.tickUntil(run.session::isStuck);
        run.process.stop();
        assertTrue(run.end().message().startsWith("Your code kept running after STOP"));
    }

    @Test void stopBeforeStartEndsNormally() throws Exception {
        Run run = new Run(teleOp("telemetry.addLine(\"ready\"); telemetry.update(); waitForStart(); while (opModeIsActive()) { }"));
        run.tickUntil(() -> run.session.telemetry().equals("ready"));
        run.process.stop();
        assertEquals("", run.end().message());
    }

    @Test void timerLoopsEnd() throws Exception {
        Run run = new Run(teleOp("waitForStart(); ElapsedTime t = new ElapsedTime(); while (t.seconds() < 1.5) { }"));
        run.session.start();
        assertEquals("", run.end().message());
        assertEquals(1.5, run.session.secondsSinceStart(), 0.1);
    }

    @Test void printingAndReadingInputCannotBreakTheMessages() throws Exception {
        Run run = new Run(teleOp("""
                for (int i = 0; i < 20000; i++) System.out.println("PTWE some printing that would fill a pipe " + i);
                boolean more = new java.util.Scanner(System.in).hasNextLine();
                telemetry.addData("more", more);
                telemetry.update();
                """));
        assertEquals("", run.end().message());
        assertEquals("more : false", run.session.telemetry());
    }

    @Test void crashesAndExitsAreReported() throws Exception {
        StudentProcess.Ending crash = new Run(teleOp("int[] a = new int[1];\n a[3] = 1;")).end();
        assertEquals(8, crash.line());
        assertTrue(crash.message().startsWith("ArrayIndexOutOfBoundsException"), crash.message());
        assertEquals("Your program closed itself before it finished", new Run(teleOp("System.exit(0);")).end().message());
    }

    @Test void codeIsCheckedAsJava8() {
        synchronized (COMPILER) {
            Compiler.Result newer = COMPILER.compile(Map.of("Test.java", teleOp("java.util.List.of(1);")));
            assertFalse(newer.ok(), "List.of is not in Java 8");
            Compiler.Result missing = COMPILER.compile(Map.of("Test.java", teleOp("int x = 1")));
            assertEquals("';' expected", missing.problems().get(0).message());
            assertEquals(7, missing.problems().get(0).line());
        }
    }

    private static final RobotSetup ARM = RobotSetup.of(RobotSetup.Kind.ARM);

    private static Map<String, String> only(String file, String text) { return Map.of(file, text); }

    @Test void theExampleAutonomousStacksABlock() throws Exception {
        World world = new World(ARM.kind());
        Run run = new Run(only("StackABlock.java", StarterCode.ARM.files().get("StackABlock.java")), ARM, world);
        run.session.start();
        assertEquals("", run.end().message());
        for (int i = 0; i < 100; i++) run.session.tick(20);
        BlockState top = run.session.field().blocks().get(0), bottom = run.session.field().blocks().get(1);
        assertEquals(1.5 * World.BLOCK, top.z(), 0.01, "it is on the other one: " + top + " " + bottom);
        assertEquals(bottom.x(), top.x(), 0.03);
        assertEquals(bottom.y(), top.y(), 0.03);
        assertTrue(run.session.secondsSinceStart() < 15, "it took " + run.session.secondsSinceStart());
    }

    @Test void theExampleTeleOpGrabsABlock() throws Exception {
        Run run = new Run(only("ArmRobot.java", StarterCode.ARM.files().get("ArmRobot.java")), ARM, new World(ARM.kind()));
        run.session.start();
        run.process.setGamepads(new double[] {0, -0.4, 0, 0, 0, 0, 0}, new double[7]);
        run.tickUntil(() -> run.session.state().y() > 0.8);
        run.process.setGamepads(new double[7], new double[7]);
        for (int i = 0; i < 40; i++) { run.session.tick(20); Thread.sleep(2); }
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, 1}, new double[7]); // A closes the claw
        run.tickUntil(() -> run.session.telemetry().contains("closed"));
        for (int i = 0; i < 40; i++) { run.session.tick(20); Thread.sleep(2); }
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, 1 << 4}, new double[7]); // dpad up
        run.tickUntil(() -> run.session.field().blocks().get(0).z() > 0.3);
        run.process.stop();
        assertEquals("", run.end().message());
    }

    private static final String IMPORTS = "import com.qualcomm.robotcore.eventloop.opmode.*; import com.qualcomm.robotcore.hardware.*; import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;\n";

    @Test void loopsThatOnlyWatchAnEncoderEndAndEncodersKeepCounting() throws Exception {
        World world = new World(ARM.kind());
        Run run = new Run(only("Test.java", teleOp("""
                DcMotor arm = hardwareMap.get(DcMotor.class, "arm_motor");
                arm.setTargetPosition(300);
                arm.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                arm.setPower(1);
                while (arm.isBusy()) { }
                """)), ARM, world);
        assertEquals("", run.end().message());
        String report = "telemetry.addData(\"at\", hardwareMap.get(DcMotor.class, \"arm_motor\").getCurrentPosition()); telemetry.update();";
        Run next = new Run(only("Test.java", teleOp(report)), ARM, world);
        assertEquals("", next.end().message());
        assertEquals(300, Integer.parseInt(next.session.telemetry().substring(5)), 8, "the count carries over, as on a real hub");
        new Run(only("Test.java", teleOp("hardwareMap.get(DcMotor.class, \"arm_motor\").setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);")), ARM, world).end();
        Run last = new Run(only("Test.java", teleOp(report)), ARM, world);
        last.end();
        assertEquals(0, Integer.parseInt(last.session.telemetry().substring(5)), 8, "the reset carries over too");
    }

    @Test void aTargetIsNeededBeforeRunToPosition() throws Exception {
        StudentProcess.Ending ending = new Run(teleOp("hardwareMap.get(DcMotor.class, \"arm_motor\").setMode(DcMotor.RunMode.RUN_TO_POSITION);"), ARM).end();
        assertEquals(7, ending.line());
        assertEquals("Test.java", ending.file());
        assertFalse(ending.message().isBlank());
    }

    @Test void theImuCountsLeftTurns() throws Exception {
        Run run = new Run(only("Test.java", IMPORTS + """
                @TeleOp public class Test extends LinearOpMode {
                    @Override public void runOpMode() {
                        IMU imu = hardwareMap.get(IMU.class, "imu");
                        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(RevHubOrientationOnRobot.LogoFacingDirection.UP, RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));
                        for (String name : new String[] {"front_left_drive", "back_left_drive", "front_right_drive", "back_right_drive"}) hardwareMap.get(DcMotor.class, name).setPower(0.3);
                        while (imu.getRobotYawPitchRollAngles().getYaw() < 90) { }
                    }
                }
                """), ARM, new World(ARM.kind()));
        assertEquals("", run.end().message());
        assertEquals(World.START.heading() + Math.PI / 2, run.session.state().heading(), 0.4);
    }

    @Test void loopOpModesAndBothGamepadsWork() throws Exception {
        Run run = new Run(only("Test.java", IMPORTS + """
                @TeleOp(name = "Loops") public class Test extends OpMode {
                    int loops;
                    @Override public void init() { telemetry.addData("Status", "ready"); }
                    @Override public void init_loop() { telemetry.addData("Status", "ready"); }
                    @Override public void loop() { loops++; telemetry.addData("pads", gamepad1.a + " " + gamepad2.a); }
                }
                """), ARM, new World(ARM.kind()));
        run.tickUntil(() -> run.session.telemetry().equals("Status : ready"));
        run.process.setGamepads(new double[7], new double[] {0, 0, 0, 0, 0, 0, 1});
        run.session.start();
        run.tickUntil(() -> run.session.telemetry().equals("pads : false true"));
        run.process.stop();
        assertEquals("", run.end().message());
    }

    @Test void filesUseEachOtherAndMistakesNameTheirFile() throws Exception {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("Test.java", teleOp("new Helper().go(null);"));
        files.put("Helper.java", "class Helper {\n    void go(DcMotorLike m) {\n        m.spin();\n    }\n}\ninterface DcMotorLike { void spin(); }\n");
        StudentProcess.Ending ending = new Run(files, ARM, new World(ARM.kind())).end();
        assertEquals("Helper.java", ending.file());
        assertEquals(3, ending.line());
        files.put("Helper.java", "class Helper {\n    int x = \"a\";\n    void go(Object o) { }\n}\n");
        synchronized (COMPILER) {
            Compiler.Problem problem = COMPILER.compile(files).problems().get(0);
            assertEquals("Helper.java", problem.file());
            assertEquals(2, problem.line());
        }
    }

    @Test void disabledOpModesAreLeftOut() {
        synchronized (COMPILER) {
            Compiler.Result result = COMPILER.compile(Map.of("Test.java", teleOp("").replace("@TeleOp", "@Disabled @TeleOp")));
            assertTrue(result.ok() && result.opModes().isEmpty(), result.problems().toString());
        }
    }

    @Test void renamedDevicesAreFoundByTheirNewName() throws Exception {
        RobotSetup renamed = ARM.rename(ARM.find("arm_motor"), "lift");
        assertNull(renamed.problemWith(renamed.find("lift"), "lift"));
        assertNotNull(renamed.problemWith(renamed.find("lift"), "claw_servo"));
        Run run = new Run(teleOp("hardwareMap.get(DcMotor.class, \"lift\").setPower(1); sleep(400);"), renamed);
        assertEquals("", run.end().message());
        assertTrue(run.session.state().arm() > ArmShape.LOWEST + 0.3);
        String code = "hardwareMap.get(DcMotor.class, \"arm_motor\"); hardwareMap.dcMotor.get(\"arm_motor\"); print(\"arm_motor\");";
        assertEquals("hardwareMap.get(DcMotor.class, \"lift\"); hardwareMap.dcMotor.get(\"lift\"); print(\"arm_motor\");", HardwareNames.replace(code, "arm_motor", "lift"));
        String lost = "Unable to find a hardware device with name \"left_front_drive\" and type DcMotor";
        assertEquals("front_left_drive", HardwareNames.closest(lost, ARM, ""));
        String helper = "void init(HardwareMap map) { left = map.get(DcMotor.class, \"front_left_drive\"); names.get(\"front_left_drive\"); }";
        assertEquals(2, HardwareNames.line("// arm_motor\nx = hardwareMap.get(DcMotor.class, \"arm_motor\");", "arm_motor"));
        assertEquals(0, HardwareNames.line(helper, "arm_motor"));
        assertTrue(HardwareNames.uses(helper, "front_left_drive"), "a helper class may call the hardware map something else");
        assertEquals("void init(HardwareMap map) { left = map.get(DcMotor.class, \"left_front\"); names.get(\"front_left_drive\"); }", HardwareNames.replace(helper, "front_left_drive", "left_front"));
        String others = "HardwareMap map; map.get(DcMotor.class, \"back_left_drive\"); map.get(DcMotor.class, \"front_right_drive\"); map.get(DcMotor.class, \"back_right_drive\"); map.get(DcMotor.class, \"arm_motor\");";
        RobotSetup moved = ARM.rename(ARM.find("front_left_drive"), "left_front");
        assertEquals("left_front", HardwareNames.closest("Unable to find a hardware device with name \"front_left_drive\" and type DcMotor", moved, others), "not a motor the code already uses");
        assertEquals("claw_servo", HardwareNames.closest("Unable to find a hardware device with name \"front_left_drive\" and type Servo", ARM, ""));
    }

    private static final RobotSetup LAUNCHER = RobotSetup.of(RobotSetup.Kind.LAUNCHER);
    private static final int RIGHT_BUMPER = 1 << 9;

    @Test void launchFourScoresFourEveryTime() throws Exception {
        FieldState first = null;
        for (int i = 0; i < 2; i++) {
            Run run = new Run(only("LaunchFour.java", StarterCode.LAUNCHER.files().get("LaunchFour.java")), LAUNCHER, new World(LAUNCHER.kind()));
            run.session.start();
            assertEquals("", run.end().message());
            // It still rolls when the program ends. How far it got by now depends on the computer, but not where it comes to rest.
            for (int tick = 0; tick < 500; tick++) run.session.tick(20);
            FieldState field = run.session.field();
            assertEquals(4, field.goal().inside());
            assertTrue(field.robot().x() < World.LAUNCH_START.x() - 0.3, "it drove away");
            if (first != null) assertEquals(first.robot().x(), field.robot().x(), 0.0001);
            first = field;
        }
    }

    /** goBILDA's own program, unchanged: it launches four balls, then picks up a fifth and scores that too. */
    @Test void goBildasStarterBotProgramRuns() throws Exception {
        String source;
        try (var in = RunTest.class.getResourceAsStream("/gobilda/BioBuzzStarterbotTeleopMecanum.java")) { source = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
        World world = new World(LAUNCHER.kind());
        playAndScoreFive(new Run(only("BioBuzzStarterbotTeleopMecanum.java", source), LAUNCHER, world), world);
    }

    @Test void theLauncherExampleRuns() throws Exception {
        World world = new World(LAUNCHER.kind());
        playAndScoreFive(new Run(only("LauncherRobot.java", StarterCode.LAUNCHER.files().get("LauncherRobot.java")), LAUNCHER, world), world);
    }

    @Test void theLiftExampleReachesAFlower() throws Exception {
        RobotSetup forager = RobotSetup.of(RobotSetup.Kind.FORAGER);
        World world = new World(forager.kind());
        Run run = new Run(only("LauncherAndLift.java", StarterCode.FORAGER.files().get("LauncherAndLift.java")), forager, world);
        run.session.start();
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, 1 << 4}, new double[7]);
        run.tickUntil(() -> world.ticks(World.ARM) > 2700);
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, 1 << 5}, new double[7]);
        run.tickUntil(() -> world.ticks(World.ARM) < 60);
    }

    @Test void pedroFollowsItsCurve() throws Exception {
        RobotSetup setup = StarterCode.PEDRO.setup();
        World world = new World(setup, Setting.of(setup.kind()).at(RobotState.at(World.FIELD_SIZE / 2, World.FIELD_SIZE / 2 - 48 * 0.0254, Math.PI / 2)), Variation.NONE);
        Run run = new Run(StarterCode.PEDRO.files(), setup, world);
        run.session.start();
        run.tickUntil(run.session::isCodeRunning);
        double[] most = {0};
        run.tickUntil(() -> { most[0] = Math.max(most[0], run.session.field().robot().x()); return run.session.time() > 9000; });
        RobotState at = run.session.field().robot();
        String told = at + " " + run.session.telemetry() + " " + run.session.isCodeRunning() + (run.ending.isDone() ? run.ending.get() : "");
        assertEquals(World.FIELD_SIZE / 2 + 38 * 0.0254, most[0], 0.06, told);
        assertEquals(0, Math.hypot(at.x() - World.FIELD_SIZE / 2, at.y() - World.FIELD_SIZE / 2 - 48 * 0.0254), 0.04, at + told);
        assertEquals(Math.PI / 2, at.heading(), Math.toRadians(3), told);
    }

    private static void playAndScoreFive(Run run, World world) throws Exception {
        run.session.start();
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, RIGHT_BUMPER}, new double[7]);
        run.tickUntil(() -> run.session.field().goal().inside() == 4);
        world.pieces.get(4).setPosition(World.LAUNCH_START.x(), 0.8, World.BALL);
        run.process.setGamepads(new double[] {0, -0.2, 0, 0, 0, 1, 0}, new double[7]);
        run.tickUntil(() -> world.loaded() == 1);
        run.process.setGamepads(new double[] {0, 0, 0, 0, 0, 0, RIGHT_BUMPER}, new double[7]);
        run.tickUntil(() -> run.session.field().goal().inside() == 5);
        assertFalse(run.session.telemetry().isEmpty());
        run.process.stop();
        assertEquals("", run.end().message());
    }

    @Test void aWrongMotorNameIsFoundForDcMotorExToo() {
        String message = "Unable to find a hardware device with name \"shooter\" and type DcMotorEx";
        assertEquals("launcher", HardwareNames.closest(message.replace("shooter", "lancher"), LAUNCHER, ""));
    }

    @Test void unknownWordsAreNamed() {
        Compiler compiler = new Compiler();
        String variable = compiler.compile(Map.of("A.java", "class A { double a = sped; }")).problems().get(0).message();
        assertEquals("cannot find symbol: variable sped", variable);
        String sensor = compiler.compile(Map.of("A.java", "import com.qualcomm.robotcore.hardware.AnalogOutput;\nclass A { }")).problems().get(0).message();
        assertEquals("cannot find symbol: class AnalogOutput. It is misspelled, or not in the simulator", sensor);
    }
}
