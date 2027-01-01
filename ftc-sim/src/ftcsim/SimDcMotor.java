package ftcsim;

import com.qualcomm.robotcore.exception.TargetPositionNotSetException;
import com.qualcomm.robotcore.hardware.DcMotorController;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.MotorControlAlgorithm;
import com.qualcomm.robotcore.hardware.PIDCoefficients;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.configuration.typecontainers.MotorConfigurationType;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

public class SimDcMotor implements DcMotorEx {
    /** How close counts as there, the same as on a REV hub. */
    private static final int DEFAULT_TOLERANCE = 5;

    private final String name;
    private final RobotBridge bridge;
    private Direction direction = Direction.FORWARD;
    private RunMode mode = RunMode.RUN_WITHOUT_ENCODER;
    private ZeroPowerBehavior zeroPower = ZeroPowerBehavior.FLOAT; // what the SDK sets when a hub starts up
    /** What the motor itself was told, before direction. */
    private double power = 0;
    /** Null until setTargetPosition() is called. Counted the motor's way, from the last reset. */
    private Integer target = null;
    /** What the encoder read at the last reset. */
    private int zero = 0;
    /** The speed it was told to hold, the motor's way, or null when it was told a power. */
    private Double velocity = null;
    private boolean enabled = true;
    private int tolerance = DEFAULT_TOLERANCE;
    /** What a hub uses until the program says otherwise. */
    private PIDFCoefficients pidf = new PIDFCoefficients(10, 3, 0, 0, MotorControlAlgorithm.LegacyPID);
    private PIDFCoefficients positionPidf = null;

    public SimDcMotor(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override
    public void setPower(double power) {
        double limited = Math.max(-1, Math.min(1, power));
        this.power = mode == RunMode.RUN_TO_POSITION ? Math.abs(limited) : adjust(limited);
        velocity = null;
        send();
    }

    @Override
    public double getPower() {
        return mode == RunMode.RUN_TO_POSITION ? Math.abs(power) : adjust(power);
    }

    @Override
    public void setMode(RunMode mode) {
        mode = mode.migrate();
        if (mode == this.mode) return;
        if (mode == RunMode.RUN_TO_POSITION && target == null) throw new TargetPositionNotSetException();
        this.mode = mode;
        velocity = null;
        bridge.setMotorRegulated(name, mode == RunMode.RUN_USING_ENCODER);
        if (mode == RunMode.STOP_AND_RESET_ENCODER) {
            bridge.setMotorPower(name, 0);
            zero = bridge.getMotorPosition(name);
            bridge.motorEncoderReset(name);
        } else {
            send(); // the power set before carries on, as on a REV hub
        }
    }

    /** In STOP_AND_RESET_ENCODER the motor stays off, whatever its power. */
    private void send() {
        if (!enabled) bridge.setMotorPower(name, 0);
        else if (velocity != null) bridge.runMotorAtVelocity(name, velocity, pidf.p, pidf.i, pidf.d, pidf.f);
        else if (mode == RunMode.RUN_TO_POSITION) bridge.runMotorToPosition(name, zero + target, Math.abs(power));
        else if (mode != RunMode.STOP_AND_RESET_ENCODER) bridge.setMotorPower(name, power);
    }

    @Override
    public void setTargetPosition(int position) {
        target = adjust(position);
        if (mode == RunMode.RUN_TO_POSITION) send();
    }

    @Override public int getTargetPosition() { return target == null ? 0 : adjust(target); }

    @Override
    public int getCurrentPosition() {
        SimClock.read(bridge);
        return adjust(position());
    }

    /** True in RUN_TO_POSITION until the motor is at its target. Always false in the other modes, as on a REV hub. */
    @Override
    public boolean isBusy() {
        SimClock.read(bridge);
        return mode == RunMode.RUN_TO_POSITION && Math.abs(target - position()) > tolerance;
    }

    /** As on a hub, a motor that isn't in a mode that uses the encoder is switched to one. */
    @Override
    public void setVelocity(double ticksPerSecond) {
        if (mode == RunMode.RUN_TO_POSITION) throw missing("setVelocity() with RUN_TO_POSITION");
        mode = RunMode.RUN_USING_ENCODER;
        double next = Math.round(adjust(ticksPerSecond));
        if (velocity != null && velocity == next && enabled) return;
        velocity = next;
        enabled = true;
        send();
    }

    /** In encoder ticks a second. */
    @Override
    public double getVelocity() {
        SimClock.read(bridge);
        return adjust((double) Math.round(bridge.getMotorVelocity(name)));
    }

    /* A number of degrees a second depends on the motor's gearbox, which isn't chosen here. */
    @Override public void setVelocity(double angularRate, AngleUnit unit) { throw missing("setVelocity() with an AngleUnit"); }
    @Override public double getVelocity(AngleUnit unit) { throw missing("getVelocity() with an AngleUnit"); }

    @Override
    public void setPIDFCoefficients(RunMode mode, PIDFCoefficients numbers) {
        if (mode.migrate() == RunMode.RUN_TO_POSITION) { positionPidf = new PIDFCoefficients(numbers); return; }
        if (mode.migrate() != RunMode.RUN_USING_ENCODER) throw new IllegalArgumentException("PIDF coefficients are for RUN_USING_ENCODER or RUN_TO_POSITION");
        pidf = new PIDFCoefficients(numbers);
        if (velocity != null) send();
    }

    @Override
    public PIDFCoefficients getPIDFCoefficients(RunMode mode) {
        if (mode.migrate() == RunMode.RUN_USING_ENCODER) return new PIDFCoefficients(pidf);
        if (positionPidf == null) throw missing("getPIDFCoefficients(RUN_TO_POSITION)");
        return new PIDFCoefficients(positionPidf);
    }

    @Override public void setVelocityPIDFCoefficients(double p, double i, double d, double f) { setPIDFCoefficients(RunMode.RUN_USING_ENCODER, new PIDFCoefficients(p, i, d, f)); }
    @Override public void setPositionPIDFCoefficients(double p) { setPIDFCoefficients(RunMode.RUN_TO_POSITION, new PIDFCoefficients(p, 0, 0, 0)); }
    @Override @Deprecated public void setPIDCoefficients(RunMode mode, PIDCoefficients numbers) { setPIDFCoefficients(mode, new PIDFCoefficients(numbers)); }
    @Override @Deprecated public PIDCoefficients getPIDCoefficients(RunMode mode) { PIDFCoefficients all = getPIDFCoefficients(mode); return new PIDCoefficients(all.p, all.i, all.d); }

    @Override public void setTargetPositionTolerance(int tolerance) { this.tolerance = tolerance; }
    @Override public int getTargetPositionTolerance() { return tolerance; }

    @Override public void setMotorEnable() { enabled = true; send(); }
    @Override public void setMotorDisable() { enabled = false; send(); }
    @Override public boolean isMotorEnabled() { return enabled; }

    @Override public double getCurrent(CurrentUnit unit) { throw missing("getCurrent()"); }
    @Override public double getCurrentAlert(CurrentUnit unit) { throw missing("getCurrentAlert()"); }
    @Override public void setCurrentAlert(double current, CurrentUnit unit) { throw missing("setCurrentAlert()"); }
    @Override public boolean isOverCurrent() { throw missing("isOverCurrent()"); }

    private int position() { return bridge.getMotorPosition(name) - zero; }
    private double adjust(double value) { return direction == Direction.REVERSE ? 0 - value : value; }
    private int adjust(int value) { return direction == Direction.REVERSE ? -value : value; }

    @Override public RunMode getMode() { return mode; }

    @Override
    public void setZeroPowerBehavior(ZeroPowerBehavior behavior) {
        if (behavior == ZeroPowerBehavior.UNKNOWN) throw new IllegalArgumentException("zeroPowerBehavior must be BRAKE or FLOAT");
        zeroPower = behavior;
        bridge.setMotorBrake(name, behavior == ZeroPowerBehavior.BRAKE);
    }

    @Override public ZeroPowerBehavior getZeroPowerBehavior() { return zeroPower; }

    @Override
    @Deprecated
    public void setPowerFloat() {
        setZeroPowerBehavior(ZeroPowerBehavior.FLOAT);
        setPower(0);
    }

    @Override public boolean getPowerFloat() { return zeroPower == ZeroPowerBehavior.FLOAT && power == 0; }

    @Override public void setDirection(Direction direction) { this.direction = direction; }
    @Override public Direction getDirection() { return direction; }
    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Simulated motor"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() { direction = Direction.FORWARD; }
    @Override public void close() {}

    @Override public MotorConfigurationType getMotorType() { throw missing("getMotorType()"); }
    @Override public void setMotorType(MotorConfigurationType motorType) { throw missing("setMotorType()"); }
    @Override public DcMotorController getController() { throw missing("getController()"); }
    @Override public int getPortNumber() { throw missing("getPortNumber()"); }

    private static NotInSimulatorException missing(String method) {
        return new NotInSimulatorException("DcMotor." + method);
    }
}
