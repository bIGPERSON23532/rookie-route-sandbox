package ftcsim;

import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.ServoController;
import com.qualcomm.robotcore.util.Range;

public class SimServo implements Servo {
    private final String name;
    private final RobotBridge bridge;
    private Direction direction = Direction.FORWARD;
    private double min = MIN_POSITION;
    private double max = MAX_POSITION;
    /** What the servo itself was told, after direction and range. */
    private double sent = 0;

    public SimServo(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override
    public void setPosition(double position) {
        sent = Range.scale(turn(Range.clip(position, MIN_POSITION, MAX_POSITION)), MIN_POSITION, MAX_POSITION, min, max);
        bridge.setServoPosition(name, sent);
    }

    /** The position last set. Like a real servo, it can't say where it is right now. */
    @Override
    public double getPosition() {
        return Range.clip(turn(Range.scale(sent, min, max, MIN_POSITION, MAX_POSITION)), MIN_POSITION, MAX_POSITION);
    }

    private double turn(double position) { return direction == Direction.REVERSE ? MAX_POSITION - position : position; }

    @Override
    public void scaleRange(double min, double max) {
        double low = Range.clip(min, MIN_POSITION, MAX_POSITION);
        double high = Range.clip(max, MIN_POSITION, MAX_POSITION);
        if (low >= high) throw new IllegalArgumentException("min must be less than max");
        this.min = low;
        this.max = high;
    }

    @Override public void setDirection(Direction direction) { this.direction = direction; }
    @Override public Direction getDirection() { return direction; }
    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Simulated servo"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void close() {}

    @Override
    public void resetDeviceConfigurationForOpMode() {
        direction = Direction.FORWARD;
        min = MIN_POSITION;
        max = MAX_POSITION;
    }

    @Override public ServoController getController() { throw new NotInSimulatorException("Servo.getController()"); }
    @Override public int getPortNumber() { throw new NotInSimulatorException("Servo.getPortNumber()"); }
}
