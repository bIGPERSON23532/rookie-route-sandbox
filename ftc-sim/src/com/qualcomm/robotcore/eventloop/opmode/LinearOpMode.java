package com.qualcomm.robotcore.eventloop.opmode;

public abstract class LinearOpMode extends OpMode {
    private static final int SLEEP_SLICE_MS = 1000;

    public LinearOpMode() {}

    public abstract void runOpMode() throws InterruptedException;

    public void waitForStart() {
        while (!isStarted() && !isStopRequested()) {
            idle();
        }
    }

    public final void idle() {
        pause(0);
    }

    public final void sleep(long milliseconds) {
        // Counts the host's time, not the computer's clock, because a simulator may run slower or faster.
        for (long left = milliseconds; left > 0 && !isStopRequested(); left -= SLEEP_SLICE_MS) {
            pause((int) Math.min(left, SLEEP_SLICE_MS));
        }
    }

    public final boolean opModeIsActive() {
        boolean active = !isStopRequested() && isStarted();
        if (active) {
            idle();
        }
        return active;
    }

    public final boolean opModeInInit() {
        return !isStarted() && !isStopRequested();
    }

    public final boolean isStarted() {
        return bridge.isStarted() || Thread.currentThread().isInterrupted();
    }

    public final boolean isStopRequested() {
        return bridge.isStopRequested() || Thread.currentThread().isInterrupted();
    }

    @Override
    final void run() throws InterruptedException {
        runOpMode();
    }

    @Override
    public final void init() {}

    @Override
    public final void init_loop() {}

    @Override
    public final void start() {}

    @Override
    public final void loop() {}

    @Override
    public final void stop() {}
}
