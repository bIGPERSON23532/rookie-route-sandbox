package ftcsim;

import java.util.concurrent.TimeUnit;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.ExposureControl;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.GainControl;

/** Remembers a camera's settings. They change nothing: the simulated camera always sees well. */
public final class SimCameraControls implements ExposureControl, GainControl {
    private static final long LONGEST = 204;
    private static final int MOST_GAIN = 255;
    private Mode mode = Mode.AperturePriority;
    private long exposure = 20;
    private int gain;
    private boolean priority;

    @Override public Mode getMode() { return mode; }
    @Override public boolean setMode(Mode mode) { if (!isModeSupported(mode)) return false; this.mode = mode; return true; }
    @Override public boolean isModeSupported(Mode mode) { return mode == Mode.Manual || mode == Mode.AperturePriority; }
    @Override public long getMinExposure(TimeUnit unit) { return 0; }
    @Override public long getMaxExposure(TimeUnit unit) { return unit.convert(LONGEST, TimeUnit.MILLISECONDS); }
    @Override public long getExposure(TimeUnit unit) { return unit.convert(exposure, TimeUnit.MILLISECONDS); }
    @Override public boolean setExposure(long duration, TimeUnit unit) {
        long next = unit.toMillis(duration);
        if (mode != Mode.Manual || next < 0 || next > LONGEST) return false;
        exposure = next;
        return true;
    }
    @Override public boolean isExposureSupported() { return true; }
    @Override public boolean getAePriority() { return priority; }
    @Override public boolean setAePriority(boolean priority) { this.priority = priority; return true; }

    @Override public int getMinGain() { return 0; }
    @Override public int getMaxGain() { return MOST_GAIN; }
    @Override public int getGain() { return gain; }
    @Override public boolean setGain(int gain) { if (gain < 0 || gain > MOST_GAIN) return false; this.gain = gain; return true; }
}
