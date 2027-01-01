package rookieroute.sim;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.HardwareMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import rookieroute.game.Match;
import rookieroute.game.Score;

/**
 * Runs a program from INIT to its end in this process, as fast as it can. Only for a process that does nothing else,
 * because the program could freeze or close it: see TrialWorker. A trial gives exactly what the same run gives in the window.
 */
final class Trial extends Host {
    /** What to run, and how much each run differs. Seconds count from START. */
    record Job(String opMode, Map<String, byte[]> classes, RobotSetup setup, Setting setting, Variation.Amount amount, Map<String, String> tuned, double seconds) {}
    /** How one run went. The path is x and y of the robot in metres, ten times a second. */
    public record Result(long seed, int points, List<String> lines, int tips, double seconds, double x, double y, double heading, float[] path, String message, String file, int line) {
        public boolean crashed() { return !message.isEmpty(); }
    }

    /** INIT takes this long before START, in robot time. */
    static final int INIT_MS = 500;
    private static final int TRACE_MS = 100;
    /** The longest wait for things to come to rest at the end. */
    private static final double REST_SECONDS = 8;

    private final Session session;
    private final World world;
    private final List<Float> path = new ArrayList<>();
    private int traced;
    private Session.Reply reply;
    /** When the program last waited, for the watchdog. */
    static volatile long lastWait;

    private Trial(Job job, long seed) {
        world = new World(job.setup, job.setting, seed < 0 ? Variation.NONE : Variation.number(seed, job.amount));
        session = new Session(world, job.setup, Compiler.Kind.AUTONOMOUS);
        session.planned(INIT_MS, job.seconds);
    }

    /** A seed below 0 is the exact run, with nothing different. */
    static Result run(Job job, long seed) {
        Trial trial = new Trial(job, seed);
        HardwareMap map = new HardwareMap();
        for (RobotSetup.Device device : job.setup.devices()) trial.plugIn(map, device.type(), job.setup.name(device));
        OpMode.blackboard.clear();
        lastWait = System.nanoTime();
        trial.read(trial.session.sensors());
        trial.session.codeStarted();
        Failure end = trial.run(job.opMode, job.classes, map, job.tuned);
        return trial.finish(seed, end);
    }

    private Result finish(long seed, Failure end) {
        session.codeEnded();
        double ended = session.secondsSinceStart();
        for (double waited = 0; waited < REST_SECONDS && !world.isStill() && world.phase() != Match.Phase.TELEOP; waited += 0.005) tick();
        FieldState field = session.field();
        List<String> lines = new ArrayList<>();
        int points = 0, tips = 0;
        if (field.match() != null) {
            Score score = field.match().own();
            points = score.total();
            tips = score.tips();
            score.lines().forEach(l -> lines.add(l.what() + "\t" + l.count() + "\t" + l.points()));
        } else if (field.goal() != null) points = field.goal().inside();
        float[] trace = new float[path.size()];
        for (int i = 0; i < trace.length; i++) trace[i] = path.get(i);
        RobotState robot = field.robot();
        return new Result(seed, points, lines, tips, ended, robot.x(), robot.y(), robot.heading(), trace, end.message(), end.file(), end.line());
    }

    private void tick() {
        session.tick(Session.STEP_MS);
        if (session.time() < traced) return;
        traced = session.time() + TRACE_MS;
        RobotState robot = session.state();
        path.add((float) robot.x());
        path.add((float) robot.y());
    }

    @Override synchronized void exchange(int milliseconds) {
        reply = null;
        session.pause(milliseconds, r -> reply = r);
        while (reply == null) tick();
        lastWait = System.nanoTime();
        started = reply.started();
        stopRequested = reply.stopRequested();
        time = reply.time();
        read(reply.sensors());
    }

    private void read(Session.Sensors s) {
        for (int i = 0; i < motors.size(); i++) { ticks.put(motors.get(i), s.ticks()[i]); speeds.put(motors.get(i), s.speeds()[i]); }
        heading = s.heading();
        turnRate = s.turnRate();
        int i = 0;
        for (Map.Entry<String, double[]> each : readings.entrySet()) each.setValue(s.readings()[i++]);
    }

    @Override public void setMotorPower(String name, double power) { session.setPower(name, power); }
    @Override public void runMotorToPosition(String name, int target, double power) { session.runTo(name, target, power); }
    @Override public void runMotorAtVelocity(String name, double ticksPerSecond, double p, double i, double d, double f) { session.holdVelocity(name, ticksPerSecond, new Motor.Tuning(p, i, d, f)); }
    @Override public void setMotorBrake(String name, boolean brake) { session.setBrake(name, brake); }
    @Override public void motorEncoderReset(String name) { session.resetEncoder(name); }
    @Override public void setServoPosition(String name, double position) { session.setServo(name, position); }
    @Override public void setServoPower(String name, double power) { session.setServoPower(name, power); }
    @Override public void writePinpoint(String name, int register, double value) { session.writePinpoint(name, register, value); }
    @Override public void rumble(int gamepad, int[] steps) {}
    @Override public void setTelemetry(String text) {}
    @Override public void showPicture(String name, int time, String marks) {}
}
