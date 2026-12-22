package rookieroute.sim;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The programs a new project can start with. */
public final class StarterCode {
    /** What a new project gets: a robot and some files. The first file is the one that opens. */
    public record Start(String title, String about, RobotSetup.Kind robot, Map<String, String> files) {
        public String first() { return files.keySet().iterator().next(); }
    }

    private static final String ARM_ROBOT = """
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
            import com.qualcomm.robotcore.hardware.DcMotor;
            import com.qualcomm.robotcore.hardware.Servo;

            // Controls
            // left stick: drive
            // right stick: turn
            // dpad up, down: move the arm
            // a: open or close the claw
            @TeleOp(name = "Arm Robot")
            public class ArmRobot extends LinearOpMode {
                static final double ARM_POWER = 0.6;
                static final double CLAW_OPEN = 0.6;
                static final double CLAW_CLOSED = 0.1;

                @Override
                public void runOpMode() {
                    DcMotor frontLeft = hardwareMap.get(DcMotor.class, "front_left_drive");
                    DcMotor backLeft = hardwareMap.get(DcMotor.class, "back_left_drive");
                    DcMotor frontRight = hardwareMap.get(DcMotor.class, "front_right_drive");
                    DcMotor backRight = hardwareMap.get(DcMotor.class, "back_right_drive");
                    DcMotor arm = hardwareMap.get(DcMotor.class, "arm_motor");
                    Servo claw = hardwareMap.get(Servo.class, "claw_servo");

                    // The left motors are mounted mirrored
                    frontLeft.setDirection(DcMotor.Direction.REVERSE);
                    backLeft.setDirection(DcMotor.Direction.REVERSE);
                    arm.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
                    boolean clawOpen = true;

                    telemetry.addData("Status", "Initialized");
                    telemetry.update();
                    waitForStart();

                    while (opModeIsActive()) {
                        // Drive
                        double drive = -gamepad1.left_stick_y;
                        double strafe = gamepad1.left_stick_x;
                        double turn = gamepad1.right_stick_x;

                        double max = Math.max(1, Math.abs(drive) + Math.abs(strafe) + Math.abs(turn));
                        frontLeft.setPower((drive + strafe + turn) / max);
                        backLeft.setPower((drive - strafe + turn) / max);
                        frontRight.setPower((drive - strafe - turn) / max);
                        backRight.setPower((drive + strafe - turn) / max);

                        // Arm
                        if (gamepad1.dpad_up) {
                            arm.setPower(ARM_POWER);
                        } else if (gamepad1.dpad_down) {
                            arm.setPower(-ARM_POWER);
                        } else {
                            arm.setPower(0);
                        }

                        // Claw: each press of A opens or closes it
                        if (gamepad1.aWasPressed()) {
                            clawOpen = !clawOpen;
                        }
                        claw.setPosition(clawOpen ? CLAW_OPEN : CLAW_CLOSED);

                        telemetry.addData("Arm", arm.getCurrentPosition());
                        telemetry.addData("Claw", clawOpen ? "open" : "closed");
                        telemetry.update();
                    }
                }
            }
            """;

    private static final String STACK_A_BLOCK = """
            import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.hardware.DcMotor;
            import com.qualcomm.robotcore.hardware.Servo;

            @Autonomous(name = "Stack a Block", preselectTeleOp = "Arm Robot")
            public class StackABlock extends LinearOpMode {
                static final double TICKS_PER_METER = 1783;
                static final double CLAW_OPEN = 0.6;
                static final double CLAW_CLOSED = 0.1;

                DcMotor[] wheels;
                DcMotor arm;
                Servo claw;

                @Override
                public void runOpMode() {
                    wheels = new DcMotor[] {
                        hardwareMap.get(DcMotor.class, "front_left_drive"),
                        hardwareMap.get(DcMotor.class, "back_left_drive"),
                        hardwareMap.get(DcMotor.class, "front_right_drive"),
                        hardwareMap.get(DcMotor.class, "back_right_drive"),
                    };
                    arm = hardwareMap.get(DcMotor.class, "arm_motor");
                    claw = hardwareMap.get(Servo.class, "claw_servo");

                    // The left motors are mounted mirrored
                    wheels[0].setDirection(DcMotor.Direction.REVERSE);
                    wheels[1].setDirection(DcMotor.Direction.REVERSE);

                    // Press "Reset field" first, so the robot starts in its place with the arm down
                    arm.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                    claw.setPosition(CLAW_OPEN);
                    waitForStart();

                    // Pick up the first block
                    driveForward(0.27);
                    claw.setPosition(CLAW_CLOSED);
                    sleep(600);
                    moveArm(300);

                    // Put it on the second one
                    driveForward(0.86);
                    moveArm(145);
                    claw.setPosition(CLAW_OPEN);
                    sleep(400);
                    driveForward(-0.4);
                }

                void driveForward(double meters) {
                    for (DcMotor wheel : wheels) {
                        wheel.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
                        wheel.setTargetPosition((int) (meters * TICKS_PER_METER));
                        wheel.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                        wheel.setPower(0.4);
                    }
                    while (opModeIsActive() && wheels[0].isBusy()) {
                        telemetry.addData("Driving", wheels[0].getCurrentPosition());
                        telemetry.update();
                    }
                }

                void moveArm(int position) {
                    arm.setTargetPosition(position);
                    arm.setMode(DcMotor.RunMode.RUN_TO_POSITION);
                    arm.setPower(0.5);
                    while (opModeIsActive() && arm.isBusy()) {
                        telemetry.addData("Arm", arm.getCurrentPosition());
                        telemetry.update();
                    }
                }
            }
            """;

    private static final String LAUNCHER_ROBOT = """
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
            import com.qualcomm.robotcore.hardware.CRServo;
            import com.qualcomm.robotcore.hardware.DcMotor;
            import com.qualcomm.robotcore.hardware.DcMotorEx;
            import com.qualcomm.robotcore.hardware.PIDFCoefficients;

            // Controls
            // left stick: drive
            // right stick: turn
            // right trigger: pick up balls
            // left trigger: push balls out
            // right bumper: hold to launch
            @TeleOp(name = "Launcher Robot")
            public class LauncherRobot extends LinearOpMode {
                // Launcher speeds, in encoder ticks per second
                static final double TARGET_VELOCITY = 1250;
                static final double MIN_VELOCITY = 1200;

                @Override
                public void runOpMode() {
                    DcMotor frontLeft = hardwareMap.get(DcMotor.class, "left_front_drive");
                    DcMotor backLeft = hardwareMap.get(DcMotor.class, "left_back_drive");
                    DcMotor frontRight = hardwareMap.get(DcMotor.class, "right_front_drive");
                    DcMotor backRight = hardwareMap.get(DcMotor.class, "right_back_drive");
                    DcMotor intake = hardwareMap.get(DcMotor.class, "intake");
                    DcMotorEx launcher = hardwareMap.get(DcMotorEx.class, "launcher");
                    CRServo feeder = hardwareMap.get(CRServo.class, "windmillServo");
                    CRServo leftIntake = hardwareMap.get(CRServo.class, "left_intake_servo");
                    CRServo rightIntake = hardwareMap.get(CRServo.class, "right_intake_servo");

                    // These are mounted mirrored
                    frontLeft.setDirection(DcMotor.Direction.REVERSE);
                    backLeft.setDirection(DcMotor.Direction.REVERSE);
                    feeder.setDirection(CRServo.Direction.REVERSE);
                    rightIntake.setDirection(CRServo.Direction.REVERSE);

                    // Helps the launcher get back to speed after each ball
                    launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                    launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

                    waitForStart();

                    while (opModeIsActive()) {
                        // Drive
                        double drive = -gamepad1.left_stick_y;
                        double strafe = gamepad1.left_stick_x;
                        double turn = gamepad1.right_stick_x;

                        double max = Math.max(1, Math.abs(drive) + Math.abs(strafe) + Math.abs(turn));
                        frontLeft.setPower((drive + strafe + turn) / max);
                        backLeft.setPower((drive - strafe + turn) / max);
                        frontRight.setPower((drive - strafe - turn) / max);
                        backRight.setPower((drive + strafe - turn) / max);

                        // Intake: right trigger takes balls in, left trigger pushes them out
                        double intakePower = gamepad1.right_trigger - gamepad1.left_trigger;
                        intake.setPower(intakePower);
                        leftIntake.setPower(intakePower);
                        rightIntake.setPower(intakePower);

                        // Launcher: hold the right bumper. Balls are only fed while it is fast enough
                        if (gamepad1.right_bumper) {
                            launcher.setVelocity(TARGET_VELOCITY);
                        } else {
                            launcher.setVelocity(0);
                        }
                        boolean ready = gamepad1.right_bumper && launcher.getVelocity() > MIN_VELOCITY;
                        feeder.setPower(ready ? 1 : 0);

                        telemetry.addData("Launcher", launcher.getVelocity());
                        telemetry.addData("Ready", ready);
                        telemetry.update();
                    }
                }
            }
            """;

    private static final String LAUNCH_FOUR = """
            import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.hardware.CRServo;
            import com.qualcomm.robotcore.hardware.DcMotor;
            import com.qualcomm.robotcore.hardware.DcMotorEx;
            import com.qualcomm.robotcore.hardware.PIDFCoefficients;
            import com.qualcomm.robotcore.util.ElapsedTime;

            @Autonomous(name = "Launch Four", preselectTeleOp = "Launcher Robot")
            public class LaunchFour extends LinearOpMode {
                static final double TARGET_VELOCITY = 1250;
                static final double MIN_VELOCITY = 1200;

                @Override
                public void runOpMode() {
                    DcMotor frontLeft = hardwareMap.get(DcMotor.class, "left_front_drive");
                    DcMotor backLeft = hardwareMap.get(DcMotor.class, "left_back_drive");
                    DcMotor frontRight = hardwareMap.get(DcMotor.class, "right_front_drive");
                    DcMotor backRight = hardwareMap.get(DcMotor.class, "right_back_drive");
                    DcMotorEx launcher = hardwareMap.get(DcMotorEx.class, "launcher");
                    CRServo feeder = hardwareMap.get(CRServo.class, "windmillServo");

                    // These are mounted mirrored
                    frontLeft.setDirection(DcMotor.Direction.REVERSE);
                    backLeft.setDirection(DcMotor.Direction.REVERSE);
                    feeder.setDirection(CRServo.Direction.REVERSE);

                    launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

                    // Press "Reset field" first, so the robot starts in its place with four balls
                    waitForStart();

                    // Feed a ball whenever the launcher is fast enough
                    launcher.setVelocity(TARGET_VELOCITY);
                    ElapsedTime timer = new ElapsedTime();
                    while (opModeIsActive() && timer.seconds() < 6) {
                        feeder.setPower(launcher.getVelocity() > MIN_VELOCITY ? 1 : 0);
                        telemetry.addData("Launcher", launcher.getVelocity());
                        telemetry.update();
                    }
                    launcher.setVelocity(0);
                    feeder.setPower(0);

                    // Drive away: left for one second
                    frontLeft.setPower(-0.5);
                    backLeft.setPower(0.5);
                    frontRight.setPower(0.5);
                    backRight.setPower(-0.5);
                    sleep(1000);
                    frontLeft.setPower(0);
                    backLeft.setPower(0);
                    frontRight.setPower(0);
                    backRight.setPower(0);
                }
            }
            """;

    private static final String TANK_DRIVE = """
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
            import com.qualcomm.robotcore.hardware.DcMotor;

            // Controls
            // left stick: drive
            // right stick: turn
            @TeleOp(name = "Tank Drive")
            public class TankDrive extends LinearOpMode {
                @Override
                public void runOpMode() {
                    DcMotor leftDrive = hardwareMap.get(DcMotor.class, "left_drive");
                    DcMotor rightDrive = hardwareMap.get(DcMotor.class, "right_drive");

                    // The left motor is mounted mirrored
                    leftDrive.setDirection(DcMotor.Direction.REVERSE);

                    telemetry.addData("Status", "Initialized");
                    telemetry.update();
                    waitForStart();

                    while (opModeIsActive()) {
                        double forward = -gamepad1.left_stick_y;
                        double turn = gamepad1.right_stick_x;
                        leftDrive.setPower(forward + turn);
                        rightDrive.setPower(forward - turn);

                        telemetry.addData("Left", leftDrive.getPower());
                        telemetry.addData("Right", rightDrive.getPower());
                        telemetry.update();
                    }
                }
            }
            """;

    private static final String DRIVE_FORWARD = """
            import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
            import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
            import com.qualcomm.robotcore.hardware.DcMotor;

            @Autonomous(name = "Drive Forward", preselectTeleOp = "Tank Drive")
            public class DriveForward extends LinearOpMode {
                @Override
                public void runOpMode() {
                    DcMotor leftDrive = hardwareMap.get(DcMotor.class, "left_drive");
                    DcMotor rightDrive = hardwareMap.get(DcMotor.class, "right_drive");

                    // The left motor is mounted mirrored
                    leftDrive.setDirection(DcMotor.Direction.REVERSE);

                    waitForStart();

                    // Drive forward for one and a half seconds, then stop
                    leftDrive.setPower(0.5);
                    rightDrive.setPower(0.5);
                    sleep(1500);
                    leftDrive.setPower(0);
                    rightDrive.setPower(0);
                }
            }
            """;

    public static final Start ARM = new Start("Arm robot", "Grab and stack blocks", RobotSetup.Kind.ARM, files("ArmRobot.java", ARM_ROBOT, "StackABlock.java", STACK_A_BLOCK));
    public static final Start LAUNCHER = new Start("Launcher robot", "Collect and launch balls", RobotSetup.Kind.LAUNCHER, files("LauncherRobot.java", LAUNCHER_ROBOT, "LaunchFour.java", LAUNCH_FOUR));
    public static final Start TANK = new Start("Tank robot", "Two motors, no arm", RobotSetup.Kind.TANK, files("TankDrive.java", TANK_DRIVE, "DriveForward.java", DRIVE_FORWARD));
    public static final Start EMPTY = new Start("Empty OpMode", "The arm robot and an outline", RobotSetup.Kind.ARM, files("MyOpMode.java", emptyOpMode("MyOpMode", "My OpMode", Compiler.Kind.TELEOP)));
    public static final List<Start> ALL = List.of(LAUNCHER, ARM, TANK, EMPTY);

    private StarterCode() {}

    private static Map<String, String> files(String... namesAndTexts) {
        Map<String, String> files = new LinkedHashMap<>();
        for (int i = 0; i < namesAndTexts.length; i += 2) files.put(namesAndTexts[i], namesAndTexts[i + 1]);
        return java.util.Collections.unmodifiableMap(files);
    }

    /** The outline of an OpMode, for a new file. */
    public static String emptyOpMode(String className, String name, Compiler.Kind kind) {
        String note = kind == Compiler.Kind.TELEOP ? "TeleOp" : "Autonomous";
        String[] imports = {"import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;", "import com.qualcomm.robotcore.eventloop.opmode." + note + ";"};
        java.util.Arrays.sort(imports);
        return String.join("\n", imports) + "\n\n@" + note + "(name = \"" + name + "\")\n" + """
                public class %s extends LinearOpMode {
                    @Override
                    public void runOpMode() {
                        waitForStart();

                %s
                    }
                }
                """.formatted(className, kind == Compiler.Kind.TELEOP ? """
                        while (opModeIsActive()) {
                            // Your code goes here
                        }""".indent(8).stripTrailing() : "        // Your code goes here");
    }

    /** The outline of a class that isn't an OpMode. */
    public static String emptyClass(String className) { return "public class " + className + " {\n    // Your code goes here\n}\n"; }
}
