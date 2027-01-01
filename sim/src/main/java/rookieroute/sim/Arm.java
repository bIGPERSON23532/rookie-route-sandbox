package rookieroute.sim;

import org.ode4j.math.DQuaternion;
import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DFixedJoint;
import org.ode4j.ode.DHingeJoint;
import org.ode4j.ode.DSliderJoint;
import org.ode4j.ode.OdeHelper;

/** An arm that swings up and down, or a lift, with a claw that stays level and grabs one block. ArmShape has the sizes. */
final class Arm {
    private static final double RESPONSE_TIME = 0.04, FALL_PER_SECOND = 600, CLAW_PER_SECOND = 2.5;
    private static final double TORQUE = 12, LIFT_FORCE = 60;
    /** A block turned less than this in the claw counts as straight, as a share of its width. */
    private static final double STRAIGHT = 1.06;

    private final World world;
    private final ArmShape.Mount mount;
    private final Motor motor;
    /** How many times faster it is geared than usual. It is as many times weaker. */
    private final double faster;
    private DBody beam, claw;
    private DHingeJoint armJoint, levelJoint;
    /** Only a lift has one. */
    private DSliderJoint slide;
    /** 1 while a lift's claw is folded up, 0 once it is down. */
    private double folded;
    private final DBox[] pads = new DBox[2];
    private double clawPosition;
    /** Null until code sets the servo. A servo doesn't move before that. */
    Double clawTarget;
    private DBody held;
    private DFixedJoint grip;
    /** Seconds the claw has been squeezing a block that isn't straight yet. */
    private double squeezing;
    private final DVector3 clawAcross = new DVector3(), inClaw = new DVector3();

    Arm(World world, ArmShape.Mount mount, double faster) { this.faster = faster; this.world = world; this.mount = mount; motor = new Motor(mount.mounting(), mount.fastest()); world.motors.put(World.ARM, motor); if (mount.lift()) buildLift(world.chassis, world.heading()); else build(world.chassis, world.heading()); }

    /** Everything that moves with the robot. */
    java.util.List<DBody> bodies() { java.util.List<DBody> all = new java.util.ArrayList<>(); if (beam != null) all.add(beam); all.add(claw); if (held != null) all.add(held); return all; }

    private void buildLift(DBody chassis, double heading) {
        double c = Math.cos(heading), s = Math.sin(heading);
        claw = world.body(chassis.getPosition().get0() + c * mount.forward() - s * mount.left(), chassis.getPosition().get1() + s * mount.forward() + c * mount.left(), mount.start(), heading, 0.35, 0.15, 0.12, 0.05);
        addClaw();
        slide = OdeHelper.createSliderJoint(world.space3d());
        slide.attach(claw, chassis);
        slide.setAxis(0, 0, 1);
        slide.setParamLoStop(mount.lowest() - mount.start());
        slide.setParamHiStop(mount.highest() - mount.start());
        fold(1);
    }

    private void addClaw() {
        world.box(claw, World.MOVING, ArmShape.BODY_LONG, ArmShape.BODY_WIDE, ArmShape.BODY_HIGH, ArmShape.BODY_FORWARD, 0, 0);
        for (int i = 0; i < 2; i++) pads[i] = world.box(claw, World.MOVING, ArmShape.PAD_LONG, ArmShape.PAD_THICK, ArmShape.PAD_HIGH, 0, 0, 0);
        placePads();
    }
    /** A folded claw touches nothing, because it is over the robot. */
    private void fold(double to) {
        folded = to;
        for (var all = claw.getGeomIterator(); all.hasNext(); ) { var part = all.next(); if (to > 0) part.disable(); else part.enable(); }
    }

    private void build(DBody chassis, double heading) {
        double fx = Math.cos(heading), fy = Math.sin(heading), a = mount.built(), length = mount.length();
        double jx = chassis.getPosition().get0() + fx * mount.forward() - fy * mount.left(), jy = chassis.getPosition().get1() + fy * mount.forward() + fx * mount.left(), jz = mount.up();
        double out = length * Math.cos(a), up = length * Math.sin(a);

        beam = world.body(0, 0, 0, heading, 0.15, length, 0.042, 0.042);
        world.box(beam, World.MOVING, length - 0.02, 0.042, 0.042, 0, 0, 0);
        claw = world.body(0, 0, 0, heading, 0.2, 0.15, 0.12, 0.05);
        place(jx, jy, heading, a);
        addClaw();

        // Turning around the robot's right side lifts what is in front.
        armJoint = hinge(beam, chassis, jx, jy, jz, fy, -fx);
        armJoint.setParamLoStop(mount.lowest() - a);
        armJoint.setParamHiStop(mount.highest() - a);
        levelJoint = hinge(claw, beam, jx + fx * out, jy + fy * out, jz + up, fy, -fx);
        levelJoint.setParamFMax(15);
        if (mount.start() != a) place(jx, jy, heading, mount.start());
    }

    /** Puts the arm and the claw where they are at this angle. */
    private void place(double jx, double jy, double heading, double a) {
        double fx = Math.cos(heading), fy = Math.sin(heading), out = mount.length() * Math.cos(a), up = mount.length() * Math.sin(a);
        beam.setPosition(jx + fx * out / 2, jy + fy * out / 2, mount.up() + up / 2);
        double wide = Math.cos(heading / 2), around = Math.sin(heading / 2), steep = Math.cos(a / 2), lift = -Math.sin(a / 2);
        beam.setQuaternion(new DQuaternion(wide * steep, -around * lift, wide * lift, around * steep)); // turned, then tilted
        claw.setPosition(jx + fx * out, jy + fy * out, mount.up() + up);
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
        double most = (mount.lift() ? LIFT_FORCE : TORQUE) / faster, power = m.powerNow(), wanted = power * mount.fastest(), strength = most * (0.25 + 0.75 * Math.abs(power));
        if (power == 0 && m.target == null) {
            strength = most;
            double hangs = mount.lift() ? 1 : Math.cos(at());
            if (!m.brake) { wanted = (hangs > 0 ? -1 : 1) * mount.mounting() * FALL_PER_SECOND; strength = mount.lift() ? 4 : 2; } // over the back it falls the other way
        } else if (m.target != null) strength = most; // holding takes strength even when it is there
        m.speed += (wanted - m.speed) * (1 - Math.exp(-seconds / RESPONSE_TIME));
        if (mount.lift()) {
            slide.setParamVel(m.speed * mount.mounting() * mount.perTick());
            slide.setParamFMax(strength);
            if (folded == 1 && at() - mount.lowest() < ArmShape.UNFOLDS) return;
            if (folded > 0) fold(Math.max(0, folded - seconds / ArmShape.UNFOLD_SECONDS));
            return;
        }
        armJoint.setParamVel(m.speed * mount.mounting() * mount.perTick());
        armJoint.setParamFMax(strength);
        levelJoint.setParamVel(-armJoint.getAngleRate() - (armJoint.getAngle() + levelJoint.getAngle()) * 60);
    }

    private void moveClaw(double seconds) {
        if (clawTarget == null || folded > 0) return;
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
                boolean middle = Math.abs(inClaw.get1()) < 0.006, straight = width < world.wide(block) * STRAIGHT;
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
            if (world.isInRobot(block)) continue;
            claw.getPosRelPoint(block.getPosition(), inClaw);
            double forward = inClaw.get0() - ArmShape.padForward(clawPosition);
            if (forward > -0.055 && forward < 0.045 && Math.abs(inClaw.get1()) < ArmShape.gap(clawPosition) / 2 && Math.abs(inClaw.get2()) < 0.045) return block;
        }
        return null;
    }

    /** How wide a block is from pad to pad, the way it is turned now. */
    private double across(DBody block) {
        if (world.isRound(block)) return world.wide(block);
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
    void read() { motor.ticks = (at() - mount.start()) * mount.mounting() / mount.perTick(); }

    /** The angle of an arm, or the height of a lift's claw. */
    double at() { return mount.lift() ? mount.start() + slide.getPosition() : mount.built() + armJoint.getAngle(); }
    double folded() { return folded; }
    ArmShape.Mount mount() { return mount; }
    DBody held() { return held; }
    double claw() { return clawPosition; }
    DBody body() { return claw; }
    boolean isHolding() { return held != null; }
    boolean isHolding(DBody block) { return held != null && block == held; }
}
