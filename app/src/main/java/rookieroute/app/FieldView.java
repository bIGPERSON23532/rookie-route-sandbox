package rookieroute.app;

import ftcsim.FieldTag;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.AmbientLight;
import javafx.scene.DirectionalLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SnapshotParameters;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Material;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Transform;
import javafx.scene.transform.Translate;
import rookieroute.sim.BlockState;
import rookieroute.sim.CameraView;
import rookieroute.game.Staging;
import rookieroute.sim.Field;
import rookieroute.sim.FieldState;
import rookieroute.sim.PieceColor;
import rookieroute.sim.GoalShape;
import rookieroute.sim.Lens;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotState;
import rookieroute.sim.SensorShape;
import rookieroute.sim.World;

/** The field, the robot and the blocks in 3D. Drag to look around, scroll to zoom. */
final class FieldView extends Region {
    enum Camera { FREE("Free"), FOLLOW("Follow"), ABOVE("Above"), DRIVER("Driver"); final String label; Camera(String label) { this.label = label; } }

    private Field field = Field.BLOCKS;
    private double SIZE = World.FIELD_SIZE;
    /** Null on a field other than BIOBUZZ. */
    private MatchField matchField;
    private static final int DOTS = 36;
    /** Dots that stay lit behind the robot, and how many of the oldest fade out. */
    private static final int TRAIL = 240, FADING = 60, SHADES = 10;

    /** Where the camera looks (x, y, z), then its angle around, angle above, and distance. */
    private double[] aim = {0, 0, 0.05, 1.3, 0.7, 6.9}, eased;
    private final Group ground = new Group(), robot = new Group(), lastDrawn = new Group(), trail = new Group(), blocks = new Group(), blockSpots = new Group(), goalPlace = new Group(), clear = new Group();
    private final List<Affine> blocksAt = new ArrayList<>();
    private List<BlockState> drawn = List.of();
    private final Translate robotAt = new Translate();
    private final Rotate robotTurn = new Rotate(0, Rotate.Y_AXIS);
    /** What the program drew on the floor, and the real robot from a log. */
    private final Group drawings = new Group(), ghost = new Group();
    private rookieroute.sim.Session.Drawing drawnNow;
    private RobotModel ghostModel;
    private final Translate ghostAt = new Translate();
    private final Rotate ghostTurn = new Rotate(0, Rotate.Y_AXIS);
    private Hands hands;
    /** What is held with the mouse: -2 for nothing, -1 for the robot, or a piece's number. */
    private int held = -2;
    private RobotState robotNow = World.START;
    private final Affine cameraAt = new Affine();
    private final PerspectiveCamera eye = new PerspectiveCamera(true);
    private final SubScene scene;
    private final Map<Integer, MeshView> lit = new LinkedHashMap<>();
    private final List<Material> trailShades = new ArrayList<>();
    private final TriangleMesh litDot = (TriangleMesh) ((MeshView) new Solid().dot("dot", 0.024, 0, 0.0016, 0).build(c -> null).getChildren().get(0)).getMesh();
    private RobotModel model;
    private Look look;
    /** Null until a field with a goal is shown. */
    private GoalModel goal;
    /** One ball's shape, shared by all of them. */
    private Group ball;
    private Camera camera = Camera.FREE;
    private final Label score = Ui.label("", "soft", "score");
    private Runnable cameraMoved = () -> {};
    private double dragX, dragY;
    private boolean glides = true;
    /** True if this is what a camera on the robot sees, which is everything but the robot itself. */
    private final boolean onRobot;

    FieldView(Look look, RobotModel model) { this(look, model, false); }

    /** What a camera on this robot sees. Always the dark field, because that is what the student's code gets. */
    static FieldView fromRobot(RobotSetup setup) { return new FieldView(Look.DARK, new RobotModel(Look.DARK, setup), true); }

    private FieldView(Look look, RobotModel model, boolean onRobot) {
        this.onRobot = onRobot;
        // JavaFX has y pointing down. Half a turn around x lets everything in here have y up.
        Group world = new Group();
        world.getTransforms().add(new Rotate(180, Rotate.X_AXIS));
        eye.setNearClip(0.05);
        eye.setFarClip(30);
        eye.getTransforms().add(cameraAt);
        DirectionalLight key = new DirectionalLight(Color.gray(0.2)), rim = new DirectionalLight(Color.gray(0.06));
        key.setDirection(new javafx.geometry.Point3D(-0.5, -1.6, -0.9));
        rim.setDirection(new javafx.geometry.Point3D(1, -0.5, 0.8));
        robot.getTransforms().addAll(robotAt, robotTurn);
        lastDrawn.getTransforms().addAll(robotAt, robotTurn);
        ghost.getTransforms().addAll(ghostAt, ghostTurn);
        ghost.setVisible(false);
        world.getChildren().addAll(new AmbientLight(Color.gray(0.77)), key, rim, ground, trail, drawings, blockSpots, goalPlace, blocks, robot, lastDrawn, ghost, clear, eye);
        scene = new SubScene(new Group(world), 100, 100, true, SceneAntialiasing.BALANCED);
        scene.setCamera(eye);
        getChildren().add(scene);
        setMinSize(0, 0);
        setLook(look, model);
        if (onRobot) { robot.setVisible(false); lastDrawn.setVisible(false); trail.setVisible(false); setMouseTransparent(true); return; }
        getChildren().add(score);
        getStyleClass().add("field");
        setOnMousePressed(e -> { dragX = e.getX(); dragY = e.getY(); held = hands != null && hands.may() ? under(e.getX(), e.getY()) : -2; requestFocus(); });
        setOnMouseReleased(e -> held = -2);
        setOnMouseDragged(e -> {
            if (held != -2) {
                double[] at = onFloor(e.getX(), e.getY(), 0);
                if (at == null) return;
                if (held >= 0) hands.piece(held, at[0], at[1]);
                else if (e.isShiftDown()) hands.robot(robotNow.x(), robotNow.y(), Math.atan2(at[1] - robotNow.y(), at[0] - robotNow.x()));
                else hands.robot(at[0], at[1], robotNow.heading());
                return;
            }
            if (camera != Camera.FREE) { camera = Camera.FREE; cameraMoved.run(); }
            aim[3] += (e.getX() - dragX) * 0.008;
            aim[4] = Math.min(1.45, Math.max(0.06, aim[4] + (e.getY() - dragY) * 0.006));
            dragX = e.getX();
            dragY = e.getY();
        });
        setOnScroll(e -> aim[5] = Math.min(9, Math.max(0.9, aim[5] * Math.exp(-e.getDeltaY() * 0.0016))));
    }

    @Override protected void layoutChildren() {
        scene.setWidth(Math.max(1, getWidth()));
        scene.setHeight(Math.max(1, getHeight()));
        scene.relocate(0, 0);
        if (onRobot) { eye.setVerticalFieldOfView(true); eye.setFieldOfView(Lens.VIEW); return; }
        double width = Math.min(Math.max(0, getWidth() - 40), Math.ceil(score.prefWidth(-1)));
        score.resizeRelocate(20, 16, width, score.prefHeight(width));
        score.setVisible(!score.getText().isEmpty());
        // In a narrow view the width decides, so the whole field still fits.
        double shape = getWidth() / Math.max(1, getHeight());
        eye.setVerticalFieldOfView(shape > 1.35);
        eye.setFieldOfView(shape > 1.35 ? 32 : 42);
    }

    /** Somebody who moves things on the field by hand. */
    interface Hands { boolean may(); void robot(double x, double y, double heading); void piece(int i, double x, double y); }
    void setHands(Hands next) { hands = next; }

    /** Where the mouse points at this height, in metres from the corner. Null above the horizon. */
    private double[] onFloor(double mouseX, double mouseY, double up) {
        double w = Math.max(1, getWidth()), h = Math.max(1, getHeight()), half = Math.tan(Math.toRadians(eye.getFieldOfView() / 2)), per = 2 * half / (eye.isVerticalFieldOfView() ? h : w);
        double cx = (mouseX - w / 2) * per, cy = (mouseY - h / 2) * per;
        double dx = cameraAt.getMxx() * cx + cameraAt.getMxy() * cy + cameraAt.getMxz(), dy = cameraAt.getMyx() * cx + cameraAt.getMyy() * cy + cameraAt.getMyz(), dz = cameraAt.getMzx() * cx + cameraAt.getMzy() * cy + cameraAt.getMzz();
        if (dy > -1e-4) return null;
        double far = (up - cameraAt.getTy()) / dy;
        return new double[] {cameraAt.getTx() + dx * far + SIZE / 2, SIZE / 2 - cameraAt.getTz() - dz * far};
    }
    private int under(double mouseX, double mouseY) {
        int found = -2;
        double nearest = 0.09;
        for (int i = 0; i < drawn.size(); i++) {
            BlockState b = drawn.get(i);
            double[] at = onFloor(mouseX, mouseY, b.z());
            if (at == null || b.z() > 0.2) continue;
            double far = Math.hypot(at[0] - b.x(), at[1] - b.y());
            if (far < nearest) { nearest = far; found = i; }
        }
        if (found >= 0) return found;
        double[] at = onFloor(mouseX, mouseY, 0.1);
        return at != null && Math.hypot(at[0] - robotNow.x(), at[1] - robotNow.y()) < 0.24 ? -1 : -2;
    }

    /** The real robot from a log, see-through. Null for none. Metres from the corner. */
    void showGhost(double[] at) {
        ghost.setVisible(at != null);
        if (at == null) return;
        if (ghostModel == null || ghostModel.setup != model.setup) {
            ghostModel = new RobotModel(look, model.setup);
            ghost.getChildren().setAll(ghostModel.node);
            PhongMaterial pale = new PhongMaterial(Color.web("#35b4ff", 0.3));
            tint(ghostModel.node, pale);
        }
        ghostAt.setX(at[0] - SIZE / 2);
        ghostAt.setZ(SIZE / 2 - at[1]);
        ghostTurn.setAngle(Math.toDegrees(at[2]));
    }
    private static void tint(Node node, Material to) { if (node instanceof MeshView mesh) mesh.setMaterial(to); else if (node instanceof Group group) group.getChildren().forEach(n -> tint(n, to)); }

    /** Pedro's path, and what the program drew with FTC Dashboard. Null for nothing. */
    void draw(rookieroute.sim.Session.Drawing next) {
        if (next == drawnNow) return;
        drawnNow = next;
        drawings.getChildren().clear();
        if (next == null) return;
        FloorLines lines = new FloorLines(SIZE, look);
        lines.pedro(next.path(), next.pose());
        lines.dashboard(next.lines());
        drawings.getChildren().setAll(lines.build());
    }

    private boolean close;
    private Camera beforeClose;
    /** Back to where the camera was before. */
    void stepBack() { if (close) setCamera(beforeClose); }
    /** Stands close to the robot, to look at how it is built. */
    void closeUp() { if (!close) beforeClose = camera; close = true; camera = Camera.FREE; aim = new double[] {robotAt.getX(), 0.14, robotAt.getZ(), aim[3], 0.42, 1.5}; }

    void setLook(Look look, RobotModel model) { setLook(look, model, field); }
    void setLook(Look look, RobotModel model, Field on) {
        if (on != field) { clearTrail(); field = on; SIZE = on.size; aim = view(camera, on != Field.BLOCKS); }
        this.model = model;
        scene.setFill(look.ground);
        Solid dots = new Solid();
        for (int i = 0; i < DOTS * DOTS; i++) dots.dot("dot", 0.0095, spotX(i), 0.001, spotZ(i));
        double half = SIZE / 2 + 0.015;
        Solid walls = new Solid();
        for (int side : new int[] {-1, 1}) walls.box("wall", SIZE + 0.06, 0.08, 0.03, 0, 0.035, side * half, 0.012).box("wall", 0.03, 0.08, SIZE, side * half, 0.035, 0, 0.012);
        boolean biobuzz = field == Field.BIOBUZZ;
        matchField = biobuzz ? new MatchField(look) : null;
        ground.getChildren().setAll(dots.build(c -> Paint3D.unlit(look.dot)), biobuzz ? matchField.solid : walls.build(c -> new PhongMaterial(look.wall)));
        clear.getChildren().setAll(biobuzz ? List.of(matchField.clear) : List.of());
        if (!biobuzz && model.setup.hasCamera()) for (FieldTag tag : FieldTag.ALL) ground.getChildren().add(TagBoard.build(tag, look));
        robot.getChildren().setAll(spot(look.spot, 0.34f), model.node);
        lastDrawn.getChildren().setAll(model.seeThrough);
        goal = null;
        ball = null;
        score.setText("");
        goalPlace.getChildren().clear();
        blocks.getChildren().clear();
        blockSpots.getChildren().clear();
        blocksAt.clear();
        drawn = List.of();
        drawnNow = null;
        drawings.getChildren().clear();
        ghostModel = null;
        this.look = look;
        trailShades.clear();
        for (int i = 0; i <= SHADES; i++) trailShades.add(Paint3D.unlit(look.dot.interpolate(Look.RED, 0.3 + 0.7 * i / SHADES)));
        shadeTrail();
    }

    /** A soft dark spot that keeps the robot or a block on the ground, and shows where a lifted one is. */
    private static MeshView spot(double darkness, float w) {
        int n = 128;
        WritableImage fade = new WritableImage(n, n);
        for (int x = 0; x < n; x++) for (int y = 0; y < n; y++) {
            double r = Math.min(1, Math.hypot(x - n / 2.0, y - n / 2.0) / (n / 2.0));
            double alpha = r < 0.55 ? 1 - 0.15 * r / 0.55 : 0.85 * (1 - (r - 0.55) / 0.45);
            fade.getPixelWriter().setColor(x, y, Color.color(0, 0, 0, Math.max(0, alpha) * darkness));
        }
        PhongMaterial material = new PhongMaterial(Color.WHITE);
        material.setDiffuseMap(fade);
        TriangleMesh mesh = new TriangleMesh();
        mesh.getPoints().setAll(-w, 0.002f, -w, w, 0.002f, -w, w, 0.002f, w, -w, 0.002f, w);
        mesh.getTexCoords().setAll(0, 0, 1, 0, 1, 1, 0, 1);
        mesh.getFaces().setAll(0, 0, 2, 2, 1, 1, 0, 0, 3, 3, 2, 2);
        MeshView spot = new MeshView(mesh);
        spot.setMaterial(material);
        spot.setCullFace(CullFace.NONE);
        return spot;
    }

    private double spotX(int i) { return (i % DOTS + 0.5) * SIZE / DOTS - SIZE / 2; }
    private double spotZ(int i) { return (i / DOTS + 0.5) * SIZE / DOTS - SIZE / 2; }

    RobotModel model() { return model; }
    Camera camera() { return camera; }
    /** Called when dragging switches the camera to Free. */
    void onCameraMoved(Runnable action) { cameraMoved = action; }
    void setCamera(Camera next) { close = false; camera = next; aim = view(next, goal != null); }

    /** With a goal on the field, the camera stands farther back so that its top is in view. */
    private double[] view(Camera camera, boolean tall) {
        return switch (camera) {
            case FREE, FOLLOW -> field == Field.BIOBUZZ ? new double[] {0, 0.55, 0.05, 1.3, 0.7, 7.9} : new double[] {0, 0, 0.05, 1.3, 0.7, 6.9}; // the HIVE stays under the score
            case ABOVE -> new double[] {0, 0, 0.001, Math.PI / 2, 1.5533, 6.9};
            case DRIVER -> field == Field.BIOBUZZ ? new double[] {0, 0.5, 0, Math.PI / 2, 0.33, 5.6} : tall ? new double[] {0, 0.42, 0, Math.PI / 2, 0.36, 5.2} : new double[] {0, 0.1, 0, Math.PI / 2, 0.42, 4.6};
        };
    }

    void setTrailShown(boolean on) { trail.setVisible(on); }
    /** Off for people who get dizzy: the camera is where it should be at once. */
    void setGlides(boolean on) { glides = on; }

    void clearTrail() { lit.clear(); trail.getChildren().clear(); }

    /** Draws the robot here and moves the camera on. */
    void show(FieldState state, double seconds) {
        place(state);
        double x = robotAt.getX(), z = robotAt.getZ();
        lightPath(x, z);
        if (camera == Camera.FOLLOW) aim = new double[] {x, goal == null ? 0.15 : 0.72, z, Math.PI - state.robot().heading(), goal == null ? 0.45 : 0.36, goal == null ? 2.3 : 3.9};
        moveCamera(seconds);
    }

    /** Shows this picture of the robot's camera. */
    void show(CameraView view) {
        FieldState state = view.field();
        place(state);
        RobotState robot = state.robot();
        for (int i = 0; i < state.blocks().size(); i++) {
            BlockState b = state.blocks().get(i);
            boolean loaded = state.goal() != null && b.z() < 0.4 && Math.hypot(b.x() - robot.x(), b.y() - robot.y()) < World.ROBOT_SIZE / 2; // a ball in the robot
            blocks.getChildren().get(i).setVisible(!loaded);
            blockSpots.getChildren().get(i).setVisible(!loaded);
        }
        SensorShape at = SensorShape.of(model.setup, RobotSetup.Type.CAMERA, view.camera().place());
        double c = Math.cos(robot.heading()), s = Math.sin(robot.heading()), facing = robot.heading() + Math.toRadians(at.turned()), ahead = Math.cos(facing), across = Math.sin(facing);
        double x = robot.x() + at.forward() * c - at.left() * s, y = robot.y() + at.forward() * s + at.left() * c;
        cameraAt.setToTransform(across, 0, ahead, x - SIZE / 2, 0, -1, 0, at.up(), ahead, 0, -across, SIZE / 2 - y);
    }

    /** The field dots that are lit, oldest first. */
    int[] trail() { return lit.keySet().stream().mapToInt(i -> i).toArray(); }

    /** A picture of the robot here with this trail, for a view that isn't on screen. */
    Image picture(FieldState state, int[] path, double width, double height, double scale) { return picture(state, path, width, height, scale, 2.7); }
    Image picture(FieldState state, int[] path, double width, double height, double scale, double distance) {
        resize(width, height);
        layout();
        clearTrail();
        for (int i : path) if (i >= 0 && i < DOTS * DOTS) light(i);
        shadeTrail();
        place(state);
        eased = new double[] {robotAt.getX(), distance < 2 ? 0.14 : 0.08, robotAt.getZ(), 1.2, distance < 2 ? 0.45 : 0.6, distance};
        aimCamera();
        SnapshotParameters sharp = new SnapshotParameters();
        sharp.setTransform(Transform.scale(scale, scale));
        return scene.snapshot(sharp, null);
    }

    private void place(FieldState field) {
        if (field.goal() != null && goal == null) { goal = new GoalModel(look); if (!close) aim = view(camera, true); goalPlace.getChildren().setAll(goal.node); }
        if (goal != null && field.goal() != null) {
            goal.show(field.goal());
            String robot = "In the robot: " + field.carried() + " of " + World.ROOM + (field.carried() == World.ROOM ? " (full)" : "");
            String inside = "In the goal: " + field.goal().inside() + ", tips at " + GoalShape.FULL, tips = "Tipped: " + field.goal().tips();
            String text = (robot + "    " + inside + "    " + tips).replace(" ", "\u00a0").replace("\u00a0\u00a0\u00a0\u00a0", "\u00a0\u00a0\u00a0 "); // only breaks between them
            if (!text.equals(score.getText())) { score.setText(text); requestLayout(); }
        }
        if (matchField != null && field.match() != null) matchField.show(field.match());
        placeBlocks(field.blocks(), this.field != Field.BLOCKS);
        RobotState state = robotNow = field.robot();
        double x = state.x() - SIZE / 2, z = SIZE / 2 - state.y();
        robotAt.setX(x);
        robotAt.setZ(z);
        robotTurn.setAngle(Math.toDegrees(state.heading()));
        model.show(state);
    }

    private void placeBlocks(List<BlockState> now, boolean balls) {
        while (blocksAt.size() < now.size()) {
            int i = blocksAt.size();
            boolean colored = model.setup.seesColors() || field == Field.BIOBUZZ;
            Color colour = colored ? look.piece(PieceColor.of(field, i)) : i % 3 == 1 ? look.otherBlock : look.block;
            Group block = balls ? ball(colored ? colour : look.ball) : new Solid().box("block", World.BLOCK, World.BLOCK, World.BLOCK, 0, 0, 0, 0.013).build(c -> new PhongMaterial(colour));
            Affine at = new Affine();
            block.getTransforms().add(at);
            if (field == Field.BIOBUZZ && Staging.piece(i).isNectar()) { double big = Staging.piece(i).inches / 2.8; block.getTransforms().add(new javafx.scene.transform.Scale(big, big, big)); }
            blocks.getChildren().add(block);
            blockSpots.getChildren().add(spot(look.spot * 0.8, balls ? 0.055f : 0.065f));
            blocksAt.add(at);
        }
        for (int i = 0; i < now.size(); i++) {
            BlockState b = now.get(i);
            if (i < drawn.size() && drawn.get(i).equals(b)) continue; // most blocks lie still
            // The field has z up and y away; here y is up and z comes closer.
            double w = b.qw(), x = b.qx(), y = b.qz(), z = -b.qy();
            blocksAt.get(i).setToTransform(1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y), b.x() - SIZE / 2,
                    2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x), b.z(),
                    2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y), SIZE / 2 - b.y());
            Node under = blockSpots.getChildren().get(i);
            under.setTranslateX(b.x() - SIZE / 2);
            under.setTranslateZ(SIZE / 2 - b.y());
        }
        drawn = now;
    }

    /** A light plastic ball with holes, so you can see it roll. */
    private Group ball(Color colour) {
        double r = World.BALL, k = 45;
        if (ball == null) {
            Solid s = new Solid().ball("ball", r);
            Transform[] ways = {Solid.HERE, Solid.turn(90, Rotate.X_AXIS), Solid.turn(90, Rotate.Y_AXIS), Solid.chain(Solid.turn(k, Rotate.Y_AXIS), Solid.turn(35, Rotate.X_AXIS)), Solid.chain(Solid.turn(-k, Rotate.Y_AXIS), Solid.turn(35, Rotate.X_AXIS)),
                    Solid.chain(Solid.turn(k, Rotate.Y_AXIS), Solid.turn(-35, Rotate.X_AXIS)), Solid.chain(Solid.turn(-k, Rotate.Y_AXIS), Solid.turn(-35, Rotate.X_AXIS))};
            for (Transform way : ways) for (int side : new int[] {0, 180}) s.at(Solid.chain(way, Solid.turn(90 + side, Rotate.X_AXIS))).dot("hole", r * 0.2, 0, r * 0.982, 0);
            Material skin = new PhongMaterial(), hole = new PhongMaterial(look.ballHole); // the skin is only a mark for now
            ball = s.build(c -> c.equals("ball") ? skin : hole);
            ball.setUserData(skin);
        }
        Group copy = new Group();
        Material skin = new PhongMaterial(colour);
        for (Node n : ball.getChildren()) { MeshView same = new MeshView(((MeshView) n).getMesh()); same.setMaterial(((MeshView) n).getMaterial() == ball.getUserData() ? skin : ((MeshView) n).getMaterial()); copy.getChildren().add(same); }
        return copy;
    }

    private void lightPath(double x, double z) {
        boolean changed = false;
        int column = (int) ((x + SIZE / 2) / SIZE * DOTS), row = (int) ((z + SIZE / 2) / SIZE * DOTS);
        for (int r = Math.max(0, row - 1); r <= Math.min(DOTS - 1, row + 1); r++) for (int c = Math.max(0, column - 1); c <= Math.min(DOTS - 1, column + 1); c++) {
            int i = r * DOTS + c;
            if (Math.hypot(spotX(i) - x, spotZ(i) - z) > 0.085) continue;
            changed |= light(i);
        }
        if (!changed) return;
        while (lit.size() > TRAIL) {
            var oldest = lit.entrySet().iterator();
            trail.getChildren().remove(oldest.next().getValue());
            oldest.remove();
        }
        shadeTrail();
    }

    /** Lights a dot, or makes it the newest if it is lit already. True if it was dark. */
    private boolean light(int i) {
        MeshView dot = lit.remove(i);
        boolean dark = dot == null;
        if (dark) {
            dot = new MeshView(litDot);
            dot.setTranslateX(spotX(i));
            dot.setTranslateZ(spotZ(i));
            trail.getChildren().add(dot);
        }
        lit.put(i, dot);
        return dark;
    }

    private void shadeTrail() {
        int fromNewest = lit.size();
        for (MeshView dot : lit.values()) {
            int left = TRAIL - fromNewest--;
            Material shade = trailShades.get(Math.min(SHADES, left * SHADES / FADING));
            if (dot.getMaterial() != shade) dot.setMaterial(shade);
        }
    }

    private void moveCamera(double seconds) {
        if (eased == null) eased = aim.clone();
        double part = glides ? 1 - Math.exp(-seconds / 0.12) : 1;
        aim[3] = eased[3] + Math.IEEEremainder(aim[3] - eased[3], 2 * Math.PI); // the short way round
        for (int i = 0; i < 6; i++) eased[i] += (aim[i] - eased[i]) * part;
        aimCamera();
    }

    private void aimCamera() {
        double around = eased[3], up = eased[4], far = eased[5];
        double bx = Math.cos(up) * Math.cos(around), by = Math.sin(up), bz = Math.cos(up) * Math.sin(around); // from the target back to the camera
        // The camera looks along its z, with x to its right and y down.
        double rx = Math.sin(around), rz = -Math.cos(around);
        double dx = -by * rz, dy = bx * rz - bz * rx, dz = by * rx; // forward x right
        cameraAt.setToTransform(rx, dx, -bx, eased[0] + far * bx, 0, dy, -by, eased[1] + far * by, rz, dz, -bz, eased[2] + far * bz);
    }
}
