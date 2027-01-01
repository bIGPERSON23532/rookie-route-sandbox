package rookieroute.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import rookieroute.sim.Compiler;
import rookieroute.sim.Debugger;
import rookieroute.sim.Field;
import rookieroute.sim.ManyRuns;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.Session;
import rookieroute.sim.StarterCode;
import rookieroute.sim.StudentProcess;
import rookieroute.sim.Variation;
import rookieroute.sim.World;

/** Compiles and runs "Stack a Block" without a window, and tries the camera, the debugger and many runs. Proves a packaged copy has everything it needs. */
final class SelfCheck {
    private SelfCheck() {}

    static void run(String reportFile) throws Exception {
        String report;
        boolean ok = false;
        try {
            Compiler.Result program = new Compiler().compile(StarterCode.ARM.files());
            if (!program.ok()) throw new IllegalStateException("compile: " + program.problems());
            RobotSetup setup = RobotSetup.of(RobotSetup.Kind.ARM);
            Session session = new Session(new World(setup.kind()), setup);
            String opMode = program.opModes().stream().filter(m -> m.kind() == Compiler.Kind.AUTONOMOUS).findFirst().orElseThrow().className();
            CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
            StudentProcess process = new StudentProcess();
            process.run(opMode, program.classes(), setup, session, end::complete);
            session.start();
            long limit = System.nanoTime() + 40_000_000_000L;
            while (!end.isDone() && System.nanoTime() < limit) { session.tick(20); Thread.sleep(2); }
            if (!end.isDone()) process.stop();
            StudentProcess.Ending ending = end.get(5, TimeUnit.SECONDS);
            double height = session.field().blocks().get(0).z();
            ok = height > World.BLOCK && ending.message().isEmpty();
            report = (ok ? "OK" : "FAILED") + "\nthe block's middle is " + height + " m up" + "\nis there a gamepad library: " + Controllers.works() + "\nended with: \"" + ending.message() + "\"";
            String more = camera() + debugger() + manyRuns();
            if (!more.isEmpty()) { ok = false; report = "FAILED\n" + more + report; }
        } catch (Exception e) {
            ok = false;
            report = "FAILED\n" + e;
        }
        report += "\nJavaFX " + javaFxVersion() + "\nJava " + Runtime.version() + "\n" + System.getProperty("java.home") + "\n";
        Files.writeString(Path.of(reportFile), report);
        System.exit(ok ? 0 : 1);
    }

    /* Each one says what is wrong, or nothing. */

    /** A pipeline of your own gets pictures from real OpenCV. */
    private static String camera() throws Exception {
        String code = """
                import com.qualcomm.robotcore.eventloop.opmode.*;
                import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
                import org.opencv.core.Mat;
                import org.opencv.imgproc.Imgproc;
                import org.openftc.easyopencv.*;
                @TeleOp public class Look extends LinearOpMode {
                    static class Count extends OpenCvPipeline {
                        volatile int width; Mat grey = new Mat();
                        public Mat processFrame(Mat input) { Imgproc.cvtColor(input, grey, Imgproc.COLOR_RGBA2GRAY); width = grey.width(); return grey; }
                    }
                    public void runOpMode() {
                        Count count = new Count();
                        OpenCvWebcam camera = OpenCvCameraFactory.getInstance().createWebcam(hardwareMap.get(WebcamName.class, "Webcam 1"));
                        camera.setPipeline(count);
                        camera.openCameraDeviceAsync(new OpenCvCamera.AsyncCameraOpenListener() {
                            public void onOpened() { camera.startStreaming(320, 240, OpenCvCameraRotation.UPRIGHT); }
                            public void onError(int code) {}
                        });
                        waitForStart();
                        sleep(2000);
                        telemetry.addLine("" + count.width);
                        telemetry.update();
                    }
                }
                """;
        Session session = play(code, "Look", RobotSetup.of(RobotSetup.Kind.ARM).add(RobotSetup.Type.CAMERA, RobotSetup.Place.FRONT), new StudentProcess());
        return session.telemetry().strip().equals("320") ? "" : "the camera gave \"" + session.telemetry().strip() + "\"\n";
    }

    private static String debugger() throws Exception {
        CompletableFuture<Integer> line = new CompletableFuture<>();
        Debugger[] it = {null};
        it[0] = new Debugger(new Debugger.Listener() {
            @Override public void stopped(Debugger.Stop stop) { line.complete(stop.frames().get(0).line()); it[0].setBreakpoints(Map.of()); it[0].resume(); }
            @Override public void resumed() {}
        });
        it[0].setBreakpoints(Map.of("Look.java", Map.of(5, "")));
        play("import com.qualcomm.robotcore.eventloop.opmode.*;\n@TeleOp public class Look extends LinearOpMode {\n    public void runOpMode() {\n        waitForStart();\n        int a = 1;\n        telemetry.addLine(\"\" + a);\n    }\n}", "Look", RobotSetup.of(RobotSetup.Kind.TANK), new StudentProcess(it[0]));
        return line.getNow(0) == 5 ? "" : "the debugger stopped at line " + line.getNow(0) + "\n";
    }

    private static String manyRuns() throws Exception {
        List<ManyRuns.Run> done = java.util.Collections.synchronizedList(new ArrayList<>());
        CountDownLatch end = new CountDownLatch(1);
        ManyRuns.start("LaunchFour", new Compiler().compile(StarterCode.LAUNCHER.files()).classes(), StarterCode.LAUNCHER.setup(), Place.of(RobotSetup.Kind.LAUNCHER).on(Field.BIOBUZZ).setting(), Variation.Amount.USUAL, Map.of(), Checks.SECONDS, 4, 2, done::add, end::countDown);
        end.await(60, TimeUnit.SECONDS);
        return done.size() == 4 && done.stream().allMatch(r -> r.tips() == 1) ? "" : "many runs: " + done + "\n";
    }

    private static Session play(String code, String name, RobotSetup setup, StudentProcess process) throws Exception {
        Compiler.Result program = new Compiler().compile(Map.of(name + ".java", code));
        if (!program.ok()) throw new IllegalStateException("compile: " + program.problems());
        Session session = new Session(new World(setup.kind()), setup);
        CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
        process.run(name, program.classes(), setup, session, end::complete);
        session.start();
        long limit = System.nanoTime() + 40_000_000_000L;
        while (!end.isDone() && System.nanoTime() < limit) { session.tick(20); Thread.sleep(2); }
        process.close();
        return session;
    }

    /** The JavaFX that is really in use: a JDK with its own JavaFX could quietly replace ours. */
    static String javaFxVersion() { return com.sun.javafx.runtime.VersionInfo.getRuntimeVersion(); }
}
