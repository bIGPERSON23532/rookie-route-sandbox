package rookieroute.sim;

import org.ode4j.math.DQuaternion;
import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DFixedJoint;
import org.ode4j.ode.DHingeJoint;
import org.ode4j.ode.OdeHelper;

/** An arm that swings up and down, with a claw that stays level and grabs one block. ArmShape has the sizes. */
final class Arm {
    private static final double RESPONSE_TIME = 0.04, TICKS_PER_SECOND = 1000, FALL_PER_SECOND = 600, CLAW_PER_SECOND = 2.5;
    private static final double TORQUE = 12;
    /** A block turned less than this in the claw counts as straight, as a share of its width. */
    private static final double STRAIGHT = 1.06;

    private final World world;
    private final Motor motor = new Motor(1, TICKS_PER_SECOND);
    private DBody beam, claw;
    private DHingeJoint armJoint, levelJoint;
    private final DBox[] pads = new DBox[2];
    private double clawPosition;
    /** Null until code sets the servo. A servo doesn't move before that. */
    Double clawTarget;
    private DBody held;
    private DFixedJoint grip;
    /** Seconds the claw has been squeezing a block that isn't straight yet. */
    private double squeezing;
    private final DVector3 clawAcross = new DVector3(), inClaw = new DVector3();

    Arm(World world) { this.world = world; world.motors.put(World.ARM, motor); build(world.chassis, world.heading()); }

    private void build(DBody chassis, double heading) {
        double fx = Math.cos(heading), fy = Math.sin(heading), a = ArmShape.LOWEST;
        double jx = chassis.getPosition().get0() + fx * ArmShape.JOINT_FORWARD, jy = chassis.getPosition().get1() + fy * ArmShape.JOINT_FORWARD, jz = ArmShape.JOINT_UP;
        double out = ArmShape.LENGTH * Math.cos(a), up = ArmShape.LENGTH * Math.sin(a);

        beam = world.body(jx + fx * out / 2, jy + fy * out / 2, jz + up / 2, heading, 0.15, ArmShape.LENGTH, 0.042, 0.042);
        double wide = Math.cos(heading / 2), around = Math.sin(heading / 2), steep = Math.cos(a / 2), lift = -Math.sin(a / 2);
        beam.setQuaternion(new DQuaternion(wide * steep, -around * lift, wide * lift, around * steep)); // turned, then tilted
        world.box(beam, World.MOVING, ArmShape.LENGTH - 0.02, 0.042, 0.042, 0, 0, 0);

        claw = world.body(jx + fx * out, jy + fy * out, jz + up, heading, 0.2, 0.15, 0.12, 0.05);
        world.box(claw, World.MOVING, ArmShape.BODY_LONG, ArmShape.BODY_WIDE, ArmShape.BODY_HIGH, ArmShape.BODY_FORWARD, 0, 0);
        for (int i = 0; i < 2; i++) pads[i] = world.box(claw, World.MOVING, ArmShape.PAD_LONG, ArmShape.PAD_THICK, ArmShape.PAD_HIGH, 0, 0, 0);
        placePads();

        // Turning around the robot's right side lifts what is in front.
        armJoint = hinge(beam, chassis, jx, jy, jz, fy, -fx);
        armJoint.setParamLoStop(0);
        armJoint.setParamHiStop(ArmShape.TOP_TICKS * ArmShape.PER_TICK);
        levelJoint = hinge(claw, beam, jx + fx * out, jy + fy * out, jz + up, fy, -fx);
        levelJoint.setParamFMax(15);
    }

    private DHingeJoint hinge(DBody moving, DBody base, double x, double y, double z, double ax, double ay) {
        DHingeJoint joint = OdeHelper.createHingeJoint(world.space3d());
        joint.attach(moving, base);
        joint.setAnchor(x, y, z);
        joint.setAxis(ax, ay, 0);
        return joint;
    }

    private void turnArm(double seconds) {
        Motor m = motor;
        m.correct(m.speed, seconds);
        double power = m.powerNow(), wanted = power * TICKS_PER_SECOND, strength = TORQUE * (0.25 + 0.75 * Math.abs(power));
        if (power == 0 && m.target == null) {
            strength = TORQUE;
            if (!m.brake) { wanted = -FALL_PER_SECOND; strength = 2; }
        } else if (m.target != null) strength = TORQUE; // holding takes strength even when it is there
        m.speed += (wanted - m.speed) * (1 - Math.exp(-seconds / RESPONSE_TIME));
        armJoint.setParamVel(m.speed * ArmShape.PER_TICK);
        armJoint.setParamFMax(strength);
        levelJoint.setParamVel(-armJoint.getAngleRate() - (armJoint.getAngle() + levelJoint.getAngle()) * 60);
    }

    private void moveClaw(double seconds) {
        if (clawTarget == null) return;
        if (held != null) {
            if (clawTarget <= clawPosition + 0.03) return; // still squeezing
            grip.destroy();
            grip = null;
            held = null;
        }
        double step = CLAW_PER_SECOND * seconds, next = clawPosition + Math.max(-step, Math.min(step, clawTarget - clawPosition));
        DBody block = next < clawPosition ? blockInClaw() : null;
        if (block != null) {
            double width = across(block);
            double touching = ArmShape.clawAt(width);
            if (next <= touching) {
                squeezing += seconds;
                boolean middle = Math.abs(inClaw.get1()) < 0.006, straight = width < World.BLOCK * STRAIGHT;
                // Pads a little too close push the block to the middle and turn it straight.
                next = Math.max(next, touching - 0.02);
                if ((middle && straight) || squeezing > 0.6) { next = touching; hold(block); }
            }
        } else squeezing = 0;
        clawPosition = Math.max(0, Math.min(1, next));
        placePads();
    }

    private void hold(DBody block) {
        held = block;
        squeezing = 0;
        block.enable();
        grip = OdeHelper.createFixedJoint(world.space3d());
        grip.attach(block, claw);
        grip.setFixed();
    }

    /** The block between the pads, if there is one. Leaves its place in the claw in inClaw: forward, left, up. */
    private DBody blockInClaw() {
        for (DBody block : world.pieces) {
            claw.getPosRelPoint(block.getPosition(), inClaw);
            double forward = inClaw.get0() - ArmShape.padForward(clawPosition);
            if (forward > -0.055 && forward < 0.045 && Math.abs(inClaw.get1()) < ArmShape.gap(clawPosition) / 2 && Math.abs(inClaw.get2()) < 0.045) return block;
        }
        return null;
    }

    /** How wide a block is from pad to pad, the way it is turned now. */
    private double across(DBody block) {
        claw.vectorToWorld(0, 1, 0, clawAcross);
        DVector3 edge = new DVector3();
        double width = 0;
        for (int i = 0; i < 3; i++) {
            block.vectorToWorld(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0, edge);
            width += Math.abs(edge.dot(clawAcross)) * World.BLOCK;
        }
        return width;
    }

    private void placePads() {
        double forward = ArmShape.padForward(clawPosition), side = (ArmShape.gap(clawPosition) + ArmShape.PAD_THICK) / 2;
        for (int i = 0; i < 2; i++) pads[i].setOffsetPosition(forward, i == 0 ? side : -side, 0);
    }

    void step(double seconds) { turnArm(seconds); moveClaw(seconds); }
    /** Call after the physics has moved. */
    void read() { motor.ticks = armJoint.getAngle() / ArmShape.PER_TICK; }

    double angle() { return ArmShape.LOWEST + armJoint.getAngle(); }
    double claw() { return clawPosition; }
    DBody body() { return claw; }
    boolean isHolding() { return held != null; }
    boolean isHolding(DBody block) { return held != null && block == held; }
}
