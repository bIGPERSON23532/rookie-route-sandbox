package org.firstinspires.ftc.robotcore.external.navigation;

/** Which axis to turn around first, second and third. */
public enum AxesOrder {
    XZX, XYX, YXY, YZY, ZYZ, ZXZ, XZY, XYZ, YXZ, YZX, ZYX, ZXY;

    public int[] indices() {
        String name = name();
        return new int[] {name.charAt(0) - 'X', name.charAt(1) - 'X', name.charAt(2) - 'X'};
    }

    public Axis[] axes() {
        int[] at = indices();
        return new Axis[] {Axis.fromIndex(at[0]), Axis.fromIndex(at[1]), Axis.fromIndex(at[2])};
    }

    public AxesOrder reverse() { return valueOf(new StringBuilder(name()).reverse().toString()); }
}
