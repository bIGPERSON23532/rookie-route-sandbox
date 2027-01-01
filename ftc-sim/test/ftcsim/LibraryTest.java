package ftcsim;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRunner;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Gamepad;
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
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.hardware.dfrobot.HuskyLens;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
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

    private static org.opencv.core.Point p(double x, double y) { return new org.opencv.core.Point(x, y); }

    private static void outlines() {
        // A block of 5 by 3 with a hole in it, and one pixel that touches nothing
        String[] rows = {"........", ".#####..", ".##.##..", ".#####..", ".......#"};
        boolean[] pixels = new boolean[40];
        for (int i = 0; i < 40; i++) pixels[i] = rows[i / 8].charAt(i % 8) == '#';
        org.opencv.core.Rect part = new org.opencv.core.Rect(10, 20, 8, 5);
        List<org.opencv.core.Point[]> found = Outline.find(pixels, part, false);
        check("two blobs", found.size() == 2 && found.get(1).length == 1 && found.get(1)[0].equals(p(17, 24)));
        check("corners only", found.get(0).length == 4 && new java.util.HashSet<org.opencv.core.Point>(Arrays.asList(found.get(0))).equals(new java.util.HashSet<org.opencv.core.Point>(Arrays.asList(p(11, 21), p(15, 21), p(15, 23), p(11, 23)))));
        check("the hole counts when asked", Outline.find(pixels, part, true).size() == 3);
        check("area and length", Outline.area(found.get(0)) == 8 && Outline.length(found.get(0)) == 12);
        org.opencv.core.RotatedRect box = Outline.box(found.get(0));
        check("a straight box has an angle of 90, as in OpenCV", box.angle == 90 && Math.abs(box.size.width - 2) < 1e-9 && Math.abs(box.size.height - 4) < 1e-9 && Math.abs(box.center.x - 13) < 1e-9 && Math.abs(box.center.y - 22) < 1e-9);
        org.opencv.core.RotatedRect tilted = Outline.box(new org.opencv.core.Point[] {p(0, 0), p(3, 3), p(2, 4), p(-1, 1), p(1, 2)});
        org.opencv.core.Point[] corners = new org.opencv.core.Point[4];
        tilted.points(corners);
        double nearest = 9;
        for (org.opencv.core.Point corner : corners) nearest = Math.min(nearest, Math.hypot(corner.x, corner.y));
        check("a tilted box", Math.abs(tilted.angle - 45) < 1e-9 && Math.abs(tilted.size.area() - 6) < 1e-9 && nearest < 1e-9);
        double[] circle = Outline.circle(new org.opencv.core.Point[] {p(0, 0), p(4, 0), p(4, 2), p(0, 2), p(2, 1)});
        check("circle", Math.abs(circle[0] - 2) < 1e-9 && Math.abs(circle[1] - 1) < 1e-9 && Math.abs(circle[2] - Math.sqrt(5)) < 1e-9);
        int count = 0;
        for (boolean on : Outline.spread(pixels, 8, 3, true)) if (on) count++;
        check("grown by one all around, inside the picture", count == 37);
        count = 0;
        for (boolean on : Outline.spread(pixels, 8, 3, false)) if (on) count++;
        check("the hole leaves nothing after shrinking", count == 0);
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
        gamepadExtras();
        pinpoint();
        regulated();
        testTelemetry();
        timers();
        encoders();
        servos();
        heading();
        tiltedHub();
        stopping();
        coreParts();
        sensors();
        outlines();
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
        boolean brake = false;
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
        check("only busy in RUN_TO_POSITION", !motor.isBusy());
        motor.setPower(1);
        check("reverse flips the power", robot.power == -1 && robot.target == null);
        check("rolls freely until told otherwise", motor.getZeroPowerBehavior() == DcMotor.ZeroPowerBehavior.FLOAT);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        check("brake", robot.brake && motor.getZeroPowerBehavior() == DcMotor.ZeroPowerBehavior.BRAKE);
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

    /** Numbers from the real SDK's own classes. */
    static void tiltedHub() {
        FakeRobot robot = new FakeRobot() { @Override public double getTurnRate() { return 90; } };
        IMU imu = new SimImu(robot);
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(RevHubOrientationOnRobot.LogoFacingDirection.DOWN, RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));
        double before = imu.getRobotYawPitchRollAngles().getYaw();
        check("a robot whose hub is said to be upside down seems to lie on its back", Math.abs(Math.abs(imu.getRobotYawPitchRollAngles().getRoll()) - 180) < 0.01);
        robot.heading = 30;
        check("and still turns", Math.abs(imu.getRobotYawPitchRollAngles().getYaw() - before - 30) < 0.01);
        check("but its turn rate is the other way", Math.abs(imu.getRobotAngularVelocity(AngleUnit.DEGREES).zRotationRate + 90) < 0.01);
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(RevHubOrientationOnRobot.xyzOrientation(0, 0, 45))));
        AngularVelocity rate = imu.getRobotAngularVelocity(AngleUnit.RADIANS);
        check("turn rate", Math.abs(rate.zRotationRate - Math.PI / 2) < 1e-5 && Math.abs(rate.xRotationRate) < 1e-5);
        robot.heading = 0;
        imu.resetYaw();
        robot.heading = 30;
        check("flat, but turned", Math.abs(imu.getRobotYawPitchRollAngles().getYaw() - 30) < 0.01);
        check("as an orientation", Math.abs(imu.getRobotOrientation(AxesReference.INTRINSIC, AxesOrder.ZYX, AngleUnit.DEGREES).firstAngle - 30) < 0.01);
        Orientation turned = new Orientation(AxesReference.INTRINSIC, AxesOrder.XYZ, AngleUnit.DEGREES, 10, 20, 30, 0).toAxesOrder(AxesOrder.ZYX);
        Orientation back = turned.toAxesOrder(AxesOrder.XYZ);
        check("another order and back", Math.abs(back.firstAngle - 10) < 0.01 && Math.abs(back.secondAngle - 20) < 0.01 && Math.abs(back.thirdAngle - 30) < 0.01);
    }

    static void stopping() throws Exception {
        final StringBuilder did = new StringBuilder();
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                waitForStart();
                requestOpModeStop();
                while (opModeIsActive()) did.append("loop ");
                did.append(isStopRequested() ? "asked " : "");
                terminateOpModeNow();
                did.append("after ");
            }
        }, new FakeBridge());
        check("an OpMode can stop itself", did.toString().equals("asked "));
        did.setLength(0);
        run(new OpMode() {
            @Override public void init() {}
            @Override public void loop() { did.append("loop "); requestOpModeStop(); }
            @Override public void stop() { did.append("stop"); }
        }, new FakeBridge());
        check("so can one with a loop()", did.toString().equals("loop stop"));
    }

    static void coreParts() throws Exception {
        FakeBridge robot = new FakeBridge();
        robot.startAfter = 0;
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                telemetry.log().setCapacity(2);
                telemetry.addAction(new Runnable() { @Override public void run() { telemetry.log().add("read"); } });
                telemetry.log().add("one");
                telemetry.log().add("number %d", 2);
                telemetry.addLine("top");
                telemetry.update();
                check("each hub has a voltage", hardwareMap.voltageSensor.iterator().next().getVoltage() == 12);
                check("getAll", hardwareMap.getAll(DcMotor.class).size() == 1 && hardwareMap.getAll(Servo.class).isEmpty());
                check("no hubs to set up", hardwareMap.getAll(LynxModule.class).isEmpty());
                try { hardwareMap.get(HuskyLens.class, "huskylens"); check("a HuskyLens", false); } catch (NotInSimulatorException e) {
                    check("a placeholder says so", e.getMessage().equals("HuskyLens is not in the simulator yet"));
                }
                new Gamepad.RumbleEffect.Builder().addStep(1, 0, 500).build();
            }
        }, robot);
        check("the log stays below, and the oldest line goes", robot.telemetry.equals("top\nnumber 2\nread"));
        check("hue to color", Color.HSVToColor(new float[] {120, 1, 1}) == Color.GREEN && Color.HSVToColor(new float[] {0, 0, 1}) == Color.WHITE && Color.HSVToColor(new float[] {60, 1, 1}) == Color.YELLOW);
    }

    static void gamepadExtras() throws Exception {
        final List<String> shaken = new ArrayList<String>();
        FakeBridge pad = new FakeBridge() {
            @Override public void rumble(int gamepad, int[] steps) { shaken.add(gamepad + Arrays.toString(steps)); }
        };
        pad.startAfter = 0;
        pad.stopAfter = 1000;
        pad.gamepad[6] = 1 << 15;
        run(new LinearOpMode() {
            @Override public void runOpMode() {
                check("the touchpad clicks", gamepad1.touchpad && gamepad1.touchpadWasPressed() && !gamepad1.ps);
                check("nothing shakes at first", !gamepad1.isRumbling());
                gamepad1.rumble(500);
                check("a rumble goes on", gamepad1.isRumbling() && !gamepad2.isRumbling());
                while (gamepad1.isRumbling()) idle();
                check("and ends", getRuntime() > 0.49 && getRuntime() < 0.6);
                gamepad2.rumble(0.5, 1, Gamepad.RUMBLE_DURATION_CONTINUOUS);
                check("one without an end", gamepad2.isRumbling());
                gamepad2.stopRumble();
                check("is stopped", !gamepad2.isRumbling());
                gamepad1.rumbleBlips(2);
                new Gamepad().rumble(100);
            }
        }, pad);
        check("rumbles", shaken.equals(Arrays.asList("1[255, 0, 500]", "2[128, 255, -1]", "2[0, 0, -1]", "1[255, 0, 250, 0, 0, 100, 255, 0, 250, 0, 0, 100]")));
    }

    static void pinpoint() throws Exception {
        final List<String> written = new ArrayList<String>();
        FakeBridge robot = new FakeBridge() {
            @Override public void writePinpoint(String name, int register, double value) { written.add(register + "=" + value); }
            @Override public void readPinpoint(String name, double[] state) { System.arraycopy(new double[] {1, 200, -40, 254, 508, Math.PI / 2, 100, 0, 1}, 0, state, 0, 9); }
        };
        HardwareMap map = new HardwareMap();
        map.put("pinpoint", new SimPinpoint("pinpoint", robot));
        GoBildaPinpointDriver odo = map.get(GoBildaPinpointDriver.class, "pinpoint");
        odo.setOffsets(-84, -168, DistanceUnit.MM);
        odo.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        odo.setEncoderDirections(GoBildaPinpointDriver.EncoderDirection.FORWARD, GoBildaPinpointDriver.EncoderDirection.REVERSED);
        odo.resetPosAndIMU();
        check("Pinpoint settings", written.size() == 6 || written.size() == 5);
        check("nothing before an update", odo.getPosX(DistanceUnit.MM) == 0);
        odo.update();
        check("Pinpoint position", Math.abs(odo.getPosition().getX(DistanceUnit.INCH) - 10) < 1e-6 && Math.abs(odo.getPosY(DistanceUnit.INCH) - 20) < 1e-6);
        check("Pinpoint heading", Math.abs(odo.getHeading(AngleUnit.DEGREES) - 90) < 1e-6 && odo.getEncoderX() == 200);
        check("Pinpoint status", odo.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY);
    }

    static void regulated() throws Exception {
        final List<String> sent = new ArrayList<String>();
        FakeBridge hub = new FakeBridge() {
            @Override public void setMotorRegulated(String name, boolean on) { sent.add(name + on); }
        };
        SimDcMotor motor = new SimDcMotor("m", hub);
        motor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        check("RUN_USING_ENCODER is passed on", sent.equals(Arrays.asList("mtrue", "mfalse")));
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
