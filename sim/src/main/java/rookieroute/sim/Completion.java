package rookieroute.sim;

import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

/** What can come after a dot, and what a call takes, asked from Java's own compiler. Use it from the compiler's thread. */
public final class Completion {
    private Completion() {}
    private static final String MARK = "zzHere";

    /** A member: params is null for a field, and owner the full name of the class it is from. */
    public record Member(String name, String params, String type, String owner) {}
    /** What a call can take, one for each method with that name, and which input the caret is at. */
    public record Call(List<String> forms, int input) {}

    /** What can follow the dot before this place, or an empty list. The word that was begun starts at from. */
    public static List<Member> members(Compiler compiler, Map<String, String> sources, String file, int from, int at) {
        String code = sources.get(file), rest = code.substring(at);
        String lineRest = rest.lines().findFirst().orElse("");
        Map<String, String> next = new HashMap<>(sources);
        next.put(file, code.substring(0, from) + MARK + (lineRest.isBlank() ? ";" : "") + rest);
        List<Member> found = new ArrayList<>();
        JavacTask task = CodeIndex.task(compiler, next);
        try {
            CompilationUnitTree unit = unitOf(task, file);
            task.analyze();
            Trees trees = Trees.instance(task);
            new TreePathScanner<Void, Void>() {
                @Override public Void visitErroneous(ErroneousTree tree, Void none) { return scan(tree.getErrorTrees(), none); } // a line that was only begun
                @Override public Void visitMemberSelect(MemberSelectTree tree, Void none) {
                    if (tree.getIdentifier().contentEquals(MARK) && found.isEmpty()) found.addAll(after(task, trees, new TreePath(getCurrentPath(), tree.getExpression())));
                    return super.visitMemberSelect(tree, none);
                }
            }.scan(unit, null);
        } catch (IOException | RuntimeException | Error broken) { /* nothing to suggest */ }
        return found;
    }

    private static CompilationUnitTree unitOf(JavacTask task, String file) throws IOException {
        CompilationUnitTree found = null;
        for (CompilationUnitTree each : task.parse()) if (Compiler.fileOf(each.getSourceFile()).equals(file)) found = each;
        return found;
    }

    private static List<Member> after(JavacTask task, Trees trees, TreePath path) {
        TypeMirror type = trees.getTypeMirror(path);
        Element element = trees.getElement(path);
        if (type instanceof ArrayType) return List.of(new Member("length", null, "int", ""));
        if (!(type instanceof DeclaredType declared) || type.getKind() == TypeKind.ERROR) return List.of();
        boolean isClass = element != null && (element.getKind().isClass() || element.getKind().isInterface());
        Map<String, Member> all = new java.util.LinkedHashMap<>();
        List<Element> members = new ArrayList<>(task.getElements().getAllMembers((TypeElement) declared.asElement()));
        members.sort(java.util.Comparator.comparing(e -> !e.getEnclosingElement().equals(declared.asElement())));
        for (Element each : members) {
            ElementKind kind = each.getKind();
            boolean inner = kind.isClass() || kind.isInterface(), method = kind == ElementKind.METHOD;
            if (!method && !kind.isField() && !inner) continue;
            if (inner && !isClass || !inner && isClass != each.getModifiers().contains(Modifier.STATIC)) continue;
            if (!trees.isAccessible(trees.getScope(path), each, declared)) continue;
            String owner = each.getEnclosingElement().toString();
            if (owner.equals("java.lang.Object") && !each.getSimpleName().contentEquals("equals") && !each.getSimpleName().contentEquals("toString")) continue;
            Member one;
            if (method) {
                ExecutableElement m = (ExecutableElement) each;
                ExecutableType as = (ExecutableType) task.getTypes().asMemberOf(declared, m);
                one = new Member(m.getSimpleName().toString(), inputs(m, as), Debugger.shortName(as.getReturnType().toString()), owner);
            } else one = new Member(each.getSimpleName().toString(), null, inner ? "class" : Debugger.shortName(task.getTypes().asMemberOf(declared, each).toString()), owner);
            all.putIfAbsent(one.name + (method ? "()" + one.params : ""), one);
        }
        if (isClass) all.put("class", new Member("class", null, "Class", ""));
        return List.copyOf(all.values());
    }
    private static String inputs(ExecutableElement method, ExecutableType as) {
        List<String> all = new ArrayList<>();
        for (int i = 0; i < method.getParameters().size(); i++) { VariableElement p = method.getParameters().get(i); all.add(Debugger.shortName(as.getParameterTypes().get(i).toString()) + " " + p.getSimpleName()); }
        return String.join(", ", all);
    }

    /** What the call around this place takes, or null. */
    public static Call call(Compiler compiler, Map<String, String> sources, String file, int at) {
        int open = openBracket(sources.get(file), at);
        if (open < 0) return null;
        JavacTask task = CodeIndex.task(compiler, sources);
        List<String> forms = new ArrayList<>();
        try {
            CompilationUnitTree unit = unitOf(task, file);
            task.analyze();
            Trees trees = Trees.instance(task);
            new TreePathScanner<Void, Void>() {
                @Override public Void visitErroneous(ErroneousTree tree, Void none) { return scan(tree.getErrorTrees(), none); } // a line that was only begun
                void look(TreePath of, Tree select) {
                    if (select == null || skipSpace(sources.get(file), (int) trees.getSourcePositions().getEndPosition(unit, select)) != open) return;
                    Element method = trees.getElement(of);
                    if (!(method instanceof ExecutableElement)) return;
                    for (Element each : task.getElements().getAllMembers((TypeElement) method.getEnclosingElement())) if (each.getKind() == method.getKind() && each.getSimpleName().equals(method.getSimpleName())) forms.add(((ExecutableElement) each).getParameters().stream().map(p -> Debugger.shortName(p.asType().toString()) + " " + p.getSimpleName()).collect(Collectors.joining(", ")));
                }
                @Override public Void visitMethodInvocation(MethodInvocationTree tree, Void none) { look(new TreePath(getCurrentPath(), tree.getMethodSelect()), tree.getMethodSelect()); return super.visitMethodInvocation(tree, none); }
                @Override public Void visitNewClass(NewClassTree tree, Void none) { look(getCurrentPath(), tree.getIdentifier()); return super.visitNewClass(tree, none); }
            }.scan(unit, null);
        } catch (IOException | RuntimeException | Error broken) { return null; }
        if (forms.isEmpty()) return null;
        int input = 0, depth = 0;
        for (int i = open + 1; i < at; i++) { char c = sources.get(file).charAt(i); if (c == '(' || c == '[' || c == '{') depth++; else if (c == ')' || c == ']' || c == '}') depth--; else if (c == ',' && depth == 0) input++; }
        return new Call(forms.stream().distinct().toList(), input);
    }
    private static int skipSpace(String code, int at) { while (at >= 0 && at < code.length() && Character.isWhitespace(code.charAt(at))) at++; return at; }
    private static int openBracket(String code, int at) {
        int depth = 0;
        for (int i = at - 1; i >= 0; i--) {
            char c = code.charAt(i);
            if (c == ')') depth++;
            else if (c == '(' && depth-- == 0) return i;
            else if (c == ';' || c == '{' || c == '}') return -1;
        }
        return -1;
    }
}
