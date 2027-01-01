package rookieroute.app;

import static rookieroute.app.Solid.move;
import static rookieroute.app.Solid.turn;

import javafx.scene.Group;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import rookieroute.sim.ArmShape;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.World;

/** What the arm and claw look like. */
final class ArmModel implements RobotModel.Moving {
    /** How far above the arm its thin second bar is, which keeps the claw level. */
    private static final double SECOND_BAR = 0.036;

    private final Rotate armTurn = new Rotate(0, Rotate.Z_AXIS);
    /** How long a lift's slides are. */
    private static final double MAST = 0.33;
    private final Translate clawAt = new Translate(), stage = new Translate();
    private final Rotate fold = new Rotate(0, Rotate.Z_AXIS);
    private final Rotate[] fingers = new Rotate[2];
    private final Translate[] pads = new Translate[2];

    private final ArmShape.Mount mount;

    ArmModel(RobotModel robot) {
        mount = robot.setup.kind().arm();
        if (mount.lift()) addLift(robot); else addArm(robot);

        Solid palm = new Solid().rod("frame", 0.015, 0.062, 0, 0, 0).rod("frame", 0.008, 0.062, 0, SECOND_BAR, 0);
        for (int side : new int[] {-1, 1}) palm.box("body", 0.036, SECOND_BAR + 0.036, 0.009, 0.004, SECOND_BAR / 2, side * 0.029, 0.004);
        palm.box("body", ArmShape.BODY_LONG, ArmShape.BODY_HIGH, ArmShape.BODY_WIDE, ArmShape.BODY_FORWARD, 0, 0, 0.016).box("hub", 0.034, 0.024, 0.044, ArmShape.BODY_FORWARD, 0.03, 0, 0.008);
        Group claw = robot.part(World.CLAW, palm);
        claw.getTransforms().addAll(clawAt, fold);
        for (RobotSetup.Sensor sensor : robot.setup.sensors()) if (sensor.place() == RobotSetup.Place.CLAW) claw.getChildren().add(robot.sensor(sensor));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            fingers[i] = new Rotate(0, Rotate.Y_AXIS);
            pads[i] = new Translate();
            Solid finger = new Solid().at(turn(90, Rotate.X_AXIS)).rod("frame", 0.014, 0.046, 0, 0, 0).at(Solid.HERE).box("body", ArmShape.FINGER + 0.022, 0.032, 0.022, ArmShape.FINGER / 2, 0, 0, 0.01);
            Group swinging = robot.part(World.CLAW, finger);
            swinging.getTransforms().addAll(move(ArmShape.FINGER_FORWARD, 0, side * ArmShape.FINGER_ACROSS), fingers[i]);
            double skin = 0.009;
            Group pad = robot.part(World.CLAW, new Solid().box("body", ArmShape.PAD_LONG + 0.02, 0.032, ArmShape.PAD_THICK - skin + 0.003, -0.006, 0, side * skin / 2, 0.007)
                    .box("rubber", ArmShape.PAD_LONG - 0.012, ArmShape.PAD_HIGH, skin, 0.002, 0, -side * (ArmShape.PAD_THICK - skin) / 2, 0.004));
            pad.getTransforms().add(pads[i]);
            claw.getChildren().addAll(swinging, pad);
        }
        robot.node.getChildren().add(claw);
    }

    private void addArm(RobotModel robot) {
        double x = mount.forward(), up = mount.up() - RobotModel.TOP, length = mount.length(), aside = -mount.left();
        Solid base = new Solid().box("frame", 0.1, 0.012, 0.11, 0, 0.006, 0, 0.005).rod("frame", 0.015, 0.09, 0, up, 0).rod("frame", 0.008, 0.09, 0, up + SECOND_BAR, 0);
        for (int side : new int[] {-1, 1}) base.box("body", 0.056, up + SECOND_BAR + 0.02, 0.014, 0, (up + SECOND_BAR + 0.02) / 2, side * 0.036, 0.006);
        base.rod("hub", 0.026, 0.05, 0, up, 0.068);
        Group standing = robot.part(World.ARM, base);
        standing.getTransforms().add(move(x, RobotModel.TOP, aside));

        Solid beam = new Solid().box("body", length + 0.042, 0.042, 0.042, length / 2, 0, 0, 0.013);
        int holes = (int) ((length - 0.02) / 0.04);
        for (int i = 0; i <= holes; i++) beam.rod("hole", 0.009, 0.0428, 0.01 + i * (length - 0.02) / holes, 0, 0);
        Group moving = robot.part(World.ARM, beam);
        moving.getTransforms().addAll(move(x, mount.up(), aside), armTurn);
        Group second = robot.part(World.ARM, new Solid().box("hub", length + 0.02, 0.014, 0.014, length / 2, 0, 0, 0.006));
        second.getTransforms().addAll(move(x, mount.up() + SECOND_BAR, aside), armTurn);
        robot.node.getChildren().addAll(standing, moving, second);
    }

    /** Two pairs of slides beside the intake: one on the robot, and one that goes up half as far as the claw. */
    private void addLift(RobotModel robot) {
        double x = mount.forward() - 0.034, aside = -mount.left(), low = RobotModel.TOP;
        Solid base = new Solid().box("frame", 0.05, 0.012, 0.1, 0, 0.006, 0, 0.004).box("frame", 0.02, 0.016, 0.1, 0, MAST - 0.008, 0, 0.004);
        for (int side : new int[] {-1, 1}) base.box("body", 0.018, MAST, 0.014, 0, MAST / 2, side * 0.038, 0.004);
        base.rod("hub", 0.022, 0.03, -0.02, 0.03, 0);
        Group standing = robot.part(World.ARM, base);
        standing.getTransforms().add(move(x, low, aside));
        Solid inner = new Solid().box("frame", 0.014, 0.014, 0.07, 0, MAST - 0.007, 0, 0.003).box("frame", 0.014, 0.014, 0.07, 0, 0.007, 0, 0.003);
        for (int side : new int[] {-1, 1}) inner.box("frame", 0.014, MAST, 0.01, 0, MAST / 2, side * 0.026, 0.003);
        Group middle = robot.part(World.ARM, inner);
        middle.getTransforms().addAll(move(x + 0.003, low, aside), stage);
        Group carriage = robot.part(World.ARM, new Solid().box("body", 0.016, 0.06, 0.06, -0.016, 0.006, 0, 0.004));
        carriage.getTransforms().add(clawAt);
        robot.node.getChildren().addAll(standing, middle, carriage);
    }

    @Override public void show(RobotState state) {
        armTurn.setAngle(Math.toDegrees(state.arm()));
        clawAt.setX(mount.reach(state.arm()));
        clawAt.setY(mount.height(state.arm()));
        stage.setY((state.arm() - mount.lowest()) / 2);
        fold.setAngle(90 * state.folded());
        clawAt.setZ(-mount.left());
        double across = (ArmShape.gap(state.claw()) + ArmShape.PAD_THICK) / 2;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            fingers[i].setAngle(-side * Math.toDegrees(ArmShape.fingerAngle(state.claw())));
            pads[i].setX(ArmShape.padForward(state.claw()));
            pads[i].setZ(side * across);
        }
    }
}
