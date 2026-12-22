package com.qualcomm.robotcore.hardware;

import java.util.Locale;

/** How a motor corrects its speed: for how wrong it is (p), has been (i) and is becoming (d), and for the target itself (f). */
public class PIDFCoefficients {
    public double p;
    public double i;
    public double d;
    public double f;
    public MotorControlAlgorithm algorithm;

    public PIDFCoefficients() { this(0, 0, 0, 0); }

    public PIDFCoefficients(double p, double i, double d, double f, MotorControlAlgorithm algorithm) {
        this.p = p;
        this.i = i;
        this.d = d;
        this.f = f;
        this.algorithm = algorithm;
    }

    public PIDFCoefficients(double p, double i, double d, double f) { this(p, i, d, f, MotorControlAlgorithm.PIDF); }

    public PIDFCoefficients(PIDFCoefficients them) { this(them.p, them.i, them.d, them.f, them.algorithm); }

    @SuppressWarnings("deprecation")
    public PIDFCoefficients(PIDCoefficients them) { this(them.p, them.i, them.d, 0, MotorControlAlgorithm.LegacyPID); }

    @Override public String toString() { return String.format(Locale.getDefault(), "%s(p=%f i=%f d=%f f=%f alg=%s)", getClass().getSimpleName(), p, i, d, f, algorithm); }
}
