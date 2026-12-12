package co.vimagox.ladrillo;

import javafx.animation.PauseTransition;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Tooltips that show in time and stay long enough to read, the same on every JavaFX version: one call per node.
 *
 * <p>A tooltip shows {@linkplain #setShowDelay(Duration) a moment} after the pointer comes to rest on its node (100 ms by
 * default), stays {@linkplain #setShowDuration(Duration) long enough} to read a paragraph (30 s), and goes shortly after
 * the pointer leaves (200 ms) or at once on a press. Moving from one node to the next while a tooltip shows, the next
 * shows at once. Long text wraps at about 32 em. The timing is done here, not by JavaFX, so it is the same on JavaFX 8,
 * whose own timing cannot be changed.
 *
 * <p>A node with no accessible text of its own takes the tooltip's text as its name, kept in step, so an icon-only button
 * and its tooltip never say different things. The defaults are read when a tooltip shows; one tooltip can have its own
 * with {@link #setShowDelay(Tooltip, Duration)}.
 */
public final class Tooltips {

    private static final String KEY = Tooltips.class.getName();
    private static final String DELAY = KEY + ".showDelay";
    private static final Duration HANDOVER = Duration.millis(400);

    private static Duration showDelay = Duration.millis(100);
    private static Duration showDuration = Duration.seconds(30);
    private static Duration hideDelay = Duration.millis(200);
    /** The tooltip showing now, and when the last one went: the next one shows at once within the handover. */
    private static Tooltip showing;
    private static long lastHidden = -1;

    private Tooltips() {
    }

    /** Gives {@code node} a tooltip with this text; returns it. */
    public static Tooltip install(Node node, String text) {
        Tooltip t = new Tooltip(text);
        install(node, t);
        return t;
    }

    /** Gives {@code node} a tooltip whose text follows {@code text}; returns it. */
    public static Tooltip install(Node node, ObservableValue<String> text) {
        Tooltip t = new Tooltip();
        t.textProperty().bind(text);
        install(node, t);
        return t;
    }

    /** Gives {@code node} this tooltip, with the timing here; a tooltip it had from here before is taken off. */
    public static void install(Node node, Tooltip tooltip) {
        uninstall(node);
        Hover h = new Hover(node, tooltip);
        node.getProperties().put(KEY, h);
        h.attach();
    }

    /** Takes off the tooltip {@link #install} gave {@code node}. */
    public static void uninstall(Node node) {
        Object h = node.getProperties().remove(KEY);
        if (h instanceof Hover) {
            ((Hover) h).detach();
        }
    }

    /** The tooltip {@link #install} gave {@code node}, or {@code null}. */
    public static Tooltip get(Node node) {
        Object h = node.getProperties().get(KEY);
        return h instanceof Hover ? ((Hover) h).tooltip : null;
    }

    /** How long the pointer rests before a tooltip shows: 100 ms by default. */
    public static void setShowDelay(Duration d) {
        showDelay = d;
    }

    public static Duration getShowDelay() {
        return showDelay;
    }

    /** How long a tooltip stays while the pointer rests: 30 s by default. */
    public static void setShowDuration(Duration d) {
        showDuration = d;
    }

    public static Duration getShowDuration() {
        return showDuration;
    }

    /** How long a tooltip stays after the pointer leaves: 200 ms by default. */
    public static void setHideDelay(Duration d) {
        hideDelay = d;
    }

    public static Duration getHideDelay() {
        return hideDelay;
    }

    /** One tooltip's own delay before showing, in place of the default; {@code null} for the default. */
    public static void setShowDelay(Tooltip tooltip, Duration d) {
        if (d == null) {
            tooltip.getProperties().remove(DELAY);
        } else {
            tooltip.getProperties().put(DELAY, d);
        }
    }

    /** Puts the defaults back, for tests. */
    static void reset() {
        showDelay = Duration.millis(100);
        showDuration = Duration.seconds(30);
        hideDelay = Duration.millis(200);
        showing = null;
        lastHidden = -1;
    }

    /** One node's hover: the timers, the handlers, and the accessible text it gave. */
    private static final class Hover {
        final Node node;
        final Tooltip tooltip;
        final PauseTransition wait = new PauseTransition();
        final PauseTransition stay = new PauseTransition();
        final PauseTransition leave = new PauseTransition();
        double x;
        double y;
        boolean pressed;
        String said;

        final EventHandler<MouseEvent> entered = this::entered;
        final EventHandler<MouseEvent> moved = this::moved;
        final EventHandler<MouseEvent> exited = this::exited;
        final EventHandler<MouseEvent> press = e -> {
            pressed = true;
            wait.stop();
            hide();
        };
        final ChangeListener<String> text = (o, was, now) -> name(was, now);
        final ChangeListener<Boolean> gone = (o, was, now) -> {
            if (!now) {
                wait.stop();
                hide();
            }
        };

        Hover(Node node, Tooltip tooltip) {
            this.node = node;
            this.tooltip = tooltip;
            wait.setOnFinished(e -> show());
            stay.setOnFinished(e -> hide());
            leave.setOnFinished(e -> hide());
            tooltip.getStyleClass().add("lad-tooltip");
            tooltip.setWrapText(true);
        }

        void entered(MouseEvent e) {
            at(e);
            pressed = false;
            leave.stop();
            if (tooltip.isShowing()) {
                return;
            }
            if (showing != null || lastHidden >= 0 && System.nanoTime() - lastHidden < HANDOVER.toMillis() * 1_000_000L) {
                show();
            } else {
                Object own = tooltip.getProperties().get(DELAY);
                wait.setDuration(own instanceof Duration ? (Duration) own : showDelay);
                wait.playFromStart();
            }
        }

        void moved(MouseEvent e) {
            if (!pressed && !tooltip.isShowing() && wait.getStatus() != javafx.animation.Animation.Status.RUNNING) {
                entered(e);
            }
            at(e);
        }

        void exited(MouseEvent e) {
            wait.stop();
            if (tooltip.isShowing()) {
                leave.setDuration(hideDelay);
                leave.playFromStart();
            }
        }

        void attach() {
            node.addEventHandler(MouseEvent.MOUSE_ENTERED, entered);
            node.addEventHandler(MouseEvent.MOUSE_MOVED, moved);
            node.addEventHandler(MouseEvent.MOUSE_EXITED, exited);
            node.addEventFilter(MouseEvent.MOUSE_PRESSED, press);
            node.visibleProperty().addListener(gone);
            tooltip.textProperty().addListener(text);
            name(null, tooltip.getText());
        }

        void detach() {
            node.removeEventHandler(MouseEvent.MOUSE_ENTERED, entered);
            node.removeEventHandler(MouseEvent.MOUSE_MOVED, moved);
            node.removeEventHandler(MouseEvent.MOUSE_EXITED, exited);
            node.removeEventFilter(MouseEvent.MOUSE_PRESSED, press);
            node.visibleProperty().removeListener(gone);
            tooltip.textProperty().removeListener(text);
            wait.stop();
            hide();
            if (said != null && said.equals(node.getAccessibleText())) {
                node.setAccessibleText(null);
            }
        }

        /** The node's accessible text follows the tooltip's while it is the one given here (or there was none). */
        void name(String was, String now) {
            String own = node.getAccessibleText();
            if (own == null || own.equals(said)) {
                node.setAccessibleText(now);
                said = now;
            }
        }

        void at(MouseEvent e) {
            x = e.getScreenX();
            y = e.getScreenY();
        }

        void show() {
            String t = tooltip.getText();
            if (t == null || t.isEmpty() || node.getScene() == null || node.isDisabled()) {
                return;
            }
            Window w = node.getScene().getWindow();
            if (w == null || !w.isShowing()) {
                return;
            }
            if (showing != null && showing != tooltip) {
                showing.hide();
            }
            double em = tooltip.getFont() == null ? 13 : tooltip.getFont().getSize();
            tooltip.setMaxWidth(Math.round(em * 32));
            tooltip.show(node, x + 2, y + em * 1.6);
            showing = tooltip;
            stay.setDuration(showDuration);
            stay.playFromStart();
        }

        void hide() {
            stay.stop();
            leave.stop();
            if (this.tooltip.isShowing()) {
                tooltip.hide();
                lastHidden = Math.max(0, System.nanoTime());
            }
            if (showing == tooltip) {
                showing = null;
            }
        }
    }
}
