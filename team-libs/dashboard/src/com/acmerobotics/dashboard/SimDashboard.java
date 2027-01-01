package com.acmerobotics.dashboard;

import com.acmerobotics.dashboard.telemetry.TelemetryPacket;
import ftcsim.RobotBridge;
import ftcsim.SimTelemetry;
import org.firstinspires.ftc.robotcore.external.Telemetry;

/** Simulator only, not part of FTC Dashboard: where its packets go. */
public abstract class SimDashboard {
    /** It formats as the Driver Station does. */
    final Telemetry telemetry = new SimTelemetry(new RobotBridge() {
        @Override public void setTelemetry(String text) { lines(text); }
        @Override public void setMotorPower(String name, double power) {}
        @Override public boolean isStarted() { return false; }
        @Override public boolean isStopRequested() { return false; }
        @Override public void pause(int milliseconds) {}
        @Override public void readGamepad1(double[] state) {}
        @Override public int getTimeMillis() { return 0; }
    });

    public static void connect(SimDashboard screen) { FtcDashboard.instance.screen = screen; }

    /** Telemetry as text, "caption : value" on each line. */
    protected abstract void lines(String text);

    /** Drawings, an operation on each line. */
    protected abstract void drawing(String operations);

    void show(TelemetryPacket packet) {
        lines(packet.text());
        drawing(packet.fieldOverlay().operations());
    }
}
