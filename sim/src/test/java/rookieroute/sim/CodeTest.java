package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Finding, renaming and completing, which use Java's own compiler. */
class CodeTest {
    private static final String TEAM = "org/firstinspires/ftc/teamcode/";
    private static final Map<String, String> CODE = new LinkedHashMap<>(Map.of(
            TEAM + "Drive.java", """
                    package org.firstinspires.ftc.teamcode;
                    import com.qualcomm.robotcore.eventloop.opmode.*;
                    import org.firstinspires.ftc.teamcode.parts.Lift;
                    @TeleOp public class Drive extends LinearOpMode {
                        double speed = 0.5; // speed
                        @Override public void runOpMode() {
                            Lift lift = new Lift(3);
                            double speed = lift.half(this.speed);
                            lift.raise(speed);
                            telemetry.addData("speed", lift.names.get(0));
                            waitForStart();
                        }
                    }
                    """,
            TEAM + "parts/Lift.java", """
                    package org.firstinspires.ftc.teamcode.parts;
                    import java.util.*;
                    public class Lift extends Part {
                        public final List<String> names = new ArrayList<>();
                        public Lift(int size) {}
                        public double half(double x) { return x / 2; }
                        @Override public void raise(double power) {}
                    }
                    """,
            TEAM + "parts/Part.java", "package org.firstinspires.ftc.teamcode.parts;\npublic abstract class Part { public abstract void raise(double power); }\n"));
    private final Compiler compiler = new Compiler();
    private final CodeIndex index = CodeIndex.of(compiler, CODE);

    private CodeIndex.Declaration at(String file, String text, int shift) { return index.at(TEAM + file, CODE.get(TEAM + file).indexOf(text) + shift); }
    private Map<String, String> renamed(CodeIndex.Declaration d, String name) {
        CodeIndex.Renaming r = index.rename(compiler, d, name);
        assertEquals("", r.problem());
        Map<String, String> next = new LinkedHashMap<>(CODE);
        r.edits().forEach((file, edits) -> next.put(file, CodeIndex.apply(CODE.get(file), edits)));
        if (r.file() != null) next.put(r.file().replace(d.name() + ".java", name + ".java"), next.remove(r.file()));
        assertTrue(compiler.compile(next).ok(), () -> compiler.compile(next).problems().toString());
        return next;
    }

    @Test void packagesCompile() {
        Compiler.Result r = compiler.compile(CODE);
        assertTrue(r.ok(), r.problems().toString());
        assertEquals(TEAM + "Drive.java", r.opModes().get(0).file());
        assertEquals("org.firstinspires.ftc.teamcode.Drive", r.opModes().get(0).className());
    }
    @Test void aRenameChangesEveryUseAndNothingElse() {
        String drive = renamed(at("Drive.java", "double speed = lift", 7), "fast").get(TEAM + "Drive.java");
        assertTrue(drive.contains("double fast = lift.half(this.speed);") && drive.contains("lift.raise(fast);") && drive.contains("double speed = 0.5; // speed") && drive.contains("\"speed\""));
    }
    @Test void aClassIsRenamedWithItsConstructorAndImports() {
        Map<String, String> next = renamed(at("Drive.java", "Lift lift", 0), "Elevator");
        assertTrue(next.get(TEAM + "Drive.java").contains("parts.Elevator;") && next.get(TEAM + "Drive.java").contains("Elevator lift = new Elevator(3)"));
        assertTrue(next.get(TEAM + "parts/Elevator.java").contains("class Elevator extends Part") && next.get(TEAM + "parts/Elevator.java").contains("public Elevator(int size)"));
    }
    @Test void overridingMethodsAreRenamedTogether() { assertTrue(renamed(at("Drive.java", "raise", 1), "lift").get(TEAM + "parts/Part.java").contains("void lift(double power)")); }
    @Test void namesOfTheLibraryStay() { assertTrue(index.rename(compiler, at("Drive.java", "runOpMode", 0), "go").problem().contains("LinearOpMode")); }
    @Test void aNameThatIsTakenIsRefused() { assertFalse(index.rename(compiler, at("Drive.java", "lift = new", 0), "speed").problem().isEmpty()); assertFalse(index.rename(compiler, at("Drive.java", "lift = new", 0), "class").problem().isEmpty()); }
    @Test void usesAreFound() {
        assertEquals(3, index.places(at("parts/Part.java", "raise", 0)).size());
        assertEquals("com.qualcomm.robotcore.eventloop.opmode.LinearOpMode#waitForStart", index.libraryAt(TEAM + "Drive.java", CODE.get(TEAM + "Drive.java").indexOf("waitForStart")));
    }

    private List<String> members(String typed) {
        String file = TEAM + "Drive.java", code = CODE.get(file).replace("waitForStart();", typed);
        Map<String, String> all = new LinkedHashMap<>(CODE);
        all.put(file, code.replace("|", ""));
        int at = code.indexOf('|'), from = at;
        while (Character.isJavaIdentifierPart(code.charAt(from - 1))) from--;
        return Completion.members(compiler, all, file, from, at).stream().map(m -> m.params() == null ? m.name() : m.name() + "(" + m.params() + ") " + m.type()).toList();
    }
    @Test void membersComeFromTheExactType() {
        assertTrue(members("lift.|").containsAll(List.of("names", "half(double x) double", "raise(double power) void")));
        assertTrue(members("lift.names.get(0).le|").contains("length() int"));
        assertTrue(members("if (lift.names.| > 2) {}").contains("size() int"));
        assertTrue(members("new com.pedropathing.math.Pose(1, 2, 3).|").contains("heading() double"));
        assertTrue(members("com.qualcomm.robotcore.hardware.DcMotor.Direction.|").contains("REVERSE"));
        assertEquals(List.of(), members("nothing.|"));
    }
    @Test void aCallSaysWhatItTakes() {
        String file = TEAM + "Drive.java";
        int at = CODE.get(file).indexOf("lift.raise(") + 11;
        assertEquals(new Completion.Call(List.of("double power"), 0), Completion.call(compiler, CODE, file, at));
    }
    @Test void importsAreTidied() {
        assertEquals("package a;\n\nimport b.B;\nimport z.Z;\nclass A { Z z; B b; }", CodeIndex.tidyImports("package a;\n\nimport z.Z;\nimport b.B;\nimport c.Unused;\nclass A { Z z; B b; }"));
    }
}
