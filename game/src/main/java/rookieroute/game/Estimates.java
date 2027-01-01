package rookieroute.game;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** What FIRST doesn't publish, from estimates.properties. Weigh and film the real thing, and correct it there. */
public record Estimates(double pollenGrams, double nectarGrams, double hiveGrams, double hiveHold, double hiveInertia, double hiveDrag, double damperDrag, double damperDegrees,
                        double cellBounce, double tileBounce, double wallBounce, double ballGrip, double ballRoll) {
    public static final Estimates DEFAULT = read();

    private static Estimates read() {
        Properties p = new Properties();
        try (InputStream in = Estimates.class.getResourceAsStream("estimates.properties")) { p.load(in); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        java.util.function.ToDoubleFunction<String> get = name -> Double.parseDouble(p.getProperty(name));
        return new Estimates(get.applyAsDouble("pollen.grams"), get.applyAsDouble("nectar.grams"), get.applyAsDouble("hive.grams"), get.applyAsDouble("hive.hold"), get.applyAsDouble("hive.inertia"), get.applyAsDouble("hive.drag"),
                get.applyAsDouble("damper.drag"), get.applyAsDouble("damper.degrees"), get.applyAsDouble("bounce.cell"), get.applyAsDouble("bounce.tile"), get.applyAsDouble("bounce.wall"), get.applyAsDouble("ball.grip"), get.applyAsDouble("ball.roll"));
    }

    /** The same with every ball this many times as heavy. What holds a HIVE stays, as on a real field. */
    public Estimates withBalls(double times) {
        return new Estimates(pollenGrams * times, nectarGrams * times, hiveGrams, hiveHold, hiveInertia, hiveDrag, damperDrag, damperDegrees, cellBounce, tileBounce, wallBounce, ballGrip, ballRoll);
    }
}
