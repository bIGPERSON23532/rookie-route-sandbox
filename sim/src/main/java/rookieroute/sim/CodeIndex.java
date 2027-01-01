package rookieroute.sim;

import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

/**
 * Every name in a project and what it means, from Java's own compiler. Finding and renaming know exactly which names belong
 * together. Made from files that may still have mistakes: what can't be understood is just not in it.
 */
public final class CodeIndex {
    /** A class, method, field or variable. at is where its name starts, and owner the one it is in, or -1. */
    public record Declaration(int number, ElementKind kind, String name, String file, int at, int from, int to, String type, int owner) {
        public boolean isType() { return kind.isClass() || kind.isInterface(); }
    }
    public record Place(String file, int at, int length) {}
    /** A place where a name is used. The library's full name is set if it isn't the project's, such as com.qualcomm.robotcore.hardware.DcMotor#setPower. */
    private record Use(String file, int at, int length, int number, String library) {}
    public record Edit(int from, int to, String text) {}
    /** What renaming changes, or why it can't be done. file is the one that gets the new name of its class, or null. */
    public record Renaming(Map<String, List<Edit>> edits, String file, String problem) {
        private Renaming(String problem) { this(Map.of(), null, problem); }
    }

    private final Map<String, String> sources;
    private final List<Declaration> declarations = new ArrayList<>();
    private final List<Use> uses = new ArrayList<>();
    /** Methods that go by the same name because one overrides the other, and ones that override a method of the library. */
    private final Map<Integer, Set<Integer>> together = new HashMap<>();
    private final Map<Integer, String> fixed = new HashMap<>();

    private CodeIndex(Map<String, String> sources) { this.sources = sources; }

    static JavacTask task(Compiler compiler, Map<String, String> sources) {
        List<Compiler.Source> units = new ArrayList<>();
        sources.forEach((file, text) -> units.add(new Compiler.Source(file, text)));
        return (JavacTask) compiler.javac.getTask(null, compiler.files, d -> {}, List.of("-proc:none", "--release", "8", "-Xlint:none", "--should-stop=ifError=FLOW"), null, units);
    }

    /** Uses the compiler, so call it from the compiler's thread. */
    public static CodeIndex of(Compiler compiler, Map<String, String> sources) {
        CodeIndex index = new CodeIndex(new TreeMap<>(sources)); // always in the same order, so two can be compared
        JavacTask task = task(compiler, index.sources);
        try {
            List<CompilationUnitTree> units = new ArrayList<>();
            for (CompilationUnitTree each : task.parse()) units.add(each);
            task.analyze();
            index.new Reader(task).read(units);
        } catch (IOException | RuntimeException | Error broken) { /* half-typed code can confuse it: what was found so far stays */ }
        return index;
    }

    private final class Reader {
        final Trees trees;
        final JavacTask task;
        final SourcePositions positions;
        final Map<Element, Integer> numbers = new IdentityHashMap<>();
        CompilationUnitTree unit;
        String file, source;

        Reader(JavacTask task) { this.task = task; trees = Trees.instance(task); positions = trees.getSourcePositions(); }

        void read(List<CompilationUnitTree> units) {
            for (CompilationUnitTree each : units) { enter(each); new Declared().scan(each, null); }
            numbers.forEach((element, number) -> { if (element.getKind() == ElementKind.METHOD) overrides((ExecutableElement) element, number, (TypeElement) element.getEnclosingElement(), (TypeElement) element.getEnclosingElement()); });
            for (CompilationUnitTree each : units) { enter(each); new Used().scan(each, null); }
        }
        void enter(CompilationUnitTree each) { unit = each; file = Compiler.fileOf(each.getSourceFile()); source = sources.get(file); }
        int start(Tree tree) { return tree == null ? -1 : (int) positions.getStartPosition(unit, tree); }
        int end(Tree tree) { return tree == null ? -1 : (int) positions.getEndPosition(unit, tree); }

        void overrides(ExecutableElement method, int number, TypeElement type, TypeElement at) {
            for (TypeMirror parent : task.getTypes().directSupertypes(at.asType())) {
                if (parent.getKind() != TypeKind.DECLARED) continue;
                TypeElement above = (TypeElement) ((DeclaredType) parent).asElement();
                for (Element each : above.getEnclosedElements()) {
                    if (each.getKind() != ElementKind.METHOD || !each.getSimpleName().equals(method.getSimpleName()) || !task.getElements().overrides(method, (ExecutableElement) each, type)) continue;
                    Integer own = numbers.get(each);
                    if (own == null) fixed.put(number, nameOf(each));
                    else { together.computeIfAbsent(number, n -> new HashSet<>()).add(own); together.computeIfAbsent(own, n -> new HashSet<>()).add(number); }
                }
                overrides(method, number, type, above);
            }
        }

        final class Declared extends TreePathScanner<Void, Void> {
            @Override public Void visitClass(ClassTree tree, Void none) {
                String name = tree.getSimpleName().toString();
                if (!name.isEmpty()) declare(tree, name, Math.max(start(tree), end(tree.getModifiers())), true);
                return super.visitClass(tree, none);
            }
            @Override public Void visitMethod(MethodTree tree, Void none) {
                if (end(tree) < 0) return null; // the constructor javac adds
                boolean constructor = tree.getReturnType() == null;
                Element element = trees.getElement(getCurrentPath());
                declare(tree, constructor && element != null ? element.getEnclosingElement().getSimpleName().toString() : tree.getName().toString(), constructor ? Math.max(start(tree), end(tree.getModifiers())) : end(tree.getReturnType()), false);
                return super.visitMethod(tree, none);
            }
            @Override public Void visitVariable(VariableTree tree, Void none) {
                Tree of = tree.getType();
                while (of instanceof ArrayTypeTree a) of = a.getType();
                int type = end(of);
                declare(tree, tree.getName().toString(), type < 0 ? Math.max(start(tree), end(tree.getModifiers())) : type, false);
                return super.visitVariable(tree, none);
            }
            void declare(Tree tree, String name, int from, boolean afterWord) {
                Element element = trees.getElement(getCurrentPath());
                int at = find(source, name, from, afterWord);
                if (element == null || at < 0 || numbers.containsKey(element)) return;
                int number = declarations.size();
                numbers.put(element, number);
                Element owner = element.getEnclosingElement();
                declarations.add(new Declaration(number, element.getKind(), name, file, at, start(tree), end(tree), typeOf(element), numbers.getOrDefault(owner, -1)));
            }
        }

        final class Used extends TreePathScanner<Void, Void> {
            @Override public Void visitIdentifier(IdentifierTree tree, Void none) { use(tree.getName().toString(), start(tree)); return super.visitIdentifier(tree, none); }
            @Override public Void visitMemberSelect(MemberSelectTree tree, Void none) { String name = tree.getIdentifier().toString(); use(name, end(tree) - name.length()); return super.visitMemberSelect(tree, none); }
            @Override public Void visitMemberReference(MemberReferenceTree tree, Void none) { String name = tree.getName().toString(); use(name, end(tree) - name.length()); return super.visitMemberReference(tree, none); }
            void use(String name, int at) {
                if (at < 0 || name.equals("this") || name.equals("super") || !source.startsWith(name, at)) return; // javac made it up
                Element element = trees.getElement(getCurrentPath());
                if (element == null) return;
                Integer own = numbers.get(element);
                uses.add(new Use(file, at, name.length(), own == null ? -1 : own, own == null ? nameOf(element) : null));
            }
        }
    }

    static String typeOf(Element element) {
        if (element instanceof ExecutableElement method) {
            String inputs = String.join(", ", method.getParameters().stream().map(p -> Debugger.shortName(p.asType().toString()) + " " + p.getSimpleName()).toList());
            return "(" + inputs + ")" + (method.getKind() == ElementKind.CONSTRUCTOR ? "" : " " + Debugger.shortName(method.getReturnType().toString()));
        }
        return Debugger.shortName(element.asType().toString());
    }
    private static String nameOf(Element element) {
        if (element instanceof TypeElement type) return type.getQualifiedName().toString();
        return element.getEnclosingElement() instanceof TypeElement owner ? owner.getQualifiedName() + "#" + element.getSimpleName() : String.valueOf(element);
    }

    /** The first place from here on where this word stands on its own, outside comments and texts. For a class, after the word "class" or its like. */
    private static int find(String source, String name, int from, boolean afterWord) {
        for (int i = Math.max(0, from); i < source.length(); i++) {
            char c = source.charAt(i);
            if (source.startsWith("//", i)) { i = source.indexOf('\n', i); if (i < 0) return -1; }
            else if (source.startsWith("/*", i)) { i = source.indexOf("*/", i) + 1; if (i < 1) return -1; }
            else if (Character.isJavaIdentifierStart(c)) {
                int to = i + 1;
                while (to < source.length() && Character.isJavaIdentifierPart(source.charAt(to))) to++;
                String word = source.substring(i, to);
                if (afterWord) afterWord = !(word.equals("class") || word.equals("interface") || word.equals("enum"));
                else if (word.equals(name)) return i;
                i = to - 1;
            }
        }
        return -1;
    }

    /* ---- Asking ---- */

    public Map<String, String> sources() { return sources; }
    public List<Declaration> declarations() { return declarations; }

    /** What the name at this place belongs to, or null. */
    public Declaration at(String file, int at) {
        for (Declaration d : declarations) if (d.file.equals(file) && at >= d.at && at <= d.at + d.name.length()) return d.kind == ElementKind.CONSTRUCTOR ? declarations.get(d.owner) : d;
        for (Use u : uses) if (u.file.equals(file) && at >= u.at && at <= u.at + u.length && u.number >= 0) return declarations.get(u.number);
        return null;
    }
    /** The library's full name for what is at this place, or null. */
    public String libraryAt(String file, int at) {
        for (Use u : uses) if (u.file.equals(file) && at >= u.at && at <= u.at + u.length && u.number < 0) return u.library;
        return null;
    }

    private Set<Integer> group(Declaration d) {
        Set<Integer> all = new HashSet<>();
        Deque<Integer> next = new ArrayDeque<>(List.of(d.number));
        while (!next.isEmpty()) {
            int n = next.poll();
            if (!all.add(n)) continue;
            next.addAll(together.getOrDefault(n, Set.of()));
            if (declarations.get(n).isType()) for (Declaration c : declarations) if (c.kind == ElementKind.CONSTRUCTOR && c.owner == n) next.add(c.number);
        }
        return all;
    }

    /** Every place with this name that means the same thing, where it is made first. */
    public List<Place> places(Declaration d) {
        Set<Integer> group = group(d);
        List<Place> made = new ArrayList<>(), used = new ArrayList<>();
        for (int n : group) { Declaration one = declarations.get(n); if (one.name.equals(d.name)) made.add(new Place(one.file, one.at, one.name.length())); }
        for (Use u : uses) if (group.contains(u.number) && sources.get(u.file).startsWith(d.name, u.at)) used.add(new Place(u.file, u.at, u.length));
        Comparator<Place> order = Comparator.comparing(Place::file).thenComparing(Place::at);
        made.sort(order);
        used.sort(order);
        made.addAll(used);
        return made.stream().distinct().toList();
    }

    /** Whether nothing uses this private thing or variable. */
    public boolean isUnused(Declaration d) { return places(d).size() == 1; }

    /** Changes a name everywhere it means this thing. The result is compiled and compared first, so it never means something else afterwards. */
    public Renaming rename(Compiler compiler, Declaration d, String name) {
        if (!name.matches("[A-Za-z_$][\\w$]*") || javax.lang.model.SourceVersion.isKeyword(name)) return new Renaming("Java can't use this as a name");
        if (name.equals(d.name)) return new Renaming("");
        for (int n : group(d)) if (fixed.containsKey(n)) return new Renaming("This name comes from " + fixed.get(n).replaceAll(".*\\.(\\w+)#.*", "$1") + ", so it has to stay");
        Map<String, List<Edit>> edits = new TreeMap<>();
        for (Place p : places(d)) edits.computeIfAbsent(p.file, f -> new ArrayList<>()).add(new Edit(p.at, p.at + p.length, name));
        Map<String, String> next = new HashMap<>(sources);
        edits.forEach((file, list) -> next.put(file, apply(sources.get(file), list)));
        CodeIndex after = of(compiler, next);
        if (!means().equals(after.means())) return new Renaming("\"" + name + "\" is already used here");
        Declaration top = d.isType() && d.owner < 0 && d.file.endsWith("/" + d.name + ".java") || d.isType() && d.owner < 0 && d.file.equals(d.name + ".java") ? d : null;
        return new Renaming(edits, top == null ? null : d.file, "");
    }
    /** What every name in the code belongs to, in order. */
    private List<String> means() {
        List<String> all = new ArrayList<>();
        for (Declaration d : declarations) all.add(d.file + " " + d.kind + " " + d.owner);
        for (Use u : uses) all.add(u.file + " " + (u.number < 0 ? u.library : u.number));
        return all;
    }

    public static String apply(String text, List<Edit> edits) {
        StringBuilder next = new StringBuilder(text);
        edits.stream().sorted(Comparator.comparingInt(Edit::from).reversed()).forEach(e -> next.replace(e.from, e.to, e.text));
        return next.toString();
    }

    /* ---- Imports ---- */

    private static final java.util.regex.Pattern IMPORT = java.util.regex.Pattern.compile("(?m)^[ \\t]*import\\s+(static\\s+)?([\\w.]+)(\\.\\*)?\\s*;[ \\t]*\\n?");
    /** The lines that import something this file doesn't use. */
    public static List<Edit> unusedImports(String code) {
        List<Edit> unused = new ArrayList<>();
        var m = IMPORT.matcher(code);
        String rest = code.replaceAll("(?m)^[ \\t]*import\\s[^;]*;", "");
        while (m.find()) {
            String name = m.group(2).substring(m.group(2).lastIndexOf('.') + 1);
            if (m.group(3) == null && !java.util.regex.Pattern.compile("\\b" + name + "\\b").matcher(rest).find()) unused.add(new Edit(m.start(), m.end(), ""));
        }
        return unused;
    }
    /** Takes out imports that aren't used, and sorts the others. */
    public static String tidyImports(String code) {
        String left = apply(code, unusedImports(code));
        var m = IMPORT.matcher(left);
        List<String> lines = new ArrayList<>();
        int from = -1, to = -1;
        while (m.find()) { if (from < 0) from = m.start(); to = m.end(); lines.add(m.group().strip()); }
        if (from < 0 || left.substring(from, to).matches("(?s).*(//|/\\*).*")) return left;
        return left.substring(0, from) + String.join("\n", lines.stream().distinct().sorted(Comparator.comparing((String l) -> !l.startsWith("import static")).thenComparing(l -> l)).toList()) + "\n" + left.substring(to);
    }
}
