package com.qualcomm.robotcore.eventloop.opmode;

import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import ftcsim.SimTelemetry;

/** Simulator only, not part of the FTC SDK. Lives here to reach package-private state. */
public final class OpModeRunner {
    private OpModeRunner() {}

    public static void run(OpMode opMode, HardwareMap hardwareMap, RobotBridge bridge)
            throws InterruptedException {
        SimClock.use(bridge);
        opMode.bridge = bridge;
        opMode.hardwareMap = hardwareMap;
        opMode.gamepad1 = new Gamepad();
        opMode.gamepad2 = new Gamepad();
        opMode.telemetry = new SimTelemetry(bridge);
        opMode.refreshGamepad();
        opMode.resetRuntime(); // as the SDK does when Init is pressed
        opMode.run();
    }
}
