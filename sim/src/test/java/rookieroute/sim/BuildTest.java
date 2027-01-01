package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.Isolated;
import rookieroute.sim.Build.Gear;

/** Robots with other sizes, wheels and motors. */
@Isolated @Execution(ExecutionMode.SAME_THREAD)
class BuildTest {
    private static World world(RobotSetup.Kind kind, Build build) { return new World(RobotSetup.of(kind).with(build), Setting.of(kind, Field.BLOCKS).at(RobotState.at(0.4, 0.5, Math.PI / 2)), Variation.NONE); }
    private static void forward(World w, double seconds) { w.setPower(World.LEFT, -1); w.setPower(World.RIGHT, 1); for (int i = 0; i < seconds * 200; i++) w.step(0.005); }

    @Test void twiceTheGearingIsTwiceTheSpeedAndHalfTheTicks() {
        World usual = world(RobotSetup.Kind.TANK, Build.USUAL), slow = world(RobotSetup.Kind.TANK, Build.USUAL.withGear(Build.WHEELS, new Gear(312, 2)));
        forward(usual, 1.2); forward(slow, 1.2);
        assertEquals(0.5, (slow.state().robot().y() - 0.5) / (usual.state().robot().y() - 0.5), 0.05);
        assertEquals(World.TICKS_PER_METRE * 2, slow.ticks(World.RIGHT) / (slow.state().robot().y() - 0.5), 30);
    }
    @Test void biggerWheelsGoFaster() { assertEquals(Wheels.MAX_SPEED * 104 / 96, Build.USUAL.withWheel(104).fastest(), 1e-9); }
    @Test void aSmallRobotGetsCloserToTheWall() {
        World small = world(RobotSetup.Kind.TANK, Build.USUAL.withSize(0.3, 0.32));
        forward(small, 4);
        assertEquals(World.FIELD_SIZE - 0.15, small.state().robot().y(), 0.01);
    }
    @Test void whatIsSavedComesBack() {
        Build build = Build.USUAL.withSize(0.35, 0.4).withWheel(140).withGear(World.ARM, new Gear(117, 1.5));
        assertEquals(build, Build.read(build.saved(), RobotSetup.Kind.ARM));
        assertEquals(Build.USUAL, Build.read("rubbish", RobotSetup.Kind.ARM));
        assertEquals(Build.USUAL.length(), Build.read(build.saved(), RobotSetup.Kind.LAUNCHER).length());
        assertEquals(Map.of(), Build.read("0.45 0.45 96 wheels=0/0", RobotSetup.Kind.TANK).gears());
    }
}
