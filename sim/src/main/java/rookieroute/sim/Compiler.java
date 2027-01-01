package rookieroute.sim;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TaskEvent;
import com.sun.source.util.TaskListener;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

/**
 * Compiles student code in memory, for Java 8 like a real FTC project. No student code runs here.
 * One instance is kept, so later compiles are much faster than the first. Use it from one thread at a time.
 */
public final class Compiler {
    public enum Kind { TELEOP, AUTONOMOUS }
    /** A class the Driver Station can run. next is the name of the TeleOp it lines up, or empty. */
    public record OpModeInfo(String className, String name, Kind kind, String file, String next) {}
    /** Positions count characters from the start of the file. */
    public record Problem(String file, int line, int start, int end, String message) {}
    public record Result(Map<String, byte[]> classes, List<OpModeInfo> opModes, List<Problem> problems) {
        public boolean ok() { return problems.isEmpty(); }
    }

    private static final Pattern UNKNOWN = Pattern.compile("^cannot find symbol\\s+symbol:\\s*(.+)"), LIBRARY = Pattern.compile("location:\\s*package (?:com\\.qualcomm|org\\.firstinspires)");

    final JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
    final StandardJavaFileManager files = javac.getStandardFileManager(null, Locale.ENGLISH, null);

    public Compiler() {
        try {
            files.setLocation(StandardLocation.CLASS_PATH, List.of(placeOf(rookieroute.vision.Eye.class), placeOf(LinearOpMode.class), placeOf(org.opencv.core.Mat.class), placeOf(rookieroute.libs.Clock.class)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The jar or folder a class was loaded from. */
    static File placeOf(Class<?> type) {
        try {
            return new File(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A source file in memory. */
    static final class Source extends SimpleJavaFileObject {
        final String file, text;
        Source(String file, String text) {
            super(URI.create("string:///" + file), JavaFileObject.Kind.SOURCE);
            this.file = file;
            this.text = text;
        }
        @Override public CharSequence getCharContent(boolean ignoreEncodingErrors) { return text; }
    }

    /** Compiles files that belong together: their names, such as ArmRobot.java, and what is in them. */
    public Result compile(Map<String, String> sources) {
        Map<String, ByteArrayOutputStream> output = new LinkedHashMap<>();
        List<OpModeInfo> opModes = new ArrayList<>();
        DiagnosticCollector<JavaFileObject> found = new DiagnosticCollector<>();
        JavaFileManager memory = new ForwardingJavaFileManager<JavaFileManager>(files) {
            @Override public JavaFileObject getJavaFileForOutput(Location at, String name, JavaFileObject.Kind kind, FileObject sibling) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                output.put(name, bytes);
                return new SimpleJavaFileObject(URI.create("mem:///" + name.replace('.', '/') + ".class"), kind) {
                    @Override public OutputStream openOutputStream() { return bytes; }
                };
            }
        };
        List<Source> units = new ArrayList<>();
        sources.forEach((file, text) -> units.add(new Source(file, text)));
        JavacTask task = (JavacTask) javac.getTask(null, memory, found, List.of("-g", "-proc:none", "--release", "8", "-Xlint:-options"), null, units);
        task.addTaskListener(new TaskListener() {
            @Override public void finished(TaskEvent e) { if (e.getKind() == TaskEvent.Kind.PARSE) findOpModes(e.getCompilationUnit(), opModes); }
        });
        boolean ok = task.call();
        List<Problem> problems = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> d : found.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            String file = d.getSource() == null ? units.get(0).file : fileOf(d.getSource());
            problems.add(new Problem(file, (int) d.getLineNumber(), (int) d.getStartPosition(), (int) d.getEndPosition(), clear(d.getMessage(Locale.ENGLISH))));
        }
        if (!ok && problems.isEmpty()) problems.add(new Problem(units.get(0).file, 1, 0, 0, "The compiler stopped without saying why"));
        Map<String, byte[]> classes = new LinkedHashMap<>();
        if (ok) output.forEach((name, bytes) -> classes.put(name, RobotTime.in(bytes.toByteArray())));
        return new Result(classes, opModes, problems);
    }

    /** Names the word the compiler doesn't know, which it only does further down. */
    private static String clear(String message) {
        Matcher symbol = UNKNOWN.matcher(message);
        if (!symbol.find()) return message;
        boolean library = LIBRARY.matcher(message).find();
        return "cannot find symbol: " + symbol.group(1).strip() + (library ? ". It is misspelled, or not in the simulator" : "");
    }

    private static void findOpModes(CompilationUnitTree unit, List<OpModeInfo> found) {
        String file = fileOf(unit.getSourceFile());
        String prefix = unit.getPackageName() == null ? "" : unit.getPackageName() + ".";
        for (Tree tree : unit.getTypeDecls()) {
            if (!(tree instanceof ClassTree type)) continue;
            List<? extends AnnotationTree> notes = type.getModifiers().getAnnotations();
            if (notes.stream().anyMatch(note -> nameOf(note).equals("Disabled"))) continue;
            for (AnnotationTree note : notes) {
                String kind = nameOf(note);
                if (!kind.equals("TeleOp") && !kind.equals("Autonomous")) continue;
                String name = textIn(note, "name");
                String className = type.getSimpleName().toString();
                found.add(new OpModeInfo(prefix + className, name.isBlank() ? className : name, kind.equals("TeleOp") ? Kind.TELEOP : Kind.AUTONOMOUS, file, textIn(note, "preselectTeleOp")));
            }
        }
    }

    /** The compiler wraps our files in its own, which only keep the path. */
    static String fileOf(JavaFileObject source) { return source.getName().replaceFirst("^/", ""); }

    private static String nameOf(AnnotationTree note) { return note.getAnnotationType().toString().replaceFirst(".*\\.", ""); }

    private static String textIn(AnnotationTree note, String part) {
        for (ExpressionTree argument : note.getArguments()) {
            if (argument instanceof AssignmentTree set && set.getVariable().toString().equals(part)
                    && set.getExpression() instanceof LiteralTree text) return String.valueOf(text.getValue());
        }
        return "";
    }
}
