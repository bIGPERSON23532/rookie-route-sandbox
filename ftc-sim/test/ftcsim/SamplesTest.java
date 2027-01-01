package ftcsim;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRunner;
import com.qualcomm.robotcore.hardware.HardwareMap;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Every sample program in FIRST's SDK has to compile, for Java 8 as in a real project. Then each one runs for a few seconds:
 * it may stop because something isn't simulated, but it has to say so.
 */
public final class SamplesTest {
    private static final int HOW_MANY = 65;
    private static final Pattern DEVICE = Pattern.compile("(?:get|tryGet)\\(\\s*(\\w+)\\.class,\\s*\"([^\"]+)\"\\)|hardwareMap\\.(\\w+)\\.get\\(\"([^\"]+)\"\\)");

    /** Answers everything, and stops the program after three seconds of its own time. */
    private static final class AnyRobot implements RobotBridge {
        private int time = 0;
        @Override public void setMotorPower(String name, double power) {}
        @Override public void runMotorToPosition(String name, int target, double power) {}
        @Override public void runMotorAtVelocity(String name, double speed, double p, double i, double d, double f) {}
        @Override public double getMotorVelocity(String name) { return 0; }
        @Override public int getMotorPosition(String name) { return 0; }
        @Override public void setMotorBrake(String name, boolean brake) {}
        @Override public void setServoPosition(String name, double position) {}
        @Override public void setServoPower(String name, double power) {}
        @Override public void writePinpoint(String name, int register, double value) {}
        @Override public void readPinpoint(String name, double[] state) { state[0] = 1; }
        @Override public void rumble(int gamepad, int[] steps) {}
        @Override public double getHeading() { return time / 100.0; }
        @Override public double getTurnRate() { return 10; }
        @Override public double getDistance(String name) { return 1; }
        @Override public boolean isTouched(String name) { return false; }
        @Override public void readColor(String name, double[] state) { Arrays.fill(state, 100); }
        /** A tag straight ahead, 1.5 metres away. */
        /** A tag straight ahead, and a purple square in the middle of the picture. */
        @Override public double[] readCamera(String name) {
            double[] state = Arrays.copyOf(new double[] {time, 585, 0, 0, 1.5}, CAMERA_SHAPES + 10), square = {0x9D66BF, 4, 280, 200, 360, 200, 360, 280, 280, 280};
            System.arraycopy(square, 0, state, CAMERA_SHAPES, square.length);
            return state;
        }
        @Override public boolean isStarted() { return time >= 500; }
        @Override public boolean isStopRequested() { return time >= 3500; }
        @Override public void pause(int milliseconds) { time += Math.max(milliseconds, 10); }
        /** Each button is held for a while, one after another. */
        @Override public void readGamepad1(double[] state) { state[1] = -0.5; state[6] = 1 << time / 200 % 15; }
        @Override public int getTimeMillis() { return time; }
        @Override public void setTelemetry(String text) {}
    }

    public static void main(String[] args) throws Exception {
        Path samples = new File(args[0]).toPath(), out = Files.createTempDirectory("samples");
        try {
            List<File> files;
            try (Stream<Path> all = Files.walk(samples)) { files = all.map(Path::toFile).filter(f -> f.getName().endsWith(".java")).sorted().collect(Collectors.toList()); }
            if (files.size() != HOW_MANY) throw new AssertionError("Found " + files.size() + " samples instead of " + HOW_MANY);
            compile(files, out);
            run(files, out);
        } finally {
            try (Stream<Path> all = Files.walk(out)) { for (Path p : all.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) Files.deleteIfExists(p); }
        }
    }

    private static void compile(List<File> files, Path out) throws IOException {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> found = new DiagnosticCollector<JavaFileObject>();
        try (StandardJavaFileManager manager = javac.getStandardFileManager(found, null, null)) {
            List<String> options = Arrays.asList("--release", "8", "-proc:none", "-Xlint:none", "-Xmaxerrs", "10000", "-cp", placeOfLibrary(), "-d", out.toString());
            javac.getTask(null, manager, found, options, null, manager.getJavaFileObjectsFromFiles(files)).call();
        }
        Map<String, List<String>> errors = new TreeMap<String, List<String>>();
        for (Diagnostic<? extends JavaFileObject> d : found.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            String file = d.getSource() == null ? "?" : new File(d.getSource().getName()).getName();
            errors.computeIfAbsent(file, f -> new ArrayList<String>()).add("  line " + d.getLineNumber() + ": " + d.getMessage(null).replaceAll("\\s+", " "));
        }
        if (errors.isEmpty()) { System.out.println("All " + files.size() + " samples compile"); return; }
        for (Map.Entry<String, List<String>> e : errors.entrySet()) { System.out.println(e.getKey()); for (String line : e.getValue()) System.out.println(line); }
        throw new AssertionError(errors.size() + " of " + files.size() + " samples don't compile");
    }

    private static String placeOfLibrary() {
        try {
            return new File(OpMode.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
        } catch (java.net.URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void run(List<File> files, Path out) throws Exception {
        List<String> ended = new ArrayList<String>(), missing = new ArrayList<String>(), wrong = new ArrayList<String>();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {out.toUri().toURL()}, SamplesTest.class.getClassLoader())) {
            for (File file : files) {
                String source = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8), name = file.getName().replace(".java", "");
                Matcher in = Pattern.compile("(?m)^package ([\\w.]+);").matcher(source);
                if (!in.find()) throw new AssertionError("No package in " + file);
                Class<?> type = loader.loadClass(in.group(1) + "." + name);
                if (!OpMode.class.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers())) continue;
                String end = run(type, source);
                if (end.isEmpty()) ended.add(name);
                else if (end.startsWith("missing: ")) missing.add(name);
                else wrong.add(name + ": " + end);
            }
        }
        System.out.println(ended.size() + " samples run to the end: " + ended);
        System.out.println(missing.size() + " samples say what isn't there: " + missing);
        for (String line : wrong) System.out.println(line);
        if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " samples end in an unclear way");
    }

    private static String run(final Class<?> type, final String source) throws InterruptedException {
        final String[] end = {"it never waits, so Stop can't end it"};
        Thread program = new Thread() {
            @Override public void run() {
                try {
                    AnyRobot robot = new AnyRobot();
                    SimClock.use(robot);
                    HardwareMap map = devices(source, robot);
                    OpModeRunner.run((OpMode) type.getDeclaredConstructor().newInstance(), map, robot);
                    end[0] = "";
                } catch (InvocationTargetException e) {
                    end[0] = describe(e.getCause());
                } catch (Throwable e) {
                    end[0] = describe(e);
                }
            }
        };
        program.setDaemon(true);
        program.start();
        program.join(10000);
        return end[0];
    }

    private static String describe(Throwable e) {
        boolean clear = e instanceof NotInSimulatorException || e instanceof IllegalArgumentException && String.valueOf(e.getMessage()).startsWith("Unable to find a hardware device");
        return clear ? "missing: " + e.getMessage() : e + (e.getStackTrace().length == 0 ? "" : " at " + e.getStackTrace()[0]);
    }

    /** A robot with the parts this program asks for, as far as the simulator has them. */
    private static HardwareMap devices(String source, RobotBridge robot) {
        HardwareMap map = new HardwareMap();
        Set<String> done = new TreeSet<String>();
        for (Matcher m = DEVICE.matcher(source); m.find();) {
            String kind = m.group(1) != null ? m.group(1) : m.group(3), name = m.group(2) != null ? m.group(2) : m.group(4);
            if (!done.add(name)) continue;
            if (kind.startsWith("DcMotor") || kind.equals("dcMotor")) map.put(name, new SimDcMotor(name, robot));
            else if (kind.equalsIgnoreCase("Servo")) map.put(name, new SimServo(name, robot));
            else if (kind.equalsIgnoreCase("CRServo")) map.put(name, new SimCrServo(name, robot));
            else if (kind.equals("WebcamName")) map.put(name, new SimWebcam(name, robot));
            else if (kind.equals("IMU")) map.put(name, new SimImu(robot));
            else if (kind.equals("GoBildaPinpointDriver")) map.put(name, new SimPinpoint(name, robot));
            else if (kind.equals("DistanceSensor") && !source.contains("(AndyMarkTOF)")) // that program needs another sensor than ours
                map.put(name, new SimDistanceSensor(name, robot));
            else if (kind.equalsIgnoreCase("TouchSensor")) map.put(name, new SimTouchSensor(name, robot));
            else if (kind.equalsIgnoreCase("ColorSensor") || kind.equals("NormalizedColorSensor")) map.put(name, new SimColorSensor(name, robot));
        }
        return map;
    }
}
