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
import rookieroute.game.Alliance;
import rookieroute.game.Balls;
import rookieroute.game.Estimates;
import rookieroute.game.FieldBuilder;
import rookieroute.game.Hive;
import rookieroute.game.Match;
import rookieroute.game.Sizes;
import rookieroute.game.Snapshot;
import rookieroute.game.Staging;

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
    /** What the four motors can push with before they stand still, in newtons. More than the grip unless they are geared for speed. */
    private static final double STALL = 198;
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
    private final Lens lens;
    final Map<String, Pinpoint> pinpoints = new HashMap<>();
    private final Map<DBody, Double> away = new HashMap<>();
    private double heading;
    private long steps;

    final Field field;
    private final Setting setting;
    private final RobotSetup.Kind kind;
    private final Build build;
    private final Estimates estimates;
    private final Variation varied;
    /** Everything that can be touched or seen. */
    private final List<DGeom> things = new ArrayList<>();
    /* Only on the BIOBUZZ field. */
    private final Hive[] hives;
    private final Match match;
    private final boolean[] waiting;
    /** Balls a HIVE dropped that haven't touched anything else yet, and where each ball was before. */
    private final java.util.Set<DBody> falling = new java.util.HashSet<>();
    private final int[] cells;
    private boolean touchesHive, caught;

    public World(RobotSetup.Kind kind) { this(kind, Setting.of(kind), Variation.NONE); }
    World(RobotSetup.Kind kind, RobotState from) { this(kind, Setting.of(kind).at(from), Variation.NONE); }

    /** How the field looks before anything moves. */
    public static FieldState start(RobotSetup setup, Setting setting) { return new World(setup, setting, Variation.NONE).state(); }
    public static FieldState start(RobotSetup.Kind kind) { return new World(kind).state(); }
    public static FieldState start(RobotSetup.Kind kind, Setting setting) { return new World(kind, setting, Variation.NONE).state(); }

    public World(RobotSetup.Kind kind, Setting setting, Variation varied) { this(RobotSetup.of(kind), setting, varied); }
    public World(RobotSetup setup, Setting setting, Variation varied) {
        kind = setup.kind();
        build = setup.build();
        this.varied = varied;
        field = setting.field();
        this.setting = setting;
        estimates = Estimates.DEFAULT.withBalls(varied.balls());
        RobotState from = put(setting.start(), varied);
        world.setGravity(0, 0, -9.81);
        world.setERP(0.4);
        world.setCFM(1e-5);
        world.setContactMaxCorrectingVel(0.6);
        world.setContactSurfaceLayer(0.0003);

        sort(OdeHelper.createPlane(space, 0, 0, 1, 0), FLOOR);
        boolean biobuzz = field == Field.BIOBUZZ;
        double size = field.size, half = size / 2, thick = 0.4, high = biobuzz ? Sizes.WALL_HIGH * Sizes.INCH : 0.08, middle = biobuzz ? high / 2 : 0.035;
        for (int side : new int[] {-1, 1}) {
            standing(thick, size + 2 * thick, high, half + side * (half + thick / 2), half, middle);
            standing(size + 2 * thick, thick, high, half, half + side * (half + thick / 2), middle);
        }

        heading = from.heading();
        chassis = body(from.x(), from.y(), 0, heading, 5, build.length(), build.width(), 0.12);
        chassis.setGravityMode(false);
        if (kind.launches) box(chassis, CHASSIS, ROBOT_SIZE, ROBOT_SIZE, 0.127, 0, 0, 0.0675); // low enough that no ball gets under it
        else box(chassis, CHASSIS, build.length(), build.width(), 0.105, 0, 0, 0.0785);
        drive = OdeHelper.createPlane2DJoint(world);
        drive.attach(chassis, null);

        for (RobotSetup.Sensor s : setup.sensors()) if (s.device().type() == RobotSetup.Type.PINPOINT) pinpoints.put(s.device().id(), new Pinpoint());
        eyes = new Eyes(this, setup);
        lens = new Lens(this, setup);
        wheels = new Wheels(kind.mecanum, motors, build, varied.battery(), varied.pull());
        arm = kind.hasArm ? new Arm(this, kind.arm().geared(build.faster(ARM)), build.faster(ARM)) : null;
        launcher = kind.launches ? new Launcher(this, build, varied.battery()) : null;
        if (kind.launches) {
            box(chassis, CHASSIS, 0.16, 0.2, 0.2, -0.14, 0, 0.23); // the launcher is too tall to fit under the goal's legs everywhere
        }
        goal = field == Field.BALLS ? new Goal(this) : null;
        hives = biobuzz ? new Hive[2] : null;
        match = biobuzz ? new Match(setting.alliance(), !setting.match()) : null;
        if (biobuzz) {
            FieldBuilder.build(space, WALL).forEach(part -> part.getGeoms().forEach(things::add));
            for (Alliance a : Alliance.values()) { hives[a.ordinal()] = new Hive(world, space, a, estimates, GOAL); hives[a.ordinal()].body.getGeomIterator().forEachRemaining(things::add); }
            stage(setting.alliance(), from);
        } else if (field == Field.BALLS) {
            if (launcher != null) for (int i = 0; i < Launcher.ROOM; i++) { DBody ball = ball(from.x(), from.y(), 1); launcher.preload(ball); }
            else for (int i = 0; i < Launcher.ROOM; i++) ball(0.35 + 0.15 * i, 2.6, BALL);
            for (double[] at : BALLS) ball(at[0], at[1], BALL);
        } else {
            for (double[] at : BLOCKS) {
                DBody block = body(at[0], at[1], BLOCK / 2, at[2], 0.06, BLOCK, BLOCK, BLOCK);
                box(block, PIECE, BLOCK, BLOCK, BLOCK, 0, 0, 0);
                restWhenStill(block);
                pieces.add(block);
            }
        }
        cells = new int[pieces.size()];
        waiting = new boolean[pieces.size()];
        if (biobuzz) for (int i = 0; i < pieces.size(); i++) if (Staging.match(setting.alliance()).get(i).place() == Staging.Place.WAITING) waiting[i] = true;
        space.getGeoms().forEach(geom -> { if (!(geom instanceof DSpace)) things.add(geom); });
        List<DGeom> once = List.copyOf(new java.util.LinkedHashSet<>(things));
        things.clear();
        things.addAll(once);
        if (biobuzz) { look(); wasIn(); }
    }

    /** Where the robot really stands when someone puts it down here. It never ends up in the wall. */
    private RobotState put(RobotState at, Variation v) {
        if (v.forward() == 0 && v.left() == 0 && v.turned() == 0) return at;
        double c = Math.cos(at.heading()), s = Math.sin(at.heading()), heading = at.heading() + v.turned();
        double c1 = Math.abs(Math.cos(heading)), s1 = Math.abs(Math.sin(heading)), acrossX = (build.length() * c1 + build.width() * s1) / 2 + 0.0005, acrossY = (build.length() * s1 + build.width() * c1) / 2 + 0.0005;
        double x = at.x() + v.forward() * c - v.left() * s, y = at.y() + v.forward() * s + v.left() * c;
        return RobotState.at(Math.max(acrossX, Math.min(field.size - acrossX, x)), Math.max(acrossY, Math.min(field.size - acrossY, y)), heading);
    }

    private void stage(Alliance alliance, RobotState robot) {
        for (Staging.Spot spot : Staging.match(alliance)) {
            double x = FieldBuilder.metres(spot.x()), y = FieldBuilder.metres(spot.y()), z = spot.z() * Sizes.INCH;
            if (spot.place() == Staging.Place.CELL) {
                org.ode4j.math.DVector3 in = hives[spot.piece().owner.ordinal()].inRaised(spot.x(), spot.y(), spot.z());
                x = in.get0(); y = in.get1(); z = in.get2();
            } else if (spot.place() == Staging.Place.ROBOT && launcher == null) { // on the tiles, touching the robot's front
                int place = pieces.size();
                double ahead = build.length() / 2 + BALL + 0.001, across = (place - 1.5) * 0.08, c = Math.cos(robot.heading()), s = Math.sin(robot.heading());
                x = robot.x() + ahead * c - across * s; y = robot.y() + ahead * s + across * c; z = BALL;
            }
            DBody ball = Balls.add(world, space, spot.piece(), estimates, PIECE, x, y, z);
            restWhenStill(ball);
            pieces.add(ball);
            if (spot.place() == Staging.Place.ROBOT && launcher != null) launcher.preload(ball);
            if (spot.place() == Staging.Place.WAITING) { ball.disable(); ball.getFirstGeom().disable(); }
        }
    }

    /** A person puts the next NECTAR in the LOADING ZONE, if the rules allow it now. */
    public boolean enterNectar() {
        if (match == null) return false;
        int ball = match.enter(match.alliance);
        if (ball < 0) return false;
        int side = match.alliance.side;
        double x = FieldBuilder.metres(side * (Sizes.INSIDE / 2 - 2.5)), y = FieldBuilder.metres(side * Sizes.BLUE_LOADING[1]);
        for (int i = 0; i < 5 && isTaken(x, y); i++) y += side * 0.1 * (i % 2 == 0 ? i + 1 : -i - 1);
        waiting[ball] = false;
        DBody nectar = pieces.get(ball);
        nectar.setPosition(x, y, 0.15);
        nectar.setLinearVel(-side * 0.25, 0, 0);
        nectar.setAngularVel(0, 0, 0);
        nectar.getFirstGeom().enable();
        nectar.enable();
        return true;
    }
    /** Puts the robot down here, standing still. It never ends up in the wall. */
    void placeRobot(double x, double y, double turned) {
        RobotState at = put(RobotState.at(x, y, turned), new Variation(0, 1e-9, 0, 0, 1, 1, 1, 0));
        double ox = chassis.getPosition().get0(), oy = chassis.getPosition().get1(), by = turned - heading, c = Math.cos(by), s = Math.sin(by);
        List<DBody> all = new ArrayList<>(List.of(chassis));
        if (arm != null) all.addAll(arm.bodies());
        for (DBody body : all) { // everything turns and moves as one thing
            DVector3C p = body.getPosition();
            double dx = p.get0() - ox, dy = p.get1() - oy;
            DQuaternion was = new DQuaternion(body.getQuaternion()), now = new DQuaternion();
            org.ode4j.ode.OdeMath.dQMultiply0(now, new DQuaternion(Math.cos(by / 2), 0, 0, Math.sin(by / 2)), was);
            body.setPosition(at.x() + dx * c - dy * s, at.y() + dx * s + dy * c, p.get2());
            body.setQuaternion(now);
            body.setLinearVel(0, 0, 0);
            body.setAngularVel(0, 0, 0);
        }
        heading = turned;
        if (launcher != null) launcher.place();
    }
    /** Puts a block or ball down here. One that is in the robot stays there. */
    void placePiece(int i, double x, double y) {
        DBody piece = pieces.get(i);
        if (isInRobot(piece) || waiting[i]) return;
        double half = wide(piece) / 2, far = field.size - half;
        piece.setPosition(Math.max(half, Math.min(far, x)), Math.max(half, Math.min(far, y)), half + 0.002);
        piece.setLinearVel(0, 0, 0);
        piece.setAngularVel(0, 0, 0);
        piece.enable();
    }

    private boolean isTaken(double x, double y) { for (DBody ball : pieces) if (ball.getFirstGeom().isEnabled() && Math.hypot(ball.getPosition().get0() - x, ball.getPosition().get1() - y) < 0.1) return true; return false; }

    public void startMatch() { if (match != null) match.start(); }
    public void startMatchWithTeleop() { if (match != null) match.startWithTeleop(); }
    Match match() { return match; }
    /** Where the MATCH is, or null on another field. */
    Match.Phase phase() { return match == null ? null : match.phase(); }
    /** True when nothing moves any more, so waiting longer changes nothing. */
    boolean isStill() {
        if (chassis.getLinearVel().length() > 0.005 || Math.abs(chassis.getAngularVel().get2()) > 0.01 || hives != null && !(hives[0].isResting() && hives[1].isResting())) return false;
        for (int i = 0; i < pieces.size(); i++) if (!waiting[i] && !isInRobot(pieces.get(i)) && pieces.get(i).isEnabled() && pieces.get(i).getLinearVel().length() > 0.02) return false;
        return true;
    }

    /** How wide a piece is, in metres. */
    double wide(DBody piece) { return piece.getFirstGeom() instanceof DSphere ball ? 2 * ball.getRadius() : BLOCK; }
    boolean isRound(DBody piece) { return piece.getFirstGeom() instanceof DSphere; }
    /** True for a ball inside the launcher or held by the claw. */
    boolean isInRobot(DBody piece) { return launcher != null && launcher.isLoaded(piece) || arm != null && arm.isHolding(piece); }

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
    /** For a new program: every motor rolls freely again until it says otherwise. */
    void releaseBrakes() { motors.values().forEach(m -> m.brake = false); }
    void motorsOff() { motors.values().forEach(Motor::off); if (launcher != null) launcher.servosOff(); }

    void setPower(String motor, double power) { motors.get(motor).setPower(power); }
    void runTo(String motor, int target, double power) { motors.get(motor).runTo(target, power); }
    void holdVelocity(String motor, double ticksPerSecond, Motor.Tuning tuning) { motors.get(motor).holdVelocity(ticksPerSecond, tuning); }
    void setBrake(String motor, boolean brake) { motors.get(motor).brake = brake; }
    void setServo(double position) { arm.clawTarget = position; }
    void setServoPower(String servo, double power) { launcher.setServo(servo, power); }
    private boolean hasPower() { return motors.values().stream().anyMatch(m -> Math.abs(m.speed) > 0.02 && !m.isOff()); }

    /** Every tick since the field was reset, and where the last encoder reset was. A hub remembers it between OpModes. */
    int ticks(String motor) { return (int) Math.round(motors.get(motor).ticks); }
    int zero(String motor) { return motors.get(motor).zero; }
    void resetEncoder(String motor) { motors.get(motor).zero = ticks(motor); }
    /** Ticks a second. */
    double velocity(String motor) {
        Motor m = motors.get(motor);
        return motor.endsWith("_drive") ? m.speed * m.mounting * build.ticksPerMetre() : m.speed;
    }

    /** What a motor is doing now, from -1 to 1. Pushing the robot forward or the arm up is positive. */
    double power(String motor) { Motor m = motors.get(motor); return m.powerNow() * m.mounting + 0.0; }
    /** The power of a servo that keeps turning. Taking in or feeding balls is positive. */
    double servoPower(String servo) { return launcher.servo(servo) + 0.0; }
    /** Where the claw servo was told to go, or null if nothing told it yet. */
    Double servo() { return arm == null ? null : arm.clawTarget; }
    double heading() { return heading; }
    /** Radians a second, to the left. */
    double turnRate() { return chassis.getAngularVel().get2(); }
    /** What programs left in OpMode.blackboard, until the field is reset. */
    final java.util.Map<String, Object> blackboard = new java.util.LinkedHashMap<>();

    /* ---- Moving ---- */

    /** Moves everything on by one short step. */
    public void step(double seconds) {
        driveWheels(seconds);
        if (arm != null) arm.step(seconds);
        if (launcher != null) launcher.step(seconds);
        if (goal != null) goal.step(seconds);
        if (hives != null) for (Hive hive : hives) hive.push();
        int parts = !(goal != null || hives != null) ? 1 : (int) Math.max(1, Math.ceil(fastestBall() * seconds / SHORT_MOVE));
        for (int i = 0; i < parts; i++) {
            space.collide(null, near);
            // Not world.step(): it gives up when a block is squeezed between the arm and the floor, and blocks fall through.
            OdeMath.dRandSetSeed(++steps); // it shuffles its work, so this makes every run the same
            world.quickStep(seconds / parts);
            touches.empty();
            keepFlat();
        }
        trackPinpoints(seconds);
        if (arm != null) arm.read();
        if (launcher != null) launcher.place();
        if (isRound(pieces.get(0))) throwBack(seconds);
        if (hives == null) return;
        for (Hive hive : hives) hive.read();
        look();
        match.step(seconds, snapshot(), hives[0].tips(), hives[1].tips(), robot());
        wasIn();
        touchesHive = caught = false;
    }

    /** A part of the field with shapes of its own is looked into only when something is near it. */
    private final DGeom.DNearCallback near = new DGeom.DNearCallback() {
        @Override public void call(Object data, DGeom a, DGeom b) { if (a instanceof DSpace || b instanceof DSpace) OdeHelper.spaceCollide2(a, b, data, this); else touch(a, b); }
    };

    private int cell(int ball) { double x = pieces.get(ball).getPosition().get0(); return hives[x < field.size / 2 ? 0 : 1].cellOf(pieces.get(ball).getPosition()); }
    private final int[] now = new int[64];
    private void look() { for (int i = 0; i < cells.length; i++) now[i] = waiting[i] || isInRobot(pieces.get(i)) ? 0 : cell(i); }
    private void wasIn() {
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != 0 && now[i] == 0 && !isInRobot(pieces.get(i))) falling.add(pieces.get(i));
            if (now[i] != 0) falling.remove(pieces.get(i));
            cells[i] = now[i];
        }
    }

    private double[][] corners() {
        double[][] corners = new double[4][];
        double c = Math.cos(heading), s = Math.sin(heading), x = chassis.getPosition().get0(), y = chassis.getPosition().get1();
        for (int i = 0; i < 4; i++) { double a = (i < 2 ? 1 : -1) * build.length() / 2, b = (i % 3 == 0 ? -1 : 1) * build.width() / 2; corners[i] = new double[] {FieldBuilder.inches(x + a * c - b * s), FieldBuilder.inches(y + a * s + b * c)}; }
        return corners;
    }

    Snapshot snapshot() {
        double[][] at = new double[pieces.size()][];
        for (int i = 0; i < at.length; i++) { DVector3C p = pieces.get(i).getPosition(); at[i] = new double[] {FieldBuilder.inches(p.get0()), FieldBuilder.inches(p.get1()), isInRobot(pieces.get(i)) ? 999 : p.get2() / Sizes.INCH}; } // a ball the robot has scores nowhere
        return new Snapshot(at, now, waiting, corners(), new int[] {hives[0].raised(), hives[1].raised()});
    }

    private Match.Robot robot() {
        List<Integer> held = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) if (isInRobot(pieces.get(i))) held.add(i);
        boolean tooBig = false;
        if (arm != null) {
            ArmShape.Mount m = arm.mount();
            double front = m.reach(arm.at()) + (arm.folded() > 0 ? 0 : ArmShape.padForward(arm.claw()) + ArmShape.PAD_LONG / 2), side = Math.abs(m.left()) + ArmShape.gap(arm.claw()) / 2 + ArmShape.PAD_THICK, top = m.height(arm.at()) + 0.046;
            tooBig = front + build.length() / 2 > Sizes.GROWN_LONG * Sizes.INCH + 0.003 || top > Sizes.GROWN_HIGH * Sizes.INCH || side > build.width() / 2 + 0.003;
        }
        return new Match.Robot(hasPower(), held, touchesHive, caught, tooBig);
    }

    private void trackPinpoints(double seconds) {
        if (pinpoints.isEmpty()) return;
        DVector3C v = chassis.getLinearVel();
        double c = Math.cos(heading), s = Math.sin(heading);
        for (Pinpoint each : pinpoints.values()) each.step(v.get0() * c + v.get1() * s, v.get1() * c - v.get0() * s, chassis.getAngularVel().get2(), seconds);
    }

    private void driveWheels(double seconds) {
        wheels.step(seconds);
        double middle = heading + wheels.turn * seconds / 2, c = Math.cos(middle), s = Math.sin(middle);
        drive.setXParamVel(wheels.forward * c + wheels.sideways * s);
        drive.setYParamVel(wheels.forward * s - wheels.sideways * c);
        drive.setAngleParam(DJoint.PARAM.dParamVel, wheels.turn);
        double push = Math.min(GRIP * varied.grip(), STALL / build.drives());
        drive.setXParamFMax(push);
        drive.setYParamFMax(push);
        drive.setAngleParam(DJoint.PARAM.dParamFMax, TURN_GRIP * varied.grip());
    }

    /** For trials: turns and drives without a program. */
    public void drive(double turn, double forward) { motors.get(FRONT_LEFT).setPower(-(forward - turn)); motors.get(BACK_LEFT).setPower(-(forward - turn)); motors.get(FRONT_RIGHT).setPower(forward + turn); motors.get(BACK_RIGHT).setPower(forward + turn); }

    public void kick() {
        for (int i = 0; i < pieces.size(); i++) {
            DBody ball = pieces.get(i);
            if (isInRobot(ball) || waiting[i]) continue;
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
        for (int i = 0; i < pieces.size(); i++) {
            DBody ball = pieces.get(i);
            if (waiting[i]) continue;
            DVector3C at = ball.getPosition();
            boolean out = at.get0() < 0 || at.get0() > field.size || at.get1() < 0 || at.get1() > field.size;
            if (!out) { away.remove(ball); continue; }
            if (away.merge(ball, seconds, Double::sum) < AWAY_SECONDS) continue;
            away.remove(ball);
            ball.setPosition(Math.max(0.15, Math.min(field.size - 0.15, at.get0())), Math.max(0.15, Math.min(field.size - 0.15, at.get1())), 0.25);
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
        if (goal != null && (sorts & GOAL) != 0 && (sorts & PIECE) == 0) return; // only balls touch the baskets
        if ((sorts & GOAL) != 0 && (sorts & (WALL | FLOOR)) != 0 || sorts == GOAL) return;
        if ((sorts & (CHASSIS | MOVING)) != 0) {
            if (arm != null && (arm.isHolding(first) || arm.isHolding(second))) return;
            if (launcher != null && (launcher.passes(first) || launcher.passes(second))) return;
        }
        DContactBuffer contacts = new DContactBuffer(CONTACTS); // each joint keeps using it, so it can't be shared
        int count = OdeHelper.collide(a, b, CONTACTS, contacts.getGeomBuffer());
        if (count > 0 && hives != null) notice(sorts, (a.getCategoryBits() & PIECE) != 0 ? first : second);
        for (int i = 0; i < count; i++) {
            DContact contact = contacts.get(i);
            contact.surface.mode = OdeConstants.dContactApprox1;
            contact.surface.mu = (sorts & PIECE) == 0 ? 0.1 : (sorts & (CHASSIS | MOVING)) != 0 ? 0.35 : 0.7;
            if (hives != null && (sorts & PIECE) != 0) {
                contact.surface.mu = estimates.ballGrip();
                if ((sorts & (CHASSIS | MOVING)) == 0) {
                    contact.surface.mode |= OdeConstants.dContactBounce;
                    contact.surface.bounce = (sorts & GOAL) != 0 ? estimates.cellBounce() : (sorts & WALL) != 0 ? estimates.wallBounce() : estimates.tileBounce();
                    contact.surface.bounce_vel = 0.4;
                }
            } else if (goal != null && (sorts & PIECE) != 0 && (sorts & CHASSIS) == 0) { // off the robot they don't bounce, or it could never catch one
                contact.surface.mode |= OdeConstants.dContactBounce;
                contact.surface.bounce = (sorts & GOAL) != 0 ? 0.25 : 0.45;
                contact.surface.bounce_vel = 0.4;
            }
            DContactJoint joint = OdeHelper.createContactJoint(world, touches, contact);
            joint.attach(first, second);
        }
    }

    private void notice(int sorts, DBody piece) {
        boolean robot = (sorts & (CHASSIS | MOVING)) != 0;
        if (robot && (sorts & GOAL) != 0) touchesHive = true;
        if ((sorts & PIECE) == 0 || !falling.contains(piece)) return;
        if (robot) caught = true;
        if (robot || (sorts & (WALL | FLOOR)) != 0) falling.remove(piece);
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

    public FieldState state() {
        double[] rolled = wheels.rolled();
        DVector3C at = chassis.getPosition();
        List<BlockState> seen = new ArrayList<>(pieces.size());
        for (DBody piece : pieces) {
            DVector3C p = piece.getPosition();
            DQuaternionC q = piece.getQuaternion();
            seen.add(new BlockState(p.get0(), p.get1(), p.get2(), q.get0(), q.get1(), q.get2(), q.get3()));
        }
        RobotState robot = new RobotState(at.get0(), at.get1(), heading, rolled[0], rolled[1], rolled[2], rolled[3], arm == null ? ArmShape.LOWEST : arm.at(), arm == null ? 0 : arm.claw(),
                launcher == null ? 0 : launcher.intakeTurn(), launcher == null ? 0 : launcher.launcherTurn(), launcher == null ? 0 : launcher.feederTurn(), arm == null ? 0 : arm.folded());
        return new FieldState(robot, seen, goal == null ? null : goal.state(), loaded(), matchState());
    }
    private MatchState matchState() {
        if (match == null) return null;
        return new MatchState(hives[0].tilt(), hives[1].tilt(), hives[0].tips(), hives[1].tips(), match.alliance, match.phase(), match.clock(), match.time(), match.isLastMinute(), match.score(Alliance.RED), match.score(Alliance.BLUE),
                match.waiting(Alliance.RED), match.waiting(Alliance.BLUE), match.mayEnter(match.alliance), List.copyOf(match.events()), match.isSettled());
    }
    public Setting setting() { return setting; }
    /** What an added sensor reads. RobotSetup.Type says how many numbers. */
    public double[] read(RobotSetup.Sensor sensor) { if (sensor.device().type() == RobotSetup.Type.PINPOINT) return pinpoints.containsKey(sensor.device().id()) ? pinpoints.get(sensor.device().id()).read() : new double[9]; return sensor.device().type() == RobotSetup.Type.CAMERA ? picture(sensor, 0) : eyes.read(sensor); }
    /** What a camera sees at this time, in milliseconds. */
    double[] picture(RobotSetup.Sensor camera, int time) { return lens.look(camera, time); }
    DBody claw() { return arm.body(); }
    /** How far the arm is turned up from its lowest position, or how many metres a lift is up. */
    double armRaised() { return arm.at() - arm.mount().lowest(); }
    /** How far a HIVE is tilted: 0 is red's, 1 is blue's. */
    double tilt(int hive) { return hives == null ? 0 : hives[hive].tilt(); }
    Iterable<DGeom> things() { return things; }
    /** The ball that will be launched next, by its place in the pieces, and how far it is from the sensor there. */
    int nextBall() { return pieces.indexOf(launcher.next()); }
    double nextBallAway() { return launcher.nextAway(); }
    boolean isHolding() { return arm != null && arm.isHolding(); }
    /** How many balls the robot has. */
    int loaded() { return (launcher == null ? 0 : launcher.count()) + (field == Field.BIOBUZZ && isHolding() ? 1 : 0); }
}
