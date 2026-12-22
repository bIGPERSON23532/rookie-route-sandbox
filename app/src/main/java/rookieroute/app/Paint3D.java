package rookieroute.app;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.Material;
import javafx.scene.paint.PhongMaterial;

/** Plain, flat materials for the 3D view. */
final class Paint3D {
    private Paint3D() {}

    /** The robot's colours, or a see-through version of them. */
    static Function<String, Material> parts(Look look, boolean seeThrough) {
        Map<String, Material> made = new HashMap<>();
        return name -> made.computeIfAbsent(name, n -> {
            Color c = look.part(n);
            return new PhongMaterial(seeThrough ? Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.5) : c);
        });
    }

    /** Exactly this colour, whatever the lights do. */
    static Material unlit(Color colour) {
        WritableImage image = new WritableImage(1, 1);
        image.getPixelWriter().setColor(0, 0, colour);
        PhongMaterial material = new PhongMaterial(Color.BLACK);
        material.setSelfIlluminationMap(image);
        return material;
    }
}
