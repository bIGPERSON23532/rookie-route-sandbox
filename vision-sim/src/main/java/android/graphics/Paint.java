package android.graphics;

/** The color and width to draw with. */
public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;
    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Cap { BUTT, ROUND, SQUARE }
    public enum Join { MITER, ROUND, BEVEL }
    public enum Align { LEFT, CENTER, RIGHT }

    private int color = Color.BLACK;
    private float strokeWidth, textSize = 12;
    private Style style = Style.FILL;
    private Align align = Align.LEFT;

    public Paint() {}
    public Paint(int flags) {}
    public Paint(Paint other) { color = other.color; strokeWidth = other.strokeWidth; textSize = other.textSize; style = other.style; align = other.align; }

    public int getColor() { return color; }
    public void setColor(int color) { this.color = color; }
    public void setARGB(int a, int r, int g, int b) { color = a << 24 | r << 16 | g << 8 | b; }
    public int getAlpha() { return color >>> 24; }
    public void setAlpha(int alpha) { color = color & 0xFFFFFF | alpha << 24; }
    public float getStrokeWidth() { return strokeWidth; }
    public void setStrokeWidth(float width) { strokeWidth = width; }
    public float getTextSize() { return textSize; }
    public void setTextSize(float size) { textSize = size; }
    public Style getStyle() { return style; }
    public void setStyle(Style style) { this.style = style; }
    public Align getTextAlign() { return align; }
    public void setTextAlign(Align align) { this.align = align; }
    public void setAntiAlias(boolean on) {}
    public void setStrokeCap(Cap cap) {}
    public void setStrokeJoin(Join join) {}
    public float measureText(String text) { return text.length() * textSize * 0.55f; }
}
