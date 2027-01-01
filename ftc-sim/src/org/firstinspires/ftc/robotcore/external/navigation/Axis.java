package org.firstinspires.ftc.robotcore.external.navigation;

public enum Axis {
    X(0), Y(1), Z(2), UNKNOWN(-1);

    public int index;

    Axis(int index) { this.index = index; }

    public static Axis fromIndex(int index) { return index >= 0 && index < 3 ? values()[index] : UNKNOWN; }
}
