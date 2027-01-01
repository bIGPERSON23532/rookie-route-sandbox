package rookieroute.app;

import java.io.File;
import java.nio.file.*;
import javafx.animation.AnimationTimer;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.stage.Stage;
import rookieroute.game.*;
import rookieroute.sim.*;

/** Shows the whole BIOBUZZ field with every ball rolling, and counts frames. */
public final class FieldTrial extends Application {
    /** Java won't start a JavaFX class directly from a plain class path. */
    public static final class Go { public static void main(String[] a) { Application.launch(FieldTrial.class, a); } }
    @Override public void start(Stage stage) {
        boolean light = getParameters().getRaw().contains("light"), still = getParameters().getRaw().contains("still");
        Look look = light ? Look.LIGHT : Look.DARK;
        RobotSetup setup = RobotSetup.of(RobotSetup.Kind.FORAGER);
        World world = new World(setup.kind(), Setting.of(setup.kind()), Variation.NONE);
        FieldView view = new FieldView(look, new RobotModel(look, setup));
        view.setLook(look, new RobotModel(look, setup), Field.BIOBUZZ);
        stage.setScene(new Scene(view, 1366, 768)); stage.setMaximized(!still); stage.show();
        FrameTimes times = new FrameTimes(); long[] last = {0}; double[] time = {0, 0, 0}; world.startMatch();
        String camera = getParameters().getNamed().get("camera"); if (camera != null) view.setCamera(FieldView.Camera.valueOf(camera));
        new AnimationTimer() { @Override public void handle(long now) {
            double ms = last[0] == 0 ? 16 : (now - last[0]) / 1e6; last[0] = now; time[0] += ms;
            long t = System.nanoTime();
            if (!still) { world.drive(Math.sin(time[0] / 900), 0.4); if (time[0] > time[1]) { world.kick(); time[1] = time[0] + 1500; } for (int i = 0; i < Math.min(8, Math.round(ms / 5)); i++) world.step(0.005); }
            view.show(world.state(), ms / 1000); time[2] = Math.max(time[2], (System.nanoTime() - t) / 1e6);
            if (time[0] > 3000) times.add(ms);
            if (time[0] > (still ? 2500 : 18000)) { stop();
                try { String out = getParameters().getNamed().get("out");
                    javax.imageio.ImageIO.write(Screenshots.copy(view.snapshot(null, null)), "png", new File(out + ".png"));
                    Files.writeString(Path.of(out + ".txt"), String.format("%.1f%% shown, %.1f a second, freezes %d, longest %.0f ms, longest step %.0f ms, %s%n", times.shownPercent(), times.perSecond(), times.freezes(), times.longest(), time[2], com.sun.prism.GraphicsPipeline.getPipeline().getClass().getSimpleName()));
                } catch (Exception e) { e.printStackTrace(); }
                stage.close(); }
        } }.start();
    }
}
