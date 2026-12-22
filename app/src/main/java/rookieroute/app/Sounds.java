package rookieroute.app;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** Short sounds, made from numbers as on the website, so there are no files. Off until the student turns them on. */
final class Sounds {
    /** Each note: frequency in Hz, start and length in seconds, loudness, and a frequency to slide to or 0. */
    enum Sound {
        INIT(new double[] {520, 0, 0.07, 0.16, 0}),
        START(new double[] {523, 0, 0.1, 0.2, 0}, new double[] {784, 0.09, 0.2, 0.22, 0}),
        STOP(new double[] {523, 0, 0.1, 0.18, 0}, new double[] {349, 0.09, 0.18, 0.18, 0}),
        MISTAKE(new double[] {220, 0, 0.12, 0.25, 0}, new double[] {165, 0.1, 0.22, 0.25, 0}),
        SCORE(new double[] {660, 0, 0.1, 0.22, 0}, new double[] {990, 0.08, 0.2, 0.22, 0}),
        TIP(new double[] {523, 0, 0.14, 0.22, 0}, new double[] {659, 0.11, 0.14, 0.22, 0}, new double[] {784, 0.22, 0.14, 0.22, 0}, new double[] {1047, 0.33, 0.4, 0.25, 0});
        final double[][] notes;
        Sound(double[]... notes) { this.notes = notes; }
    }
    private static final int RATE = 44100;

    /** Opening the speakers can take a moment, so it never happens on the window's thread. */
    private final ExecutorService player = Executors.newSingleThreadExecutor(work -> { Thread t = new Thread(work, "sounds"); t.setDaemon(true); return t; });
    private final Map<Sound, Clip> clips = new EnumMap<>(Sound.class);
    private boolean on;
    private volatile double volume = 1;

    void setOn(boolean next) { on = next; }
    boolean isOn() { return on; }
    /** From 0 to 1. */
    void setVolume(double next) { volume = next; }

    void play(Sound sound) {
        if (!on) return;
        player.execute(() -> {
            try {
                Clip clip = clips.get(sound);
                if (clip == null) {
                    byte[] wave = wave(sound);
                    clip = AudioSystem.getClip();
                    clip.open(new AudioFormat(RATE, 16, 1, true, false), wave, 0, wave.length);
                    clips.put(sound, clip);
                }
                clip.stop();
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                    gain.setValue((float) Math.max(gain.getMinimum(), 20 * Math.log10(Math.max(volume, 1e-4)))); // it counts in decibels
                }
                clip.setFramePosition(0);
                clip.start();
            } catch (Exception noSpeakers) { /* the app works without sound */ }
        });
    }

    void close() { player.execute(() -> clips.values().forEach(Clip::close)); player.shutdown(); }

    /** 16-bit samples of soft triangle waves, with a short fade at both ends so nothing clicks. */
    static byte[] wave(Sound sound) {
        double end = 0;
        for (double[] note : sound.notes) end = Math.max(end, note[1] + note[2]);
        double[] sum = new double[(int) (end * RATE) + RATE / 50];
        for (double[] note : sound.notes) {
            double turn = 0;
            for (int i = 0, n = (int) (note[2] * RATE); i < n; i++) {
                double part = (double) i / n, time = (double) i / RATE;
                turn += (note[4] == 0 ? note[0] : note[0] * Math.pow(note[4] / note[0], part)) / RATE;
                double fade = Math.min(1, time / 0.01) * Math.pow(0.001 / note[3], part) * Math.min(1, (1 - part) * 20);
                sum[(int) (note[1] * RATE) + i] += note[3] * fade * 2 / Math.PI * Math.asin(Math.sin(2 * Math.PI * turn));
            }
        }
        byte[] bytes = new byte[sum.length * 2];
        for (int i = 0; i < sum.length; i++) {
            int value = (int) (Math.max(-1, Math.min(1, sum[i])) * 32767);
            bytes[2 * i] = (byte) value;
            bytes[2 * i + 1] = (byte) (value >> 8);
        }
        return bytes;
    }
}
