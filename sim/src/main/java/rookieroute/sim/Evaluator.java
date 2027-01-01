package rookieroute.sim;

import com.sun.jdi.*;
import com.sun.jdi.Field;
import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/** Works out a Java expression in a program that is stopped: for conditions of breakpoints, watches and changed values. */
final class Evaluator {
    private final VirtualMachine vm;
    private final ThreadReference thread;
    private final int frame;
    private final Set<String> classes;
    Evaluator(VirtualMachine vm, ThreadReference thread, int frame, Set<String> classes) { this.vm = vm; this.thread = thread; this.frame = frame; this.classes = classes; }

    static final class Wrong extends Exception { Wrong(String message) { super(message); } }

    Value value(String expression) throws Exception { return value(parse(expression)); }

    private static ExpressionTree parse(String expression) throws Exception {
        DiagnosticCollector<JavaFileObject> found = new DiagnosticCollector<>();
        String source = "class X { Object x = (" + expression + "\n); }";
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///X.java"), JavaFileObject.Kind.SOURCE) { @Override public CharSequence getCharContent(boolean ignore) { return source; } };
        JavacTask task = (JavacTask) ToolProvider.getSystemJavaCompiler().getTask(null, null, found, List.of("-proc:none"), null, List.of(file));
        CompilationUnitTree unit = task.parse().iterator().next();
        if (expression.isBlank() || !found.getDiagnostics().isEmpty()) throw new Wrong("This isn't an expression");
        return ((ParenthesizedTree) ((VariableTree) ((ClassTree) unit.getTypeDecls().get(0)).getMembers().get(0)).getInitializer()).getExpression();
    }

    private StackFrame at() throws IncompatibleThreadStateException { return thread.frame(frame); }

    private Value value(ExpressionTree e) throws Exception {
        if (e instanceof ParenthesizedTree p) return value(p.getExpression());
        if (e instanceof LiteralTree l) return literal(l.getValue());
        if (e instanceof IdentifierTree i) return name(i.getName().toString());
        if (e instanceof MemberSelectTree s) return select(s);
        if (e instanceof MethodInvocationTree m) return call(m);
        if (e instanceof ArrayAccessTree a) { if (!(value(a.getExpression()) instanceof ArrayReference array)) throw new Wrong("Not an array"); return array.getValue((int) number(value(a.getIndex()))); }
        if (e instanceof UnaryTree u) return unary(u);
        if (e instanceof BinaryTree b) return binary(b);
        if (e instanceof ConditionalExpressionTree c) return value(truth(value(c.getCondition())) ? c.getTrueExpression() : c.getFalseExpression());
        if (e instanceof TypeCastTree c && c.getType() instanceof PrimitiveTypeTree t) return cast(value(c.getExpression()), t.getPrimitiveTypeKind().name().toLowerCase(java.util.Locale.ROOT));
        if (e instanceof TypeCastTree c) return value(c.getExpression());
        if (e instanceof InstanceOfTree i) { Value v = value(i.getExpression()); ReferenceType type = type(i.getType().toString()); return vm.mirrorOf(v instanceof ObjectReference o && type != null && isA(o.referenceType(), type)); }
        throw new Wrong("This kind of expression doesn't work here");
    }

    private Value literal(Object value) {
        if (value instanceof Integer i) return vm.mirrorOf(i);
        if (value instanceof Double d) return vm.mirrorOf(d);
        if (value instanceof Boolean b) return vm.mirrorOf(b);
        if (value instanceof Long l) return vm.mirrorOf(l);
        if (value instanceof Float f) return vm.mirrorOf(f);
        if (value instanceof Character c) return vm.mirrorOf(c);
        return value == null ? null : vm.mirrorOf((String) value);
    }

    private Value name(String name) throws Exception {
        StackFrame at = at();
        if (name.equals("this")) { if (at.thisObject() == null) throw new Wrong("There is no this here"); return at.thisObject(); }
        try { LocalVariable local = at.visibleVariableByName(name); if (local != null) return at.getValue(local); } catch (AbsentInformationException none) { /* look at fields */ }
        for (ObjectReference self = at.thisObject(); self != null; ) {
            Field field = self.referenceType().fieldByName(name);
            if (field != null) return self.getValue(field);
            Field outer = self.referenceType().fields().stream().filter(f -> f.name().startsWith("this$")).findFirst().orElse(null);
            self = outer == null ? null : (ObjectReference) self.getValue(outer);
        }
        Field field = at.location().declaringType().fieldByName(name);
        if (field != null && field.isStatic()) return field.declaringType().getValue(field);
        throw new Wrong("There is no " + name + " here");
    }

    /** A class the program knows, by its short or full name. */
    private ReferenceType type(String name) throws Exception {
        List<ReferenceType> exact = vm.classesByName(name);
        if (!exact.isEmpty()) return exact.get(0);
        String end = "." + name.replace('.', '$');
        ReferenceType found = null;
        for (ReferenceType type : vm.allClasses()) {
            if (!type.name().endsWith(end) && !type.name().equals(name) && !type.name().endsWith("$" + name)) continue;
            if (found == null || classes.contains(type.name()) || type.name().startsWith("java.lang.") && !classes.contains(found.name())) found = type;
        }
        return found;
    }

    private Value select(MemberSelectTree s) throws Exception {
        String name = s.getIdentifier().toString();
        ReferenceType type = typeIn(s.getExpression());
        if (type != null) {
            Field field = type.fieldByName(name);
            if (field == null || !field.isStatic()) throw new Wrong("There is no " + name + " in " + s.getExpression());
            return type.getValue(field);
        }
        Value of = value(s.getExpression());
        if (of == null) throw new Wrong(s.getExpression() + " is null");
        if (of instanceof ArrayReference a && name.equals("length")) return vm.mirrorOf(a.length());
        if (!(of instanceof ObjectReference o) || o.referenceType().fieldByName(name) == null) throw new Wrong("There is no " + name + " in " + s.getExpression());
        return o.getValue(o.referenceType().fieldByName(name));
    }
    /** The class an expression names, or null if it is a value. */
    private ReferenceType typeIn(ExpressionTree e) throws Exception {
        if (!(e instanceof IdentifierTree || e instanceof MemberSelectTree)) return null;
        try { value(e); return null; } catch (Wrong notAValue) { return type(e.toString()); }
    }

    private Value call(MethodInvocationTree m) throws Exception {
        List<Value> arguments = new ArrayList<>();
        for (ExpressionTree each : m.getArguments()) arguments.add(value(each));
        String name;
        ObjectReference on = null;
        ReferenceType type;
        if (m.getMethodSelect() instanceof MemberSelectTree s) {
            name = s.getIdentifier().toString();
            type = typeIn(s.getExpression());
            if (type == null) {
                Value of = value(s.getExpression());
                if (!(of instanceof ObjectReference o)) throw new Wrong(s.getExpression() + (of == null ? " is null" : " has no methods"));
                on = o;
                type = o.referenceType();
            }
        } else { name = m.getMethodSelect().toString(); on = at().thisObject(); type = on == null ? at().location().declaringType() : on.referenceType(); }
        // The program keeps time by waiting, and waiting here would never end.
        if (Set.of("sleep", "idle", "waitForStart", "opModeIsActive", "opModeInInit", "isStopRequested").contains(name)) throw new Wrong(name + "() would wait, and the program is stopped");
        List<Method> fits = new ArrayList<>();
        for (Method method : type.methodsByName(name)) if (!method.isAbstract() && method.argumentTypeNames().size() == arguments.size() && (on != null || method.isStatic()) && accepts(method, arguments)) fits.add(method);
        if (fits.isEmpty()) throw new Wrong("There is no " + name + "() that takes this");
        Method method = fits.stream().min(java.util.Comparator.comparingInt(f -> distance(f, arguments))).orElseThrow();
        for (int i = 0; i < arguments.size(); i++) arguments.set(i, convert(vm, arguments.get(i), method.argumentTypes().get(i)));
        List<com.sun.jdi.request.EventRequest> on1 = new ArrayList<>();
        for (var r : vm.eventRequestManager().breakpointRequests()) if (r.isEnabled()) { r.disable(); on1.add(r); }
        for (var r : vm.eventRequestManager().exceptionRequests()) if (r.isEnabled()) { r.disable(); on1.add(r); }
        try {
            if (method.isStatic()) return type instanceof ClassType c ? c.invokeMethod(thread, method, arguments, ObjectReference.INVOKE_SINGLE_THREADED) : ((InterfaceType) type).invokeMethod(thread, method, arguments, ObjectReference.INVOKE_SINGLE_THREADED);
            return on.invokeMethod(thread, method, arguments, ObjectReference.INVOKE_SINGLE_THREADED);
        } finally { on1.forEach(com.sun.jdi.request.EventRequest::enable); }
    }

    private static final List<String> WIDER = List.of("byte", "short", "char", "int", "long", "float", "double");
    private static boolean accepts(Method method, List<Value> arguments) {
        for (int i = 0; i < arguments.size(); i++) {
            Value value = arguments.get(i);
            String wanted = method.argumentTypeNames().get(i);
            if (value instanceof BooleanValue) { if (!wanted.equals("boolean")) return false; }
            else if (value instanceof PrimitiveValue) { if (WIDER.indexOf(wanted) < WIDER.indexOf(value.type().name())) return false; }
            else if (WIDER.contains(wanted) || wanted.equals("boolean")) return false;
            else if (value instanceof ObjectReference o) try { if (!isA(o.referenceType(), method.argumentTypes().get(i))) return false; } catch (ClassNotLoadedException never) { return false; }
        }
        return true;
    }
    private static int distance(Method method, List<Value> arguments) { int sum = 0; for (int i = 0; i < arguments.size(); i++) if (arguments.get(i) instanceof PrimitiveValue v) sum += WIDER.indexOf(method.argumentTypeNames().get(i)) - WIDER.indexOf(v.type().name()); return sum; }
    private static boolean isA(ReferenceType type, Type wanted) {
        if (type.equals(wanted) || wanted.name().equals("java.lang.Object")) return true;
        if (type instanceof ClassType c) return c.superclass() != null && isA(c.superclass(), wanted) || c.allInterfaces().stream().anyMatch(i -> i.equals(wanted));
        return type instanceof InterfaceType i && i.superinterfaces().stream().anyMatch(s -> isA(s, wanted));
    }

    private Value unary(UnaryTree u) throws Exception {
        Value v = value(u.getExpression());
        return switch (u.getKind()) {
            case LOGICAL_COMPLEMENT -> vm.mirrorOf(!truth(v));
            case UNARY_MINUS -> v instanceof DoubleValue || v instanceof FloatValue ? vm.mirrorOf(-number(v)) : unbox(v) instanceof LongValue l ? vm.mirrorOf(-l.value()) : isWhole(v) ? vm.mirrorOf(-(int) number(v)) : vm.mirrorOf(-number(v));
            case UNARY_PLUS -> v;
            default -> throw new Wrong("This would change the program. Change the value in the list instead");
        };
    }

    private Value binary(BinaryTree b) throws Exception {
        Value left = value(b.getLeftOperand());
        switch (b.getKind()) {
            case CONDITIONAL_AND -> { return vm.mirrorOf(truth(left) && truth(value(b.getRightOperand()))); }
            case CONDITIONAL_OR -> { return vm.mirrorOf(truth(left) || truth(value(b.getRightOperand()))); }
            default -> { }
        }
        Value right = value(b.getRightOperand());
        boolean equal = b.getKind() == Tree.Kind.EQUAL_TO;
        if (equal || b.getKind() == Tree.Kind.NOT_EQUAL_TO) {
            boolean same = left instanceof PrimitiveValue || right instanceof PrimitiveValue ? (unbox(left) instanceof BooleanValue ? truth(left) == truth(right) : number(left) == number(right)) : java.util.Objects.equals(left, right);
            return vm.mirrorOf(same == equal);
        }
        if (b.getKind() == Tree.Kind.PLUS && (left instanceof StringReference || right instanceof StringReference)) return vm.mirrorOf(text(left) + text(right));
        double x = number(left), y = number(right);
        boolean whole = isWhole(left) && isWhole(right), isLong = unbox(left) instanceof LongValue || unbox(right) instanceof LongValue;
        return switch (b.getKind()) {
            case LESS_THAN -> vm.mirrorOf(x < y);
            case GREATER_THAN -> vm.mirrorOf(x > y);
            case LESS_THAN_EQUAL -> vm.mirrorOf(x <= y);
            case GREATER_THAN_EQUAL -> vm.mirrorOf(x >= y);
            case PLUS, MINUS, MULTIPLY, DIVIDE, REMAINDER -> {
                if (whole) {
                    long a = (long) x, c = (long) y;
                    if (c == 0 && (b.getKind() == Tree.Kind.DIVIDE || b.getKind() == Tree.Kind.REMAINDER)) throw new Wrong("Divided by zero");
                    long result = switch (b.getKind()) { case PLUS -> a + c; case MINUS -> a - c; case MULTIPLY -> a * c; case DIVIDE -> a / c; default -> a % c; };
                    yield isLong ? vm.mirrorOf(result) : vm.mirrorOf((int) result);
                }
                yield vm.mirrorOf(switch (b.getKind()) { case PLUS -> x + y; case MINUS -> x - y; case MULTIPLY -> x * y; case DIVIDE -> x / y; default -> x % y; });
            }
            default -> throw new Wrong("This operator doesn't work here");
        };
    }

    private static Value unbox(Value v) { if (v instanceof ObjectReference o && !(v instanceof StringReference)) { Field field = o.referenceType().fieldByName("value"); if (field != null && o.referenceType().name().startsWith("java.lang.")) return o.getValue(field); } return v; }
    private static boolean isWhole(Value v) { Value u = unbox(v); return u instanceof PrimitiveValue && !(u instanceof DoubleValue || u instanceof FloatValue || u instanceof BooleanValue); }
    private static double number(Value v) throws Wrong { if (unbox(v) instanceof PrimitiveValue p && !(p instanceof BooleanValue)) return p.doubleValue(); throw new Wrong("Not a number"); }
    private static boolean truth(Value v) throws Wrong { if (unbox(v) instanceof BooleanValue b) return b.value(); throw new Wrong("Not true or false"); }
    private static String text(Value v) { Value u = unbox(v); return u instanceof StringReference s ? s.value() : String.valueOf(u); }

    private Value cast(Value v, String type) throws Exception {
        PrimitiveValue p = (PrimitiveValue) unbox(v);
        return switch (type) { case "int" -> vm.mirrorOf(p.intValue()); case "long" -> vm.mirrorOf(p.longValue()); case "float" -> vm.mirrorOf(p.floatValue()); case "double" -> vm.mirrorOf(p.doubleValue()); case "short" -> vm.mirrorOf(p.shortValue()); case "byte" -> vm.mirrorOf(p.byteValue()); case "char" -> vm.mirrorOf(p.charValue()); default -> p; };
    }
    /** The value as Java would store it in something of this type. */
    static Value convert(VirtualMachine vm, Value value, Type type) {
        Value v = type instanceof PrimitiveType ? unbox(value) : value;
        if (!(type instanceof PrimitiveType) || !(v instanceof PrimitiveValue p) || v instanceof BooleanValue) return v;
        return switch (type.name()) { case "int" -> vm.mirrorOf(p.intValue()); case "long" -> vm.mirrorOf(p.longValue()); case "float" -> vm.mirrorOf(p.floatValue()); case "double" -> vm.mirrorOf(p.doubleValue()); case "short" -> vm.mirrorOf(p.shortValue()); case "byte" -> vm.mirrorOf(p.byteValue()); case "char" -> vm.mirrorOf(p.charValue()); default -> p; };
    }
}
