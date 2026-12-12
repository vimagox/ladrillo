package co.vimagox.ladrillo.button;

import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.overlay.LadConfirmOverlay;
import javafx.animation.PauseTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.Pane;
import javafx.util.Duration;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A button tied to the work it starts. Every {@code Button} behaviour stays; the rest is off until used.
 *
 * <p><b>An action</b> ({@link #action(Callable)} or {@link #task(Supplier)}) runs off the UI thread when the button is
 * pressed. While it runs the button is {@code :busy}, not disabled: it is not faded, it does not start the work twice, it
 * shows {@link #busyTextProperty() busyText} and a spinner. {@link #onDone(Consumer)} and {@link #onFailed(Consumer)} run on
 * the UI thread, and the button always comes back, whether the work ended, failed or was cancelled. After a success it
 * shows {@link #doneTextProperty() doneText} for a moment; a failure stays, its message in the tooltip, until the next
 * press. {@link #cancellableProperty() cancellable}: pressed while busy, it cancels. {@link #confirm(String)}: it asks in a
 * {@link LadConfirmOverlay} first.
 *
 * <p><b>Looks</b>: a {@link ButtonKind}; {@link #attentionProperty() attention} ("something to apply") draws a dot;
 * {@link #icon(Node, String)} makes an icon-only button whose name is its tooltip and accessible text;
 * {@link #widthFor(String...)} and {@link #sameWidth(javafx.scene.control.ButtonBase...)} keep widths still.
 *
 * <p>Style class {@code lad-button}, plus the kind's; pseudo-classes {@code :busy}, {@code :done}, {@code :failed},
 * {@code :attention}.
 */
public class LadButton extends Button implements Children.Owner {

    /** Where the button's work is. */
    public enum State { IDLE, BUSY, DONE, FAILED }

    private static final PseudoClass BUSY = PseudoClass.getPseudoClass("busy");
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");
    private static Executor defaultExecutor;

    private final ButtonSupport support = new ButtonSupport(this);
    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(this, "state", State.IDLE);
    private final StringProperty busyText = new SimpleStringProperty(this, "busyText");
    private final StringProperty doneText = new SimpleStringProperty(this, "doneText");
    private final StringProperty cancelText = new SimpleStringProperty(this, "cancelText", Words.get("button.cancel"));
    private final ObjectProperty<Duration> doneTime = new SimpleObjectProperty<>(this, "doneTime", Duration.millis(1500));
    private final BooleanProperty cancellable = new SimpleBooleanProperty(this, "cancellable");
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final PauseTransition doneTimer = new PauseTransition();

    private Supplier<? extends Task<?>> work;
    private Consumer<Object> onDone;
    private Consumer<Throwable> onFailed;
    private Executor executor;
    private String question;
    private Task<?> running;
    private String ownText;
    private Node ownGraphic;
    private boolean swapping;

    public LadButton() {
        this("");
    }

    public LadButton(String text) {
        super(text);
        getStyleClass().add("lad-button");
        support.adopt();
        spinner.getStyleClass().add("busy-spinner");
        spinner.setFocusTraversable(false);
        ownText = text;
        textProperty().addListener((o, was, now) -> {
            if (!swapping) {
                ownText = now;
            }
        });
        graphicProperty().addListener((o, was, now) -> {
            if (!swapping) {
                ownGraphic = now;
            }
        });
        doneTimer.setOnFinished(e -> set(State.IDLE));
    }

    /** A button with this text. */
    public static LadButton of(String text) {
        return new LadButton(text);
    }

    /** An icon-only button: {@code name} is its tooltip and accessible text, and is required. */
    public static LadButton icon(Node glyph, String name) {
        LadButton b = new LadButton();
        ButtonSupport.icon(b, glyph, name);
        return b;
    }

    // ---- the action

    /** The work a press starts, off the UI thread; its result goes to {@link #onDone}. */
    public <R> LadButton action(Callable<R> callable) {
        return task(() -> new Task<R>() {
            @Override
            protected R call() throws Exception {
                return callable.call();
            }
        });
    }

    /** The work a press starts, as a new task each time (for its progress, message and cancel). */
    public LadButton task(Supplier<? extends Task<?>> tasks) {
        this.work = tasks;
        return this;
    }

    /** Runs on the UI thread with the work's result. */
    @SuppressWarnings("unchecked")
    public <R> LadButton onDone(Consumer<R> handler) {
        this.onDone = (Consumer<Object>) handler;
        return this;
    }

    /** Runs on the UI thread with the work's failure. */
    public LadButton onFailed(Consumer<Throwable> handler) {
        this.onFailed = handler;
        return this;
    }

    /** Where the work runs; by default a small pool of daemon threads shared by every button. */
    public LadButton executor(Executor executor) {
        this.executor = executor;
        return this;
    }

    /** Asks {@code question} in a confirmation over the window before the work starts. */
    public LadButton confirm(String question) {
        this.question = question;
        return this;
    }

    /** Sets the busy text; returns this button. */
    public LadButton busyText(String text) {
        setBusyText(text);
        return this;
    }

    /** Sets the done text; returns this button. */
    public LadButton doneText(String text) {
        setDoneText(text);
        return this;
    }

    /** Sets the kind; returns this button. */
    public LadButton kind(ButtonKind kind) {
        setKind(kind);
        return this;
    }

    /** The default executor of every button. */
    public static synchronized void setDefaultExecutor(Executor e) {
        defaultExecutor = e;
    }

    private static synchronized Executor defaultExecutor() {
        if (defaultExecutor == null) {
            ExecutorService pool = Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "ladrillo-button");
                t.setDaemon(true);
                return t;
            });
            defaultExecutor = pool;
        }
        return defaultExecutor;
    }

    @Override
    public void fire() {
        if (isDisabled()) {
            return;
        }
        if (getState() == State.BUSY) {
            if (isCancellable() && running != null) {
                running.cancel();
            }
            return;                     // never the same work twice
        }
        if (question != null && getScene() != null && getScene().getRoot() instanceof Pane) {
            LadConfirmOverlay card = new LadConfirmOverlay().title(question).secondary(Words.get("button.cancel"), null);
            String yes = ownText == null || ownText.isEmpty() ? Words.get("button.yes") : ownText;
            if (getKind() == ButtonKind.DESTRUCTIVE) {
                card.destructive(yes, LadConfirmOverlay::close);
            } else {
                card.primary(yes, LadConfirmOverlay::close);
            }
            LadConfirmOverlay.ask((Pane) getScene().getRoot(), () -> true, card, this::go);
            return;
        }
        go();
    }

    private void go() {
        super.fire();
        if (work == null) {
            return;
        }
        Task<?> task = work.get();
        running = task;
        set(State.BUSY);
        task.setOnSucceeded(e -> {
            running = null;
            set(State.DONE);
            if (onDone != null) {
                onDone.accept(task.getValue());
            }
        });
        task.setOnFailed(e -> {
            running = null;
            Throwable x = task.getException();
            set(State.FAILED);
            if (x != null && x.getMessage() != null) {
                Tooltips.install(this, x.getMessage());
            }
            if (onFailed != null) {
                onFailed.accept(x);
            }
        });
        task.setOnCancelled(e -> {
            running = null;
            set(State.IDLE);
        });
        (executor == null ? defaultExecutor() : executor).execute(task);
    }

    /** Cancels the running work, if any. */
    public void cancel() {
        if (running != null) {
            running.cancel();
        }
    }

    private void set(State s) {
        doneTimer.stop();
        if (getState() == State.FAILED && s != State.FAILED) {
            Tooltips.uninstall(this);
        }
        state.set(s);
        pseudoClassStateChanged(BUSY, s == State.BUSY);
        pseudoClassStateChanged(DONE, s == State.DONE);
        pseudoClassStateChanged(FAILED, s == State.FAILED);
        swapping = true;
        try {
            String t = ownText;
            Node g = ownGraphic;
            if (s == State.BUSY) {
                t = isCancellable() && getCancelText() != null ? getCancelText()
                        : getBusyText() != null ? getBusyText() : ownText;
                g = isCancellable() ? ownGraphic : spinner;
            } else if (s == State.DONE && getDoneText() != null) {
                t = getDoneText();
            }
            setText(t);
            setGraphic(g);
        } finally {
            swapping = false;
        }
        setAccessibleHelp(s == State.BUSY ? Words.get("button.busy") : s == State.FAILED ? Words.get("button.failed") : null);
        if (s == State.DONE) {
            Duration d = getDoneTime();
            if (d != null && d.greaterThan(Duration.ZERO) && !d.isIndefinite()) {
                doneTimer.setDuration(d);
                doneTimer.playFromStart();
            } else {
                set(State.IDLE);
            }
        }
    }

    // ---- widths

    /** The button is as wide as the widest of these texts and its own, so the row does not move when its text changes. */
    public LadButton widthFor(String... texts) {
        support.widthFor(texts);
        return this;
    }

    /** Gives every button the width of the widest, kept so as texts and fonts change. */
    public static void sameWidth(javafx.scene.control.ButtonBase... buttons) {
        ButtonSupport.sameWidth(buttons);
    }

    @Override
    protected double computePrefWidth(double height) {
        double base = super.computePrefWidth(height);
        if (getState() == State.BUSY && getGraphic() == spinner && ownGraphic == null) {
            base -= spinner.prefWidth(-1) + getGraphicTextGap();      // the spinner does not widen the button
        }
        return support.prefWidth(base);
    }

    @Override
    protected double computeMinWidth(double height) {
        return support.widthTexts.isEmpty() ? super.computeMinWidth(height) : computePrefWidth(height);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        support.place();
    }

    @Override
    public List<Node> ownChildren() {
        return getChildren();
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadButton.class.getResource("lad-button.css").toExternalForm();
    }

    // ---- properties

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    public State getState() {
        return state.get();
    }

    /** What the button says while its work runs; {@code null}: its own text. */
    public StringProperty busyTextProperty() {
        return busyText;
    }

    public String getBusyText() {
        return busyText.get();
    }

    public void setBusyText(String value) {
        busyText.set(value);
    }

    /** What the button says for a moment after a success ("Saved", "Copied"); {@code null}: nothing changes. */
    public StringProperty doneTextProperty() {
        return doneText;
    }

    public String getDoneText() {
        return doneText.get();
    }

    public void setDoneText(String value) {
        doneText.set(value);
    }

    /** What a cancellable button says while busy: "Cancel" from {@code Words} by default. */
    public StringProperty cancelTextProperty() {
        return cancelText;
    }

    public String getCancelText() {
        return cancelText.get();
    }

    /** How long the done text stays: 1.5 s by default. */
    public ObjectProperty<Duration> doneTimeProperty() {
        return doneTime;
    }

    public Duration getDoneTime() {
        return doneTime.get();
    }

    public void setDoneTime(Duration value) {
        doneTime.set(value);
    }

    /** Whether a press while busy cancels the work: off by default. */
    public BooleanProperty cancellableProperty() {
        return cancellable;
    }

    public boolean isCancellable() {
        return cancellable.get();
    }

    public void setCancellable(boolean value) {
        cancellable.set(value);
    }

    public ObjectProperty<ButtonKind> kindProperty() {
        return support.kind;
    }

    public ButtonKind getKind() {
        return support.kind.get();
    }

    public void setKind(ButtonKind value) {
        support.kind.set(value == null ? ButtonKind.DEFAULT : value);
    }

    /** Whether there is something to apply: a dot, and {@code :attention}. The app binds it to its own flag. */
    public BooleanProperty attentionProperty() {
        return support.attention;
    }

    public boolean isAttention() {
        return support.attention.get();
    }

    public void setAttention(boolean value) {
        support.attention.set(value);
    }

    /** The attention dot, for tests. */
    javafx.scene.shape.Circle dot() {
        return support.dot;
    }
}
