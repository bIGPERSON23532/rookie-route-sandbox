package rookieroute.app;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import rookieroute.sim.Compiler;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.Session;
import rookieroute.sim.StarterCode;
import rookieroute.sim.StudentProcess;
import rookieroute.sim.World;

/** Compiles and runs "Stack a Block" without a window. Proves a packaged copy has everything it needs. */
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
        } catch (Exception e) {
            report = "FAILED\n" + e;
        }
        report += "\nJavaFX " + javaFxVersion() + "\nJava " + Runtime.version() + "\n" + System.getProperty("java.home") + "\n";
        Files.writeString(Path.of(reportFile), report);
        System.exit(ok ? 0 : 1);
    }

    /** The JavaFX that is really in use: a JDK with its own JavaFX could quietly replace ours. */
    static String javaFxVersion() { return com.sun.javafx.runtime.VersionInfo.getRuntimeVersion(); }
}
