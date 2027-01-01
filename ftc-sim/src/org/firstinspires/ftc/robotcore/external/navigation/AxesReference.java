package org.firstinspires.ftc.robotcore.external.navigation;

/** Whether the axes stay where they are while something turns (EXTRINSIC), or turn along with it (INTRINSIC). */
public enum AxesReference {
    EXTRINSIC, INTRINSIC;

    public AxesReference reverse() { return this == EXTRINSIC ? INTRINSIC : EXTRINSIC; }
}
