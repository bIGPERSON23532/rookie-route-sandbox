package com.qualcomm.robotcore.eventloop.opmode;

import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.SimGamepad;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import java.util.HashMap;
import org.firstinspires.ftc.robotcore.external.Telemetry;

public abstract class OpMode {
    /** Keeps values from one OpMode to the next, until the robot restarts. */
    public static final HashMap<String, Object> blackboard = new HashMap<String, Object>();

    public volatile Gamepad gamepad1 = null;
    public volatile Gamepad gamepad2 = null;
    public Telemetry telemetry = null;
    public volatile HardwareMap hardwareMap = null;
    public volatile double time = 0.0;

    // Set by OpModeRunner before the OpMode runs.
    RobotBridge bridge;
    private volatile boolean stopWanted = false;
    private final double[] gamepadState = new double[RobotBridge.GAMEPAD_STATE_LENGTH];
    private volatile long startTime = SimClock.nanoTime();

    public OpMode() {}

    /** Seconds since Init was pressed, or since resetRuntime(). */
    public double getRuntime() {
        return (SimClock.nanoTime() - startTime) / 1e9;
    }

    public void resetRuntime() {
        startTime = SimClock.nanoTime();
    }

    /** Ends this OpMode as the Stop button does. */
    public final void requestOpModeStop() { stopWanted = true; }

    /** Ends this OpMode at once. Code after it doesn't run. */
    public final void terminateOpModeNow() { throw new ForceStopException(); }

    static final class ForceStopException extends RuntimeException {}

    /** True once the Stop button was pressed or the code asked to stop. */
    final boolean isStopping() { return stopWanted || bridge.isStopRequested(); }

    public void updateTelemetry(Telemetry telemetry) {
        telemetry.update();
    }

    public abstract void init();

    public void init_loop() {}

    public void start() {}

    public abstract void loop();

    public void stop() {}

    /** The one place student code waits, so also where the gamepads get fresh values. */
    final void pause(int milliseconds) {
        bridge.pause(milliseconds);
        SimClock.waited();
        refreshGamepad();
    }

    final void refreshGamepad() {
        bridge.readGamepad1(gamepadState);
        SimGamepad.update(gamepad1, gamepadState);
        java.util.Arrays.fill(gamepadState, 0);
        bridge.readGamepad2(gamepadState);
        SimGamepad.update(gamepad2, gamepadState);
    }

    /** Runs init(), start(), loop() and stop() in the SDK's order. LinearOpMode has its own way. */
    void run() throws InterruptedException {
        init();
        while (!bridge.isStarted() && !isStopping()) {
            time = getRuntime();
            init_loop();
            telemetry.update();
            pause(0);
        }
        if (bridge.isStarted() && !isStopping()) {
            time = getRuntime();
            start();
            telemetry.update();
            while (!isStopping()) {
                time = getRuntime();
                loop();
                telemetry.update();
                pause(0);
            }
        }
        time = getRuntime();
        stop();
        telemetry.update();
    }
}
