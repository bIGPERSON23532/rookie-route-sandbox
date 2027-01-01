package org.firstinspires.ftc.robotcore.external.navigation;

/** How something is turned in space, as three turns one after another. */
public class Orientation {
    public AxesReference axesReference;
    public AxesOrder axesOrder;
    public AngleUnit angleUnit;
    public float firstAngle;
    public float secondAngle;
    public float thirdAngle;
    public long acquisitionTime;

    public Orientation() { this(AxesReference.EXTRINSIC, AxesOrder.XYZ, AngleUnit.RADIANS, 0, 0, 0, 0); }

    public Orientation(AxesReference axesReference, AxesOrder axesOrder, AngleUnit angleUnit, float firstAngle, float secondAngle, float thirdAngle, long acquisitionTime) {
        this.axesReference = axesReference;
        this.axesOrder = axesOrder;
        this.angleUnit = angleUnit;
        this.firstAngle = firstAngle;
        this.secondAngle = secondAngle;
        this.thirdAngle = thirdAngle;
        this.acquisitionTime = acquisitionTime;
    }

    public Orientation toAngleUnit(AngleUnit angleUnit) {
        if (angleUnit == this.angleUnit) return this;
        return new Orientation(axesReference, axesOrder, angleUnit, angleUnit.fromUnit(this.angleUnit, firstAngle),
                angleUnit.fromUnit(this.angleUnit, secondAngle), angleUnit.fromUnit(this.angleUnit, thirdAngle), acquisitionTime);
    }

    /** The same turns around moving axes are the opposite order around still ones. */
    public Orientation toAxesReference(AxesReference axesReference) {
        if (axesReference == this.axesReference) return this;
        return new Orientation(axesReference, axesOrder.reverse(), angleUnit, thirdAngle, secondAngle, firstAngle, acquisitionTime);
    }

    public Orientation toAxesOrder(AxesOrder axesOrder) {
        if (axesOrder == this.axesOrder) return this;
        Orientation next = Quaternion.of(this).toOrientation(axesReference, axesOrder, angleUnit);
        next.acquisitionTime = acquisitionTime;
        return next;
    }

    @Override public String toString() {
        return String.format(angleUnit == AngleUnit.DEGREES ? "{%s %s %.0f %.0f %.0f}" : "{%s %s %.3f %.3f %.3f}",
                axesReference, axesOrder, firstAngle, secondAngle, thirdAngle);
    }
}
