package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.ode4j.ode.DBody;

/** The intake, the launcher, the balls and the goal, without student code. */
@ResourceLock(Resources.GLOBAL)
class LauncherTest {
    private static final Motor.Tuning TUNING = new Motor.Tuning(40, 0, 0, 12.5);
    private World world = new World(RobotSetup.Kind.LAUNCHER);

    private void run(double seconds) { for (int i = 0; i < Math.round(seconds / 0.005); i++) world.step(0.005); }
    private int inside() { return world.state().goal().inside(); }
    private void feed(boolean on) { world.setServoPower(World.FEEDER, on ? -1 : 0); }
    /** Feeds only when the wheel is fast enough, as the example program does. */
    private void launchAll(double velocity) {
        world.holdVelocity(World.LAUNCHER, velocity, TUNING);
        for (int i = 0; i < 1500; i++) { feed(world.velocity(World.LAUNCHER) > velocity - 50); world.step(0.005); }
        feed(false);
    }
    private void drive(double power) {
        world.setPower(World.FRONT_LEFT, -power); world.setPower(World.BACK_LEFT, -power);
        world.setPower(World.FRONT_RIGHT, power); world.setPower(World.BACK_RIGHT, power);
    }

    @Test void scoresAllFourFromTheStart() {
        assertEquals(4, world.loaded());
        launchAll(1250);
        assertEquals(0, world.loaded());
        assertEquals(4, inside());
        assertEquals(0, world.state().goal().tips());
    }

    @Test void throwsFartherWithASpinningFasterWheel() {
        double before = 0;
        for (double velocity : new double[] {700, 1000, 1250, 1500}) {
            world = new World(RobotSetup.Kind.LAUNCHER, RobotState.at(0.4, 0.4, 0)); // along the wall, clear of the goal
            world.holdVelocity(World.LAUNCHER, velocity, TUNING);
            run(3);
            DBody ball = world.pieces.get(0);
            feed(true);
            while (world.loaded() == 4) world.step(0.005);
            feed(false);
            do world.step(0.005); while (ball.getPosition().get2() > 0.05);
            double far = ball.getPosition().get0() - 0.4;
            assertTrue(far > before + 0.2, velocity + " ticks/s lands " + far + " m away, after " + before);
            before = far;
        }
    }

    @Test void theWheelSlowsWithEachBallAndRecovers() {
        world.holdVelocity(World.LAUNCHER, 1250, TUNING);
        run(1);
        assertTrue(world.velocity(World.LAUNCHER) > 900 && world.velocity(World.LAUNCHER) < 1200, "still speeding up after a second");
        run(2);
        double steady = world.velocity(World.LAUNCHER);
        assertEquals(1250, steady, 25);
        feed(true);
        while (world.loaded() == 4) world.step(0.005);
        feed(false);
        assertEquals(steady * 0.9, world.velocity(World.LAUNCHER), 15);
        run(1.5);
        assertEquals(steady, world.velocity(World.LAUNCHER), 15);
    }

    @Test void feedingTooEarlyFallsShort() {
        world.holdVelocity(World.LAUNCHER, 1250, TUNING);
        feed(true);
        run(6);
        assertEquals(0, world.loaded());
        assertTrue(inside() < 4, "scored " + inside());
        assertFalse(world.pieces.get(0).getPosition().get2() > 0.5, "the first ball isn't in the goal");
    }

    @Test void holdsFourAndPushesTheFifth() {
        world = new World(RobotSetup.Kind.LAUNCHER, RobotState.at(0.35, 0.42, Math.PI / 2)); // four balls lie ahead
        world.setPower(World.INTAKE, 1);
        double before = world.state().blocks().get(4).y();
        drive(0.3);
        run(1.5);
        assertEquals(4, world.loaded());
        assertTrue(world.state().blocks().get(4).y() > before + 0.1, "the next ball is pushed ahead");
    }

    @Test void theIntakeWorksBothWays() {
        world = new World(RobotSetup.Kind.LAUNCHER, RobotState.at(0.35, 0.42, Math.PI / 2));
        launchAll(1250);
        assertEquals(0, world.loaded());
        drive(0.3);
        run(1.5);
        assertEquals(0, world.loaded(), "nothing comes in while the roller stands still");
        world.setPower(World.INTAKE, 1);
        run(3);
        int had = world.loaded();
        assertTrue(had >= 2 && had <= 4, "took in " + had);
        drive(-0.3);
        world.setPower(World.INTAKE, -1);
        run(2);
        assertEquals(0, world.loaded(), "reversed, they come back out");
        for (BlockState ball : world.state().blocks()) assertTrue(ball.z() > World.BALL - 0.005, "a ball is under the floor");
    }

    @Test void noBallGetsUnderTheRobot() {
        world = new World(RobotSetup.Kind.LAUNCHER, RobotState.at(0.35, 0.42, Math.PI / 2));
        world.setPower(World.INTAKE, -1); // pushes its four balls out into the four that lie there
        run(1.5);
        assertEquals(0, world.loaded());
        drive(0.5);
        for (int i = 0; i < 400; i++) {
            world.step(0.005);
            for (BlockState ball : world.state().blocks()) assertTrue(ball.z() > World.BALL - 0.012, "squeezed into the floor: " + ball);
        }
    }

    @Test void sixBallsTipTheGoalAndRollOut() {
        for (int i = 0; i < 6; i++) {
            if (i == 5) { run(2); assertEquals(5, inside()); assertEquals(0, world.state().goal().tips(), "five aren't enough"); }
            DBody ball = world.pieces.get(4 + i);
            ball.setPosition(GoalShape.OPEN_X - 0.09 + 0.09 * (i % 3), 1.75 + 0.1 * (i / 3), 1.45);
            ball.enable();
        }
        run(6);
        GoalState goal = world.state().goal();
        assertEquals(1, goal.tips());
        assertEquals(0, goal.inside());
        assertEquals(-GoalShape.TILT, goal.tilt(), 1e-9, "now the other basket faces up");
        for (int i = 4; i < 10; i++) assertEquals(World.BALL, world.state().blocks().get(i).z(), 0.01, "ball " + i + " lies on the floor");
    }

    @Test void ballsStayOnTheField() {
        world = new World(RobotSetup.Kind.LAUNCHER, RobotState.at(3.1, 3.1, Math.PI / 4)); // aims out of the corner
        launchAll(1500);
        for (int i = 0; i < 6; i++) { world.kick(); run(1.5); }
        run(4);
        for (BlockState ball : world.state().blocks()) {
            assertTrue(ball.x() > 0 && ball.x() < World.FIELD_SIZE && ball.y() > 0 && ball.y() < World.FIELD_SIZE, "outside: " + ball);
            assertTrue(ball.z() > World.BALL - 0.005 && ball.z() < 1.8, "height: " + ball);
        }
    }

    @Test void twoRunsAreTheSame() {
        launchAll(1250);
        FieldState first = world.state();
        world = new World(RobotSetup.Kind.LAUNCHER);
        launchAll(1250);
        assertEquals(first, world.state());
    }
}
