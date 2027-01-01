package rookieroute.app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import rookieroute.sim.Compiler;
import rookieroute.sim.ManyRuns;
import rookieroute.sim.Variation;

/** What an autonomous has to do, such as 2 TIPS in 95 of 100 runs. Kept with the project, and also tried without a window: "Check autos" and a project's folder. */
public final class Checks {
    enum What {
        POINTS("points"), TIPS("TIPS"), FINISHES("no crash");
        final String label;
        What(String label) { this.label = label; }
    }
    /** OpMode is its class. Percent is how many of 100 runs have to do it. */
    record Check(String opMode, What what, int least, int percent) {
        boolean passes(ManyRuns.Run run) { return switch (what) { case POINTS -> run.points() >= least; case TIPS -> run.tips() >= least; case FINISHES -> !run.crashed(); }; }
        /** How many of 100 did it. */
        double share(List<ManyRuns.Run> runs) { return runs.isEmpty() ? 0 : 100.0 * runs.stream().filter(this::passes).count() / runs.size(); }
        boolean holds(List<ManyRuns.Run> runs) { return !runs.isEmpty() && share(runs) >= percent - 1e-9; }
        String text() { return (what == What.FINISHES ? "No crash" : "At least " + least + " " + (least == 1 ? what.label.replaceFirst("[sS]$", "") : what.label)) + " in " + percent + " of 100 runs"; }
    }
    static final int RUNS = 100;
    /** How long an autonomous may run. */
    static final double SECONDS = 30;

    private Checks() {}

    static String save(List<Check> all) { return String.join("\n", all.stream().map(c -> c.opMode + "\t" + c.what + "\t" + c.least + "\t" + c.percent).toList()); }
    static List<Check> read(String text) {
        List<Check> all = new ArrayList<>();
        for (String line : text.split("\n")) {
            String[] w = line.split("\t");
            try { if (w.length == 4) all.add(new Check(w[0], What.valueOf(w[1]), Math.max(0, Integer.parseInt(w[2])), Math.max(1, Math.min(100, Integer.parseInt(w[3]))))); } catch (IllegalArgumentException damaged) { /* this one is lost */ }
        }
        return all;
    }

    /** From the command line. The exit code is 0 if every check holds, 1 if one doesn't, and 2 if they couldn't be tried. */
    public static void main(String[] args) throws Exception {
        int runs = RUNS;
        List<String> folders = new ArrayList<>();
        for (int i = 0; i < args.length; i++) if (args[i].equals("--runs") && i + 1 < args.length) { try { runs = Math.max(1, Math.min(10_000, Integer.parseInt(args[++i]))); } catch (NumberFormatException no) { folders.clear(); break; } } else folders.add(args[i]);
        if (folders.size() != 1) { System.out.println("Give the folder of a project, and how many runs if it isn't " + RUNS + ":\n  \"Check autos\" \"C:\\...\\My robot\" --runs 200"); System.exit(2); }
        System.exit(tryAll(Path.of(folders.get(0)).toAbsolutePath(), runs));
    }

    static int tryAll(Path folder, int runs) throws Exception {
        Projects.Project project = Projects.at(folder);
        if (project == null) { System.out.println("There is no project in " + folder); return 2; }
        Map<String, List<Check>> wanted = new TreeMap<>();
        for (Check c : read(project.note("checks"))) wanted.computeIfAbsent(c.opMode, n -> new ArrayList<>()).add(c);
        if (wanted.isEmpty()) { System.out.println("This project has no checks yet. They are made in the app, under Runs."); return 2; }
        Compiler.Result program = new Compiler().compile(new Projects(folder.getParent()).files(project));
        if (!program.ok()) { program.problems().forEach(p -> System.out.println(p.file() + ", line " + p.line() + ": " + p.message())); return 2; }
        boolean all = true;
        for (Map.Entry<String, List<Check>> each : wanted.entrySet()) {
            Compiler.OpModeInfo opMode = program.opModes().stream().filter(m -> m.className().equals(each.getKey())).findFirst().orElse(null);
            if (opMode == null) { System.out.println("There is no OpMode " + each.getKey() + " anymore"); all = false; continue; }
            List<ManyRuns.Run> done = new ArrayList<>();
            CountDownLatch end = new CountDownLatch(1);
            ManyRuns.start(opMode.className(), program.classes(), project.setup(), project.place().setting(), Variation.Amount.USUAL, Map.of(), SECONDS, runs, ManyRuns.usualWorkers(), run -> { synchronized (done) { done.add(run); } }, end::countDown);
            end.await();
            System.out.println(opMode.name() + ", " + done.size() + " runs");
            for (Check c : each.getValue()) { boolean holds = c.holds(done); all &= holds; System.out.printf(Locale.ROOT, "  %s  %s: %.0f of 100%n", holds ? "OK    " : "FAILED", c.text(), Math.floor(c.share(done))); }
        }
        return all ? 0 : 1;
    }
}
