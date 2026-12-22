package rookieroute.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaceTest {
    @Test void evensOutSkippedBeatsWithoutLosingTime() {
        Pace pace = new Pace();
        double real = 0, shown = 0;
        for (int i = 1; i <= 6000; i++) {
            double ms = i % 24 == 0 ? 32 : 16, step = pace.step(ms);
            real += ms;
            shown += step;
            if (i > 100) assertEquals(16.7, step, 1.2, "frame " + i);
        }
        assertEquals(real, shown, 25);
    }

    @Test void keepsUpOnSlowAndFastScreens() {
        for (double ms : new double[] {8, 16, 33, 50}) {
            Pace pace = new Pace();
            double shown = 0;
            for (int i = 0; i < 1000; i++) shown += pace.step(ms);
            assertEquals(1000 * ms, shown, 30, ms + " ms frames");
        }
    }

    @Test void catchesUpAtOnceAfterAFreeze() {
        Pace pace = new Pace();
        for (int i = 0; i < 100; i++) pace.step(16.7);
        assertTrue(pace.step(500) > 480);
    }
}
