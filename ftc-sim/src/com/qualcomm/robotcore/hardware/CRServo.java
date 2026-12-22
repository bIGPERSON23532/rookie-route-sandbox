package com.qualcomm.robotcore.hardware;

/** A servo that keeps turning, like a small motor. */
public interface CRServo extends DcMotorSimple {
    ServoController getController();
    int getPortNumber();
}
