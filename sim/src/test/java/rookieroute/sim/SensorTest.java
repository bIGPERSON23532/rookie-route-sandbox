package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import rookieroute.sim.RobotSetup.Kind;
import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Sensor;
import rookieroute.sim.RobotSetup.Type;

class SensorTest {
    private static Sensor sensor(Kind kind, Type type, Place place) { return RobotSetup.of(kind).add(type, place).sensors().get(0); }
    private static double read(World world, Kind kind, Type type, Place place) { return world.read(sensor(kind, type, place))[0]; }
    private static void drive(World world, double power, double seconds) {
        world.setPower(World.LEFT, -power); // mounted mirrored
        world.setPower(World.RIGHT, power);
        for (int i = 0; i < seconds * 200; i++) world.step(0.005);
    }

    @Test void distanceIsMeasuredFromTheRobotsEdge() {
        World world = new World(Kind.TANK);
        // The first block's near side is 1.41 up the field, and the robot's front is at 0.825.
        assertEquals(0.585, read(world, Kind.TANK, Type.DISTANCE, Place.FRONT), 0.01);
        assertEquals(0.375, read(world, Kind.TANK, Type.DISTANCE, Place.BACK), 0.002);
        assertEquals(1.83 - 0.17, read(world, Kind.TANK, Type.DISTANCE, Place.LEFT), 0.002);
        assertEquals(1.83 - 0.17, read(world, Kind.TANK, Type.DISTANCE, Place.RIGHT), 0.002);
    }

    @Test void nothingWithinTwoMetres() {
        World world = new World(Kind.TANK, RobotState.at(0.4, 0.4, 0));
        assertEquals(Eyes.NOTHING, read(world, Kind.TANK, Type.DISTANCE, Place.FRONT));
    }

    @Test void aBumperIsPressedAtTheWall() {
        World world = new World(Kind.TANK);
        assertEquals(0, read(world, Kind.TANK, Type.TOUCH, Place.BACK));
        drive(world, -0.5, 2);
        assertEquals(1, read(world, Kind.TANK, Type.TOUCH, Place.BACK));
        assertEquals(0, read(world, Kind.TANK, Type.TOUCH, Place.FRONT));
        drive(world, 0.5, 0.5);
        assertEquals(0, read(world, Kind.TANK, Type.TOUCH, Place.BACK));
    }

    @Test void colorsShowUpClose() {
        World world = new World(Kind.TANK, RobotState.at(1.83 + 0.06, 1.45 - 0.04 - 0.225 - 0.02, Math.PI / 2)); // the sensor is a little to the left
        double[] red = world.read(sensor(Kind.TANK, Type.COLOR, Place.FRONT));
        assertTrue(red[0] > 1000 && red[0] > 2 * red[1] && red[0] > 2 * red[2], red[0] + " " + red[1] + " " + red[2]);
        assertEquals(0.02, red[3], 0.002);
        double[] nothing = new World(Kind.TANK).read(sensor(Kind.TANK, Type.COLOR, Place.FRONT));
        assertArrayEquals(new double[] {40, 40, 40, 0.1524}, nothing);
    }

    @Test void theClawSeesTheBlockItHolds() {
        World world = new World(Kind.ARM, RobotState.at(1.83, 1.45 - 0.75, Math.PI / 2));
        Sensor claw = sensor(Kind.ARM, Type.COLOR, Place.CLAW), low = sensor(Kind.ARM, Type.TOUCH, Place.ARM_DOWN);
        world.setServo(1);
        for (int i = 0; i < 200; i++) world.step(0.005);
        for (String motor : List.of(World.FRONT_LEFT, World.BACK_LEFT)) world.setPower(motor, -0.3); // mounted mirrored
        for (String motor : List.of(World.FRONT_RIGHT, World.BACK_RIGHT)) world.setPower(motor, 0.3);
        for (int i = 0; i < 600 && world.state().robot().y() < 1.45 - 0.6; i++) world.step(0.005);
        world.motorsOff();
        world.setServo(0.1);
        for (int i = 0; i < 300; i++) world.step(0.005);
        assertTrue(world.isHolding(), "no block in the claw");
        assertEquals(1, world.read(low)[0]);
        world.setPower(World.ARM, 0.6);
        for (int i = 0; i < 200; i++) world.step(0.005);
        assertEquals(0, world.read(low)[0]);
        double[] seen = world.read(claw);
        assertTrue(seen[0] > 2 * seen[1] && seen[3] < 0.1, seen[0] + " " + seen[1] + " " + seen[3]);
    }

    @Test void theLauncherKnowsItsNextBall() {
        World world = new World(Kind.LAUNCHER);
        double[] purple = world.read(sensor(Kind.LAUNCHER, Type.COLOR, Place.NEXT_BALL));
        assertTrue(purple[2] > purple[0] && purple[0] > purple[1], "purple");
        world.setPower(World.LAUNCHER, 0.5);
        for (int i = 0; i < 600 && world.loaded() == 4; i++) { world.setServoPower(World.FEEDER, -1); world.step(0.005); }
        world.setServoPower(World.FEEDER, 0);
        world.setPower(World.INTAKE, 1); // moves the next one up
        for (int i = 0; i < 100; i++) world.step(0.005);
        double[] green = world.read(sensor(Kind.LAUNCHER, Type.COLOR, Place.NEXT_BALL));
        assertTrue(green[1] > green[0] && green[1] > green[2], "green");
    }

    @Test void sensorsHaveTheirOwnNamesPlacesAndPorts() {
        RobotSetup setup = RobotSetup.of(Kind.ARM).add(Type.DISTANCE, Place.FRONT).add(Type.DISTANCE, Place.BACK).add(Type.COLOR, Place.CLAW).add(Type.DISTANCE, Place.LEFT).add(Type.TOUCH, Place.FRONT).add(Type.TOUCH, Place.ARM_DOWN);
        assertEquals(List.of("sensor_distance 0:1", "sensor_distance_2 0:2", "sensor_color 0:3", "sensor_distance_3 1:0", "sensor_touch 0:1", "sensor_touch_2 0:3"),
                setup.sensors().stream().map(s -> setup.name(s.device()) + " " + s.device().hub() + ":" + s.device().port()).toList());
        assertEquals(List.of(Place.RIGHT), setup.freePlaces(Type.DISTANCE));
        RobotSetup renamed = setup.rename(setup.sensors().get(0).device(), "front_eye");
        assertEquals(renamed.name(renamed.sensors().get(0).device()), "front_eye");
        RobotSetup less = renamed.remove(renamed.sensors().get(0));
        assertNull(less.find("front_eye"));
        assertEquals("sensor_distance", less.name(less.add(Type.DISTANCE, Place.FRONT).sensors().get(5).device()));
        RobotSetup back = RobotSetup.of(Kind.ARM).withSaved(setup.saved());
        assertEquals(setup.saved(), back.saved());
        assertEquals(java.util.Set.copyOf(setup.devices()), java.util.Set.copyOf(back.devices()));
    }

    @Test void damagedSensorsAreLeftOut() {
        RobotSetup tank = RobotSetup.of(Kind.TANK).withSaved(Map.of("a", "DISTANCE FRONT 1", "b", "DISTANCE FRONT 2", "c", "COLOR CLAW 3", "d", "MOTOR FRONT 1", "e", "", "f", "TOUCH BACK x", "g", "TOUCH BACK 99", World.LEFT, "TOUCH BACK 1"));
        assertEquals(List.of("a"), tank.sensors().stream().map(s -> s.device().id()).toList());
    }

    @Test void codeReadsThem() throws Exception {
        RobotSetup setup = RobotSetup.of(Kind.TANK).add(Type.DISTANCE, Place.BACK).add(Type.TOUCH, Place.BACK).add(Type.COLOR, Place.FRONT);
        setup = setup.rename(setup.sensors().get(0).device(), "behind");
        Compiler.Result program = new Compiler().compile(Map.of("Test.java", """
                import android.graphics.Color;
                import com.qualcomm.robotcore.eventloop.opmode.*;
                import com.qualcomm.robotcore.hardware.*;
                import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
                @Autonomous(name = "Test")
                public class Test extends LinearOpMode {
                    @Override public void runOpMode() {
                        DcMotor left = hardwareMap.get(DcMotor.class, "left_drive"), right = hardwareMap.get(DcMotor.class, "right_drive");
                        DistanceSensor behind = hardwareMap.get(DistanceSensor.class, "behind");
                        TouchSensor bumper = hardwareMap.touchSensor.get("sensor_touch");
                        NormalizedColorSensor color = hardwareMap.get(NormalizedColorSensor.class, "sensor_color");
                        right.setDirection(DcMotor.Direction.REVERSE);
                        waitForStart();
                        double before = behind.getDistance(DistanceUnit.CM);
                        left.setPower(0.3);
                        right.setPower(0.3);
                        while (!bumper.isPressed()) { }
                        left.setPower(0);
                        right.setPower(0);
                        float[] hsv = new float[3];
                        Color.colorToHSV(color.getNormalizedColors().toColor(), hsv);
                        telemetry.addLine(Math.round(before) + " " + (behind.getDistance(DistanceUnit.CM) < 1) + " " + (color instanceof SwitchableLight) + " " + (color instanceof DistanceSensor));
                        telemetry.update();
                    }
                }
                """));
        assertTrue(program.ok(), program.problems().toString());
        Session session = new Session(new World(Kind.TANK), setup);
        StudentProcess process = new StudentProcess();
        CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
        process.run("Test", program.classes(), setup, session, end::complete);
        session.start();
        long limit = System.nanoTime() + 20_000_000_000L;
        while (!end.isDone() && System.nanoTime() < limit) { session.tick(20); Thread.sleep(1); }
        assertEquals("", end.getNow(new StudentProcess.Ending("still running", "", 0)).message());
        assertEquals("38 true false true", session.telemetry());
        assertEquals(1, session.reading(setup.sensors().get(1))[0]);
    }
}
