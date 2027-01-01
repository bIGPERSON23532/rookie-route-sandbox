import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Writes the placeholders in ftc-sim: classes of the real SDK that FIRST's samples use and the simulator doesn't have, so
 * that code using them compiles and then says what is missing when it runs. The names and signatures come from the SDK's
 * own class files. A class someone wrote by hand is never touched.
 *
 * java tools/Placeholders.java [folder with the real SDK's jars]      writes them again
 *
 * The folder needs the classes.jar of RobotCore, Hardware, Vision, FtcCommon and EasyOpenCV, the OpenCV one, and Android's
 * android.jar, under any names. When a class gets a real version, delete its placeholder and run this again.
 */
public final class Placeholders {
    private static final Path SOURCES = Path.of("ftc-sim/src"), SAMPLES = Path.of("ftc-sim/samples");
    private static final String MARK = "Made by tools/Placeholders.java.";

    private final Elements elements;
    private final Types types;
    private final Trees trees;
    private final Set<String> byHand;
    /** What the samples name. See isWhole() for which members are kept. */
    private final Set<Element> used = new LinkedHashSet<>();
    private final Set<TypeElement> wanted = new LinkedHashSet<>();

    private Placeholders(JavacTask task, Set<String> byHand) {
        elements = task.getElements();
        types = task.getTypes();
        trees = Trees.instance(task);
        this.byHand = byHand;
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) throw new IllegalArgumentException("Give the folder with the real SDK's jars");
        List<Path> old = new ArrayList<>();
        Set<String> byHand = new TreeSet<>();
        for (Path file : javaFiles(SOURCES)) {
            if (Files.readString(file).contains(MARK)) old.add(file);
            else byHand.add(SOURCES.relativize(file).toString().replace(File.separatorChar, '.').replaceAll("\\.java$", ""));
        }
        String classPath;
        try (Stream<Path> jars = Files.list(Path.of(args[0]))) { classPath = jars.map(Path::toString).collect(Collectors.joining(File.pathSeparator)); }
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager files = javac.getStandardFileManager(null, Locale.ENGLISH, null);
        Iterable<? extends JavaFileObject> sources = files.getJavaFileObjectsFromPaths(javaFiles(SAMPLES));
        JavacTask task = (JavacTask) javac.getTask(null, files, null, List.of("--release", "8", "-proc:none", "-Xlint:none", "-cp", classPath), null, sources);
        Iterable<? extends CompilationUnitTree> units = task.parse();
        task.analyze();
        Placeholders made = new Placeholders(task, byHand);
        for (CompilationUnitTree unit : units) made.collect(unit);
        made.follow();
        for (String problem : made.missingByHand()) System.out.println("Missing in a class written by hand: " + problem);
        for (Path file : old) Files.delete(file);
        int count = 0;
        for (TypeElement type : made.wanted) {
            if (type.getNestingKind().isNested()) continue;
            Path file = SOURCES.resolve(type.getQualifiedName().toString().replace('.', '/') + ".java");
            Files.createDirectories(file.getParent());
            Files.writeString(file, made.file(type));
            count++;
        }
        System.out.println("Wrote " + count + " placeholders");
    }

    private static List<Path> javaFiles(Path folder) throws IOException {
        try (Stream<Path> all = Files.walk(folder)) { return all.filter(f -> f.toString().endsWith(".java")).sorted().toList(); }
    }

    private static boolean isOurs(TypeElement type) {
        String name = type.getQualifiedName().toString();
        return name.startsWith("com.qualcomm.") || name.startsWith("org.firstinspires.");
    }

    private static boolean isOutside(TypeElement type) { String name = type.getQualifiedName().toString(); return name.contains(".") && !name.startsWith("java"); }

    /** Whether to keep every member. The SDK's own inner workings get only the ones the samples use. */
    private static boolean isWhole(TypeElement type) { return isOurs(type) && !type.getQualifiedName().toString().contains(".internal."); }

    private static TypeElement outermost(TypeElement type) {
        Element at = type;
        while (at.getEnclosingElement() instanceof TypeElement outer) at = outer;
        return (TypeElement) at;
    }

    private boolean isByHand(TypeElement type) { return byHand.contains(outermost(type).getQualifiedName().toString()); }

    private void collect(CompilationUnitTree unit) {
        Set<Element> own = new LinkedHashSet<>();
        new TreePathScanner<Void, Void>() {
            @Override public Void visitClass(ClassTree node, Void nothing) { own.add(trees.getElement(getCurrentPath())); return super.visitClass(node, null); }
        }.scan(unit, null);
        new TreePathScanner<Void, Void>() {
            @Override public Void scan(Tree tree, Void nothing) {
                if (tree != null) {
                    TreePath parent = getCurrentPath();
                    Element element = parent == null ? null : trees.getElement(new TreePath(parent, tree));
                    if (element != null) use(element);
                }
                return super.scan(tree, null);
            }
        }.scan(unit, null);
        used.removeIf(e -> e instanceof TypeElement t ? own.contains(outermost(t)) : own.contains(outermost((TypeElement) e.getEnclosingElement())));
    }

    private void use(Element element) {
        if (element instanceof TypeElement type) { if (isOutside(type)) used.add(type); return; }
        if (!(element.getEnclosingElement() instanceof TypeElement owner) || !isOutside(owner)) return;
        used.add(element);
        used.add(owner);
    }

    /** Adds the types that the used ones can't do without. */
    private void follow() {
        List<TypeElement> next = new ArrayList<>();
        for (Element element : used) {
            if (element instanceof TypeElement type) next.add(type);
            else next.addAll(typesIn(element));
        }
        while (!next.isEmpty()) {
            TypeElement type = next.remove(next.size() - 1);
            if (!isOutside(type) || isByHand(type) || !isVisible(type) || !wanted.add(type)) continue;
            if (type.getNestingKind().isNested()) next.add((TypeElement) type.getEnclosingElement());
            if (isWhole(type)) for (TypeElement nested : ElementFilter.typesIn(type.getEnclosedElements())) next.add(nested);
            if (isOurs(type)) for (TypeMirror parent : types.directSupertypes(type.asType())) next.addAll(typesIn(parent));
        }
    }

    private static boolean isVisible(Element element) {
        for (Element at = element; at instanceof TypeElement; at = at.getEnclosingElement()) if (!at.getModifiers().contains(Modifier.PUBLIC)) return false;
        return true;
    }

    private List<TypeElement> typesIn(Element element) {
        List<TypeElement> found = new ArrayList<>();
        if (element instanceof ExecutableElement method) {
            found.addAll(typesIn(method.getReturnType()));
            for (VariableElement parameter : method.getParameters()) found.addAll(typesIn(parameter.asType()));
            for (TypeMirror thrown : method.getThrownTypes()) found.addAll(typesIn(thrown));
            for (TypeParameterElement parameter : method.getTypeParameters()) for (TypeMirror bound : parameter.getBounds()) found.addAll(typesIn(bound));
        } else found.addAll(typesIn(element.asType()));
        return found;
    }

    private List<TypeElement> typesIn(TypeMirror type) {
        List<TypeElement> found = new ArrayList<>();
        if (type instanceof ArrayType array) found.addAll(typesIn(array.getComponentType()));
        else if (type instanceof WildcardType wild) {
            if (wild.getExtendsBound() != null) found.addAll(typesIn(wild.getExtendsBound()));
            if (wild.getSuperBound() != null) found.addAll(typesIn(wild.getSuperBound()));
        } else if (type.getKind() == TypeKind.DECLARED || type.getKind() == TypeKind.ERROR) { // ERROR: from a library that isn't in the folder
            found.add((TypeElement) ((DeclaredType) type).asElement());
            for (TypeMirror argument : ((DeclaredType) type).getTypeArguments()) found.addAll(typesIn(argument));
        }
        return found;
    }

    /** Whether every type is one that exists in the simulator, or will. */
    private boolean exist(List<TypeElement> all) { return all.stream().allMatch(t -> !isOutside(t) || wanted.contains(t) || isByHand(t) && existsByHand(t)); }

    private boolean existsByHand(TypeElement type) {
        if (!type.getNestingKind().isNested()) return true;
        return source(type).matches("(?s).*\\b(class|interface|enum) " + type.getSimpleName() + "\\b.*");
    }

    private String source(TypeElement type) {
        try {
            return Files.readString(SOURCES.resolve(outermost(type).getQualifiedName().toString().replace('.', '/') + ".java"));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private List<String> missingByHand() {
        Set<String> missing = new TreeSet<>();
        for (Element element : used) {
            TypeElement owner = element instanceof TypeElement type ? type : (TypeElement) element.getEnclosingElement();
            if (!isByHand(owner) || element.getKind() == ElementKind.CONSTRUCTOR) continue;
            if (!source(owner).matches("(?s).*\\b" + element.getSimpleName() + "\\b.*")) missing.add(owner.getQualifiedName() + "  " + element);
        }
        return new ArrayList<>(missing);
    }

    private String file(TypeElement type) {
        StringBuilder out = new StringBuilder();
        out.append("package ").append(elements.getPackageOf(type).getQualifiedName()).append(";\n\n");
        out.append("import ftcsim.NotInSimulatorException;\nimport ftcsim.Placeholder;\n\n");
        out.append("/** Not in the simulator yet. Here so that code naming it compiles. ").append(MARK).append(" */\n");
        write(type, "", out);
        return out.toString();
    }

    private static boolean isInherited(ExecutableElement method) {
        String name = method.getSimpleName().toString();
        return method.getParameters().isEmpty() && (name.equals("toString") || name.equals("hashCode")) || name.equals("equals") && method.getParameters().size() == 1;
    }

    private boolean keeps(TypeElement owner, Element member) {
        if (!member.getModifiers().contains(Modifier.PUBLIC) && !member.getModifiers().contains(Modifier.PROTECTED)) return false;
        return used.contains(member) || isWhole(owner) && exist(typesIn(member));
    }

    private void write(TypeElement type, String in, StringBuilder out) {
        boolean isInterface = type.getKind().isInterface(), isEnum = type.getKind() == ElementKind.ENUM, isAnnotation = type.getKind() == ElementKind.ANNOTATION_TYPE;
        String name = type.getSimpleName().toString(), more = in + "    ";
        if (!type.getNestingKind().isNested()) out.append("@Placeholder\n");
        out.append(in).append("public ");
        if (!isInterface && !isEnum && type.getModifiers().contains(Modifier.STATIC)) out.append("static ");
        if (!isInterface && !isEnum && type.getModifiers().contains(Modifier.ABSTRACT)) out.append("abstract ");
        out.append(isAnnotation ? "@interface " : isInterface ? "interface " : isEnum ? "enum " : "class ").append(name).append(parameters(type.getTypeParameters()));
        TypeMirror parent = type.getSuperclass();
        // A class in between that isn't needed is skipped.
        while (parent.getKind() == TypeKind.DECLARED && !exist(typesIn(parent))) parent = ((TypeElement) types.asElement(parent)).getSuperclass();
        boolean hasParent = !isInterface && !isEnum && parent.getKind() == TypeKind.DECLARED && !parent.toString().equals("java.lang.Object");
        if (hasParent) out.append(" extends ").append(parent);
        List<String> parents = type.getInterfaces().stream().filter(i -> exist(typesIn(i))).map(TypeMirror::toString).toList();
        if (!parents.isEmpty() && !isAnnotation) out.append(isInterface ? " extends " : " implements ").append(String.join(", ", parents));
        out.append(" {\n");
        if (isEnum) out.append(more).append(type.getEnclosedElements().stream().filter(e -> e.getKind() == ElementKind.ENUM_CONSTANT).map(e -> e.getSimpleName().toString()).collect(Collectors.joining(", "))).append(";\n");
        List<VariableElement> finals = new ArrayList<>();
        for (VariableElement field : ElementFilter.fieldsIn(type.getEnclosedElements())) {
            if (field.getKind() == ElementKind.ENUM_CONSTANT || !keeps(type, field)) continue;
            Set<Modifier> is = field.getModifiers();
            if (isEnum && !is.contains(Modifier.STATIC)) continue; // its value would be wrong
            boolean constant = is.contains(Modifier.STATIC) && is.contains(Modifier.FINAL);
            if (!constant && is.contains(Modifier.FINAL)) finals.add(field);
            out.append(more).append(modifiers(is, isInterface)).append(field.asType()).append(' ').append(field.getSimpleName());
            if (constant) out.append(" = ").append(field.getConstantValue() != null ? elements.getConstantExpression(field.getConstantValue()) : nothing(field.asType()));
            out.append(";\n");
        }
        if (!isInterface && !isEnum) {
            boolean marked = hasParent && wanted.contains((TypeElement) types.asElement(parent));
            String up = marked ? "super((Placeholder) null); " : "";
            // For the placeholders that extend this one. It makes nothing.
            out.append(more).append("protected ").append(name).append("(Placeholder none) { ").append(up);
            for (VariableElement field : finals) out.append(field.getSimpleName()).append(" = ").append(nothing(field.asType())).append("; ");
            out.append("}\n");
            for (ExecutableElement made : ElementFilter.constructorsIn(type.getEnclosedElements())) {
                if (keeps(type, made)) out.append(more).append(access(made)).append(name).append(arguments(made)).append(" { ").append(up).append(missing(type, "")).append(" }\n");
            }
        }
        for (ExecutableElement method : ElementFilter.methodsIn(type.getEnclosedElements())) {
            if (!keeps(type, method) || isInherited(method) || method.getModifiers().contains(Modifier.NATIVE) && !used.contains(method)) continue;
            String own = method.getSimpleName().toString();
            if (isEnum && (own.equals("values") || own.equals("valueOf") && method.getParameters().size() == 1)) continue;
            boolean isStatic = method.getModifiers().contains(Modifier.STATIC), isAbstract = method.getModifiers().contains(Modifier.ABSTRACT) && !isEnum && (isInterface || isWhole(type)); // those with only some of their members can't be extended anyway
            out.append(more).append(isInterface ? "" : access(method)).append(isStatic ? "static " : isInterface && !isAbstract ? "default " : "").append(!isInterface && isAbstract ? "abstract " : "");
            String own2 = parameters(method.getTypeParameters());
            out.append(own2).append(own2.isEmpty() ? "" : " ").append(method.getReturnType()).append(' ').append(own).append(arguments(method));
            if (isAnnotation) out.append(method.getDefaultValue() == null ? "" : " default " + method.getDefaultValue()).append(";\n");
            else out.append(isAbstract ? ";" : " { " + missing(type, "." + own + "()") + " }").append("\n");
        }
        for (TypeElement nested : ElementFilter.typesIn(type.getEnclosedElements())) if (wanted.contains(nested)) write(nested, more, out);
        out.append(in).append("}\n");
    }

    private static String missing(TypeElement type, String member) {
        Element outer = type.getEnclosingElement();
        String name = (outer instanceof TypeElement o ? o.getSimpleName() + "." : "") + type.getSimpleName();
        return "throw new NotInSimulatorException(\"" + name + member + "\");";
    }

    private static String nothing(TypeMirror type) { return type.getKind() == TypeKind.BOOLEAN ? "false" : type.getKind() == TypeKind.CHAR ? "'\\0'" : type.getKind().isPrimitive() ? "0" : "null"; }

    private static String access(Element member) { return member.getModifiers().contains(Modifier.PUBLIC) ? "public " : "protected "; }

    private static String modifiers(Set<Modifier> all, boolean isInterface) {
        return isInterface ? "" : all.stream().filter(m -> m != Modifier.TRANSIENT).map(m -> m + " ").collect(Collectors.joining());
    }

    private static String parameters(List<? extends TypeParameterElement> all) {
        if (all.isEmpty()) return "";
        return "<" + all.stream().map(p -> {
            String bounds = p.getBounds().stream().map(TypeMirror::toString).filter(b -> !b.equals("java.lang.Object")).collect(Collectors.joining(" & "));
            return p.getSimpleName() + (bounds.isEmpty() ? "" : " extends " + bounds);
        }).collect(Collectors.joining(", ")) + ">";
    }

    private static String arguments(ExecutableElement method) {
        List<String> all = new ArrayList<>();
        List<? extends VariableElement> parameters = method.getParameters();
        for (int i = 0; i < parameters.size(); i++) {
            String type = parameters.get(i).asType().toString();
            if (method.isVarArgs() && i == parameters.size() - 1) type = type.replaceAll("\\[\\]$", "...");
            all.add(type + " " + parameters.get(i).getSimpleName());
        }
        String thrown = method.getThrownTypes().stream().map(TypeMirror::toString).collect(Collectors.joining(", "));
        return "(" + String.join(", ", all) + ")" + (thrown.isEmpty() ? "" : " throws " + thrown);
    }
}
