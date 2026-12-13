package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.diagnostics.DiagnosticReport;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * The window an app shows while it starts: its picture, name and version, the step it is on and how far it has got. The
 * app gives the steps; the splash runs them one after another on a thread of its own, stays up at least
 * {@link #minimumTimeProperty() minimumTime} so it never flashes, then fades and calls {@link #setOnDone(Runnable) onDone}
 * on the UI thread, where the app shows its main window.
 *
 * <p>A step that throws stops the start: the splash stays, says which step failed and why, and offers to copy the
 * details (the error and a {@link DiagnosticReport}) and to close; closing calls {@link #setOnFailed(Consumer) onFailed}.
 *
 * <p>{@link #show()} puts the splash in a frameless window of its own ({@link LadWindowFrame}) and starts; an app that
 * places the splash itself calls {@link #start()}. With {@code -splash:} in the jar's manifest the JVM shows a picture
 * before JavaFX is up; {@link #closeImageSplash()} closes it when this one shows.
 *
 * <p>Style class {@code lad-splash}, with {@code title}, {@code version}, {@code status}, {@code steps} (a {@code step}
 * each, with a {@code mark}) and {@code failure}; pseudo-classes {@code :running}, {@code :done} and {@code :failed}, on
 * the splash and on each step.
 */
public class LadSplash extends Region {

    /** Where the splash is. */
    public enum State {
        READY, RUNNING, DONE, FAILED
    }

    /** One step of the start: its work, which may say how far it has got (0 to 1) through {@code progress}. */
    @FunctionalInterface
    public interface Work {
        void run(DoubleConsumer progress) throws Exception;
    }

    private static final PseudoClass RUNNING = PseudoClass.getPseudoClass("running");
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    private final StringProperty title = new SimpleStringProperty(this, "title", "");
    private final StringProperty version = new SimpleStringProperty(this, "version", "");
    private final ObjectProperty<Node> graphic = new SimpleObjectProperty<>(this, "graphic");
    private final ObjectProperty<Duration> minimumTime = new SimpleObjectProperty<>(this, "minimumTime",
            Duration.seconds(1));
    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(this, "state", State.READY);
    private final ReadOnlyDoubleWrapper progress = new ReadOnlyDoubleWrapper(this, "progress", -1);
    private final ReadOnlyStringWrapper status = new ReadOnlyStringWrapper(this, "status", "");
    private final ReadOnlyObjectWrapper<Throwable> failure = new ReadOnlyObjectWrapper<>(this, "failure");
    private final javafx.beans.property.BooleanProperty showSteps =
            new javafx.beans.property.SimpleBooleanProperty(this, "showSteps");

    private final List<String> names = new ArrayList<>();
    private final List<Work> works = new ArrayList<>();
    private final List<HBox> rows = new ArrayList<>();
    private final VBox box = new VBox();
    private final StackPane picture = new StackPane();
    private final Label titleLabel = new Label();
    private final Label versionLabel = new Label();
    private final Label statusLabel = new Label();
    private final ProgressBar bar = new ProgressBar();
    private final VBox steps = new VBox();
    private final HBox failureBox = new HBox();
    private Runnable onDone;
    private Consumer<Throwable> onFailed;
    private Stage stage;
    private boolean closesImageSplash;
    private long started;

    public LadSplash() {
        getStyleClass().add("lad-splash");
        picture.getStyleClass().add("picture");
        titleLabel.getStyleClass().add("title");
        versionLabel.getStyleClass().add("version");
        statusLabel.getStyleClass().add("status");
        steps.getStyleClass().add("steps");
        failureBox.getStyleClass().add("failure");
        titleLabel.textProperty().bind(title);
        version.addListener((o, was, now) -> versionLabel.setText(now == null || now.isEmpty() ? ""
                : Words.get("splash.version", now)));
        versionLabel.managedProperty().bind(versionLabel.textProperty().isNotEmpty());
        versionLabel.visibleProperty().bind(versionLabel.managedProperty());
        titleLabel.managedProperty().bind(title.isNotEmpty());
        titleLabel.visibleProperty().bind(titleLabel.managedProperty());
        graphic.addListener((o, was, now) -> {
            if (now == null) {
                picture.getChildren().clear();
            } else {
                picture.getChildren().setAll(now);
            }
        });
        picture.managedProperty().bind(graphic.isNotNull());
        picture.visibleProperty().bind(picture.managedProperty());
        statusLabel.textProperty().bind(status);
        statusLabel.setWrapText(true);
        bar.progressProperty().bind(progress);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setAccessibleText(Words.get("splash.progress"));
        steps.managedProperty().bind(showSteps);
        steps.visibleProperty().bind(showSteps);
        Button copy = new Button(Words.get("splash.copyDetails"));
        copy.getStyleClass().add("copy");
        copy.setOnAction(e -> copyDetails());
        Button close = new Button(Words.get("splash.close"));
        close.getStyleClass().add("close");
        close.setOnAction(e -> close());
        failureBox.getChildren().addAll(copy, close);
        failureBox.setAlignment(Pos.CENTER_RIGHT);
        failureBox.managedProperty().bind(failureBox.visibleProperty());
        failureBox.setVisible(false);
        box.getChildren().addAll(picture, titleLabel, versionLabel, statusLabel, bar, steps, failureBox);
        box.getStyleClass().add("content");
        getChildren().add(box);
        state.addListener((o, was, now) -> {
            pseudoClassStateChanged(RUNNING, now == State.RUNNING);
            pseudoClassStateChanged(DONE, now == State.DONE);
            pseudoClassStateChanged(FAILED, now == State.FAILED);
            failureBox.setVisible(now == State.FAILED);
            bar.setVisible(now != State.FAILED);
        });
    }

    /** A splash with the app's name and picture (a logo, as an {@code ImageView}), or {@code null} for none. */
    public LadSplash(String title, Node graphic) {
        this();
        setTitle(title);
        setGraphic(graphic);
    }

    /** Adds a step, shown as {@code name} while it runs; before {@link #start()}. Returns this splash. */
    public LadSplash addStep(String name, Work work) {
        if (state.get() != State.READY) {
            throw new IllegalStateException("Steps are added before the splash starts");
        }
        names.add(name);
        works.add(work);
        Region mark = new Region();
        mark.getStyleClass().add("mark");
        Label word = new Label(name);
        HBox row = new HBox(mark, word);
        row.getStyleClass().add("step");
        row.setAlignment(Pos.CENTER_LEFT);
        rows.add(row);
        steps.getChildren().add(row);
        return this;
    }

    /** The steps' names, in order. */
    public List<String> getStepNames() {
        return Collections.unmodifiableList(names);
    }

    /**
     * Shows the splash in a frameless window of its own, centred on the screen, and starts. Returns the window, which the
     * splash closes when it is done.
     */
    public Stage show() {
        Stage s = new Stage();
        s.setResizable(false);
        s.setTitle(title.get());
        LadWindowFrame.install(s, new StackPane(this));
        stage = s;
        s.setOnShown(e -> {
            if (closesImageSplash) {
                closeImageSplash();
            }
        });
        s.centerOnScreen();
        s.show();
        start();
        return s;
    }

    /** Runs the steps, one after another, on a thread of its own. Call it once, on the UI thread. */
    public void start() {
        if (state.get() != State.READY) {
            throw new IllegalStateException("The splash has started already");
        }
        started = System.nanoTime();
        state.set(State.RUNNING);
        progress.set(works.size() == 1 ? -1 : 0);
        Thread t = new Thread(this::runSteps, "ladrillo-splash");
        t.setDaemon(true);
        t.start();
    }

    private void runSteps() {
        int n = works.size();
        for (int i = 0; i < n; i++) {
            int at = i;
            Platform.runLater(() -> stepStarted(at));
            double[] last = {-1};
            try {
                works.get(i).run(f -> {
                    double v = Math.max(0, Math.min(1, f));
                    if (Math.abs(v - last[0]) >= 0.005 || v == 1) {
                        last[0] = v;
                        Platform.runLater(() -> {
                            if (state.get() == State.RUNNING) {
                                progress.set((at + v) / n);
                            }
                        });
                    }
                });
            } catch (Throwable e) {
                Platform.runLater(() -> failed(at, e));
                return;
            }
            Platform.runLater(() -> stepDone(at));
        }
        Platform.runLater(this::finish);
    }

    private void stepStarted(int i) {
        status.set(names.get(i));
        rows.get(i).pseudoClassStateChanged(RUNNING, true);
        if (works.size() > 1) {
            progress.set((double) i / works.size());
        }
    }

    private void stepDone(int i) {
        rows.get(i).pseudoClassStateChanged(RUNNING, false);
        rows.get(i).pseudoClassStateChanged(DONE, true);
    }

    private void failed(int i, Throwable e) {
        rows.get(i).pseudoClassStateChanged(RUNNING, false);
        rows.get(i).pseudoClassStateChanged(FAILED, true);
        failure.set(e);
        String why = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        status.set(Words.get("splash.failed", names.get(i), why));
        state.set(State.FAILED);
    }

    private void finish() {
        progress.set(1);
        double waited = (System.nanoTime() - started) / 1e6;
        double rest = minimumTime.get() == null ? 0 : minimumTime.get().toMillis() - waited;
        if (rest > 0) {
            PauseTransition pause = new PauseTransition(Duration.millis(rest));
            pause.setOnFinished(e -> done());
            pause.play();
        } else {
            done();
        }
    }

    private void done() {
        state.set(State.DONE);
        if (stage != null && Motion.isEnabled()) {
            Timeline fade = new Timeline(new KeyFrame(Motion.MEDIUM, new KeyValue(stage.opacityProperty(), 0,
                    Motion.EASE_OUT)));
            fade.setOnFinished(e -> {
                stage.close();
                callDone();
            });
            fade.play();
        } else {
            if (stage != null) {
                stage.close();
            }
            callDone();
        }
    }

    private void callDone() {
        if (onDone != null) {
            onDone.run();
        }
    }

    /** Closes the splash after a failure, and calls {@code onFailed}. */
    public void close() {
        if (stage != null) {
            stage.close();
        }
        if (onFailed != null && failure.get() != null) {
            onFailed.accept(failure.get());
        }
    }

    /** What failed, with a diagnostic report, as text; empty while nothing has failed. */
    public String details() {
        Throwable e = failure.get();
        if (e == null) {
            return "";
        }
        StringWriter w = new StringWriter();
        PrintWriter p = new PrintWriter(w);
        p.println(status.get());
        p.println();
        e.printStackTrace(p);
        p.println();
        p.print(DiagnosticReport.collect().toString());
        p.flush();
        return w.toString();
    }

    /** Puts {@link #details()} on the clipboard. */
    public void copyDetails() {
        ClipboardContent c = new ClipboardContent();
        c.putString(details());
        Clipboard.getSystemClipboard().setContent(c);
    }

    /**
     * Closes the picture the JVM shows for {@code -splash:} in the jar's manifest, if there is one; nothing otherwise.
     * Through reflection, so an app without the desktop module still runs.
     */
    public static void closeImageSplash() {
        try {
            Class<?> type = Class.forName("java.awt.SplashScreen");
            Object splash = type.getMethod("getSplashScreen").invoke(null);
            if (splash != null) {
                type.getMethod("close").invoke(splash);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            // no picture to close
        }
    }

    @Override
    protected void layoutChildren() {
        Insets in = getInsets();
        box.resizeRelocate(in.getLeft(), in.getTop(), getWidth() - in.getLeft() - in.getRight(),
                getHeight() - in.getTop() - in.getBottom());
    }

    @Override
    protected double computePrefWidth(double height) {
        return getInsets().getLeft() + getInsets().getRight() + box.prefWidth(-1);
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets in = getInsets();
        double w = width < 0 ? -1 : width - in.getLeft() - in.getRight();
        return in.getTop() + in.getBottom() + box.prefHeight(w);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSplash.class.getResource("lad-splash.css").toExternalForm();
    }

    /** The app's name. */
    public StringProperty titleProperty() {
        return title;
    }

    public void setTitle(String value) {
        title.set(value);
    }

    /** The app's version, shown as "Version 2.1"; empty for none. */
    public StringProperty versionProperty() {
        return version;
    }

    public void setVersion(String value) {
        version.set(value);
    }

    /** The picture above the name: a logo. */
    public ObjectProperty<Node> graphicProperty() {
        return graphic;
    }

    public void setGraphic(Node value) {
        graphic.set(value);
    }

    /** The least time the splash is up, so a quick start does not flash it: one second by default. Not motion. */
    public ObjectProperty<Duration> minimumTimeProperty() {
        return minimumTime;
    }

    public void setMinimumTime(Duration value) {
        minimumTime.set(value);
    }

    /** Whether every step is listed, with a mark for done, running and failed: no by default. */
    public javafx.beans.property.BooleanProperty showStepsProperty() {
        return showSteps;
    }

    public void setShowSteps(boolean value) {
        showSteps.set(value);
    }

    /** Called on the UI thread when every step is done and the splash has gone. */
    public void setOnDone(Runnable value) {
        onDone = value;
    }

    /** Called with the error when the person closes the splash after a failure. */
    public void setOnFailed(Consumer<Throwable> value) {
        onFailed = value;
    }

    /** Whether {@link #show()} closes the JVM's {@code -splash:} picture once this window is up: no by default. */
    public void setClosesImageSplash(boolean value) {
        closesImageSplash = value;
    }

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    public State getState() {
        return state.get();
    }

    /** How far the start has got, 0 to 1; -1 (unknown) while a single step has not said. */
    public ReadOnlyDoubleProperty progressProperty() {
        return progress.getReadOnlyProperty();
    }

    /** The step running, or after a failure what failed and why. */
    public ReadOnlyStringProperty statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** The error that stopped the start, or {@code null}. */
    public ReadOnlyObjectProperty<Throwable> failureProperty() {
        return failure.getReadOnlyProperty();
    }

    /** The window {@link #show()} made, or {@code null}. */
    public Stage getStage() {
        return stage;
    }
}
