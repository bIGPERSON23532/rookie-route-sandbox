package com.qualcomm.robotcore.hardware;

import com.qualcomm.robotcore.util.Range;

/** A color, with each part from 0 to 1. */
public class NormalizedRGBA {
    public float red;
    public float green;
    public float blue;
    public float alpha;

    /** The same color as one number, for the methods of android.graphics.Color. */
    public int toColor() { return part(alpha) << 24 | part(red) << 16 | part(green) << 8 | part(blue); }

    private static int part(float value) { return Range.clip((int) (value * 256), 0, 255); }
}
