package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** How something is turned in space, as four numbers. */
public class Quaternion {
    public float w;
    public float x;
    public float y;
    public float z;
    public long acquisitionTime;

    public Quaternion() { this(0, 0, 0, 0, 0); }

    public Quaternion(float w, float x, float y, float z, long acquisitionTime) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
        this.acquisitionTime = acquisitionTime;
    }

    public static Quaternion identityQuaternion() { return new Quaternion(1, 0, 0, 0, 0); }

    public float magnitude() { return (float) Math.sqrt(w * w + x * x + y * y + z * z); }

    public Quaternion normalized() {
        float size = magnitude();
        return new Quaternion(w / size, x / size, y / size, z / size, acquisitionTime);
    }

    public Quaternion conjugate() { return new Quaternion(w, -x, -y, -z, acquisitionTime); }
    /** The SDK kept this spelling for old code. */
    public Quaternion congugate() { return conjugate(); }
    public Quaternion inverse() { return normalized().conjugate(); }

    public Quaternion multiply(Quaternion q, long acquisitionTime) {
        return new Quaternion(
                w * q.w - x * q.x - y * q.y - z * q.z,
                w * q.x + x * q.w + y * q.z - z * q.y,
                w * q.y - x * q.z + y * q.w + z * q.x,
                w * q.z + x * q.y - y * q.x + z * q.w, acquisitionTime);
    }

    /** Simulator only: the same turn as an Orientation. */
    public static Quaternion of(Orientation turned) {
        Orientation from = turned.toAxesReference(AxesReference.INTRINSIC);
        int[] axes = from.axesOrder.indices();
        float[] angles = {from.firstAngle, from.secondAngle, from.thirdAngle};
        Quaternion all = identityQuaternion();
        for (int i = 0; i < 3; i++) {
            double half = (from.angleUnit == AngleUnit.DEGREES ? Math.toRadians(angles[i]) : angles[i]) / 2;
            float sin = (float) Math.sin(half);
            all = all.multiply(new Quaternion((float) Math.cos(half), axes[i] == 0 ? sin : 0, axes[i] == 1 ? sin : 0, axes[i] == 2 ? sin : 0, 0), 0);
        }
        return all.normalized();
    }

    private double[][] rotation() {
        double s = 2 / ((double) w * w + (double) x * x + (double) y * y + (double) z * z);
        return new double[][] {
            {1 - s * (y * y + z * z), s * (x * y - z * w), s * (x * z + y * w)},
            {s * (x * y + z * w), 1 - s * (x * x + z * z), s * (y * z - x * w)},
            {s * (x * z - y * w), s * (y * z + x * w), 1 - s * (x * x + y * y)}};
    }

    /** Two sets of angles describe every turn. Like the SDK, this gives the one with the smaller angles. */
    public Orientation toOrientation(AxesReference axesReference, AxesOrder axesOrder, AngleUnit angleUnit) {
        if (axesReference == AxesReference.EXTRINSIC) return toOrientation(AxesReference.INTRINSIC, axesOrder.reverse(), angleUnit).toAxesReference(axesReference);
        double[][] r = rotation();
        int[] axes = axesOrder.indices();
        int i = axes[0], j = axes[1], k = 3 - i - j;
        boolean twice = axes[2] == i; // such as ZXZ
        double way = (j - i + 3) % 3 == 1 ? 1 : -1, first, second, third;
        if (twice) {
            second = Math.acos(Math.max(-1, Math.min(1, r[i][i])));
            first = Math.atan2(r[j][i], -way * r[k][i]);
            third = Math.atan2(r[i][j], way * r[i][k]);
        } else {
            second = Math.asin(Math.max(-1, Math.min(1, way * r[i][k])));
            first = Math.atan2(-way * r[j][k], r[k][k]);
            third = Math.atan2(-way * r[i][j], r[i][i]);
        }
        Orientation one = angles(axesOrder, angleUnit, first, second, third);
        Orientation other = angles(axesOrder, angleUnit, first + Math.PI, twice ? -second : Math.PI - second, third + Math.PI);
        return size(one) <= size(other) ? one : other;
    }

    private Orientation angles(AxesOrder order, AngleUnit unit, double first, double second, double third) {
        return new Orientation(AxesReference.INTRINSIC, order, unit, (float) unit.fromRadians(first), (float) unit.fromRadians(second), (float) unit.fromRadians(third), acquisitionTime);
    }

    private static double size(Orientation o) { return Math.sqrt(o.firstAngle * o.firstAngle + o.secondAngle * o.secondAngle + o.thirdAngle * o.thirdAngle); }

    @Override public String toString() { return String.format(Locale.US, "{w=%.3f, x=%.3f, y=%.3f, z=%.3f}", w, x, y, z); }
}
