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
    private final Translate clawAt = new Translate();
    private final Rotate[] fingers = new Rotate[2];
    private final Translate[] pads = new Translate[2];

    ArmModel(RobotModel robot) {
        double x = ArmShape.JOINT_FORWARD, up = ArmShape.JOINT_UP - RobotModel.TOP, length = ArmShape.LENGTH;
        Solid base = new Solid().box("frame", 0.1, 0.012, 0.11, 0, 0.006, 0, 0.005).rod("frame", 0.015, 0.09, 0, up, 0).rod("frame", 0.008, 0.09, 0, up + SECOND_BAR, 0);
        for (int side : new int[] {-1, 1}) base.box("body", 0.056, up + SECOND_BAR + 0.02, 0.014, 0, (up + SECOND_BAR + 0.02) / 2, side * 0.036, 0.006);
        base.rod("hub", 0.026, 0.05, 0, up, 0.068);
        Group standing = robot.part(World.ARM, base);
        standing.getTransforms().add(move(x, RobotModel.TOP, 0));

        Solid beam = new Solid().box("body", length + 0.042, 0.042, 0.042, length / 2, 0, 0, 0.013);
        int holes = (int) ((length - 0.02) / 0.04);
        for (int i = 0; i <= holes; i++) beam.rod("hole", 0.009, 0.0428, 0.01 + i * (length - 0.02) / holes, 0, 0);
        Group moving = robot.part(World.ARM, beam);
        moving.getTransforms().addAll(move(x, ArmShape.JOINT_UP, 0), armTurn);
        Group second = robot.part(World.ARM, new Solid().box("hub", length + 0.02, 0.014, 0.014, length / 2, 0, 0, 0.006));
        second.getTransforms().addAll(move(x, ArmShape.JOINT_UP + SECOND_BAR, 0), armTurn);

        Solid palm = new Solid().rod("frame", 0.015, 0.062, 0, 0, 0).rod("frame", 0.008, 0.062, 0, SECOND_BAR, 0);
        for (int side : new int[] {-1, 1}) palm.box("body", 0.036, SECOND_BAR + 0.036, 0.009, 0.004, SECOND_BAR / 2, side * 0.029, 0.004);
        palm.box("body", ArmShape.BODY_LONG, ArmShape.BODY_HIGH, ArmShape.BODY_WIDE, ArmShape.BODY_FORWARD, 0, 0, 0.016).box("hub", 0.034, 0.024, 0.044, ArmShape.BODY_FORWARD, 0.03, 0, 0.008);
        Group claw = robot.part(World.CLAW, palm);
        claw.getTransforms().add(clawAt);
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
        robot.node.getChildren().addAll(standing, moving, second, claw);
    }

    @Override public void show(RobotState state) {
        armTurn.setAngle(Math.toDegrees(state.arm()));
        clawAt.setX(ArmShape.JOINT_FORWARD + ArmShape.LENGTH * Math.cos(state.arm()));
        clawAt.setY(ArmShape.JOINT_UP + ArmShape.LENGTH * Math.sin(state.arm()));
        double across = (ArmShape.gap(state.claw()) + ArmShape.PAD_THICK) / 2;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            fingers[i].setAngle(-side * Math.toDegrees(ArmShape.fingerAngle(state.claw())));
            pads[i].setX(ArmShape.padForward(state.claw()));
            pads[i].setZ(side * across);
        }
    }
}
