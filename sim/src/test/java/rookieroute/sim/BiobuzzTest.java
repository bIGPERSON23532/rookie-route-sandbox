package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import rookieroute.game.Alliance;
import rookieroute.game.FieldBuilder;
import rookieroute.game.Match;
import rookieroute.game.Sizes;
import rookieroute.game.Staging;

/** The robots on the BIOBUZZ field. What counts and when is tested in the game module. Trials share the robot clock, so nothing may run beside them. */
@Isolated @Execution(ExecutionMode.SAME_THREAD)
class BiobuzzTest {
    private static Compiler.Result program;
    @BeforeAll static void compile() { program = new Compiler().compile(Map.of("FourAndAround.java", ManyRunsTrial.AUTO)); assertTrue(program.ok()); }

    private static Trial.Result trial(long seed, Alliance alliance) {
        return Trial.run(new Trial.Job("FourAndAround", program.classes(), RobotSetup.of(RobotSetup.Kind.LAUNCHER), Setting.biobuzz(alliance, Staging.Start.BY_THE_HIVE, true), Variation.Amount.USUAL, Map.of(), 30), seed);
    }

    /** goBILDA's own launcher speed, from an official starting position straight in front of the HIVE. */
    @ParameterizedTest @EnumSource(Alliance.class) void fourPollenTipTheHive(Alliance alliance) {
        Trial.Result r = trial(-1, alliance);
        assertEquals("", r.message());
        assertEquals(1, r.tips(), r.lines().toString());
        assertTrue(r.lines().contains("LEAVE\t1\t3"), r.lines().toString());
    }

    @Test void theSameRunIsAlwaysTheSame() {
        Trial.Result a = trial(3, Alliance.BLUE), b = trial(3, Alliance.BLUE), other = trial(4, Alliance.BLUE);
        assertEquals(a.x(), b.x()); assertEquals(a.y(), b.y()); assertEquals(a.heading(), b.heading()); assertEquals(a.lines(), b.lines());
        assertArrayEquals(a.path(), b.path());
        assertNotEquals(a.x(), other.x());
    }

    /** A bad run found among many can be watched in the window, so it has to go the same way there. */
    @Test void theWindowShowsTheSameRun() throws Exception {
        Trial.Result fast = trial(5, Alliance.BLUE);
        RobotSetup setup = RobotSetup.of(RobotSetup.Kind.LAUNCHER);
        World world = new World(setup.kind(), Setting.biobuzz(Alliance.BLUE, Staging.Start.BY_THE_HIVE, true), Variation.number(5, Variation.Amount.USUAL));
        Session session = new Session(world, setup, Compiler.Kind.AUTONOMOUS);
        session.planned(Trial.INIT_MS, 30);
        StudentProcess process = new StudentProcess();
        var ending = new java.util.concurrent.CompletableFuture<StudentProcess.Ending>();
        process.run("FourAndAround", program.classes(), setup, session, ending::complete);
        long limit = System.nanoTime() + 60_000_000_000L;
        while (!ending.isDone()) { assertTrue(System.nanoTime() < limit); session.tick(5); Thread.yield(); }
        assertEquals("", ending.get().message());
        assertEquals(fast.seconds(), session.secondsSinceStart());
        for (int i = 0; i < 1600 && !world.isStill(); i++) session.tick(5); // it rolls on a little
        RobotState robot = session.state();
        assertEquals(fast.x(), robot.x());
        assertEquals(fast.y(), robot.y());
        assertEquals(1, session.field().match().own().autoTips());
    }

    @Test void anAutonomousStopsWithAuto() {
        Compiler.Result endless = new Compiler().compile(Map.of("Endless.java", "import com.qualcomm.robotcore.eventloop.opmode.*; @Autonomous public class Endless extends LinearOpMode { public void runOpMode() { waitForStart(); while (opModeIsActive()) { } } }"));
        Trial.Result r = Trial.run(new Trial.Job("Endless", endless.classes(), RobotSetup.of(RobotSetup.Kind.LAUNCHER), Setting.biobuzz(Alliance.RED, Staging.Start.BY_THE_GARDEN, true), Variation.Amount.NOTHING, Map.of(), 99), 1);
        assertEquals(30, r.seconds(), 0.02);
        assertEquals("", r.message());
    }

    @Test void tunedValuesReachTheProgram() {
        Compiler.Result p = new Compiler().compile(Map.of("Tuned.java", "import com.qualcomm.robotcore.eventloop.opmode.*; @Autonomous public class Tuned extends LinearOpMode { public static double WAIT = 1; public static boolean LONG; public void runOpMode() { waitForStart(); sleep((long) (WAIT * 1000)); if (LONG) sleep(1000); } }"));
        for (int i = 0; i < 2; i++) {
            Trial.Result r = Trial.run(new Trial.Job("Tuned", p.classes(), RobotSetup.of(RobotSetup.Kind.LAUNCHER), Setting.of(RobotSetup.Kind.LAUNCHER, Field.BIOBUZZ), Variation.Amount.NOTHING, i == 0 ? Map.of() : Map.of("Tuned.WAIT", "2.5", "Tuned.LONG", "true"), 30), 1);
            assertEquals(i == 0 ? 1 : 3.5, r.seconds(), 0.02);
        }
    }

    /** The new robot takes a NECTAR off the floor and drops it into a FLOWER, which then belongs to its alliance. */
    @Test void theForagerFillsAFlower() {
        double[] flower = FieldBuilder.flower(0, false);
        double fx = FieldBuilder.metres(flower[0]), fy = FieldBuilder.metres(flower[1]);
        ArmShape.Mount m = ArmShape.LIFT;
        int above = (int) ((0.66 - m.start()) / m.perTick()), first = 300;
        double wide = Sizes.NECTAR * Sizes.INCH, pads = ArmShape.padForward(ArmShape.clawAt(wide));
        double over = m.forward() + pads;
        World w = new World(RobotSetup.Kind.FORAGER, Setting.biobuzz(Alliance.BLUE, Staging.Start.BY_THE_FLOWER, true).at(RobotState.at(fx - over - 0.35, fy - m.left(), 0)), Variation.NONE);
        w.startMatchWithTeleop();
        for (int i = 0; i < 200 * 61; i++) w.step(0.005); // the last minute
        assertTrue(w.enterNectar());
        int ball = Sizes.ALL_POLLEN + Sizes.NECTAR_EACH + 3;
        assertEquals(1, w.state().robot().folded());
        w.setServo(1);
        w.runTo(World.ARM, first, 0.6); // the claw folds down
        run(w, 1);
        assertEquals(0, w.state().robot().folded());
        w.runTo(World.ARM, 0, 0.6);
        run(w, 1);
        w.pieces.get(ball).setPosition(fx - over - 0.35 + over, fy, wide / 2);
        w.pieces.get(ball).setLinearVel(0, 0, 0);
        run(w, 0.3);
        w.setServo(0);
        run(w, 1);
        assertTrue(w.isHolding(), "it has the NECTAR");
        w.runTo(World.ARM, above, 0.6);
        run(w, 3);
        for (int i = 0; i < 1000 && w.state().robot().x() < fx - over - 0.002; i++) { drive(w, Math.min(0.3, 2 * (fx - over - w.state().robot().x()) + 0.03)); w.step(0.005); }
        drive(w, 0);
        run(w, 0.5);
        w.setServo(1);
        run(w, 2);
        FieldState s = w.state();
        assertEquals(1, s.match().blue().bottomNectar());
        assertEquals(4, s.match().blue().inFlowers(), "the NECTAR and three POLLEN, because the lowest lies under the middle ring, " + s.blocks().get(ball) + " over " + fx + " " + fy + " robot " + s.robot());
        assertEquals(List.of(Match.Rule.TOO_MANY), s.match().events().stream().map(Match.Event::rule).filter(java.util.Objects::nonNull).toList(), "it still has its four POLLEN, so the NECTAR was a fifth");
    }
    private static void run(World w, double seconds) { for (int i = 0; i < seconds * 200; i++) w.step(0.005); }
    private static void drive(World w, double power) { for (String motor : new String[] {World.FRONT_LEFT, World.BACK_LEFT, World.FRONT_RIGHT, World.BACK_RIGHT}) w.setPower(motor, power * w.motors.get(motor).mounting); }
}
