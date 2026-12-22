package com.qualcomm.robotcore.exception;

public class TargetPositionNotSetException extends RuntimeException {
    public TargetPositionNotSetException() {
        super("Set a target position before switching to RUN_TO_POSITION mode");
    }
}
