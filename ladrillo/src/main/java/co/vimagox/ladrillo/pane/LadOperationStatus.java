package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.concurrent.Worker;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/**
 * One line that says how a job went, next to the button that started it: a spinner while it works, a check that goes
 * after a moment when it is done, an alert that stays when it failed.
 *
 * <p>{@link #working(String)}, {@link #done(String)}, {@link #failed(String, String)} and {@link #clear()} set it; or
 * {@link #watch(Worker)} follows a {@code Task} or {@code Service}. The spinner shows only after
 * {@link #showDelayProperty() showDelay} (200 ms), so a fast job shows nothing until its result. Done goes back to idle
 * after {@link #doneTimeProperty() doneTime} (2 s); failed stays, with its details in a tooltip and copied with
 * Ctrl/Cmd+C. A job that works longer than {@link #timeoutProperty() timeout} turns to failed. Idle keeps its room,
 * unless {@link #collapseWhenIdleProperty() collapseWhenIdle}.
 *
 * <p>Style class {@code lad-operation-status}, with {@code mark} and {@code text}; pseudo-classes {@code :working},
 * {@code :done}, {@code :failed}; colours {@code -lad-success} and {@code -lad-error}. Timers stop when it leaves the scene.
 */
public class LadOperationStatus extends HBox {

    /** Where a job is. */
    public enum State { IDLE, WORKING, DONE, FAILED }

    private static final PseudoClass WORKING = PseudoClass.getPseudoClass("working");
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    // drawn for Ladrillo, in a 16-unit box
    private static final String CHECK = "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zm3.3 4.3 1.4 1.4L7 12.4 3.3 8.7l1.4-1.4L7 9.6z";
    private static final String ALERT = "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zM7.1 4h1.8v5H7.1zm0 6.2h1.8V12H7.1z";

    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(this, "state", State.IDLE);
    private final ReadOnlyStringWrapper text = new ReadOnlyStringWrapper(this, "text", "");
    private final ReadOnlyStringWrapper details = new ReadOnlyStringWrapper(this, "details");
    private final DoubleProperty progress = new SimpleDoubleProperty(this, "progress", ProgressIndicator.INDETERMINATE_PROGRESS);
    private final ObjectProperty<Duration> showDelay = new SimpleObjectProperty<>(this, "showDelay", Duration.millis(200));
    private final ObjectProperty<Duration> doneTime = new SimpleObjectProperty<>(this, "doneTime", Duration.seconds(2));
    private final ObjectProperty<Duration> timeout = new SimpleObjectProperty<>(this, "timeout");
    private final BooleanProperty collapseWhenIdle = new SimpleBooleanProperty(this, "collapseWhenIdle");

    private final StackPane mark = new StackPane();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final SVGPath check = new SVGPath();
    private final SVGPath alert = new SVGPath();
    private final Label line = new Label();
    private final PauseTransition grace = new PauseTransition();
    private final PauseTransition doneTimer = new PauseTransition();
    private final PauseTransition limit = new PauseTransition();
    private final FadeTransition fade = new FadeTransition(Duration.millis(300), this);
    private Worker<?> watched;
    private final ChangeListener<Worker.State> onWorker = (o, was, now) -> follow();

    public LadOperationStatus() {
        getStyleClass().add("lad-operation-status");
        setAlignment(Pos.CENTER_LEFT);
        mark.getStyleClass().add("mark");
        line.getStyleClass().add("text");
        check.setContent(CHECK);
        check.getStyleClass().add("check");
        alert.setContent(ALERT);
        alert.getStyleClass().add("alert");
        spinner.progressProperty().bind(progress);
        spinner.setFocusTraversable(false);
        mark.getChildren().addAll(spinner, check, alert);
        line.textProperty().bind(text);
        getChildren().addAll(mark, line);
        // the line's height is kept while idle: one line of text
        line.setMinHeight(USE_PREF_SIZE);
        grace.setOnFinished(e -> showWork());
        doneTimer.setOnFinished(e -> fadeToIdle());
        limit.setOnFinished(e -> failed(Words.get("status.timedOut"), null));
        collapseWhenIdle.addListener(o -> apply());
        setAccessibleRole(AccessibleRole.TEXT);
        sceneProperty().addListener((o, was, now) -> {
            if (now == null) {
                grace.stop();
                doneTimer.stop();
                limit.stop();
                fade.stop();
                setOpacity(1);
                if (getState() == State.DONE) {
                    set(State.IDLE, "", null);
                }
            }
        });
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (KeyCombination.keyCombination("Shortcut+C").match(e) && getState() == State.FAILED) {
                copyDetails();
                e.consume();
            }
        });
        MenuItem copy = new MenuItem(Words.get("status.copyDetails"));
        copy.setOnAction(e -> copyDetails());
        setOnContextMenuRequested(e -> {
            if (getState() == State.FAILED) {
                new ContextMenu(copy).show(this, e.getScreenX(), e.getScreenY());
                e.consume();
            }
        });
        apply();
    }

    // ---- the states

    /** The job runs: a spinner after the delay, with {@code words} beside it. */
    public void working(String words) {
        set(State.WORKING, words, null);
        Duration d = getShowDelay();
        if (d == null || d.lessThanOrEqualTo(Duration.ZERO)) {
            showWork();
        } else {
            setVisible(false);
            grace.setDuration(d);
            grace.playFromStart();
        }
        Duration t = getTimeout();
        if (t != null && t.greaterThan(Duration.ZERO) && !t.isIndefinite()) {
            limit.setDuration(t);
            limit.playFromStart();
        }
    }

    /** The job is done: a check and {@code words}, gone after {@code doneTime}. */
    public void done(String words) {
        set(State.DONE, words, null);
        Duration d = getDoneTime();
        if (d != null && d.greaterThan(Duration.ZERO) && !d.isIndefinite()) {
            doneTimer.setDuration(d);
            doneTimer.playFromStart();
        }
    }

    /** The job failed: an alert and {@code words}, staying; {@code details} in a tooltip, and copied with Ctrl/Cmd+C. */
    public void failed(String words, String details) {
        set(State.FAILED, words, details);
    }

    /** Back to idle. */
    public void clear() {
        set(State.IDLE, "", null);
    }

    /** Follows a {@code Task} or {@code Service}: running, succeeded, failed, cancelled; its message and progress. */
    public void watch(Worker<?> worker) {
        if (watched != null) {
            watched.stateProperty().removeListener(onWorker);
            progress.unbind();
        }
        watched = worker;
        if (worker != null) {
            worker.stateProperty().addListener(onWorker);
            progress.bind(worker.progressProperty());
            follow();
        }
    }

    private void follow() {
        Worker<?> w = watched;
        String m = w.getMessage();
        boolean has = m != null && !m.isEmpty();
        switch (w.getState()) {
            case SCHEDULED:
            case RUNNING:
                if (getState() != State.WORKING) {
                    working(has ? m : Words.get("status.working"));
                }
                break;
            case SUCCEEDED:
                done(has ? m : Words.get("status.done"));
                break;
            case FAILED:
                Throwable x = w.getException();
                failed(has ? m : Words.get("status.failed"), x == null ? null : String.valueOf(x.getMessage()));
                break;
            case CANCELLED:
                clear();
                break;
            default:
                break;
        }
    }

    private void set(State s, String words, String more) {
        grace.stop();
        doneTimer.stop();
        if (s != State.WORKING) {
            limit.stop();
        }
        fade.stop();
        setOpacity(1);
        state.set(s);
        text.set(words == null ? "" : words);
        details.set(more);
        if (more != null && !more.isEmpty()) {
            Tooltips.install(this, more);
        } else {
            Tooltips.uninstall(this);
        }
        setVisible(s != State.WORKING);
        apply();
    }

    private void showWork() {
        if (getState() == State.WORKING) {
            setVisible(true);
        }
    }

    private void fadeToIdle() {
        Duration d = Motion.of(Duration.millis(300));
        if (d.lessThanOrEqualTo(Duration.ZERO) || getScene() == null) {
            clear();
            return;
        }
        fade.setDuration(d);
        fade.setFromValue(1);
        fade.setToValue(0);
        fade.setOnFinished(e -> clear());
        fade.playFromStart();
    }

    private void apply() {
        State s = getState();
        pseudoClassStateChanged(WORKING, s == State.WORKING);
        pseudoClassStateChanged(DONE, s == State.DONE);
        pseudoClassStateChanged(FAILED, s == State.FAILED);
        spinner.setVisible(s == State.WORKING);
        check.setVisible(s == State.DONE);
        alert.setVisible(s == State.FAILED);
        mark.setVisible(s != State.IDLE);
        setManaged(s != State.IDLE || !isCollapseWhenIdle());
        setFocusTraversable(s == State.FAILED);
        setAccessibleText(s == State.IDLE ? null
                : Words.get(s == State.WORKING ? "status.working" : s == State.DONE ? "status.done" : "status.failed")
                + ": " + text.get());
    }

    private void copyDetails() {
        ClipboardContent c = new ClipboardContent();
        String d = getDetails();
        c.putString(d == null || d.isEmpty() ? getText() : getText() + "\n" + d);
        javafx.scene.input.Clipboard.getSystemClipboard().setContent(c);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadOperationStatus.class.getResource("lad-operation-status.css").toExternalForm();
    }

    // ---- properties

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    public State getState() {
        return state.get();
    }

    /** The line beside the mark. */
    public ReadOnlyStringProperty textProperty() {
        return text.getReadOnlyProperty();
    }

    public String getText() {
        return text.get();
    }

    /** A failure's details: in a tooltip, and copied with the text. */
    public ReadOnlyStringProperty detailsProperty() {
        return details.getReadOnlyProperty();
    }

    public String getDetails() {
        return details.get();
    }

    /** The spinner's progress, 0 to 1; indeterminate by default; bound to the worker's while watching one. */
    public DoubleProperty progressProperty() {
        return progress;
    }

    /** How long a job works before the spinner shows: 200 ms by default. */
    public ObjectProperty<Duration> showDelayProperty() {
        return showDelay;
    }

    public Duration getShowDelay() {
        return showDelay.get();
    }

    public void setShowDelay(Duration value) {
        showDelay.set(value);
    }

    /** How long "done" stays: 2 s by default. */
    public ObjectProperty<Duration> doneTimeProperty() {
        return doneTime;
    }

    public Duration getDoneTime() {
        return doneTime.get();
    }

    public void setDoneTime(Duration value) {
        doneTime.set(value);
    }

    /** A job that works longer turns to failed; none by default. */
    public ObjectProperty<Duration> timeoutProperty() {
        return timeout;
    }

    public Duration getTimeout() {
        return timeout.get();
    }

    public void setTimeout(Duration value) {
        timeout.set(value);
    }

    /** Whether idle takes no room: off by default, so the layout does not move. */
    public BooleanProperty collapseWhenIdleProperty() {
        return collapseWhenIdle;
    }

    public boolean isCollapseWhenIdle() {
        return collapseWhenIdle.get();
    }

    public void setCollapseWhenIdle(boolean value) {
        collapseWhenIdle.set(value);
    }

    /** The mark, for tests. */
    StackPane mark() {
        return mark;
    }

    /** The line, for tests. */
    Label line() {
        return line;
    }
}
