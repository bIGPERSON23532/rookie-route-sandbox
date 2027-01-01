package rookieroute.app;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import rookieroute.app.Projects.Project;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;
import rookieroute.sim.World;

/** The home screen: every project as a card with a picture of its robot. */
final class HomeView extends ScrollPane {
    private static final double CARD = 290, GAP = 20, SHAPE = 0.58, TEXT_HEIGHT = 72;
    /** Pictures are made at this size and scaled to the card. */
    private static final double PICTURE_WIDTH = 400, ROBOT_WIDTH = 170;

    private final Projects projects;
    private final StackPane root;
    private final Consumer<Project> open;
    private final TextField search = new TextField();
    private final VBox content = new VBox();
    private final Label problem = Ui.label("", "problem-text");
    private final Label nothing = Ui.label("", "soft");
    private final Pane grid = new Pane() {
        /** Its height depends on its width. Without this the screen thinks it is empty, and doesn't scroll. */
        @Override public Orientation getContentBias() { return Orientation.HORIZONTAL; }
        @Override protected void layoutChildren() {
            double card = cardWidth(getWidth()), height = cardHeight(card), x = 0, y = 0;
            for (Node node : getManagedChildren()) {
                node.resizeRelocate(snapPositionX(x), snapPositionY(y), snapSizeX(card), height);
                x += card + GAP;
                if (x + card > getWidth() + 1) { x = 0; y += height + GAP; }
            }
        }
        @Override protected double computePrefHeight(double width) {
            if (getManagedChildren().isEmpty() || width <= 0) return 0;
            double card = cardWidth(width);
            int rows = (getManagedChildren().size() + columns(width) - 1) / columns(width);
            return rows * (cardHeight(card) + GAP);
        }
    };
    private final Map<String, Image> pictures = new HashMap<>();
    private final ArrayDeque<Runnable> toDraw = new ArrayDeque<>();
    /** A field that is never on screen, to take the pictures with. */
    private FieldView studio;
    private Look look;
    private List<Project> all = List.of();

    HomeView(Projects projects, StackPane root, Look look, Consumer<Project> open) {
        this.projects = projects;
        this.root = root;
        this.look = look;
        this.open = open;
        search.setPromptText("Search");
        search.setAccessibleText("Search projects");
        search.textProperty().addListener((o, was, is) -> draw());
        HBox top = new HBox(12, Ui.label("Projects", "home-title"), Ui.gap(), search, Ui.button("Open a zip", this::askZip, "glass"), Ui.button("New project", this::askNew, "primary"));
        top.setAlignment(Pos.CENTER_LEFT);
        Ui.show(problem, false);
        content.getChildren().addAll(top, problem, nothing, grid);
        content.getStyleClass().add("home");
        getStyleClass().add("home-scroll");
        setContent(content);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setOnDragOver(e -> { if (e.getDragboard().hasFiles()) e.acceptTransferModes(javafx.scene.input.TransferMode.COPY); e.consume(); });
        setOnDragDropped(e -> { if (e.getDragboard().hasFiles()) openZip(e.getDragboard().getFiles().get(0).toPath()); e.setDropCompleted(true); e.consume(); });
    }

    private static int columns(double width) { return Math.max(1, (int) ((width + GAP) / (CARD + GAP))); }
    private static double cardWidth(double width) { return Math.min(CARD * 1.4, (width - GAP * (columns(width) - 1)) / columns(width)); }

    private static double cardHeight(double width) { return Math.round(width * SHAPE) + TEXT_HEIGHT; }

    void setLook(Look next) { look = next; draw(); }

    /** Reads the projects again. Call when the home screen opens. */
    void refresh() {
        try {
            if (projects.isNew()) projects.create("Arm Robot", StarterCode.ARM); // so nobody starts with an empty screen
            all = projects.list();
            say(null);
        } catch (IOException e) { fail("Your projects could not be read.", e); }
        draw();
    }

    private void fail(String what, IOException e) { say(what + " " + (e.getMessage() == null ? e : e.getMessage())); }
    private void say(String text) { problem.setText(text == null ? "" : text); Ui.show(problem, text != null); }

    private void draw() {
        toDraw.clear();
        String wanted = search.getText().strip().toLowerCase(Locale.ROOT);
        List<Project> shown = all.stream().filter(p -> p.name().toLowerCase(Locale.ROOT).contains(wanted)).toList();
        grid.getChildren().setAll(shown.stream().map(this::card).toList());
        grid.requestLayout();
        nothing.setText(all.isEmpty() ? "No projects yet. Press New project to make one." : "No project has \"" + search.getText().strip() + "\" in its name.");
        Ui.show(nothing, shown.isEmpty());
        Ui.show(search, all.size() > 1);
        Platform.runLater(this::drawNextPicture);
    }

    /* ---- Cards ---- */

    private Node card(Project project) {
        ImageView picture = new ImageView();
        Pane frame = new Pane(picture);
        picture.fitWidthProperty().bind(frame.widthProperty());
        picture.fitHeightProperty().bind(frame.heightProperty());
        Rectangle round = new Rectangle();
        round.widthProperty().bind(frame.widthProperty());
        round.heightProperty().bind(frame.heightProperty().add(20)); // only the top corners are round
        round.setArcWidth(26);
        round.setArcHeight(26);
        frame.setClip(round);
        Label name = Ui.label(project.name(), "card-name"), when = Ui.label(when(project.opened()), "dim", "small");
        name.setWrapText(false);
        when.setWrapText(false);
        VBox text = new VBox(1, name, when);
        text.getStyleClass().add("card-text");
        VBox face = new VBox(frame, text);
        Button card = Ui.button(null, () -> open.accept(project), "project");
        card.setGraphic(face);
        card.setAccessibleText("Open " + project.name());
        frame.minWidthProperty().bind(card.widthProperty().subtract(2));
        frame.maxWidthProperty().bind(card.widthProperty().subtract(2));
        frame.minHeightProperty().bind(card.heightProperty().subtract(TEXT_HEIGHT));
        frame.maxHeightProperty().bind(card.heightProperty().subtract(TEXT_HEIGHT));

        ContextMenu menu = new ContextMenu(item("Rename", () -> askRename(project)), item("Make a copy", () -> copy(project)), item("Save as a zip", () -> saveZip(project)), item("Show in folder", () -> showFolder(project)), item("Delete", () -> askDelete(project)));
        Button more = Ui.button(null, null, "more");
        more.setGraphic(Ui.icon(Ui.MORE, "more-icon", 1));
        more.setAccessibleText("More for " + project.name());
        more.setOnAction(e -> menu.show(more, Side.BOTTOM, 0, 4));
        card.setOnContextMenuRequested(e -> menu.show(card, e.getScreenX(), e.getScreenY()));
        StackPane.setAlignment(more, Pos.BOTTOM_RIGHT);
        StackPane both = new StackPane(card, more);
        for (Button part : new Button[] {card, more}) part.focusVisibleProperty().addListener((o, was, is) -> { if (is) reveal(both); });
        card.setMinSize(0, 0);
        card.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setPicture(picture, project);
        return both;
    }

    /** Scrolls to a card that was reached with the keyboard. */
    private void reveal(Node card) {
        double seen = getViewportBounds().getHeight(), hidden = content.getHeight() - seen;
        if (hidden <= 0) return;
        double top = grid.getLayoutY() + card.getLayoutY() - GAP, bottom = top + card.getLayoutBounds().getHeight() + 2 * GAP, at = getVvalue() * hidden;
        setVvalue(Math.max(0, Math.min(1, Math.min(top, Math.max(at, bottom - seen)) / hidden)));
    }

    private static MenuItem item(String text, Runnable action) { MenuItem item = new MenuItem(text); item.setOnAction(e -> action.run()); return item; }

    private void setPicture(ImageView view, Project project) {
        RobotSetup setup = project.setup();
        String key = look + " " + project.place() + setup.build() + setup.kind() + setup.saved() + " " + project.field() + " " + Arrays.hashCode(project.trail());
        Image ready = pictures.get(key);
        if (ready != null) { view.setImage(ready); return; }
        toDraw.add(() -> {
            view.setImage(pictures.computeIfAbsent(key, k -> studio(setup, project.place().field()).picture(project.field(), project.trail(), PICTURE_WIDTH, PICTURE_WIDTH * SHAPE, 1.5)));
        });
    }

    private FieldView studio(RobotSetup setup, rookieroute.sim.Field on) {
        if (studio == null) { studio = new FieldView(look, new RobotModel(look, setup)); Group alone = new Group(studio); alone.setAutoSizeChildren(false); new Scene(alone); } // 3D is only drawn inside a scene
        studio.setLook(look, new RobotModel(look, setup), on);
        return studio;
    }

    /** One at a time, so the screen can already be used. */
    private void drawNextPicture() {
        Runnable next = toDraw.poll();
        if (next == null) return;
        next.run();
        Platform.runLater(this::drawNextPicture);
    }

    static String when(long time) {
        if (time == 0) return "Not opened yet";
        long minutes = ChronoUnit.MINUTES.between(Instant.ofEpochMilli(time), Instant.now());
        if (minutes < 1) return "Opened just now";
        if (minutes < 60) return "Opened " + minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        LocalDate day = LocalDate.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault()), today = LocalDate.now();
        if (day.equals(today)) return "Opened today";
        if (day.equals(today.minusDays(1))) return "Opened yesterday";
        return "Opened " + day.format(DateTimeFormatter.ofPattern(day.getYear() == today.getYear() ? "MMMM d" : "MMMM d, yyyy", Locale.ENGLISH));
    }

    /* ---- New, rename, copy, delete ---- */

    private void askNew() {
        ToggleGroup starts = new ToggleGroup();
        javafx.scene.layout.FlowPane choices = new javafx.scene.layout.FlowPane(10, 10);
        choices.setPrefWrapLength(640);
        for (StarterCode.Start start : StarterCode.ALL) choices.getChildren().add(Ui.choice(starts, robotPicture(start.robot()), start.title(), start.about(), start));
        Popup.askName(root, "New project", "Project name", freeName(), "Create", name -> projects.problemWith(name, null), name -> open.accept(projects.create(name, (StarterCode.Start) starts.getSelectedToggle().getUserData())),
                Ui.label("Start with", "heading"), choices);
    }

    private Node robotPicture(RobotSetup.Kind kind) {
        ImageView view = new ImageView(pictures.computeIfAbsent(look + " " + kind, k -> studio(RobotSetup.of(kind), rookieroute.sim.Field.first(kind)).picture(World.start(kind), new int[0], ROBOT_WIDTH, ROBOT_WIDTH * 0.7, 2, 1.45)));
        view.setFitWidth(ROBOT_WIDTH);
        view.setFitHeight(ROBOT_WIDTH * 0.7);
        view.setPreserveRatio(true);
        return view;
    }

    private String freeName() {
        String name = "My robot";
        for (int i = 2; projects.problemWith(name, null) != null; i++) name = "My robot " + i;
        return name;
    }

    private void askRename(Project project) {
        Popup.askName(root, "Rename project", "Project name", project.name(), "Rename", name -> projects.problemWith(name, project), name -> { if (!name.equals(project.name())) projects.rename(project, name); refresh(); });
    }

    private void copy(Project project) {
        try { projects.copy(project); refresh(); } catch (IOException e) { fail("The copy could not be made.", e); }
    }

    private static javafx.stage.FileChooser zips(String title) { var chooser = new javafx.stage.FileChooser(); chooser.setTitle(title); chooser.getExtensionFilters().setAll(new javafx.stage.FileChooser.ExtensionFilter("Zip", "*.zip")); return chooser; }
    private void askZip() { java.io.File zip = zips("Open a project from a zip").showOpenDialog(getScene().getWindow()); if (zip != null) openZip(zip.toPath()); }
    /** From the website, from this app, or a team's own code. It asks before it runs, like any project from somebody else. */
    void openZip(java.nio.file.Path zip) {
        try {
            Exchange.Found found = Exchange.open(zip);
            String base = found.name().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(), name;
            if (base.length() > 34) base = base.substring(0, 34).strip();
            if (base.isEmpty() || base.startsWith(".") || base.endsWith(".")) base = "From a zip";
            name = base;
            for (int i = 2; projects.problemWith(name, null) != null; i++) { if (i > 500) throw new IOException("Its name can't be used"); name = base + " " + i; }
            projects.create(name, found.setup(), found.place(), found.files().keySet().iterator().next(), found.files());
            search.clear();
            refresh();
            if (!found.skipped().isEmpty()) say("\"" + name + "\" is here. Left out: " + String.join(", ", found.skipped().subList(0, Math.min(6, found.skipped().size()))) + (found.skipped().size() > 6 ? " and " + (found.skipped().size() - 6) + " more" : "") + ".");
        } catch (IOException e) { fail("The zip could not be opened.", e); }
    }
    private void saveZip(Project project) {
        var chooser = zips("Save as a zip");
        chooser.setInitialFileName(project.name() + ".zip");
        java.io.File to = chooser.showSaveDialog(getScene().getWindow());
        if (to == null) return;
        try { Exchange.save(to.toPath(), project.name(), project.setup(), project.place(), projects.files(project)); say(null); } catch (IOException e) { fail("The zip could not be saved.", e); }
    }

    private void showFolder(Project project) {
        try { java.awt.Desktop.getDesktop().open(project.folder().toFile()); } catch (IOException e) { fail("The folder could not be opened.", e); }
    }

    private void askDelete(Project project) {
        Popup popup = new Popup(root);
        Button cancel = Ui.button("Cancel", popup::close, "glass");
        HBox buttons = new HBox(12, Ui.button("Delete", () -> {
            popup.close();
            try { projects.delete(project); refresh(); } catch (IOException e) { refresh(); fail("The project could not be deleted.", e); }
        }, "primary"), cancel);
        buttons.setAlignment(Pos.CENTER_LEFT);
        popup.show(cancel, Ui.label("Delete " + project.name() + "?", "title"), Ui.label("It moves to the Recycle Bin, so you can still get it back.", "soft"), buttons);
    }
}
