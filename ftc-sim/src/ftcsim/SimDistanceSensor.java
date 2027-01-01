package ftcsim;

import com.qualcomm.hardware.rev.Rev2mDistanceSensor;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class SimDistanceSensor extends Rev2mDistanceSensor {
    private final String name;
    private final RobotBridge bridge;

    public SimDistanceSensor(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override
    public double getDistance(DistanceUnit unit) {
        SimClock.read(bridge);
        return unit.fromMeters(bridge.getDistance(name));
    }

    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}
}
