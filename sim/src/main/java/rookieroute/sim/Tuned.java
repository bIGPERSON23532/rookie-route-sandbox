package rookieroute.sim;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Changes the public static values of an @Config class, by name and as text. */
public final class Tuned {
    private Tuned() {}
    /** A value that can be tuned: its full name, its kind, what it is now, and what it can be if it is an enum. */
    public record Value(String name, String type, String text, List<String> options) {}

    /** Every public static value of the @Config classes that isn't final, in the order of the code. */
    static List<Value> find(ClassLoader loader, Collection<String> classes) {
        List<Value> found = new ArrayList<>();
        for (String name : classes) {
            try {
                Class<?> type = Class.forName(name, false, loader);
                if (!type.isAnnotationPresent(com.acmerobotics.dashboard.config.Config.class)) continue;
                for (Field field : type.getDeclaredFields()) {
                    int is = field.getModifiers();
                    Class<?> kind = field.getType();
                    if (!Modifier.isPublic(is) || !Modifier.isStatic(is) || Modifier.isFinal(is) || !(kind.isEnum() || kind == String.class || kind.isPrimitive() && kind != char.class && kind != byte.class && kind != short.class)) continue;
                    field.setAccessible(true);
                    found.add(new Value(name + "." + field.getName(), kind.isEnum() ? "enum" : kind.getSimpleName(), kind.isEnum() && field.get(null) != null ? ((Enum<?>) field.get(null)).name() : String.valueOf(field.get(null)), kind.isEnum() ? java.util.Arrays.stream(kind.getEnumConstants()).map(c -> ((Enum<?>) c).name()).toList() : List.of()));
                }
            } catch (ReflectiveOperationException | LinkageError broken) { /* running the program will say what is wrong */ }
        }
        return found;
    }


    /** The name is a class and a field, such as org.firstinspires.ftc.teamcode.Tuning.kP. Inner classes have a $. */
    static void set(ClassLoader loader, String name, String text) throws ReflectiveOperationException {
        int dot = name.lastIndexOf('.');
        Field field = Class.forName(name.substring(0, dot), true, loader).getDeclaredField(name.substring(dot + 1));
        if (!Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) return;
        field.setAccessible(true);
        Object value = read(field.getType(), text);
        if (value != null) field.set(null, value);
    }

    /** Null if this kind of value can't be tuned. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object read(Class<?> type, String text) {
        if (type == double.class) return Double.parseDouble(text);
        if (type == int.class) return (int) Math.round(Double.parseDouble(text));
        if (type == long.class) return Math.round(Double.parseDouble(text));
        if (type == float.class) return Float.parseFloat(text);
        if (type == boolean.class) return Boolean.parseBoolean(text);
        if (type == String.class) return text;
        if (type.isEnum()) return Enum.valueOf((Class<? extends Enum>) type, text);
        return null;
    }
}
