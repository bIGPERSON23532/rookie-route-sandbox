package rookieroute.sim;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import rookieroute.game.*;

/** How long many runs of a 30 second autonomous take. */
public final class ManyRunsTrial {
    static final String AUTO = """
        import com.qualcomm.robotcore.eventloop.opmode.*;
        import com.qualcomm.robotcore.hardware.*;
        @Autonomous(name = "Four and around")
        public class FourAndAround extends LinearOpMode {
            DcMotor lf, lb, rf, rb; DcMotorEx launcher; CRServo feeder;
            void drive(double forward, double turn, double seconds) { lf.setPower(forward + turn); lb.setPower(forward + turn); rf.setPower(forward - turn); rb.setPower(forward - turn); sleep((long) (seconds * 1000)); lf.setPower(0); lb.setPower(0); rf.setPower(0); rb.setPower(0); }
            @Override public void runOpMode() {
                lf = hardwareMap.get(DcMotor.class, "left_front_drive"); lb = hardwareMap.get(DcMotor.class, "left_back_drive"); rf = hardwareMap.get(DcMotor.class, "right_front_drive"); rb = hardwareMap.get(DcMotor.class, "right_back_drive");
                lf.setDirection(DcMotor.Direction.REVERSE); lb.setDirection(DcMotor.Direction.REVERSE);
                launcher = hardwareMap.get(DcMotorEx.class, "launcher"); feeder = hardwareMap.get(CRServo.class, "windmillServo");
                launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER); launcher.setVelocityPIDFCoefficients(40, 0, 0, 12.5);
                waitForStart();
                launcher.setVelocity(1250);
                while (opModeIsActive() && getRuntime() < 7) { feeder.setPower(launcher.getVelocity() > 1220 ? -1 : 0); telemetry.addData("speed", launcher.getVelocity()); telemetry.update(); }
                feeder.setPower(0); launcher.setVelocity(0);
                while (opModeIsActive() && getRuntime() < 28) { drive(0.4, 0, 0.5); drive(0, 0.4, 0.4); drive(-0.3, 0, 0.5); }
            }
        }
        """;
    public static void main(String[] args) throws Exception {
        int count = Integer.parseInt(args[0]), workers = args.length > 1 ? Integer.parseInt(args[1]) : ManyRuns.usualWorkers();
        Compiler.Result program = new Compiler().compile(Map.of("FourAndAround.java", AUTO));
        if (!program.ok()) throw new IllegalStateException(program.problems().toString());
        Setting s = Setting.biobuzz(Alliance.BLUE, Staging.Start.BY_THE_HIVE, true);
        RobotState r = s.start();
        s = s.at(RobotState.at(r.x(), r.y(), Math.atan2(FieldBuilder.metres(15.8) - r.y(), FieldBuilder.metres(12.76) - r.x())));
        CountDownLatch done = new CountDownLatch(1);
        TreeMap<Integer, Integer> points = new TreeMap<>(); TreeMap<String, Integer> messages = new TreeMap<>(); java.util.List<ManyRuns.Run> runs = new java.util.ArrayList<>();
        long t = System.nanoTime();
        ManyRuns.start("FourAndAround", program.classes(), RobotSetup.of(RobotSetup.Kind.LAUNCHER), s, Variation.Amount.USUAL, Map.of(), 30, count, workers, run -> { synchronized (points) { points.merge(run.points(), 1, Integer::sum); messages.merge(run.message(), 1, Integer::sum); runs.add(run); } }, done::countDown);
        done.await();
        System.out.printf("%d runs on %d processes in %.1f s%n%s%n%s%n", count, workers, (System.nanoTime() - t) / 1e9, points, messages);
        ManyRuns.Run one = runs.get(0);
        System.out.println(one.seed() + " " + one.lines() + " ended after " + one.seconds());
    }
}
