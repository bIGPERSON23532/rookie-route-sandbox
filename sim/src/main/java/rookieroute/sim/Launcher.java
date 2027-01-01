package rookieroute.sim;

import static rookieroute.sim.LauncherShape.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;

/**
 * A roller that takes in balls, room for four of them, a servo wheel that feeds them on, and a fast wheel that throws
 * them. A ball inside the robot follows a fixed path, which is steadier than squeezing it with simulated wheels.
 */
final class Launcher {
    static final int ROOM = 4;
    /** Ticks a second at full power. The launcher is a motor without a gearbox, a little slowed by its wheel. */
    static final double LAUNCHER_FASTEST = 2600, INTAKE_FASTEST = 1500;
    private static final double SPIN_UP_TIME = 1.5, INTAKE_TIME = 0.15;
    /** How fast a ball leaves for each tick a second of the wheel, in metres a second. */
    private static final double THROW = 0.00448;
    /** The part of its speed the wheel keeps after a throw. */
    private static final double KEEPS = 0.9;
    /** A ball leaves at least this fast, so it never lands back in the robot. */
    private static final double WEAKEST = 1.3;
    private static final double PULL = 0.8, FEED = 0.5, KICK = 0.6, GAP = 0.0725;
    private static final double RISE = Math.hypot(MOUTH[0] - RAMP[0], RAMP[1] - MOUTH[1]), PATH = RISE + Math.hypot(RAMP[0] - TOP[0], TOP[1] - RAMP[1]), LIFT = Math.hypot(MUZZLE[0] - TOP[0], MUZZLE[1] - TOP[1]);

    private static final class Loaded {
        final DBody ball;
        /** How far along the path it is, and how far to the left it came in. */
        double along;
        final double side;
        Loaded(DBody ball, double along, double side) { this.ball = ball; this.along = along; this.side = side; }
    }

    private final World world;
    private final Motor intake, launcher;
    /** How many times faster each is geared than usual. */
    private final double takes, throwsFaster;
    /** What each servo was told, with power that pulls balls in or feeds them positive. */
    private double feeder, leftCorner, rightCorner;
    /** The balls inside, the next one to be thrown first. */
    private final List<Loaded> loaded = new ArrayList<>();
    /** How far the feeding wheel has pushed the first ball up. */
    private double lifted;
    /** Balls that just left, which can't touch the robot for this many seconds. */
    private final Map<DBody, Double> leaving = new HashMap<>();
    private double feederTurn, intakeTurn, launcherTurn;

    Launcher(World world, Build build, double battery) { takes = build.faster(World.INTAKE); throwsFaster = build.faster(World.LAUNCHER); this.world = world; intake = new Motor(1, INTAKE_FASTEST * battery); launcher = new Motor(1, LAUNCHER_FASTEST * battery); world.motors.put(World.INTAKE, intake); world.motors.put(World.LAUNCHER, launcher); }

    void setServo(String servo, double power) {
        switch (servo) { // the feeder and the right corner are mounted mirrored
            case World.FEEDER -> feeder = 0 - power;
            case World.LEFT_CORNER -> leftCorner = power;
            case World.RIGHT_CORNER -> rightCorner = 0 - power;
            default -> throw new IllegalArgumentException(servo);
        }
    }
    double servo(String servo) { return switch (servo) { case World.FEEDER -> feeder; case World.LEFT_CORNER -> leftCorner; default -> rightCorner; }; }
    void servosOff() { feeder = leftCorner = rightCorner = 0; }

    /** Puts a ball in before the program starts. */
    void preload(DBody ball) { take(ball, PATH - loaded.size() * GAP, 0); place(); }

    private void take(DBody ball, double along, double side) {
        ball.disable();
        ball.getFirstGeom().disable();
        loaded.add(new Loaded(ball, along, side));
    }

    /** Call before the physics moves. */
    void step(double seconds) {
        turn(intake, INTAKE_TIME, seconds);
        turn(launcher, SPIN_UP_TIME * throwsFaster, seconds);
        double pull = intake.speed / INTAKE_FASTEST * takes;
        intakeTurn += pull * 22 * seconds;
        launcherTurn += throwsFaster * launcher.speed / 28 * 2 * Math.PI * seconds;
        feederTurn += feeder * 9 * seconds;
        leaving.replaceAll((ball, left) -> isInMouth(ball) ? pushOut(ball) : left - seconds);
        leaving.values().removeIf(left -> left <= 0);

        if (pull > 0.1 && loaded.size() < ROOM) {
            double reach = 0.15 + (leftCorner > 0.1 || rightCorner > 0.1 ? 0.05 : 0);
            DVector3 at = new DVector3();
            for (DBody ball : world.pieces) {
                if (loaded.size() == ROOM) break;
                if (world.isInRobot(ball) || leaving.containsKey(ball) || world.wide(ball) > 2.1 * BALL) continue; // NECTAR is too big
                world.chassis.getPosRelPoint(ball.getPosition(), at);
                boolean roomAtMouth = loaded.isEmpty() || loaded.get(loaded.size() - 1).along > GAP;
                if (roomAtMouth && at.get0() > 0.15 && at.get0() < World.ROBOT_SIZE / 2 + BALL + 0.015 && Math.abs(at.get1()) < reach && at.get2() < 0.09) take(ball, 0, at.get1());
            }
        }

        double forward = Math.max(pull * PULL, feeder * FEED);
        if (pull < -0.1 && feeder <= 0.1) forward = pull * PULL;
        for (int i = 0; i < loaded.size(); i++) {
            Loaded l = loaded.get(i);
            double most = i == 0 ? PATH : Math.max(l.along, loaded.get(i - 1).along - GAP); // behind the one in front
            l.along = Math.min(most, l.along + forward * seconds);
        }
        boolean waiting = !loaded.isEmpty() && loaded.get(0).along >= PATH - 1e-9;
        lifted = waiting && feeder > 0.1 ? lifted + feeder * KICK * seconds : Math.max(0, lifted - 0.3 * seconds);
        if (lifted >= LIFT) { lifted = 0; launch(loaded.remove(0).ball); }
        for (Iterator<Loaded> all = loaded.iterator(); all.hasNext(); ) {
            Loaded l = all.next();
            if (l.along >= 0) continue;
            all.remove();
            release(l.ball, new double[] {MOUTH[0] + 0.03, MOUTH[1]}, l.side, -pull * 0.9, 0);
        }
    }

    /** A ball the roller gave back that isn't clear of the robot yet, because others lie in front of it. */
    private boolean isInMouth(DBody ball) {
        DVector3 at = new DVector3();
        world.chassis.getPosRelPoint(ball.getPosition(), at);
        return at.get2() < 0.1 && at.get0() > 0.1 && at.get0() < World.ROBOT_SIZE / 2 + BALL && Math.abs(at.get1()) < 0.2;
    }

    /** Keeps the roller pushing it. Returns how long it still can't touch the robot. */
    private double pushOut(DBody ball) {
        DVector3 speed = new DVector3();
        world.chassis.vectorToWorld(0.5, 0, 0, speed);
        speed.add(world.chassis.getLinearVel());
        ball.setLinearVel(speed);
        return 0.02;
    }

    private static void turn(Motor m, double time, double seconds) {
        m.correct(m.speed, seconds);
        m.speed += (m.powerNow() * m.fastest - m.speed) * (1 - Math.exp(-seconds / time));
        m.ticks += m.speed * seconds;
    }

    private void launch(DBody ball) {
        double speed = launcher.speed * THROW * throwsFaster;
        release(ball, MUZZLE, 0, Math.max(WEAKEST, speed * Math.cos(ANGLE)), Math.max(0, speed * Math.sin(ANGLE)));
        launcher.speed *= KEEPS;
    }

    private void release(DBody ball, double[] from, double side, double forward, double up) {
        DVector3 at = new DVector3(), speed = new DVector3();
        world.chassis.getRelPointPos(from[0], side, from[1], at);
        world.chassis.vectorToWorld(forward, 0, up, speed);
        speed.add(world.chassis.getLinearVel()); // a moving robot throws farther ahead
        ball.setPosition(at);
        ball.setLinearVel(speed);
        ball.setAngularVel(0, 0, 0);
        ball.getFirstGeom().enable();
        ball.enable();
        leaving.put(ball, 0.25);
    }

    /** Moves the loaded balls along with the robot. Call after the physics has moved. */
    void place() {
        DVector3 at = new DVector3();
        for (int i = 0; i < loaded.size(); i++) {
            Loaded l = loaded.get(i);
            double[] p = i == 0 && lifted > 0 ? between(TOP, MUZZLE, lifted / LIFT) : l.along < RISE ? between(MOUTH, RAMP, Math.max(0, l.along) / RISE) : between(RAMP, TOP, (l.along - RISE) / (PATH - RISE));
            world.chassis.getRelPointPos(p[0], l.side * Math.max(0, 1 - Math.max(0, l.along) / RISE), p[1], at);
            l.ball.setPosition(at);
        }
    }
    private static double[] between(double[] a, double[] b, double part) { return new double[] {a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part}; }

    boolean isLoaded(DBody ball) { return loaded.stream().anyMatch(l -> l.ball == ball); }
    boolean passes(DBody ball) { return leaving.containsKey(ball); }
    List<DBody> balls() { return loaded.stream().map(l -> l.ball).toList(); }
    int count() { return loaded.size(); }
    /** The ball that will be launched next. */
    DBody next() { return loaded.isEmpty() ? null : loaded.get(0).ball; }
    /** How far it is from the sensor that looks at the end of the path, or a lot if it hasn't come that far. */
    double nextAway() {
        double left = loaded.isEmpty() ? 1 : PATH - loaded.get(0).along;
        return left > BALL ? Eyes.NOTHING : 0.015 + left;
    }
    double intakeTurn() { return intakeTurn; }
    double launcherTurn() { return launcherTurn; }
    double feederTurn() { return feederTurn; }
}
