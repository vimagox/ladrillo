package co.vimagox.ladrillo.submit;

import co.vimagox.ladrillo.field.CommitHandler;
import co.vimagox.ladrillo.field.LadField;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A value that is asked for and answered later: by a device, a server, anything slower than the screen.
 *
 * <p>The {@linkplain #answeredProperty() answered value} is the other side's, as it last said it. {@link #submit} sends a
 * request through the {@linkplain #setSender sender} and the submission is {@link State#SUBMITTING} until
 * {@link #answer} brings the other side's value, or until the {@linkplain #timeoutProperty() timeout} (5 s by default) runs
 * out and the request is dropped. A second request is refused while one is out. An answer that comes with no request out is a
 * change nobody here asked for (a refresh), and is taken all the same. Every way back to {@link State#IDLE} is reported as a
 * {@link Settlement}, with its {@link Settlement.Reason reason}.
 *
 * <p>Everything but {@link #answer} runs on the JavaFX thread. {@code answer} may be called from any thread: on the JavaFX
 * thread it runs at once, also from inside the sender (a sender that answers before it returns), and from another thread
 * it is run on the JavaFX thread later. Every answer counts, the same value twice too.
 *
 * <p>A submission knows nothing of a UI. {@link #attach} shows it in any {@link LadField}: the field's commits are submitted,
 * the field is pending while a request is out, and its value is the answered one.
 *
 * @param <T> the value's type
 */
public final class Submission<T> {

    /** Where a submission is: waiting for nothing, or waiting for an answer. */
    public enum State { IDLE, SUBMITTING }

    /** The timeout when none is set: 5 seconds. */
    public static final Duration DEFAULT_TIMEOUT = Duration.seconds(5);

    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(this, "state", State.IDLE);
    private final ReadOnlyObjectWrapper<T> answered = new ReadOnlyObjectWrapper<>(this, "answered");
    private final ReadOnlyObjectWrapper<T> requested = new ReadOnlyObjectWrapper<>(this, "requested");
    private final ReadOnlyObjectWrapper<Settlement<T>> lastSettlement = new ReadOnlyObjectWrapper<>(this, "lastSettlement");
    private final ObjectProperty<Duration> timeout = new SimpleObjectProperty<>(this, "timeout", DEFAULT_TIMEOUT);
    private final List<Consumer<? super Settlement<T>>> listeners = new ArrayList<>();
    private Consumer<? super T> sender;
    private PauseTransition timer;
    private long round;
    private final Map<LadField<T>, Runnable> attached = new IdentityHashMap<>();

    /** A submission with nothing answered yet ({@code null}). */
    public Submission() {
    }

    /** A submission whose other side's value is known: {@code answered}. */
    public Submission(T answered) {
        this.answered.set(answered);
    }

    /** A submission with its sender. */
    public Submission(T answered, Consumer<? super T> sender) {
        this(answered);
        this.sender = sender;
    }

    /**
     * Sends {@code value}: the submission is {@link State#SUBMITTING} until an answer, or the timeout. Returns false, and sends
     * nothing, when a request is already out. A sender that throws drops the request at once ({@link Settlement.Reason#FAILED}).
     */
    public boolean submit(T value) {
        checkFxThread("submit");
        if (state.get() == State.SUBMITTING) {
            return false;
        }
        if (sender == null) {
            throw new IllegalStateException("A submission needs a sender before it can submit");
        }
        long mine = ++round;
        requested.set(value);
        state.set(State.SUBMITTING);
        startTimer(mine);
        try {
            sender.accept(value);
        } catch (RuntimeException e) {
            if (round == mine && state.get() == State.SUBMITTING) {
                settle(Settlement.Reason.FAILED, answered.get(), e);
            }
        }
        return true;
    }

    /**
     * The other side's value: what it answered to a request (the same value or another: it corrected it), or a change it made
     * on its own. From any thread.
     */
    public void answer(T value) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> answer(value));
            return;
        }
        Settlement.Reason reason;
        if (state.get() == State.SUBMITTING) {
            reason = Objects.equals(value, requested.get()) ? Settlement.Reason.CONFIRMED : Settlement.Reason.CORRECTED;
        } else {
            reason = Settlement.Reason.UPDATED;
        }
        settle(reason, value, null);
    }

    /** Drops the request that is out, if one is: the answered value stays, and a later answer is taken as a change. */
    public void cancel() {
        checkFxThread("cancel");
        if (state.get() == State.SUBMITTING) {
            settle(Settlement.Reason.CANCELLED, answered.get(), null);
        }
    }

    private void settle(Settlement.Reason reason, T value, Throwable error) {
        round++;
        stopTimer();
        T asked = state.get() == State.SUBMITTING ? requested.get() : null;
        answered.set(value);
        requested.set(null);
        state.set(State.IDLE);
        Settlement<T> s = new Settlement<>(reason, asked, value, error);
        lastSettlement.set(s);
        for (Consumer<? super Settlement<T>> l : new ArrayList<>(listeners)) {
            l.accept(s);
        }
    }

    private void startTimer(long mine) {
        Duration d = timeout.get();
        if (d == null || d.isIndefinite() || d.isUnknown()) {
            return;
        }
        timer = new PauseTransition(d);
        timer.setOnFinished(e -> {
            if (round == mine && state.get() == State.SUBMITTING) {
                settle(Settlement.Reason.TIMED_OUT, answered.get(), null);
            }
        });
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private static void checkFxThread(String what) {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException(what + " must be called on the JavaFX thread");
        }
    }

    /**
     * Shows this submission in {@code field}, through the hooks every field has: the field's commits are {@linkplain #submit
     * submitted}, the field is {@linkplain LadField#pendingProperty() pending} while a request is out, and its value is the
     * {@linkplain #answeredProperty() answered} one, from now on. Several fields may show the same submission. Refused for a
     * field whose commits already go to another handler. Returns this submission.
     */
    public Submission<T> attach(LadField<T> field) {
        checkFxThread("attach");
        Objects.requireNonNull(field);
        if (attached.containsKey(field)) {
            return this;
        }
        if (field.getCommitHandler() != null) {
            throw new IllegalStateException("The field's commits already go to another handler");
        }
        CommitHandler<T> handler = this::submit;
        ChangeListener<T> onAnswered = (o, was, now) -> field.setValue(now);
        ChangeListener<State> onState = (o, was, now) -> field.setPending(now == State.SUBMITTING);
        field.setValue(answered.get());
        field.setCommitHandler(handler);
        field.setPending(isSubmitting());
        answered.addListener(onAnswered);
        state.addListener(onState);
        attached.put(field, () -> {
            answered.removeListener(onAnswered);
            state.removeListener(onState);
            if (field.getCommitHandler() == handler) {
                field.setCommitHandler(null);
            }
            field.setPending(false);
        });
        return this;
    }

    /** Stops showing this submission in {@code field}: its commits set its own value again; its value stays as it is. */
    public void detach(LadField<T> field) {
        checkFxThread("detach");
        Runnable undo = attached.remove(field);
        if (undo != null) {
            undo.run();
        }
    }

    /** Called with every settlement, on the JavaFX thread. */
    public void addSettlementListener(Consumer<? super Settlement<T>> listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void removeSettlementListener(Consumer<? super Settlement<T>> listener) {
        listeners.remove(listener);
    }

    /** What sends a request to the other side. It may answer before it returns. */
    public void setSender(Consumer<? super T> sender) {
        this.sender = sender;
    }

    public Consumer<? super T> getSender() {
        return sender;
    }

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    public State getState() {
        return state.get();
    }

    public boolean isSubmitting() {
        return state.get() == State.SUBMITTING;
    }

    /** The other side's value, as it last said it. */
    public ReadOnlyObjectProperty<T> answeredProperty() {
        return answered.getReadOnlyProperty();
    }

    public T getAnswered() {
        return answered.get();
    }

    /** The value asked for while {@link State#SUBMITTING}; {@code null} otherwise. */
    public ReadOnlyObjectProperty<T> requestedProperty() {
        return requested.getReadOnlyProperty();
    }

    public T getRequested() {
        return requested.get();
    }

    /** The last settlement, a new one each time (so a listener hears the same reason twice in a row). */
    public ReadOnlyObjectProperty<Settlement<T>> lastSettlementProperty() {
        return lastSettlement.getReadOnlyProperty();
    }

    /** How long to wait for an answer; {@code null} or {@link Duration#INDEFINITE} waits for ever. Read at each submit. */
    public ObjectProperty<Duration> timeoutProperty() {
        return timeout;
    }

    public Duration getTimeout() {
        return timeout.get();
    }

    public void setTimeout(Duration value) {
        timeout.set(value);
    }
}
