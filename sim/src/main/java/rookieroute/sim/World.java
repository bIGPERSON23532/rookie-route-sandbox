package rookieroute.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.ode4j.math.DQuaternion;
import org.ode4j.math.DQuaternionC;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DContact;
import org.ode4j.ode.DContactBuffer;
import org.ode4j.ode.DContactJoint;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DJoint;
import org.ode4j.ode.DJointGroup;
import org.ode4j.ode.DMass;
import org.ode4j.ode.DPlane2DJoint;
import org.ode4j.ode.DSpace;
import org.ode4j.ode.DSphere;
import org.ode4j.ode.DWorld;
import org.ode4j.ode.OdeConstants;
import org.ode4j.ode.OdeHelper;
import org.ode4j.ode.OdeMath;

/**
 * The field, the robot and the pieces to play with. The robot's motors push with limited force, so walls stop it.
 * Wheels, Arm and Launcher are the parts a robot can have. Speeds and encoder ticks are the website's, so code behaves
 * the same in both. Not for use from two threads at once; Session takes care of that.
 */
public final class World {
    public static final double FIELD_SIZE = 3.66; // 12 ft
    public static final double ROBOT_SIZE = 0.45; // 18 in
    public static final double BLOCK = 0.08;
    /** How many balls fit in the robot. */
    public static final int ROOM = Launcher.ROOM;
    public static final double BALL = LauncherShape.BALL; // half as wide as a ball
    public static final RobotState START = RobotState.at(FIELD_SIZE / 2, 0.6, Math.PI / 2);
    /** In line with the open basket, at the right distance to score. */
    public static final RobotState LAUNCH_START = RobotState.at(GoalShape.OPEN_X, 0.42, Math.PI / 2);

    /** The launcher wheel at full power, in ticks a second. */
    public static final double LAUNCHER_FASTEST = Launcher.LAUNCHER_FASTEST;

    /* What each motor, servo and sensor is called in here. The configuration can give it another name. */
    public static final String LEFT = "left_drive", RIGHT = "right_drive";
    public static final String FRONT_LEFT = "front_left_drive", BACK_LEFT = "back_left_drive", FRONT_RIGHT = "front_right_drive", BACK_RIGHT = "back_right_drive";
    public static final String ARM = "arm_motor", CLAW = "claw_servo", IMU = "imu";
    public static final String INTAKE = "intake", LAUNCHER = "launcher", FEEDER = "windmillServo", LEFT_CORNER = "left_intake_servo", RIGHT_CORNER = "right_intake_servo";

    /** The first block is straight ahead of the robot, and the second behind it to stack on. */
    private static final double[][] BLOCKS = {{1.83, 1.45, 0}, {1.83, 2.35, 0}, {1.05, 1.5, 0.3}, {0.8, 1.75, -0.2}, {2.6, 1.35, 0.5}, {2.85, 1.65, 0}, {1.15, 2.75, 0.8}, {2.6, 2.7, -0.4}};
    /** Three rows of four. The robot starts with four more. */
    private static final double[][] BALLS = {{0.35, 0.9}, {0.35, 1.05}, {0.35, 1.2}, {0.35, 1.35}, {3.3, 1.7}, {3.3, 1.85}, {3.3, 2}, {3.3, 2.15}, {1.6, 3.3}, {1.75, 3.3}, {1.9, 3.3}, {2.05, 3.3}};

    /** Like a goBILDA 312 RPM motor on a 96 mm wheel. */
    static final double TICKS_PER_METRE = 1783;
    /** Newtons the wheels can push with before they slip, and newton metres they turn the robot with. */
    private static final double GRIP = 90, TURN_GRIP = 30;
    /** The most points where two shapes can touch at once. */
    private static final int CONTACTS = 4;
    static final int WALL = 1, FLOOR = 2, CHASSIS = 4, MOVING = 8, PIECE = 16, GOAL = 32;
    /** A fast ball is moved this far at a time, so it can't jump through a wall. */
    private static final double SHORT_MOVE = 0.03;
    /** Seconds before a ball that left the field is thrown back in. */
    private static final double AWAY_SECONDS = 1.5;

    static { OdeHelper.initODE2(0); }

    final Map<String, Motor> motors = new HashMap<>();
    /** The blocks or balls. */
    final List<DBody> pieces = new ArrayList<>();
    final DBody chassis;
    private final DWorld world = OdeHelper.createWorld();
    private final DSpace space = OdeHelper.createSimpleSpace(); // a hash space checks shapes in a different order each run
    private final DJointGroup touches = OdeHelper.createJointGroup();
    private final DPlane2DJoint drive;
    private final Wheels wheels;
    /** Each is null if this robot or field doesn't have one. */
    private final Arm arm;
    private final Launcher launcher;
    private final Goal goal;
    private final Eyes eyes;
    private final Map<DBody, Double> away = new HashMap<>();
    private double heading;
    private long steps;

    public World(RobotSetup.Kind kind) { this(kind, kind.launches ? LAUNCH_START : START); }

    /** How the field looks before anything moves. */
    public static FieldState start(RobotSetup.Kind kind) { return new World(kind).state(); }

    World(RobotSetup.Kind kind, RobotState from) {
        world.setGravity(0, 0, -9.81);
        world.setERP(0.4);
        world.setCFM(1e-5);
        world.setContactMaxCorrectingVel(0.6);
        world.setContactSurfaceLayer(0.0003);

        sort(OdeHelper.createPlane(space, 0, 0, 1, 0), FLOOR);
        double half = FIELD_SIZE / 2, thick = 0.4;
        for (int side : new int[] {-1, 1}) {
            standing(thick, FIELD_SIZE + 2 * thick, 0.08, half + side * (half + thick / 2), half, 0.035);
            standing(FIELD_SIZE + 2 * thick, thick, 0.08, half, half + side * (half + thick / 2), 0.035);
        }

        heading = from.heading();
        chassis = body(from.x(), from.y(), 0, heading, 5, ROBOT_SIZE, ROBOT_SIZE, 0.12);
        chassis.setGravityMode(false);
        if (kind.launches) box(chassis, CHASSIS, ROBOT_SIZE, ROBOT_SIZE, 0.127, 0, 0, 0.0675); // low enough that no ball gets under it
        else box(chassis, CHASSIS, ROBOT_SIZE, ROBOT_SIZE, 0.105, 0, 0, 0.0785);
        drive = OdeHelper.createPlane2DJoint(world);
        drive.attach(chassis, null);

        eyes = new Eyes(this, kind);
        wheels = new Wheels(kind.mecanum, motors);
        arm = kind.hasArm ? new Arm(this) : null;
        launcher = kind.launches ? new Launcher(this) : null;
        if (kind.launches) {
            box(chassis, CHASSIS, 0.16, 0.2, 0.2, -0.14, 0, 0.23); // the launcher is too tall to fit under the goal's legs everywhere
            for (int i = 0; i < Launcher.ROOM; i++) { DBody ball = ball(from.x(), from.y(), 1); launcher.preload(ball); }
            for (double[] at : BALLS) ball(at[0], at[1], BALL);
            goal = new Goal(this);
        } else {
            goal = null;
            for (double[] at : BLOCKS) {
                DBody block = body(at[0], at[1], BLOCK / 2, at[2], 0.06, BLOCK, BLOCK, BLOCK);
                box(block, PIECE, BLOCK, BLOCK, BLOCK, 0, 0, 0);
                restWhenStill(block);
                pieces.add(block);
            }
        }
    }

    /* ---- Building ---- */

    DWorld space3d() { return world; }

    DBody body(double x, double y, double z, double turned, double mass, double lx, double ly, double lz) {
        DBody body = OdeHelper.createBody(world);
        DMass m = OdeHelper.createMass();
        m.setBoxTotal(mass, lx, ly, lz);
        body.setMass(m);
        body.setPosition(x, y, z);
        body.setQuaternion(new DQuaternion(Math.cos(turned / 2), 0, 0, Math.sin(turned / 2)));
        return body;
    }

    DBox box(DBody body, int sort, double lx, double ly, double lz, double x, double y, double z) {
        DBox box = OdeHelper.createBox(space, lx, ly, lz);
        box.setBody(body);
        box.setOffsetPosition(x, y, z);
        sort(box, sort);
        return box;
    }

    /** A box that never moves. */
    DBox standing(double lx, double ly, double lz, double x, double y, double z) {
        DBox box = OdeHelper.createBox(space, lx, ly, lz);
        box.setPosition(x, y, z);
        sort(box, WALL);
        return box;
    }

    private DBody ball(double x, double y, double z) {
        DBody ball = OdeHelper.createBody(world);
        DMass m = OdeHelper.createMass();
        m.setSphereTotal(0.04, BALL);
        ball.setMass(m);
        ball.setPosition(x, y, z);
        DSphere round = OdeHelper.createSphere(space, BALL);
        round.setBody(ball);
        sort(round, PIECE);
        ball.setAngularDamping(0.02); // so it rolls to a stop
        restWhenStill(ball);
        pieces.add(ball);
        return ball;
    }

    private static void restWhenStill(DBody piece) {
        piece.setAutoDisableFlag(true);
        piece.setAutoDisableLinearThreshold(0.01);
        piece.setAutoDisableAngularThreshold(0.02);
        piece.setAutoDisableSteps(20);
        piece.setAutoDisableTime(0);
    }

    private static void sort(DGeom geom, int sort) { geom.setCategoryBits(sort); }

    /* ---- What the hubs are told ---- */

    /** Motors off and holding, as when an OpMode is loaded. Servos stay where they are, but the ones that keep turning stop. */
    void motorsOff() { motors.values().forEach(Motor::off); if (launcher != null) launcher.servosOff(); }

    void setPower(String motor, double power) { motors.get(motor).setPower(power); }
    void runTo(String motor, int target, double power) { motors.get(motor).runTo(target, power); }
    void holdVelocity(String motor, double ticksPerSecond, Motor.Tuning tuning) { motors.get(motor).holdVelocity(ticksPerSecond, tuning); }
    void setBrake(String motor, boolean brake) { motors.get(motor).brake = brake; }
    void setServo(double position) { arm.clawTarget = position; }
    void setServoPower(String servo, double power) { launcher.setServo(servo, power); }

    /** Every tick since the field was reset, and where the last encoder reset was. A hub remembers it between OpModes. */
    int ticks(String motor) { return (int) Math.round(motors.get(motor).ticks); }
    int zero(String motor) { return motors.get(motor).zero; }
    void resetEncoder(String motor) { motors.get(motor).zero = ticks(motor); }
    /** Ticks a second. */
    double velocity(String motor) {
        Motor m = motors.get(motor);
        return motor.endsWith("_drive") ? m.speed * m.mounting * TICKS_PER_METRE : m.speed;
    }

    /** What a motor is doing now, from -1 to 1. Pushing the robot forward or the arm up is positive. */
    double power(String motor) { Motor m = motors.get(motor); return m.powerNow() * m.mounting + 0.0; }
    /** The power of a servo that keeps turning. Taking in or feeding balls is positive. */
    double servoPower(String servo) { return launcher.servo(servo) + 0.0; }
    /** Where the claw servo was told to go, or null if nothing told it yet. */
    Double servo() { return arm == null ? null : arm.clawTarget; }
    double heading() { return heading; }

    /* ---- Moving ---- */

    /** Moves everything on by one short step. */
    void step(double seconds) {
        driveWheels(seconds);
        if (arm != null) arm.step(seconds);
        if (launcher != null) launcher.step(seconds);
        if (goal != null) goal.step(seconds);
        int parts = goal == null ? 1 : (int) Math.max(1, Math.ceil(fastestBall() * seconds / SHORT_MOVE));
        for (int i = 0; i < parts; i++) {
            space.collide(null, (data, a, b) -> touch(a, b));
            // Not world.step(): it gives up when a block is squeezed between the arm and the floor, and blocks fall through.
            OdeMath.dRandSetSeed(++steps); // it shuffles its work, so this makes every run the same
            world.quickStep(seconds / parts);
            touches.empty();
            keepFlat();
        }
        if (arm != null) arm.read();
        if (launcher != null) { launcher.place(); throwBack(seconds); }
    }

    private void driveWheels(double seconds) {
        wheels.step(seconds);
        double middle = heading + wheels.turn * seconds / 2, c = Math.cos(middle), s = Math.sin(middle);
        drive.setXParamVel(wheels.forward * c + wheels.sideways * s);
        drive.setYParamVel(wheels.forward * s - wheels.sideways * c);
        drive.setAngleParam(DJoint.PARAM.dParamVel, wheels.turn);
        drive.setXParamFMax(GRIP);
        drive.setYParamFMax(GRIP);
        drive.setAngleParam(DJoint.PARAM.dParamFMax, TURN_GRIP);
    }

    void kick() {
        for (int i = 0; i < pieces.size(); i++) {
            DBody ball = pieces.get(i);
            if (launcher != null && launcher.isLoaded(ball)) continue;
            ball.enable();
            ball.setLinearVel(1.5 * Math.cos(i * 2.4 + steps), 1.5 * Math.sin(i * 2.4 + steps), 1.5);
        }
    }

    private double fastestBall() {
        double most = 0;
        for (DBody ball : pieces) if (ball.isEnabled()) most = Math.max(most, ball.getLinearVel().length());
        return most;
    }

    /** A ball that flew out of the field comes back near where it left, as if someone handed it back. */
    private void throwBack(double seconds) {
        for (DBody ball : pieces) {
            DVector3C at = ball.getPosition();
            boolean out = at.get0() < 0 || at.get0() > FIELD_SIZE || at.get1() < 0 || at.get1() > FIELD_SIZE;
            if (!out) { away.remove(ball); continue; }
            if (away.merge(ball, seconds, Double::sum) < AWAY_SECONDS) continue;
            away.remove(ball);
            ball.setPosition(Math.max(0.15, Math.min(FIELD_SIZE - 0.15, at.get0())), Math.max(0.15, Math.min(FIELD_SIZE - 0.15, at.get1())), 0.25);
            ball.setLinearVel(0, 0, 0);
            ball.setAngularVel(0, 0, 0);
            ball.enable();
        }
    }

    private void touch(DGeom a, DGeom b) {
        int sorts = (int) (a.getCategoryBits() | b.getCategoryBits());
        DBody first = a.getBody(), second = b.getBody();
        if (first == null && second == null) return;
        if (sorts == (CHASSIS | FLOOR) || (sorts & (CHASSIS | MOVING)) == sorts) return; // the robot never bumps into itself
        if ((sorts & GOAL) != 0 && (sorts & PIECE) == 0) return; // only balls touch the baskets
        if ((sorts & (CHASSIS | MOVING)) != 0) {
            if (arm != null && (arm.isHolding(first) || arm.isHolding(second))) return;
            if (launcher != null && (launcher.passes(first) || launcher.passes(second))) return;
        }
        DContactBuffer contacts = new DContactBuffer(CONTACTS); // each joint keeps using it, so it can't be shared
        int count = OdeHelper.collide(a, b, CONTACTS, contacts.getGeomBuffer());
        for (int i = 0; i < count; i++) {
            DContact contact = contacts.get(i);
            contact.surface.mode = OdeConstants.dContactApprox1;
            contact.surface.mu = (sorts & PIECE) == 0 ? 0.1 : (sorts & (CHASSIS | MOVING)) != 0 ? 0.35 : 0.7;
            if (goal != null && (sorts & PIECE) != 0 && (sorts & CHASSIS) == 0) { // off the robot they don't bounce, or it could never catch one
                contact.surface.mode |= OdeConstants.dContactBounce;
                contact.surface.bounce = (sorts & GOAL) != 0 ? 0.25 : 0.45;
                contact.surface.bounce_vel = 0.4;
            }
            DContactJoint joint = OdeHelper.createContactJoint(world, touches, contact);
            joint.attach(first, second);
        }
    }

    /** Takes out the tiny tilts and lifts that rounding leaves, and keeps count of the turns. */
    private void keepFlat() {
        DVector3C at = chassis.getPosition();
        DQuaternionC q = chassis.getQuaternion();
        double now = 2 * Math.atan2(q.get3(), q.get0());
        heading += Math.IEEEremainder(now - heading, 2 * Math.PI);
        chassis.setPosition(at.get0(), at.get1(), 0);
        chassis.setQuaternion(new DQuaternion(Math.cos(now / 2), 0, 0, Math.sin(now / 2)));
        chassis.setAngularVel(0, 0, chassis.getAngularVel().get2());
    }

    /* ---- Looking ---- */

    FieldState state() {
        double[] rolled = wheels.rolled();
        DVector3C at = chassis.getPosition();
        List<BlockState> seen = new ArrayList<>(pieces.size());
        for (DBody piece : pieces) {
            DVector3C p = piece.getPosition();
            DQuaternionC q = piece.getQuaternion();
            seen.add(new BlockState(p.get0(), p.get1(), p.get2(), q.get0(), q.get1(), q.get2(), q.get3()));
        }
        RobotState robot = new RobotState(at.get0(), at.get1(), heading, rolled[0], rolled[1], rolled[2], rolled[3], arm == null ? ArmShape.LOWEST : arm.angle(), arm == null ? 0 : arm.claw(),
                launcher == null ? 0 : launcher.intakeTurn(), launcher == null ? 0 : launcher.launcherTurn(), launcher == null ? 0 : launcher.feederTurn());
        return new FieldState(robot, seen, goal == null ? null : goal.state(), loaded());
    }
    /** What an added sensor reads. RobotSetup.Type says how many numbers. */
    public double[] read(RobotSetup.Sensor sensor) { return eyes.read(sensor); }
    DBody claw() { return arm.body(); }
    /** How far the arm is turned up from its lowest position. */
    double armRaised() { return arm.angle() - ArmShape.LOWEST; }
    Iterable<DGeom> things() { return space.getGeoms(); }
    /** The ball that will be launched next, by its place in the pieces, and how far it is from the sensor there. */
    int nextBall() { return pieces.indexOf(launcher.next()); }
    double nextBallAway() { return launcher.nextAway(); }
    boolean isHolding() { return arm != null && arm.isHolding(); }
    /** How many balls the robot has. */
    int loaded() { return launcher == null ? 0 : launcher.count(); }
}
