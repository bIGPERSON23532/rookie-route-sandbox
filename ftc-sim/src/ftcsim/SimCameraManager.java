package ftcsim;

import java.util.List;
import org.firstinspires.ftc.robotcore.external.hardware.camera.BuiltinCameraDirection;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraManager;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.internal.camera.delegating.SwitchableCameraName;
import org.firstinspires.ftc.robotcore.internal.system.Deadline;

public class SimCameraManager implements CameraManager {
    /** A few webcams, of which one is on at a time. The first one is on at the start. */
    public static final class Switchable implements SwitchableCameraName {
        public final SimWebcam[] members;
        private Switchable(SimWebcam[] members) { this.members = members; }
        @Override public boolean isWebcam() { return false; }
        @Override public boolean isCameraDirection() { return false; }
        @Override public boolean isSwitchable() { return true; }
        @Override public boolean isUnknown() { return false; }
        @Override public boolean requestCameraPermission(Deadline deadline) { return true; }
    }

    @Override public SwitchableCameraName nameForSwitchableCamera(CameraName... cameraNames) {
        if (cameraNames.length == 0) throw new IllegalArgumentException("A switchable camera needs at least one webcam");
        SimWebcam[] members = new SimWebcam[cameraNames.length];
        for (int i = 0; i < members.length; i++) {
            if (!(cameraNames[i] instanceof SimWebcam)) throw new NotInSimulatorException("Switching to a camera that isn't a webcam");
            members[i] = (SimWebcam) cameraNames[i];
        }
        return new Switchable(members);
    }

    @Override public List<WebcamName> getAllWebcams() { throw new NotInSimulatorException("CameraManager.getAllWebcams()"); }
    @Override public CameraName nameFromCameraDirection(BuiltinCameraDirection direction) { throw new NotInSimulatorException("A phone's own camera"); }
    @Override public CameraName nameForUnknownCamera() { throw new NotInSimulatorException("CameraManager.nameForUnknownCamera()"); }
}
