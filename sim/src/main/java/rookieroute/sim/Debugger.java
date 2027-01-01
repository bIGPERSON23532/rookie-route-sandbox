package rookieroute.sim;

import com.sun.jdi.*;
import com.sun.jdi.Field;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.connect.ListeningConnector;
import com.sun.jdi.event.*;
import com.sun.jdi.request.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Stops a student's program at a line, with Java's own debug interface, and shows and changes what is in it. The robot's
 * clock stands still meanwhile. Make one for each StudentProcess. Everything that talks to the program happens on one thread of its own.
 */
public final class Debugger {
    /** Where a program stopped, and why: a line, or what went wrong. */
    public record Stop(List<Frame> frames, String error) {}
    public record Frame(int index, String file, int line, String method, String className) {}
    /** A variable: children is null if there is nothing inside it, and setter if it can't be changed. */
    public static final class Variable {
        public final String name, type, text;
        private final Value value;
        private final Setter setter;
        private Variable(String name, String type, Value value, Setter setter) { this.name = name; this.type = type; this.value = value; this.text = describe(value); this.setter = setter; }
        public boolean canChange() { return setter != null; }
        public boolean hasInside() { return value instanceof ArrayReference a ? a.length() > 0 : value instanceof ObjectReference o && !(o instanceof StringReference) && !isPlain(o) && o.referenceType().allFields().stream().anyMatch(f -> !f.isStatic() && !f.isSynthetic()); }
    }
    private interface Setter { void set(Value value) throws Exception; }

    public interface Listener {
        void stopped(Stop stop);
        void resumed();
    }

    /** Most of a collection or an array that is shown. */
    private static final int MOST = 100;
    private static final String[] LIBRARY = {"java.*", "javax.*", "jdk.*", "sun.*", "com.sun.*", "com.qualcomm.*", "com.acmerobotics.*", "com.pedropathing.*", "ftcsim.*", "rookieroute.*", "android.*", "org.opencv.*", "org.openftc.*", "org.firstinspires.ftc.robotcore.*", "org.firstinspires.ftc.vision.*"};

    private final Listener listener;
    private final ListeningConnector connector;
    private final Map<String, Connector.Argument> arguments;
    private final ExecutorService work = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "debugger"); t.setDaemon(true); return t; });
    /** Lines to stop at, by file, with a condition or an empty text. */
    private volatile Map<String, Map<Integer, String>> breakpoints = Map.of();
    private volatile boolean stopsOnCrash = true, closed;
    private volatile VirtualMachine vm;
    private Session session;
    private Set<String> classes = Set.of();
    private volatile ThreadReference stopped;
    private final Map<String, List<ReferenceType>> loaded = new HashMap<>();

    public Debugger(Listener listener) {
        this.listener = listener;
        connector = Bootstrap.virtualMachineManager().listeningConnectors().stream().filter(c -> c.name().equals("com.sun.jdi.SocketListen")).findFirst().orElseThrow();
        arguments = connector.defaultArguments();
        arguments.get("localAddress").setValue("127.0.0.1");
        arguments.get("port").setValue("0");
        if (arguments.containsKey("timeout")) arguments.get("timeout").setValue("8000");
    }

    /** What the program's Java has to be started with. */
    String listen() throws IOException {
        try {
            String address = connector.startListening(arguments);
            return "-agentlib:jdwp=transport=dt_socket,server=n,suspend=n,address=127.0.0.1:" + address.substring(address.lastIndexOf(':') + 1);
        } catch (com.sun.jdi.connect.IllegalConnectorArgumentsException e) { throw new IOException(e); }
    }

    /** Waits for the program to connect. Call before it is given any code. */
    void attach(Collection<String> names, Session session) throws IOException {
        this.session = session;
        classes = Set.copyOf(names);
        try { vm = connector.accept(arguments); } catch (com.sun.jdi.connect.IllegalConnectorArgumentsException e) { throw new IOException(e); }
        finally { stopListening(); }
        EventRequestManager all = vm.eventRequestManager();
        for (String name : classes) { ClassPrepareRequest r = all.createClassPrepareRequest(); r.addClassFilter(name); r.setSuspendPolicy(EventRequest.SUSPEND_EVENT_THREAD); r.enable(); }
        ExceptionRequest crash = all.createExceptionRequest(null, true, true);
        crash.setSuspendPolicy(EventRequest.SUSPEND_ALL);
        crash.enable();
        Thread events = new Thread(this::listenForEvents, "debugger-events");
        events.setDaemon(true);
        events.start();
    }
    private void stopListening() { try { connector.stopListening(arguments); } catch (Exception over) { /* nobody listens any more */ } }

    public void setStopsOnCrash(boolean on) { stopsOnCrash = on; }
    /** Files as in the project, lines from 1. Works while the program runs, too. */
    public void setBreakpoints(Map<String, Map<Integer, String>> next) {
        breakpoints = next;
        if (vm != null) later(() -> { EventRequestManager all = vm.eventRequestManager(); all.deleteAllBreakpoints(); synchronized (loaded) { loaded.values().forEach(types -> types.forEach(this::place)); } });
    }

    private void place(ReferenceType type) {
        try {
            String file = Host.pathOf(type.name(), type.sourceName());
            for (Map.Entry<String, Map<Integer, String>> each : breakpoints.entrySet()) {
                if (!isSame(each.getKey(), file)) continue;
                for (Map.Entry<Integer, String> line : each.getValue().entrySet()) {
                    List<Location> at = type.locationsOfLine(line.getKey());
                    if (at.isEmpty()) continue;
                    BreakpointRequest request = vm.eventRequestManager().createBreakpointRequest(at.get(0));
                    request.putProperty("condition", line.getValue());
                    request.setSuspendPolicy(EventRequest.SUSPEND_ALL);
                    request.enable();
                }
            }
        } catch (AbsentInformationException noLines) { /* not the student's */ }
    }
    /** A project's files may be in folders that don't match their package. */
    static boolean isSame(String file, String path) { return file.equals(path) || !file.contains("/") && path.endsWith("/" + file); }

    /* ---- What happens in the program ---- */

    private void listenForEvents() {
        try {
            while (!closed) {
                EventSet set = vm.eventQueue().remove();
                boolean stop = false;
                String error = "";
                for (Event event : set) {
                    if (event instanceof ClassPrepareEvent e) { synchronized (loaded) { loaded.computeIfAbsent(e.referenceType().name(), n -> new ArrayList<>()).add(e.referenceType()); } place(e.referenceType()); }
                    else if (event instanceof BreakpointEvent e) { String condition = (String) e.request().getProperty("condition"); if (condition.isBlank() || holds(e.thread(), condition)) { stop = true; stopped = e.thread(); } }
                    else if (event instanceof StepEvent e) { stop = true; stopped = e.thread(); }
                    else if (event instanceof ExceptionEvent e && stopsOnCrash && isCrash(e)) { stop = true; stopped = e.thread(); error = textOf(e.exception()); }
                    else if (event instanceof VMDeathEvent || event instanceof VMDisconnectEvent) return;
                }
                if (stop) report(stopped, error); else set.resume();
            }
        } catch (InterruptedException | VMDisconnectedException over) { /* the program ended */ }
    }

    /** One that nothing in the student's code will catch. */
    private boolean isCrash(ExceptionEvent e) {
        String type = e.exception().referenceType().name();
        if (type.equals("java.lang.InterruptedException") || type.contains("ForceStop")) return false;
        String catcher = e.catchLocation() == null ? "" : e.catchLocation().declaringType().name();
        boolean ends = catcher.isEmpty() || catcher.startsWith("rookieroute.sim.") || catcher.startsWith("java.lang.reflect.") || catcher.startsWith("jdk.internal.reflect.") || catcher.startsWith("java.lang.invoke.");
        try { return ends && e.thread().frames().stream().anyMatch(f -> classes.contains(f.location().declaringType().name())); } catch (IncompatibleThreadStateException running) { return false; }
    }
    private static String textOf(ObjectReference error) {
        Field message = error.referenceType().fieldByName("detailMessage");
        Value text = message == null ? null : error.getValue(message);
        String name = error.referenceType().name();
        return name.substring(name.lastIndexOf('.') + 1) + (text instanceof StringReference s ? ": " + s.value() : "");
    }

    /** A condition that can't be worked out stops the program, so the mistake is seen. */
    private boolean holds(ThreadReference thread, String condition) {
        try { return !(new Evaluator(vm, thread, firstOwn(thread), classes).value(condition) instanceof BooleanValue b) || b.value(); } catch (Exception wrong) { return true; }
    }
    private int firstOwn(ThreadReference thread) throws IncompatibleThreadStateException {
        List<StackFrame> frames = thread.frames();
        for (int i = 0; i < frames.size(); i++) if (classes.contains(frames.get(i).location().declaringType().name())) return i;
        return 0;
    }

    private void report(ThreadReference thread, String error) {
        session.hold(true);
        clearSteps();
        listener.stopped(new Stop(framesOf(thread), error));
    }
    private List<Frame> framesOf(ThreadReference thread) {
        List<Frame> frames = new ArrayList<>();
        try {
            List<StackFrame> all = thread.frames();
            for (int i = 0; i < all.size(); i++) {
                Location at = all.get(i).location();
                String type = at.declaringType().name();
                if (!classes.contains(type)) continue;
                String source;
                try { source = at.sourceName(); } catch (AbsentInformationException none) { source = null; }
                frames.add(new Frame(i, Host.pathOf(type, source), at.lineNumber(), at.method().name().equals("<init>") ? "new " + type.substring(type.lastIndexOf('.') + 1) : at.method().name().startsWith("lambda$") ? "lambda" : at.method().name(), type.substring(type.lastIndexOf('.') + 1)));
            }
        } catch (IncompatibleThreadStateException running) { /* no frames */ }
        return frames;
    }

    /* ---- Going on ---- */

    private void later(Runnable task) { if (!closed) work.execute(() -> { try { task.run(); } catch (VMDisconnectedException | InvalidStackFrameException over) { /* the program ended */ } }); }
    private void clearSteps() { EventRequestManager all = vm.eventRequestManager(); all.deleteEventRequests(List.copyOf(all.stepRequests())); }
    private void go() {
        stopped = null;
        session.hold(false);
        listener.resumed();
        vm.resume();
    }
    public void resume() { later(() -> { if (stopped != null) go(); }); }
    public void stepOver() { step(StepRequest.STEP_OVER); }
    public void stepInto() { step(StepRequest.STEP_INTO); }
    public void stepOut() { step(StepRequest.STEP_OUT); }
    private void step(int how) {
        later(() -> {
            if (stopped == null) return;
            clearSteps();
            StepRequest step = vm.eventRequestManager().createStepRequest(stopped, StepRequest.STEP_LINE, how);
            for (String name : LIBRARY) step.addClassExclusionFilter(name);
            step.addCountFilter(1);
            step.setSuspendPolicy(EventRequest.SUSPEND_ALL);
            step.enable();
            go();
        });
    }
    /** Stops wherever the program is now. */
    public void pause() {
        later(() -> {
            if (vm == null || stopped != null) return;
            vm.suspend();
            for (ThreadReference thread : vm.allThreads()) {
                if (!framesOf(thread).isEmpty()) { stopped = thread; report(thread, ""); return; }
            }
            vm.resume();
        });
    }
    /** Lets go of the program, which runs on by itself. */
    public void close() {
        if (closed) return;
        closed = true;
        stopListening();
        if (session != null) session.hold(false);
        try { if (vm != null) vm.dispose(); } catch (VMDisconnectedException over) { /* gone already */ }
        work.shutdown();
    }

    /* ---- Looking and changing. Answers come on the debugger's own thread. ---- */

    /** The variables where a frame is, then the fields of its object. */
    public void variables(int frame, Consumer<List<Variable>> then) {
        later(() -> {
            List<Variable> all = new ArrayList<>();
            ThreadReference thread = stopped;
            if (thread == null) return;
            try {
                StackFrame at = thread.frame(frame);
                ObjectReference self = at.thisObject();
                if (self != null) all.add(new Variable("this", shortName(self.referenceType().name()), self, null));
                for (LocalVariable v : at.visibleVariables()) all.add(new Variable(v.name(), shortName(v.typeName()), at.getValue(v), value -> thread.frame(frame).setValue(v, convert(value, v.type()))));
                for (Field field : at.location().declaringType().fields()) if (field.isStatic() && !field.isSynthetic()) all.add(ofField(null, field));
            } catch (IncompatibleThreadStateException | AbsentInformationException none) { /* nothing to show */ }
            then.accept(all);
        });
    }
    private Variable ofField(ObjectReference of, Field field) {
        Value value = of == null ? field.declaringType().getValue(field) : of.getValue(field);
        Setter setter = field.isFinal() ? null : next -> { Value fits = convert(next, field.type()); if (of != null) of.setValue(field, fits); else ((ClassType) field.declaringType()).setValue(field, fits); };
        return new Variable(field.name(), shortName(field.typeName()), value, setter);
    }
    public void inside(Variable variable, Consumer<List<Variable>> then) {
        later(() -> {
            List<Variable> all = new ArrayList<>();
            if (variable.value instanceof ArrayReference array) {
                String type = array.type().name();
                for (int i = 0; i < Math.min(MOST, array.length()); i++) { int at = i; all.add(new Variable("[" + i + "]", shortName(type.substring(0, type.length() - 2)), array.getValue(i), value -> array.setValue(at, convert(value, ((ArrayType) array.type()).componentType())))); }
            } else if (variable.value instanceof ObjectReference object) {
                for (Field field : object.referenceType().allFields()) if (!field.isStatic() && !field.isSynthetic()) all.add(ofField(object, field));
            }
            then.accept(all);
        });
    }
    /** Changes a value to what an expression gives. Answers with what went wrong, or an empty text. */
    public void change(Variable variable, int frame, String expression, Consumer<String> then) {
        later(() -> { String wrong = ""; try { variable.setter.set(new Evaluator(vm, stopped, frame, classes).value(expression)); } catch (Exception e) { wrong = problem(e); } then.accept(wrong); });
    }
    /** What an expression gives here. The error is empty if it worked. */
    public record Answer(Variable variable, String error) {}
    public void evaluate(int frame, String expression, Consumer<Answer> then) {
        later(() -> {
            if (stopped == null) return;
            Answer answer;
            try { Value value = new Evaluator(vm, stopped, frame, classes).value(expression); answer = new Answer(new Variable(expression, value == null ? "" : shortName(value.type().name()), value, null), ""); } catch (Exception e) { answer = new Answer(null, problem(e)); }
            then.accept(answer);
        });
    }
    private static String problem(Exception e) { return e instanceof InvocationException i ? textOf(i.exception()) : e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(); }

    private Value convert(Value value, Type type) throws ClassNotLoadedException { return Evaluator.convert(vm, value, type); }

    static String shortName(String type) { return type.replaceAll("\\b[a-z_][\\w]*\\.", "").replace('$', '.'); }
    private static boolean isPlain(ObjectReference o) { return o.referenceType() instanceof ClassType c && c.isEnum() || o.referenceType().name().matches("java\\.lang\\.(Integer|Double|Float|Long|Boolean|Short|Byte|Character)"); }
    private static String describe(Value value) {
        if (value == null) return "null";
        if (value instanceof StringReference s) { String text = s.value(); return '"' + (text.length() > 300 ? text.substring(0, 300) + "..." : text) + '"'; }
        if (value instanceof CharValue c) return "'" + c.value() + "'";
        if (value instanceof PrimitiveValue || value instanceof VoidValue) return value.toString();
        if (value instanceof ArrayReference a) return shortName(a.type().name()).replaceFirst("\\[\\]", "[" + a.length() + "]");
        ObjectReference o = (ObjectReference) value;
        if (isPlain(o)) { Field field = o.referenceType().fieldByName(((ClassType) o.referenceType()).isEnum() ? "name" : "value"); if (field != null) { Value inner = o.getValue(field); return inner instanceof StringReference s ? s.value() : String.valueOf(inner); } }
        Field size = o.referenceType().fieldByName("size");
        return shortName(o.referenceType().name()) + (size != null && o.referenceType().name().startsWith("java.util.") ? ", size " + o.getValue(size) : "");
    }
}
