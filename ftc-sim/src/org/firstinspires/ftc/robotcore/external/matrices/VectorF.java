package org.firstinspires.ftc.robotcore.external.matrices;

import java.util.Arrays;

/** A few numbers that belong together, such as a place on the field. The SDK's matrices aren't in the simulator. */
public class VectorF {
    protected float[] data;

    public VectorF(float[] data) { this.data = data; }
    public VectorF(float x) { this(new float[] {x}); }
    public VectorF(float x, float y) { this(new float[] {x, y}); }
    public VectorF(float x, float y, float z) { this(new float[] {x, y, z}); }
    public VectorF(float x, float y, float z, float w) { this(new float[] {x, y, z, w}); }

    public static VectorF length(int length) { return new VectorF(new float[length]); }

    public float[] getData() { return data; }
    public int length() { return data.length; }
    public float get(int index) { return data[index]; }
    public void put(int index, float value) { data[index] = value; }

    public float magnitude() { return (float) Math.sqrt(dotProduct(this)); }

    public float dotProduct(VectorF him) {
        sameLength(him);
        float sum = 0;
        for (int i = 0; i < data.length; i++) sum += data[i] * him.data[i];
        return sum;
    }

    public VectorF added(VectorF him) { VectorF next = copy(); next.add(him); return next; }
    public VectorF subtracted(VectorF him) { VectorF next = copy(); next.subtract(him); return next; }
    public VectorF multiplied(float scale) { VectorF next = copy(); next.multiply(scale); return next; }
    public void add(VectorF him) { sameLength(him); for (int i = 0; i < data.length; i++) data[i] += him.data[i]; }
    public void subtract(VectorF him) { sameLength(him); for (int i = 0; i < data.length; i++) data[i] -= him.data[i]; }
    public void multiply(float scale) { for (int i = 0; i < data.length; i++) data[i] *= scale; }

    private VectorF copy() { return new VectorF(data.clone()); }
    private void sameLength(VectorF him) { if (him.data.length != data.length) throw new IllegalArgumentException("vector dimensions are incorrect: length=" + him.data.length); }

    @Override public String toString() {
        StringBuilder text = new StringBuilder("{");
        for (int i = 0; i < data.length; i++) text.append(i == 0 ? "" : " ").append(String.format("%.2f", data[i]));
        return text.append("}").toString();
    }
    @Override public boolean equals(Object other) { return other instanceof VectorF && Arrays.equals(data, ((VectorF) other).data); }
    @Override public int hashCode() { return Arrays.hashCode(data); }
}
