package rookieroute.app;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rookieroute.app.Projects.Project;
import rookieroute.sim.BlockState;
import rookieroute.sim.Compiler;
import rookieroute.sim.FieldState;
import rookieroute.sim.GoalState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.StarterCode;

class ProjectsTest {
    @TempDir Path folder;
    private Projects projects;

    @BeforeEach void open() { projects = new Projects(folder.resolve("Rookie Route Sandbox")); }

    @Test void everythingComesBackFromDisk() throws IOException {
        Project made = create("Größe 1", "A.java", "class A {} // ü");
        projects.remember(made, new FieldState(new RobotState(1, 2, 0.5, 9, 9, 9, 9, 0.7, 0.4), List.of(new BlockState(1, 2, 3, 1, 0, 0, 0))), new int[] {5, 3, 9});
        Project read = new Projects(folder.resolve("Rookie Route Sandbox")).list().get(0);
        assertEquals("Größe 1", read.name());
        assertEquals("class A {} // ü", projects.files(read).get("A.java"));
        assertEquals(new FieldState(new RobotState(1, 2, 0.5, 0, 0, 0, 0, 0.7, 0.4), List.of(new BlockState(1, 2, 3, 1, 0, 0, 0))), read.field());
        assertArrayEquals(new int[] {5, 3, 9}, read.trail());
    }

    @Test void lastOpenedComesFirst() throws Exception {
        Project a = create("A", "A.java", "a");
        Thread.sleep(5);
        create("B", "B.java", "b");
        Thread.sleep(5);
        projects.markOpened(a);
        assertEquals(List.of("A", "B"), names());
    }

    @Test void foldersMadeByHandWorkAndOthersAreSkipped() throws IOException {
        Path home = Files.createDirectories(folder.resolve("Rookie Route Sandbox"));
        Files.writeString(Files.createDirectory(home.resolve("By hand")).resolve("Mine.java"), "class Mine {}");
        Files.createDirectory(home.resolve("Not a project"));
        Path damaged = Files.createDirectory(home.resolve("Damaged"));
        Files.writeString(damaged.resolve("D.java"), "class D {}");
        Files.writeString(damaged.resolve("project.properties"), "file=..\\\\..\\\\secret.java\nopened=soon\nrobot=x y z\n");
        assertEquals(List.of("By hand", "Damaged"), names());
        assertEquals("D.java", projects.list().get(1).file());
    }

    @Test void badNamesAreRefused() throws IOException {
        Project here = create("Here", "A.java", "a");
        for (String bad : List.of("", "a/b", "..", "what?", "CON", "nul.txt", "here", "x".repeat(41), "dot.")) assertNotNull(projects.problemWith(bad, null), bad);
        for (String good : List.of("My robot 2", "Robot's arm", "Console")) assertNull(projects.problemWith(good, null), good);
        assertNull(projects.problemWith("HERE", here), "changing only the capitals");
        assertThrows(IOException.class, () -> create("Here", "A.java", "other"));
        assertEquals("a", projects.files(here).get("A.java"));
    }

    @Test void renameAndCopyKeepTheCode() throws IOException {
        Project p = create("One", "A.java", "a");
        projects.rename(p, "Two");
        projects.copy(p);
        projects.copy(p);
        assertEquals(List.of("Two", "Two copy", "Two copy 2"), names().stream().sorted().toList());
        assertEquals("a", projects.files(projects.list().get(0)).get("A.java"));
    }

    @Test void theFileIsNamedAfterItsClassButNeverReplacesAnother() throws IOException {
        Project p = create("One", "A.java", "a");
        assertTrue(projects.nameFile(p, "A.java", "B.java"));
        assertEquals("B.java", projects.list().get(0).file());
        Files.writeString(p.folder().resolve("C.java"), "someone else's");
        assertFalse(projects.nameFile(p, "B.java", "C.java"));
        assertEquals("someone else's", Files.readString(p.folder().resolve("C.java")));
        assertEquals("a", projects.files(p).get("B.java"));
    }

    @Test void everyStarterCompilesAndUsesItsOwnRobot() {
        for (StarterCode.Start start : StarterCode.ALL) {
            Compiler.Result result = new Compiler().compile(start.files());
            assertTrue(result.ok() && result.opModes().size() == start.files().keySet().stream().filter(f -> !f.endsWith("Constants.java")).count(), start.title() + " " + result.problems());
        }
    }

    @Test void theRobotAndItsNamesAreKept() throws IOException {
        Project p = projects.create("One", StarterCode.ARM);
        RobotSetup setup = p.setup().rename(p.setup().find("arm_motor"), "lift: ü=1").add(RobotSetup.Type.DISTANCE, RobotSetup.Place.BACK).add(RobotSetup.Type.COLOR, RobotSetup.Place.CLAW);
        setup = setup.rename(setup.find("sensor_distance"), "behind me");
        projects.setSetup(p, setup);
        projects.copy(p);
        for (Project read : projects.list()) {
            assertEquals(setup, read.setup());
            assertEquals(List.of("ArmRobot.java", "StackABlock.java"), List.copyOf(projects.files(read).keySet()));
            assertEquals(8, read.field().blocks().size(), "a robot that never ran stands on a fresh field");
        }
    }

    @Test void theLauncherRobotKeepsItsGoalAndBalls() throws IOException {
        Project p = projects.create("One", StarterCode.LAUNCHER);
        assertEquals(16, p.field().blocks().size());
        assertEquals("left_front_drive", projects.list().get(0).setup().name(projects.list().get(0).setup().find("left_front_drive")));
        FieldState start = p.field();
        projects.remember(p, new FieldState(start.robot(), start.blocks(), new GoalState(-0.5, 3, 7)), new int[0]);
        Project read = projects.list().get(0);
        assertEquals(RobotSetup.Kind.LAUNCHER, read.setup().kind());
        assertEquals(new GoalState(-0.5, 3, 7), read.field().goal());
        assertEquals(16, read.field().blocks().size());
    }

    @Test void projectsFromTheFirstVersionStillOpen() throws IOException {
        Path old = Files.createDirectories(folder.resolve("Rookie Route Sandbox/Old"));
        Files.writeString(old.resolve("TankDrive.java"), "class TankDrive {}");
        Files.writeString(old.resolve("project.properties"), "file=TankDrive.java\nopened=5\nrobot=1.5 2.5 0.1\ntrail=1 2\n");
        Project read = projects.list().get(0);
        assertEquals(RobotSetup.Kind.TANK, read.setup().kind());
        assertEquals(2.5, read.field().robot().y());
    }

    private Project create(String name, String file, String code) throws IOException { return projects.create(name, new StarterCode.Start("", "", RobotSetup.Kind.TANK, Map.of(file, code))); }
    private List<String> names() throws IOException { return projects.list().stream().map(Project::name).toList(); }

    @Test void onlyProjectsMadeHereAreTrusted() throws IOException {
        Path file = folder.resolve("settings.properties");
        projects = new Projects(folder.resolve("Rookie Route Sandbox"), new Settings(file));
        Project mine = projects.create("Mine", StarterCode.TANK);
        assertTrue(projects.isTrusted(mine));
        projects.rename(mine, "Still mine");
        Project copy = projects.copy(mine);
        Path theirs = folder.resolve("Rookie Route Sandbox/Theirs");
        Files.createDirectory(theirs);
        try (var files = Files.list(mine.folder())) { for (Path f : files.toList()) Files.copy(f, theirs.resolve(f.getFileName())); }
        Projects later = new Projects(folder.resolve("Rookie Route Sandbox"), new Settings(file));
        for (Project p : later.list()) assertEquals(!p.name().equals("Theirs"), later.isTrusted(p), p.name());
        Project their = later.list().stream().filter(p -> p.name().equals("Theirs")).findFirst().orElseThrow();
        assertFalse(later.isTrusted(later.copy(their)), "a copy is no safer");
        later.rename(their, "Renamed");
        assertFalse(later.isTrusted(their));
    }
}
