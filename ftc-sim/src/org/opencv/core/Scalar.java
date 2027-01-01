package org.opencv.core;

import java.util.Arrays;

/** Up to four numbers together, such as the parts of a color. */
public class Scalar {
    public double[] val;

    public Scalar(double v0, double v1, double v2, double v3) { val = new double[] {v0, v1, v2, v3}; }
    public Scalar(double v0, double v1, double v2) { this(v0, v1, v2, 0); }
    public Scalar(double v0, double v1) { this(v0, v1, 0, 0); }
    public Scalar(double v0) { this(v0, 0, 0, 0); }
    public Scalar(double[] vals) { val = new double[4]; set(vals); }

    public void set(double[] vals) { val = vals == null ? new double[4] : Arrays.copyOf(vals, 4); }
    public static Scalar all(double v) { return new Scalar(v, v, v, v); }
    @Override public Scalar clone() { return new Scalar(val); }
    public Scalar mul(Scalar it, double scale) { return new Scalar(val[0] * it.val[0] * scale, val[1] * it.val[1] * scale, val[2] * it.val[2] * scale, val[3] * it.val[3] * scale); }
    public Scalar mul(Scalar it) { return mul(it, 1); }
    public Scalar conj() { return new Scalar(val[0], -val[1], -val[2], -val[3]); }
    public boolean isReal() { return val[1] == 0 && val[2] == 0 && val[3] == 0; }

    @Override public boolean equals(Object other) { return other instanceof Scalar && Arrays.equals(val, ((Scalar) other).val); }
    @Override public int hashCode() { return 31 + Arrays.hashCode(val); }
    @Override public String toString() { return "[" + val[0] + ", " + val[1] + ", " + val[2] + ", " + val[3] + "]"; }
}
