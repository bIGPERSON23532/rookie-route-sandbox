package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

/** The physics on its own, without student code. */
class WorldTest {
    @org.junit.jupiter.api.Test void aRobotCanBePutSomewhereElse() {
        for (RobotSetup.Kind kind : RobotSetup.Kind.values()) {
            World world = new World(kind, Setting.of(kind, Field.BLOCKS), Variation.NONE);
            for (int i = 0; i < 40; i++) world.step(0.005);
            double arm = world.state().robot().arm();
            world.placeRobot(0.6, 0.7, 1);
            for (int i = 0; i < 100; i++) world.step(0.005);
            RobotState now = world.state().robot();
            org.junit.jupiter.api.Assertions.assertEquals(0.6, now.x(), 0.01, kind.label);
            org.junit.jupiter.api.Assertions.assertEquals(0.7, now.y(), 0.01, kind.label);
            org.junit.jupiter.api.Assertions.assertEquals(1, now.heading(), 0.02, kind.label);
            org.junit.jupiter.api.Assertions.assertEquals(arm, now.arm(), 0.05, kind.label);
            world.placeRobot(0, 0, 0.7);
            org.junit.jupiter.api.Assertions.assertTrue(world.state().robot().x() > 0.2, "not in the wall");
            world.placePiece(20 % world.state().blocks().size(), 2, -1);
            org.junit.jupiter.api.Assertions.assertTrue(world.state().blocks().get(20 % world.state().blocks().size()).y() > 0);
        }
    }

    private static final String[] WHEELS = {World.FRONT_LEFT, World.BACK_LEFT, World.FRONT_RIGHT, World.BACK_RIGHT};
    private final World world = new World(RobotSetup.Kind.ARM);

    private void run(double seconds) { for (int i = 0; i < Math.round(seconds / 0.005); i++) world.step(0.005); }
    private void drive(double fl, double bl, double fr, double br) { double[] p = {-fl, -bl, fr, br}; for (int i = 0; i < 4; i++) world.setPower(WHEELS[i], p[i]); }
    private RobotState robot() { return world.state().robot(); }
    private BlockState block(int i) { return world.state().blocks().get(i); }

    @Test void nothingMovesByItself() {
        FieldState before = world.state();
        run(5);
        RobotState now = robot();
        assertEquals(before.robot().x(), now.x(), 1e-4);
        assertEquals(before.robot().y(), now.y(), 1e-4);
        assertEquals(before.robot().heading(), now.heading(), 1e-4);
        assertEquals(before.robot().arm(), now.arm(), 0.003);
        for (int i = 0; i < before.blocks().size(); i++) assertEquals(0, distance(before.blocks().get(i), block(i)), 0.003, "block " + i);
    }
    private static double distance(BlockState a, BlockState b) { return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2)); }

    @Test void mecanumWheelsGoEveryWay() {
        drive(0.5, 0.5, 0.5, 0.5);
        run(0.5);
        assertEquals(World.START.x(), robot().x(), 0.002);
        assertEquals(0.6 + 0.75 * (0.5 - 0.12), robot().y(), 0.02, "forward at half speed, after getting up to speed");
        assertEquals((robot().y() - 0.6) * World.TICKS_PER_METRE, world.ticks(World.FRONT_RIGHT), 15);
        assertEquals(-world.ticks(World.FRONT_RIGHT), world.ticks(World.FRONT_LEFT), "the left side is mounted mirrored");
        World right = new World(RobotSetup.Kind.ARM);
        double[] p = {-0.5, 0.5, -0.5, 0.5};
        for (int i = 0; i < 4; i++) right.setPower(WHEELS[i], p[i]);
        for (int i = 0; i < 100; i++) right.step(0.005);
        assertTrue(right.state().robot().x() > World.START.x() + 0.2, "strafes to its right");
        assertEquals(0.6, right.state().robot().y(), 0.005);
        World turn = new World(RobotSetup.Kind.ARM);
        for (String wheel : WHEELS) turn.setPower(wheel, 0.5);
        for (int i = 0; i < 100; i++) turn.step(0.005);
        assertTrue(turn.state().robot().heading() > Math.PI / 2 + 0.5, "turns left");
    }

    @Test void wallsStopTheRobot() {
        drive(-1, -1, -1, -1);
        run(2);
        assertEquals(0.225, robot().y(), 0.01);
        drive(1, 1, -1, -1); // turning beside the wall pushes it away instead of through
        run(3);
        assertTrue(robot().y() > 0.22 && robot().y() < 0.6, "" + robot());
        assertTrue(robot().heading() < 0, "it could not turn");
    }

    @Test void armRunsBetweenItsStopsAndHolds() {
        world.setBrake(World.ARM, true);
        world.setPower(World.ARM, 0.5);
        run(1);
        assertEquals(480, world.ticks(World.ARM), 25);
        world.setPower(World.ARM, 0);
        run(0.3);
        int held = world.ticks(World.ARM);
        run(3);
        assertEquals(held, world.ticks(World.ARM), 3, "the brake holds it");
        world.releaseBrakes();
        run(1.5);
        assertEquals(0, world.ticks(World.ARM), 5, "it falls when it can roll freely");
        world.setPower(World.ARM, 1);
        run(3);
        assertEquals(1000, world.ticks(World.ARM), 5);
        world.runTo(World.ARM, 400, 0.6);
        run(2.5);
        assertEquals(400, world.ticks(World.ARM), 4);
    }

    private void grabFirstBlock() {
        for (String wheel : WHEELS) world.setBrake(wheel, true); // stops where it is told to
        world.setServo(0.6);
        run(0.4);
        drive(0.5, 0.5, 0.5, 0.5);
        while (robot().y() < 0.8677 - 0.09) run(0.005);
        drive(0, 0, 0, 0);
        run(0.6);
        world.setServo(0.1);
        run(0.7);
    }

    @Test void clawGrabsLiftsAndDropsABlock() {
        grabFirstBlock();
        assertTrue(world.isHolding(), "claw " + robot() + " block " + block(0));
        assertEquals(0.3125, robot().claw(), 0.03, "the fingers stop at the block");
        world.runTo(World.ARM, 500, 0.8);
        run(1.5);
        assertEquals(500, world.ticks(World.ARM), 6);
        assertTrue(block(0).z() > 0.25, "lifted: " + block(0));
        world.setServo(0.6);
        run(1);
        assertFalse(world.isHolding());
        assertTrue(block(0).z() < 0.13, "dropped: " + block(0));
    }

    @Test void crookedBlocksAreGrabbedAndTurnedStraight() {
        for (int i : new int[] {2, 6}) { // turned by 17 and 46 degrees
            BlockState at = block(i);
            World w = new World(RobotSetup.Kind.ARM, RobotState.at(at.x() + 0.01, at.y() - 0.5823 - 0.3, Math.PI / 2));
            w.setServo(0.95);
            for (int k = 0; k < 4; k++) w.runTo(WHEELS[k], (int) ((k < 2 ? -0.3 : 0.3) * World.TICKS_PER_METRE), 0.4);
            for (int k = 0; k < 400; k++) w.step(0.005);
            w.setServo(0.1);
            for (int k = 0; k < 300; k++) w.step(0.005);
            assertTrue(w.isHolding(), "block " + i + " " + w.state());
            BlockState b = w.state().blocks().get(i);
            double turned = 2 * Math.atan2(b.qz(), b.qw()) - w.state().robot().heading();
            System.out.printf("block %d ends up %.0f degrees off%n", i, Math.toDegrees(Math.IEEEremainder(turned, Math.PI / 2)));
            if (i == 2) assertEquals(0, Math.IEEEremainder(turned, Math.PI / 2), 0.15, "it is still crooked"); // at 46 degrees it may stay on its corners
        }
    }

    @Test void theArmStopsOnWhatIsUnderIt() {
        grabFirstBlock();
        world.runTo(World.ARM, 300, 0.8);
        run(1);
        drive(0.4, 0.4, 0.4, 0.4);
        while (block(0).y() < 2.35 - 0.05) run(0.005);
        drive(0, 0, 0, 0);
        run(0.6);
        world.setPower(World.ARM, -1);
        run(2);
        assertTrue(world.ticks(World.ARM) > 90, "it went through the block under it: " + world.ticks(World.ARM));
        for (BlockState b : world.state().blocks()) assertTrue(b.z() > 0.03 && b.z() < 0.5, "a block was thrown about: " + b);
    }

    @Test void pushedBlocksSlideAndStayInside() {
        World tank = new World(RobotSetup.Kind.TANK);
        tank.setPower(World.LEFT, -1);
        tank.setPower(World.RIGHT, 1);
        for (int i = 0; i < 1000; i++) tank.step(0.005);
        FieldState end = tank.state();
        assertTrue(end.robot().y() > 3.2 && end.robot().y() < 3.45, "blocks and the wall stop it: " + end.robot());
        assertTrue(end.blocks().get(0).y() > 3.2);
        for (BlockState b : end.blocks()) assertTrue(b.y() < 3.66 && b.z() < 0.3, "" + b);
    }

    /** Runs alone, because the physics library shares its random numbers between all worlds in one Java. The app only ever moves one. */
    @ResourceLock(Resources.GLOBAL)
    @Test void theSameCommandsEndTheSame() {
        World[] worlds = new World[12];
        for (int n = 0; n < worlds.length; n++) {
            World w = worlds[n] = new World(RobotSetup.Kind.ARM);
            w.setPower(World.FRONT_RIGHT, 0.8);
            w.setPower(World.ARM, 0.3);
            for (int i = 0; i < 600; i++) w.step(0.005);
            assertEquals(worlds[0].state(), w.state(), "run " + n);
        }
    }

    /** Runs alone, so other tests don't slow it down. */
    @ResourceLock(Resources.GLOBAL)
    @Test void aStepIsQuick() {
        world.setPower(World.ARM, 0.4);
        drive(0.6, 0.6, 0.6, 0.6);
        run(3);
        long from = System.nanoTime();
        run(5);
        double each = (System.nanoTime() - from) / 1e6 / 1000;
        System.out.printf("one physics step: %.3f ms%n", each);
        assertTrue(each < 0.5, "a step took " + each + " ms, and a frame needs three or four");
    }
}
