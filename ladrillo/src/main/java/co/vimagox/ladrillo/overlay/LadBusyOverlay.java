package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * A veil and a spinner over a node while something runs. The content stays visible under a half-transparent veil; the
 * veil takes the clicks, and the focus leaves the content while it is up.
 *
 * <p>The app binds {@link #busyProperty() busy} to its own signal (a {@code Task}'s {@code running}); the overlay never
 * sets it. The veil shows only once the work has run longer than {@link #showDelayProperty() showDelay} (200 ms), so
 * fast work paints nothing, and stays at least {@link #minimumShowTimeProperty() minimumShowTime} once shown, so it does
 * not flash. {@link #showingProperty() showing} is the veil's own signal, for the rest of the app to hold back its
 * refreshes. After {@link #timeoutProperty() timeout}, the veil goes even if the work goes on, and
 * {@link #onTimeoutProperty() onTimeout} runs.
 *
 * <p>The message under the spinner is cleared when the work ends, so the next run never shows the last one's. Style
 * classes {@code lad-busy-overlay}, {@code busy-layer} (over the content), {@code veil} (its fill, Modena's background at
 * 70 % opacity), {@code busy-box} (the spinner and the {@code message}); pseudo-class {@code :showing}. It listens to {@code busy} only while in a scene, so a long-lived signal does not keep it.
 */
public class LadBusyOverlay extends StackPane {

    private static final PseudoClass SHOWING = PseudoClass.getPseudoClass("showing");

    private final ObjectProperty<Node> content = new SimpleObjectProperty<>(this, "content");
    private final BooleanProperty busy = new SimpleBooleanProperty(this, "busy");
    private final ReadOnlyBooleanWrapper showing = new ReadOnlyBooleanWrapper(this, "showing");
    private final StringProperty message = new SimpleStringProperty(this, "message");
    private final DoubleProperty progress = new SimpleDoubleProperty(this, "progress", ProgressIndicator.INDETERMINATE_PROGRESS);
    private final ObjectProperty<Duration> showDelay = new SimpleObjectProperty<>(this, "showDelay", Duration.millis(200));
    private final ObjectProperty<Duration> minimumShowTime = new SimpleObjectProperty<>(this, "minimumShowTime", Duration.ZERO);
    private final ObjectProperty<Duration> timeout = new SimpleObjectProperty<>(this, "timeout");
    private final ObjectProperty<EventHandler<ActionEvent>> onTimeout = new SimpleObjectProperty<>(this, "onTimeout");

    private final StackPane veil = new StackPane();       // the layer: the veil's fill, and the spinner over it
    private final javafx.scene.layout.Region fill = new javafx.scene.layout.Region();
    private final VBox box = new VBox();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final Label line = new Label();
    private final PauseTransition grace = new PauseTransition();
    private final PauseTransition linger = new PauseTransition();
    private final PauseTransition limit = new PauseTransition();
    private final FadeTransition fade = new FadeTransition(Duration.millis(150), veil);
    private final InvalidationListener onBusy = o -> busyChanged();
    private boolean listening;
    private boolean lingering;
    private boolean timedOut;
    private Node focusedBefore;

    public LadBusyOverlay() {
        this(null);
    }

    public LadBusyOverlay(Node content) {
        getStyleClass().add("lad-busy-overlay");
        veil.getStyleClass().add("busy-layer");
        fill.getStyleClass().add("veil");
        box.getStyleClass().add("busy-box");
        line.getStyleClass().add("message");
        box.getChildren().addAll(spinner, line);
        box.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        veil.getChildren().addAll(fill, box);
        veil.setVisible(false);
        veil.setFocusTraversable(true);
        veil.setAccessibleRole(AccessibleRole.TEXT);
        veil.addEventFilter(javafx.scene.input.KeyEvent.ANY, e -> {
            if (e.getCode() != javafx.scene.input.KeyCode.TAB) {
                e.consume();          // keys stop at the veil; Tab may leave it, for the rest of the window
            }
        });
        spinner.progressProperty().bind(progress);
        spinner.setFocusTraversable(false);
        line.textProperty().bind(message);
        line.visibleProperty().bind(message.isNotEmpty());
        line.managedProperty().bind(line.visibleProperty());
        veil.accessibleTextProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> message.get() == null || message.get().isEmpty() ? Words.get("busy.working") : message.get(), message));
        grace.setOnFinished(e -> show());
        linger.setOnFinished(e -> {
            lingering = false;
            if (!busy.get()) {
                hide();
            }
        });
        limit.setOnFinished(e -> {
            timedOut = true;
            hide();
            if (getOnTimeout() != null) {
                getOnTimeout().handle(new ActionEvent(this, this));
            }
        });
        this.content.addListener((o, was, now) -> {
            if (was != null) {
                getChildren().remove(was);
            }
            if (now != null) {
                getChildren().add(0, now);
            }
        });
        getChildren().add(veil);
        setContent(content);
        sceneProperty().addListener((o, was, now) -> listen(now != null));
        listen(getScene() != null);
    }

    private void listen(boolean on) {
        if (on == listening) {
            return;
        }
        listening = on;
        if (on) {
            busy.addListener(onBusy);
            busyChanged();
        } else {
            busy.removeListener(onBusy);
            grace.stop();
            linger.stop();
            limit.stop();
            lingering = false;
            hideNow();
        }
    }

    private void busyChanged() {
        if (busy.get()) {
            timedOut = false;
            if (!showing.get()) {
                Duration d = getShowDelay() == null ? Duration.ZERO : getShowDelay();
                if (d.lessThanOrEqualTo(Duration.ZERO)) {
                    show();
                } else {
                    grace.setDuration(d);
                    grace.playFromStart();
                }
            }
        } else {
            grace.stop();
            limit.stop();
            if (!lingering) {
                hide();
            }
            message.set(null);      // the next run starts without this one's words
        }
    }

    private void show() {
        if (!busy.get() || timedOut) {
            return;
        }
        showing.set(true);
        pseudoClassStateChanged(SHOWING, true);
        Node owner = getScene() == null ? null : getScene().getFocusOwner();
        focusedBefore = owner != null && isInside(owner) ? owner : null;
        veil.setVisible(true);
        fade.stop();
        fade.setDuration(Motion.of(Duration.millis(150)));
        veil.setOpacity(fade.getDuration().greaterThan(Duration.ZERO) ? 0 : 1);
        fade.setFromValue(veil.getOpacity());
        fade.setToValue(1);
        fade.setOnFinished(null);
        fade.playFromStart();
        if (focusedBefore != null) {
            veil.requestFocus();
        }
        Duration min = getMinimumShowTime();
        if (min != null && min.greaterThan(Duration.ZERO)) {
            lingering = true;
            linger.setDuration(min);
            linger.playFromStart();
        }
        Duration t = getTimeout();
        if (t != null && t.greaterThan(Duration.ZERO) && !t.isIndefinite()) {
            limit.setDuration(t);
            limit.playFromStart();
        }
    }

    private boolean isInside(Node n) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    private void hide() {
        if (!showing.get()) {
            return;
        }
        Duration d = Motion.of(Duration.millis(150));
        if (d.greaterThan(Duration.ZERO) && getScene() != null) {
            fade.stop();
            fade.setDuration(d);
            fade.setFromValue(veil.getOpacity());
            fade.setToValue(0);
            fade.setOnFinished(e -> hideNow());
            fade.playFromStart();
            showing.set(false);
            pseudoClassStateChanged(SHOWING, false);
            giveFocusBack();
        } else {
            hideNow();
        }
    }

    private void hideNow() {
        fade.stop();
        veil.setVisible(false);
        veil.setOpacity(1);
        limit.stop();
        if (showing.get()) {
            showing.set(false);
            pseudoClassStateChanged(SHOWING, false);
            giveFocusBack();
        }
    }

    private void giveFocusBack() {
        Node back = focusedBefore;
        focusedBefore = null;
        if (back != null && back.getScene() == getScene() && getScene() != null
                && (getScene().getFocusOwner() == veil || getScene().getFocusOwner() == null)) {
            back.requestFocus();
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadBusyOverlay.class.getResource("lad-busy-overlay.css").toExternalForm();
    }

    // ---- properties

    /** The node it covers. */
    public ObjectProperty<Node> contentProperty() {
        return content;
    }

    public Node getContent() {
        return content.get();
    }

    public void setContent(Node value) {
        content.set(value);
    }

    /** Whether the work runs: the app's own signal, bound by the app; never set by the overlay. */
    public BooleanProperty busyProperty() {
        return busy;
    }

    public boolean isBusy() {
        return busy.get();
    }

    public void setBusy(boolean value) {
        busy.set(value);
    }

    /** Whether the veil is up: after the grace, until the work ends (and the linger), or the timeout. */
    public ReadOnlyBooleanProperty showingProperty() {
        return showing.getReadOnlyProperty();
    }

    public boolean isShowing() {
        return showing.get();
    }

    /** The line under the spinner; empty for none. Cleared when the work ends. */
    public StringProperty messageProperty() {
        return message;
    }

    public String getMessage() {
        return message.get();
    }

    public void setMessage(String value) {
        message.set(value);
    }

    /** The spinner's progress, 0 to 1; indeterminate by default. */
    public DoubleProperty progressProperty() {
        return progress;
    }

    /** How long the work runs before the veil shows: 200 ms by default. */
    public ObjectProperty<Duration> showDelayProperty() {
        return showDelay;
    }

    public Duration getShowDelay() {
        return showDelay.get();
    }

    public void setShowDelay(Duration value) {
        showDelay.set(value);
    }

    /** How long the veil stays once shown, even if the work ends sooner: none by default. */
    public ObjectProperty<Duration> minimumShowTimeProperty() {
        return minimumShowTime;
    }

    public Duration getMinimumShowTime() {
        return minimumShowTime.get();
    }

    public void setMinimumShowTime(Duration value) {
        minimumShowTime.set(value);
    }

    /** After this long, the veil goes even if the work goes on, and {@code onTimeout} runs; none by default. */
    public ObjectProperty<Duration> timeoutProperty() {
        return timeout;
    }

    public Duration getTimeout() {
        return timeout.get();
    }

    public void setTimeout(Duration value) {
        timeout.set(value);
    }

    /** Runs when the timeout takes the veil away. */
    public ObjectProperty<EventHandler<ActionEvent>> onTimeoutProperty() {
        return onTimeout;
    }

    public EventHandler<ActionEvent> getOnTimeout() {
        return onTimeout.get();
    }

    public void setOnTimeout(EventHandler<ActionEvent> value) {
        onTimeout.set(value);
    }

    /** The layer over the content, for tests. */
    StackPane layer() {
        return veil;
    }

    /** The veil's fill, for tests. */
    javafx.scene.layout.Region veil() {
        return fill;
    }
}
