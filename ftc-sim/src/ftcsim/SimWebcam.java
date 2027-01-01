package ftcsim;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.internal.system.Deadline;

public class SimWebcam implements WebcamName {
    public final String name;
    public final RobotBridge bridge;

    public SimWebcam(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    @Override public boolean isWebcam() { return true; }
    @Override public boolean isCameraDirection() { return false; }
    @Override public boolean isSwitchable() { return false; }
    @Override public boolean isUnknown() { return false; }
    @Override public boolean requestCameraPermission(Deadline deadline) { return true; }
    @Override public String getUsbDeviceNameIfAttached() { return name; }
    @Override public boolean isAttached() { return true; }

    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Webcam"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}
    @Override public String toString() { return name; }
}
