package ftcsim;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.ServoController;
import com.qualcomm.robotcore.util.Range;

public class SimCrServo implements CRServo {
    private final String name;
    private final RobotBridge bridge;
    private Direction direction = Direction.FORWARD;
    /** What the servo itself was told, after direction. */
    private double sent = 0;

    public SimCrServo(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override
    public void setPower(double power) {
        sent = Range.clip(turn(power), -1.0, 1.0);
        bridge.setServoPower(name, sent);
    }

    @Override public double getPower() { return turn(sent); }
    private double turn(double power) { return direction == Direction.REVERSE ? 0 - power : power; }

    @Override public void setDirection(Direction direction) { this.direction = direction; }
    @Override public Direction getDirection() { return direction; }
    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Simulated continuous servo"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() { direction = Direction.FORWARD; }
    @Override public void close() {}

    @Override public ServoController getController() { throw new NotInSimulatorException("CRServo.getController()"); }
    @Override public int getPortNumber() { throw new NotInSimulatorException("CRServo.getPortNumber()"); }
}
