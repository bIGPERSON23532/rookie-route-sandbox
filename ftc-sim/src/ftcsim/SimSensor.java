package ftcsim;

import com.qualcomm.robotcore.hardware.HardwareDevice;

/** What every simulated sensor has in common. */
abstract class SimSensor implements HardwareDevice {
    final String name;
    final RobotBridge bridge;

    SimSensor(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}
}
