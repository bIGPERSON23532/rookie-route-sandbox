package ftcsim;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRunner;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.DistanceSensor;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.TouchSensor;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import android.graphics.Color;

/** Runs OpModes on a normal JVM, which also proves the library doesn't need a browser. */
public class LibraryTest {
    /** Starts after a few pauses and stops after a few more. */
    static class FakeBridge implements RobotBridge {
        final List<Double> powers = new ArrayList<Double>();
        int pauses = 0;
        int startAfter = 3;
        int stopAfter = 10;
        final double[] gamepad = new double[GAMEPAD_STATE_LENGTH];
        String telemetry = null;

        @Override public void setMotorPower(String deviceName, double power) { powers.add(power); }
        @Override public boolean isStarted() { return pauses >= startAfter; }
        @Override public boolean isStopRequested() { return pauses >= stopAfter; }
        @Override public void pause(int milliseconds) { pauses++; }
        /** Each pause is a 10 ms loop. */
        @Override public int getTimeMillis() { return pauses * 10; }
        @Override public void readGamepad1(double[] state) { System.arraycopy(gamepad, 0, state, 0, state.length); }
        @Override public void setTelemetry(String text) { telemetry = text; }
    }

    static FakeBridge run(OpMode opMode, FakeBridge bridge) throws Exception {
        HardwareMap map = new HardwareMap();
        map.put("drive", new SimDcMotor("drive", bridge));
        OpModeRunner.run(opMode, map, bridge);
        return bridge;
    }

    private static void sensors() {
        final double[] seen = {0.5, 1, 6553.5, 0, 0, 0.0254};
        FakeBridge robot = new FakeBridge() {
            @Override public double getDistance(String name) { return seen[0]; }
            @Override public boolean isTouched(String name) { return seen[1] == 1; }
            @Override public void readColor(String name, double[] state) { System.arraycopy(seen, 2, state, 0, 4); }
        };
        HardwareMap map = new HardwareMap();
        map.put("far", new SimDistanceSensor("far", robot));
        map.put("bumper", new SimTouchSensor("bumper", robot));
        map.put("color", new SimColorSensor("color", robot));
        check("cm", map.get(DistanceSensor.class, "far").getDistance(DistanceUnit.CM) == 50);
        check("inches", Math.abs(map.get(DistanceSensor.class, "color").getDistance(DistanceUnit.INCH) - 1) < 1e-9);
        check("distances are written with their unit", DistanceUnit.CM.toString(12.34).equals("12.3cm") && DistanceUnit.INCH.toString().equals("in"));
        check("too far stays too far", DistanceUnit.CM.toInches(DistanceSensor.distanceOutOfRange) == DistanceSensor.distanceOutOfRange);
        check("pressed", map.touchSensor.get("bumper").isPressed() && map.get(TouchSensor.class, "bumper").getValue() == 1);
        check("raw colors", map.colorSensor.get("color").red() == 6553 && map.colorSensor.get("color").blue() == 0);
        NormalizedColorSensor color = map.get(NormalizedColorSensor.class, "color");
        check("from 0 to 1", Math.abs(color.getNormalizedColors().red - 0.1) < 1e-4);
        color.setGain(100);
        check("gain, but never over 1", color.getNormalizedColors().red == 1);
        float[] hsv = new float[3];
        Color.colorToHSV(color.getNormalizedColors().toColor(), hsv);
        check("red", hsv[0] == 0 && hsv[1] == 1 && hsv[2] == 1);
        Color.colorToHSV(Color.rgb(0, 0, 255), hsv);
        check("blue", hsv[0] == 240);
        Color.colorToHSV(Color.rgb(255, 0, 128), hsv);
        check("hue never goes below 0", hsv[0] > 300 && hsv[0] < 360);
    }

    public static void main(String[] args) throws Exception {
        FakeBridge loop = run(new LinearOpMode() {
            @Override public void runOpMode() {
                DcMotor drive = hardwareMap.get(DcMotor.class, "drive");
                check("same motor both ways", drive == hardwareMap.dcMotor.get("drive"));
                check("in init before start", opModeInInit() && !isStarted());
                waitForStart();
                check("started", isStarted() && !opModeInInit());
                drive.setPower(0.5);
                while (opModeIsActive()) {}
                check("stop requested", isStopRequested());
            }
        }, new FakeBridge());
        check("loop ended at stop", loop.pauses == 10);
        check("power sent", loop.powers.equals(Arrays.asList(0.5)));

        FakeBridge direction = run(new LinearOpMode() {
            @Override public void runOpMode() {
                DcMotor drive = hardwareMap.get(DcMotor.class, "drive");
                drive.setDirection(DcMotorSimple.Direction.REVERSE);
                drive.setPower(2);
                check("power is clipped and keeps its sign", drive.getPower() == 1);
            }
        }, new FakeBridge());
        check("reverse flips the motor", direction.powers.equals(Arrays.asList(-1.0)));

        FakeBridge stoppedInInit = new FakeBridge();
        stoppedInInit.startAfter = 99;
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                waitForStart();
                check("stop during init ends waitForStart", !opModeIsActive());
                sleep(60000);
            }
        }, stoppedInInit);

        run(new LinearOpMode() {
            @Override public void runOpMode() {
                try {
                    hardwareMap.get(DcMotor.class, "drvie");
                    check("wrong name throws", false);
                } catch (IllegalArgumentException e) {
                    check("wrong name message", e.getMessage().equals(
                            "Unable to find a hardware device with name \"drvie\" and type DcMotor"));
                }
                try {
                    hardwareMap.get(DcMotor.class, "drive").getCurrentPosition();
                    check("a host without encoders", false);
                } catch (NotInSimulatorException e) {
                    check("encoder message", e.getMessage().equals(
                            "DcMotor.getCurrentPosition() is not in the simulator yet"));
                }
            }
        }, new FakeBridge());
        testGamepad();
        testTelemetry();
        timers();
        encoders();
        servos();
        heading();
        sensors();
        iterative();
        velocity();
        System.out.println("Java library tests passed");
    }

    static void testGamepad() throws Exception {
        final FakeBridge bridge = new FakeBridge();
        bridge.stopAfter = 99;
        bridge.gamepad[1] = -1;
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                check("stick is readable before start", gamepad1.left_stick_y == -1f && !gamepad1.atRest());
                waitForStart();
                bridge.gamepad[5] = 0.5;
                bridge.gamepad[6] = 1 | 1 << 14;
                check("values only change while waiting", !gamepad1.a);
                check("active", opModeIsActive());
                check("buttons", gamepad1.a && gamepad1.cross && gamepad1.guide && !gamepad1.b);
                check("trigger", gamepad1.right_trigger == 0.5f && gamepad1.right_trigger_pressed);
                check("press is reported once", gamepad1.aWasPressed() && !gamepad1.aWasPressed());
                bridge.gamepad[6] = 0;
                idle();
                check("release", !gamepad1.a && gamepad1.aWasReleased() && !gamepad1.aWasPressed());
            }
        }, bridge);
    }

    static void testTelemetry() throws Exception {
        final FakeBridge bridge = new FakeBridge();
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                telemetry.addData("Status", "Ready");
                check("nothing shown before update", bridge.telemetry == null);
                telemetry.update();
                check("caption", bridge.telemetry.equals("Status : Ready"));
                telemetry.addData("Motors", "left (%.2f), right (%.2f)", 0.5, -1.0);
                telemetry.addData("Power", 1.0 / 3);
                telemetry.addLine("Line ").addData("a", 1).addData("b", true);
                telemetry.update();
                check("formats, and clears the old lines", bridge.telemetry.equals(
                        "Motors : left (0.50), right (-1.00)\nPower : 0.3333\nLine a : 1 | b : true"));
                telemetry.setAutoClear(false);
                telemetry.update();
                telemetry.addData("More", 1);
                telemetry.update();
                check("auto clear off", bridge.telemetry.endsWith("b : true\nMore : 1"));
                telemetry.clearAll();
                telemetry.update();
                check("clearAll", bridge.telemetry.equals(""));
            }
        }, bridge);
    }

    static void timers() throws Exception {
        final FakeBridge bridge = new FakeBridge();
        bridge.stopAfter = 1000;
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                ElapsedTime timer = new ElapsedTime();
                waitForStart();
                check("counts host time", Math.abs(timer.seconds() - 0.03) < 1e-9 && timer.milliseconds() == 30.0);
                check("runtime counts from init", Math.abs(getRuntime() - 0.03) < 1e-9);
                timer.reset();
                while (opModeIsActive() && timer.seconds() < 0.5) { }
                check("a loop that waits", bridge.pauses == 53);
                timer.reset();
                while (timer.seconds() < 0.2) { }
                check("a loop that only reads the timer still ends", bridge.pauses == 73);
                check("toString", new ElapsedTime(ElapsedTime.Resolution.MILLISECONDS).toString().equals("0.0000 milliseconds"));
                check("clip", Range.clip(1.4, -1, 1) == 1 && Range.clip(-3, -1, 1) == -1 && Range.clip(0.2, -1, 1) == 0.2);
                check("scale", Range.scale(0.5, 0, 1, -1, 1) == 0);
            }
        }, bridge);
    }

    /** A robot that does what it is told, one pause at a time. */
    static class FakeRobot extends FakeBridge {
        int position = 40;
        Integer target = null;
        double power = 0;
        boolean brake = true;
        double servo = -1;
        double heading = 0;

        @Override public void setMotorPower(String deviceName, double power) { this.power = power; target = null; }
        @Override public void runMotorToPosition(String deviceName, int target, double power) { this.target = target; this.power = power; }
        @Override public int getMotorPosition(String deviceName) { return position; }
        @Override public void setMotorBrake(String deviceName, boolean brake) { this.brake = brake; }
        @Override public void setServoPosition(String deviceName, double position) { servo = position; }
        @Override public double getHeading() { return heading; }
        @Override public void pause(int milliseconds) {
            super.pause(milliseconds);
            if (target == null) position += (int) (power * 100);
            else position += Math.max(-50, Math.min(50, target - position));
        }
    }

    static void encoders() {
        FakeRobot robot = new FakeRobot();
        SimDcMotor motor = new SimDcMotor("arm", robot);
        motor.setPower(0.5);
        motor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        check("reset stops the motor and counts from 0", robot.power == 0 && motor.getCurrentPosition() == 0);
        motor.setPower(0.4);
        check("no power while resetting", robot.power == 0);
        try {
            motor.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            check("a target is needed first", false);
        } catch (com.qualcomm.robotcore.exception.TargetPositionNotSetException e) {
            check("the mode did not change", motor.getMode() == DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        }
        motor.setTargetPosition(100);
        motor.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        motor.setPower(-0.6);
        check("power is only a speed here", robot.power == 0.6 && motor.getPower() == 0.6 && robot.target == 140);
        check("busy on the way", motor.isBusy());
        robot.pause(0);
        robot.pause(0);
        check("not busy once there", !motor.isBusy() && motor.getCurrentPosition() == 100);
        motor.setTargetPosition(0);
        check("a new target starts right away", motor.isBusy() && robot.target == 40);
        motor.setDirection(DcMotorSimple.Direction.REVERSE);
        check("reverse flips the encoder", motor.getCurrentPosition() == -100);
        motor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        motor.setPower(1);
        check("reverse flips the power", robot.power == -1 && robot.target == null);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        check("float", !robot.brake && motor.getZeroPowerBehavior() == DcMotor.ZeroPowerBehavior.FLOAT);
        int before = robot.pauses;
        motor.setPower(0.3);
        motor.setDirection(DcMotorSimple.Direction.FORWARD);
        motor.setPower(0.3);
        while (motor.getCurrentPosition() < 200) { }
        check("a loop that only reads the encoder still ends", robot.pauses > before);
    }

    static void servos() {
        FakeRobot robot = new FakeRobot();
        Servo claw = new SimServo("claw", robot);
        claw.setPosition(1.4);
        check("position is clipped", robot.servo == 1 && claw.getPosition() == 1);
        claw.setDirection(Servo.Direction.REVERSE);
        claw.setPosition(0.25);
        check("reverse", robot.servo == 0.75 && claw.getPosition() == 0.25);
        claw.setDirection(Servo.Direction.FORWARD);
        claw.scaleRange(0.2, 0.6);
        claw.setPosition(0.5);
        check("range", Math.abs(robot.servo - 0.4) < 1e-9 && Math.abs(claw.getPosition() - 0.5) < 1e-9);
        try {
            claw.scaleRange(0.6, 0.2);
            check("a range the wrong way round", false);
        } catch (IllegalArgumentException e) { }
    }

    static void heading() {
        FakeRobot robot = new FakeRobot();
        IMU imu = new SimImu(robot);
        RevHubOrientationOnRobot flat = new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP, RevHubOrientationOnRobot.UsbFacingDirection.FORWARD);
        check("initialize", imu.initialize(new IMU.Parameters(flat)));
        robot.heading = 90;
        check("left is positive", imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) == 90);
        check("radians", Math.abs(imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS) - Math.PI / 2) < 1e-9);
        robot.heading = 190;
        check("past 180 it goes negative", imu.getRobotYawPitchRollAngles().getYaw() == -170);
        imu.resetYaw();
        robot.heading = 180;
        check("reset", imu.getRobotYawPitchRollAngles().getYaw() == -10);
        try {
            new RevHubOrientationOnRobot(RevHubOrientationOnRobot.LogoFacingDirection.UP, RevHubOrientationOnRobot.UsbFacingDirection.DOWN);
            check("an impossible hub", false);
        } catch (IllegalArgumentException e) { }
        check("normalize", AngleUnit.normalizeDegrees(540) == -180 && AngleUnit.normalizeDegrees(-190) == 170 && AngleUnit.normalizeDegrees(180) == -180);
    }

    static void iterative() throws Exception {
        final StringBuilder order = new StringBuilder();
        class Loops extends OpMode {
            @Override public void init() { order.append('i'); telemetry.addLine("ready"); }
            @Override public void init_loop() { order.append('w'); }
            @Override public void start() { order.append('s'); }
            @Override public void loop() {
                order.append('l');
                check("time is set before each loop", time > 0);
                telemetry.addData("a", gamepad1.a + " " + gamepad2.a);
            }
            @Override public void stop() { order.append('e'); }
        }
        FakeBridge both = new FakeBridge() {
            @Override public void readGamepad2(double[] state) { state[6] = 1; }
        };
        run(new Loops(), both);
        check("init, start, loop and stop run in order", order.toString().equals("iwwwsllllllle"));
        check("the two gamepads are separate", both.telemetry.equals("") || both.telemetry.equals("a : false true"));
        order.setLength(0);
        FakeBridge stopped = new FakeBridge();
        stopped.startAfter = 99;
        run(new Loops(), stopped);
        check("a stop during init skips start and loop", order.toString().equals("iwwwwwwwwwwe"));
        final Loops alone = new Loops();
        run(alone, new FakeBridge());
        check("nobody holds gamepad2", alone.gamepad2.atRest() && !alone.gamepad2.a);
    }

    static void velocity() throws Exception {
        final List<String> sent = new ArrayList<String>();
        final double[] speed = {0};
        FakeBridge hub = new FakeBridge() {
            @Override public void setMotorPower(String name, double power) { sent.add("power " + power); }
            @Override public void runMotorAtVelocity(String name, double v, double p, double i, double d, double f) { sent.add("velocity " + v + " " + p + " " + i + " " + d + " " + f); }
            @Override public double getMotorVelocity(String name) { return speed[0]; }
            @Override public void setServoPower(String name, double power) { sent.add("servo " + power); }
        };
        HardwareMap map = new HardwareMap();
        map.put("launcher", new SimDcMotor("launcher", hub));
        map.put("feeder", new SimCrServo("feeder", hub));
        DcMotorEx launcher = map.get(DcMotorEx.class, "launcher");
        check("the same motor under both names", launcher == map.get(DcMotor.class, "launcher"));
        launcher.setVelocity(1000);
        check("a hub starts with its own numbers", sent.toString().equals("[velocity 1000.0 10.0 3.0 0.0 0.0]"));
        check("setVelocity turns the encoder mode on", launcher.getMode() == DcMotor.RunMode.RUN_USING_ENCODER);
        launcher.setVelocity(1000);
        check("the same speed isn't sent twice", sent.size() == 1);
        sent.clear();
        launcher.setDirection(DcMotor.Direction.REVERSE);
        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));
        launcher.setVelocity(1250);
        check("direction turns the speed around", sent.get(sent.size() - 1).equals("velocity -1250.0 40.0 0.0 0.0 12.5"));
        speed[0] = -1200.4;
        check("and the reading", launcher.getVelocity() == 1200);
        check("numbers can be read back", launcher.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER).f == 12.5);
        launcher.setPower(0.5);
        check("a power ends it", sent.get(sent.size() - 1).equals("power -0.5"));
        launcher.setMotorDisable();
        check("a disabled motor gets no power", sent.get(sent.size() - 1).equals("power 0.0") && !launcher.isMotorEnabled());
        launcher.setVelocity(100);
        check("setVelocity enables it again", launcher.isMotorEnabled());
        try { launcher.getCurrent(null); check("current isn't simulated", false); } catch (NotInSimulatorException e) { }

        CRServo feeder = map.get(CRServo.class, "feeder");
        check("also in hardwareMap.crservo", feeder == map.crservo.get("feeder"));
        check("not an ordinary servo", map.tryGet(Servo.class, "feeder") == null);
        feeder.setDirection(DcMotorSimple.Direction.REVERSE);
        feeder.setPower(2);
        check("reversed and limited", sent.get(sent.size() - 1).equals("servo -1.0") && feeder.getPower() == 1);
        feeder.setPower(0);
        check("stopped", sent.get(sent.size() - 1).equals("servo 0.0") && feeder.getPower() == 0);
    }

    static void check(String what, boolean ok) {
        if (!ok) throw new AssertionError(what);
    }
}
