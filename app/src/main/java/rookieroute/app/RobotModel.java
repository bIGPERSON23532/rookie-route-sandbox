package rookieroute.app;

import static rookieroute.app.Solid.chain;
import static rookieroute.app.Solid.move;
import static rookieroute.app.Solid.turn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Material;
import javafx.scene.transform.Rotate;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.SensorShape;
import rookieroute.sim.World;

/** What the robot looks like. The shapes are the ones in the design mockup. */
final class RobotModel {
    static final double LENGTH = 0.45, WIDTH = 0.44, WHEEL = 0.056, BODY_Y = 0.092, TOP = BODY_Y + 0.037;

    /** A part that moves with the robot's state. */
    interface Moving { void show(RobotState state); }

    final Group node = new Group();
    /** Drawn after everything else, because JavaFX hides what is behind a see-through part drawn before it. */
    final Group seeThrough = new Group();
    private final List<Moving> moving = new ArrayList<>();
    final Function<String, Material> paint;
    /** Front left, back left, front right, back right. */
    private final Rotate[] wheels = new Rotate[4];
    private final List<Rotate> extraArms = new ArrayList<>();
    /** The red lines around each motor's or servo's part, by its id. */
    private final Map<String, List<Node>> lines = new HashMap<>();
    private final Material red = Paint3D.unlit(Look.RED);
    private String lined;
    private final double radius;

    final RobotSetup setup;

    RobotModel(Look look, RobotSetup setup) {
        this.setup = setup;
        RobotSetup.Kind kind = setup.kind();
        paint = Paint3D.parts(look, false);
        boolean mecanum = kind.mecanum;
        // A little narrower than the physics, so that the wheels are inside
        double length = setup.build().length(), width = setup.build().width() - World.ROBOT_SIZE + WIDTH;
        radius = WHEEL * setup.build().wheel() / 96;
        double inner = width - 0.1;
        Solid hub = new Solid(), body = new Solid();
        if (kind.launches) LauncherModel.chassis(body, hub);
        else {
            hub.box("hub", 0.1, 0.03, 0.14, -length / 2 + 0.08, BODY_Y + 0.043, 0, 0.012);
            for (double z : new double[] {-0.036, -0.012, 0.012, 0.036}) hub.at(chain(move(-length / 2 + 0.055, BODY_Y + 0.0586, z), turn(90, Rotate.X_AXIS))).rod("hole", 0.006, 0.001, 0, 0, 0);
            body.box("body", length, 0.074, inner, 0, BODY_Y, 0, 0.032).box("frame", length - 0.06, 0.02, inner - 0.05, 0, 0.052, 0, 0.008);
        }
        for (double z : kind.launches ? new double[] {-0.145, 0.145} : new double[] {-0.06, 0, 0.06}) body.at(chain(move(length / 2 - 0.05, BODY_Y + 0.0374, z), turn(90, Rotate.X_AXIS))).rod("front", 0.018, 0.003, 0, 0, 0);
        body.at(Solid.HERE);
        String[] ids = mecanum ? new String[] {World.FRONT_LEFT, World.BACK_LEFT, World.FRONT_RIGHT, World.BACK_RIGHT} : new String[] {World.LEFT, World.LEFT, World.RIGHT, World.RIGHT};
        for (int i = 0; i < 4; i++) {
            int end = i % 2 == 0 ? 1 : -1, side = i < 2 ? -1 : 1;
            double x = end * (length / 2 - 0.01 - radius);
            body.rod("frame", 0.012, 0.03, x, radius, side * (width / 2 - 0.05));
            wheels[i] = new Rotate(0, Rotate.Z_AXIS);
            Group wheel = part(ids[i], mecanum ? mecanumWheel(end * side) : tractionWheel());
            wheel.getTransforms().addAll(move(x, radius, side * (width / 2 - 0.022)), wheels[i], new javafx.scene.transform.Scale(radius / WHEEL, radius / WHEEL, 1));
            node.getChildren().add(wheel);
        }
        node.getChildren().addAll(body.build(paint), part(World.IMU, hub)); // the IMU is inside the Control Hub
        for (RobotSetup.Sensor sensor : setup.sensors()) if (sensor.place() != RobotSetup.Place.CLAW) node.getChildren().add(sensor(sensor));
        if (kind.hasArm) moving.add(new ArmModel(this));
        if (kind.launches) moving.add(new LauncherModel(this));
    }

    /** A small dark board with what the sensor looks or feels with on it. Its front is where the physics has it. */
    Group sensor(RobotSetup.Sensor sensor) {
        RobotSetup.Type type = sensor.device().type();
        SensorShape at = SensorShape.of(setup, type, sensor.place());
        Solid s = new Solid();
        if (type == RobotSetup.Type.CAMERA) return camera(sensor, at);
        boolean upright = sensor.place() == RobotSetup.Place.ARM_DOWN;
        if (upright) s.box("frame", 0.02, 0.026, 0.03, 0, -0.02, 0, 0.004).box("front", 0.012, 0.012, 0.016, 0, -0.006, 0, 0.004);
        else {
            s.box("rubber", 0.012, 0.03, 0.044, -0.003, 0, 0, 0.004);
            if (type == RobotSetup.Type.TOUCH) s.box("front", 0.008, 0.016, 0.026, 0.004, 0, 0, 0.003);
            s.at(turn(90, Rotate.Y_AXIS));
            if (type == RobotSetup.Type.DISTANCE) for (int side : new int[] {-1, 1}) s.rod("wheel", 0.0075, 0.006, side * 0.011, 0, 0.003);
            if (type == RobotSetup.Type.COLOR) s.rod("body", 0.009, 0.006, 0, 0, 0.003);
            s.at(Solid.HERE);
        }
        Group group = part(sensor.device().id(), s);
        double up = setup.kind().launches && sensor.place() == RobotSetup.Place.FRONT ? 0.043 : 0; // drawn above the corner rollers, which would hide it
        group.getTransforms().addAll(move(at.forward(), at.up() + up, -at.left()), turn(at.turned(), Rotate.Y_AXIS));
        return group;
    }

    /** A webcam on a post. The front of its lens is where the physics has it. */
    private Group camera(RobotSetup.Sensor camera, SensorShape at) {
        double post = at.up() - 0.016 - TOP;
        Solid s = new Solid().box("rubber", 0.028, 0.03, 0.09, -0.02, 0, 0, 0.012).box("frame", 0.014, post, 0.014, -0.02, -0.016 - post / 2, 0, 0.003).box("frame", 0.05, 0.006, 0.04, -0.02, -0.016 - post + 0.003, 0, 0.002);
        s.at(turn(90, Rotate.Y_AXIS)).rod("frame", 0.0125, 0.008, 0, 0, -0.005).rod("hole", 0.0085, 0.002, 0, 0, -0.001).at(Solid.HERE);
        Group group = part(camera.device().id(), s);
        group.getTransforms().addAll(move(at.forward(), at.up(), -at.left()), turn(at.turned(), Rotate.Y_AXIS), turn(at.tilted(), Rotate.Z_AXIS));
        return group;
    }

    /** Builds a part, with a red line around it that stays hidden until it is asked for. */
    Group part(String device, Solid solid) {
        Group group = solid.build(paint), line = solid.outline(red, 0.005);
        line.setVisible(false);
        lines.computeIfAbsent(device, d -> new ArrayList<>()).add(line);
        group.getChildren().add(line);
        return group;
    }

    /** Draws a red line around the part this motor, servo or sensor belongs to. Null takes it away. */
    void point(String device) {
        if (java.util.Objects.equals(lined, device)) return;
        if (lined != null) lines.getOrDefault(lined, List.of()).forEach(n -> n.setVisible(false));
        lined = device;
        if (device != null) lines.getOrDefault(device, List.of()).forEach(n -> n.setVisible(true));
    }

    /** More than any real robot will have, to test drawing speed. */
    static RobotModel biggest(Look look) {
        RobotModel model = new RobotModel(look, RobotSetup.of(RobotSetup.Kind.ARM));
        model.addArm(model.node, model.paint, -0.05, TOP, 0.1, 0.4, true);
        model.addArm(model.seeThrough, Paint3D.parts(look, true), -0.02, TOP, -0.1, 0.45, false);
        for (int side : new int[] {1, -1}) {
            Group roller = roller(0.3).build(model.paint);
            roller.getTransforms().addAll(turn(side > 0 ? 0 : 180, Rotate.Y_AXIS), move(LENGTH / 2, 0.082, 0));
            model.node.getChildren().add(roller);
        }
        return model;
    }

    private void addArm(Group parent, Function<String, Material> paint, double x, double y, double z, double length, boolean outlined) {
        Solid base = new Solid().box("frame", 0.1, 0.012, 0.11, 0, 0.006, 0, 0.005).rod("frame", 0.015, 0.09, 0, 0.11, 0);
        for (int side : new int[] {-1, 1}) base.box("body", 0.056, 0.136, 0.014, 0, 0.068, side * 0.036, 0.006).rod("hub", 0.026, 0.05, 0, 0.11, side * 0.068);
        Solid beam = new Solid().box("body", length + 0.042, 0.042, 0.042, length / 2, 0, 0, 0.013);
        int holes = Math.max(2, (int) ((length - 0.02) / 0.04));
        for (int i = 0; i <= holes; i++) beam.rod("hole", 0.009, 0.0428, 0.01 + i * (length - 0.02) / holes, 0, 0);
        wristAndClaw(beam, length + 0.021);

        Rotate joint = new Rotate(30, Rotate.Z_AXIS);
        extraArms.add(joint);
        Group moving = beam.build(paint), arm = base.build(paint);
        if (outlined) {
            Material line = Paint3D.unlit(Look.RED);
            moving.getChildren().add(beam.outline(line, 0.0032));
            arm.getChildren().add(base.outline(line, 0.0032));
        }
        moving.getTransforms().addAll(move(0, 0.11, 0), joint);
        arm.getChildren().add(moving);
        arm.getTransforms().add(move(x, y, z));
        parent.getChildren().add(arm);
    }

    private static void wristAndClaw(Solid s, double x) {
        s.box("hub", 0.05, 0.044, 0.044, x + 0.024, 0, 0, 0.01).rod("frame", 0.018, 0.062, x + 0.044, 0, 0);
        for (int side : new int[] {-1, 1}) s.box("body", 0.056, 0.03, 0.009, x + 0.062, 0, side * 0.029, 0.004);
        double claw = x + 0.095;
        s.box("body", 0.012, 0.034, 0.066, claw - 0.006, 0, 0, 0.005).box("body", 0.044, 0.042, 0.112, claw + 0.022, 0, 0, 0.016).box("hub", 0.034, 0.024, 0.044, claw + 0.02, 0.03, 0, 0.008);
        for (int side : new int[] {-1, 1}) {
            var lower = chain(move(claw + 0.038, 0, side * 0.038), turn(-side * 44, Rotate.Y_AXIS));
            s.at(lower).box("body", 0.066, 0.032, 0.022, 0.028, 0, 0, 0.01);
            s.at(chain(lower, move(0.05, 0, 0), turn(side * 40, Rotate.Y_AXIS))).box("body", 0.066, 0.032, 0.022, 0.026, 0, 0, 0.01).box("rubber", 0.04, 0.036, 0.009, 0.036, 0, -side * 0.0125, 0.004);
        }
        s.at(Solid.HERE);
    }

    private static Solid roller(double width) {
        Solid s = new Solid();
        for (int side : new int[] {-1, 1}) s.at(chain(move(0, 0.008, side * width / 2), turn(-8, Rotate.Z_AXIS))).box("body", 0.13, 0.046, 0.014, 0.056, 0, 0, 0.006);
        s.at(Solid.HERE).rod("frame", 0.0055, width + 0.02, 0.1, -0.012, 0);
        int count = (int) Math.round(width / 0.05);
        for (int i = 0; i < count; i++) {
            double z = ((i + 0.5) / count - 0.5) * (width - 0.012);
            s.at(Solid.HERE).rod("frame", 0.017, 0.03, 0.1, -0.012, z);
            for (int k = 0; k < 6; k++) s.at(chain(move(0.1, -0.012, z), turn(k * 60 + i * 14, Rotate.Z_AXIS))).box("rubber", 0.034, 0.011, 0.028, 0.026, 0, 0, 0.005);
        }
        return s;
    }

    private static Solid tractionWheel() {
        Solid s = new Solid().rod("rubber", WHEEL, 0.05, 0, 0, 0).rod("frame", WHEEL * 0.66, 0.052, 0, 0, 0).rod("wheel", WHEEL * 0.24, 0.055, 0, 0, 0);
        for (int i = 0; i < 5; i++) s.at(chain(turn(i * 72, Rotate.Z_AXIS), move(WHEEL * 0.44, 0, 0))).rod("rubber", 0.0062, 0.0526, 0, 0, 0); // holes, so you can see it turn
        return s;
    }

    private static Solid mecanumWheel(int handed) {
        Solid s = new Solid().rod("frame", WHEEL * 0.7, 0.047, 0, 0, 0).rod("wheel", WHEEL * 0.34, 0.054, 0, 0, 0);
        double r = 0.0155;
        for (int i = 0; i < 8; i++) s.at(chain(turn(i * 45, Rotate.Z_AXIS), move(WHEEL - r, 0, 0), turn(handed * 45, Rotate.X_AXIS))).capsule("wheel", r, 0.051, 0, 0, 0);
        return s;
    }

    /** Turns the wheels and moves the parts to match the robot. */
    void show(RobotState state) {
        double[] rolled = {state.frontLeft(), state.backLeft(), state.frontRight(), state.backRight()};
        for (int i = 0; i < 4; i++) wheels[i].setAngle(-Math.toDegrees(rolled[i] / radius));
        moving.forEach(part -> part.show(state));
    }

    void swingArms(double seconds) {
        for (int i = 0; i < extraArms.size(); i++) extraArms.get(i).setAngle(45 + 40 * Math.sin(seconds * 1.4 + i * 2));
    }

    int meshes() { return count(node) + count(seeThrough); }
    private static int count(Node n) { return n instanceof Group g ? g.getChildren().stream().mapToInt(RobotModel::count).sum() : 1; }
}
