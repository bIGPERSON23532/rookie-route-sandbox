package com.acmerobotics.dashboard;

import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import ftcsim.NotInSimulatorException;
import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * What programs use of FTC Dashboard (https://github.com/acmerobotics/ftc-dashboard), written for the simulator: its telemetry
 * goes to the graphs, its drawings go on the field, and @Config values are on the Tuning tab.
 */
public final class FtcDashboard {
    static final FtcDashboard instance = new FtcDashboard();

    SimDashboard screen = null;
    private int interval = 100;

    private FtcDashboard() {}

    public static FtcDashboard getInstance() { return instance; }

    public void sendTelemetryPacket(TelemetryPacket packet) { if (screen != null) screen.show(packet); }

    public void clearTelemetry() {}

    public Telemetry getTelemetry() { return screen.telemetry; }

    public int getTelemetryTransmissionInterval() { return interval; }

    public void setTelemetryTransmissionInterval(int milliseconds) { interval = milliseconds; }

    public void updateConfig() {}

    public void stopCameraStream() {}

    public void startCameraStream(Object source, double maxFps) { throw new NotInSimulatorException("FtcDashboard.startCameraStream()"); }
}
