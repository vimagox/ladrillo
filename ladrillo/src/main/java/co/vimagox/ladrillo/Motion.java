package co.vimagox.ladrillo;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * The one switch for motion, the shared timing, and the few moves Ladrillo's components make.
 *
 * <p>Every fade and slide in Ladrillo asks the switch, so turning it off makes them instant, for a person who asks for
 * less motion, for tests, or for a slow machine. It starts off when the system property {@code ladrillo.reduceMotion} is
 * {@code true}; an app may set or bind it at any time. Timing that is not motion (a delay before a spinner shows) does
 * not ask it.
 *
 * <p>The moves keep the same rules, so an app's own animations can too: one move of a kind at a time on a node (a new one
 * stops the old one, and starts from where it stood); nothing animates on a node that is not in a showing window, or with
 * motion off: it is put in its end state at once; and what a move touched is put back when it ends.
 */
public final class Motion {

    /** A small change: a fade in or out, a turn. */
    public static final Duration SHORT = Duration.millis(150);
    /** A change of place: a view moving in, a panel opening. */
    public static final Duration MEDIUM = Duration.millis(250);
    /** One beat of something that repeats, as a pulse. */
    public static final Duration LONG = Duration.millis(700);
    /** For what arrives: quick, then settling. */
    public static final Interpolator EASE_OUT = Interpolator.SPLINE(0.2, 0, 0, 1);
    /** For panels opening and closing: a soft start and a soft end. */
    public static final Interpolator PANEL = Interpolator.SPLINE(0.4, 0, 0.2, 1);
    /** A short distance, in pixels: a lift. */
    public static final double NEAR = 8;
    /** A longer distance, in pixels: a slide. */
    public static final double FAR = 32;

    private static final BooleanProperty ENABLED = new SimpleBooleanProperty(Motion.class, "enabled",
            !Boolean.getBoolean("ladrillo.reduceMotion"));
    private static final String RUNNING = "ladrillo.motion.";

    private Motion() {
    }

    /** Whether motion is on: on unless the system property {@code ladrillo.reduceMotion} is {@code true}. */
    public static BooleanProperty enabledProperty() {
        return ENABLED;
    }

    public static boolean isEnabled() {
        return ENABLED.get();
    }

    public static void setEnabled(boolean on) {
        ENABLED.set(on);
    }

    /** {@code length} while motion is on, zero when off. */
    public static Duration of(Duration length) {
        return isEnabled() ? length : Duration.ZERO;
    }

    /** Whether a move on {@code node} would be seen: motion is on and the node is in a showing window. */
    public static boolean canAnimate(Node node) {
        return isEnabled() && node.getScene() != null && node.getScene().getWindow() != null
                && node.getScene().getWindow().isShowing();
    }

    /**
     * Plays {@code move} on {@code node} as its move of {@code kind} ("opacity", "translate", "size", ...): a move of the
     * same kind still running is stopped first, so it ends where it stood. When the node cannot animate, the move jumps to
     * its end and its end handler runs at once.
     */
    public static Animation play(Node node, String kind, Animation move) {
        stop(node, kind);
        EventHandler<ActionEvent> done = move.getOnFinished();
        move.setOnFinished(e -> {
            node.getProperties().remove(RUNNING + kind, move);
            if (done != null) {
                done.handle(e);
            }
        });
        if (canAnimate(node)) {
            node.getProperties().put(RUNNING + kind, move);
            move.play();
        } else {
            finish(move);
        }
        return move;
    }

    /** Stops {@code node}'s running move of {@code kind}, where it stands, without its end handler. */
    public static void stop(Node node, String kind) {
        Object running = node.getProperties().remove(RUNNING + kind);
        if (running instanceof Animation) {
            Animation a = (Animation) running;
            a.setOnFinished(null);
            a.stop();
        }
    }

    /** Puts a move in its end state and runs its end handler. */
    private static void finish(Animation move) {
        move.playFrom(move.getTotalDuration());
        move.jumpTo(move.getTotalDuration());
        move.stop();
        if (move.getOnFinished() != null) {
            move.getOnFinished().handle(new ActionEvent());
        }
    }

    /** Shows {@code node}: a fade in with a small lift. The node is made visible first. */
    public static Animation reveal(Node node) {
        stop(node, "translate");
        node.setVisible(true);
        FadeTransition fade = new FadeTransition(SHORT, node);
        fade.setFromValue(node.getOpacity() < 1 ? node.getOpacity() : 0);
        fade.setToValue(1);
        fade.setInterpolator(EASE_OUT);
        TranslateTransition lift = new TranslateTransition(SHORT, node);
        lift.setFromY(NEAR);
        lift.setToY(0);
        lift.setInterpolator(EASE_OUT);
        ParallelTransition both = new ParallelTransition(fade, lift);
        both.setOnFinished(e -> {
            node.setOpacity(1);
            node.setTranslateY(0);
        });
        return play(node, "opacity", both);
    }

    /**
     * Hides {@code node}: a fade out, during which it takes no input, then {@code then} (which removes or hides it). Its
     * opacity is put back afterwards; if {@code then} does not hide it, it shows again at full.
     */
    public static Animation hide(Node node, Runnable then) {
        boolean wasTransparent = node.isMouseTransparent();
        double opacity = node.getOpacity();
        node.setMouseTransparent(true);
        FadeTransition fade = new FadeTransition(SHORT, node);
        fade.setToValue(0);
        fade.setInterpolator(EASE_OUT);
        fade.setOnFinished(e -> {
            if (then != null) {
                then.run();
            }
            node.setOpacity(opacity == 0 ? 1 : opacity);
            node.setMouseTransparent(wasTransparent);
        });
        return play(node, "opacity", fade);
    }

    /** Turns {@code node} to {@code angle} degrees (never by it, so quick calls cannot over-turn). */
    public static Animation turn(Node node, double angle) {
        RotateTransition r = new RotateTransition(SHORT, node);
        r.setToAngle(angle);
        r.setInterpolator(EASE_OUT);
        r.setOnFinished(e -> node.setRotate(angle));
        return play(node, "rotate", r);
    }

    /**
     * Opens or shuts {@code region} to {@code target} pixels across ({@link Orientation#HORIZONTAL}) or down: its minimum,
     * preferred and maximum sizes follow one value, so its parent gives it that room each frame, and it is clipped, so its
     * content keeps its own size and is uncovered, not squeezed. At the end the sizes are the target (or computed again
     * when {@code target} is negative), and the clip is removed. Opening from nothing shows the region first; shutting to
     * nothing hides it at the end.
     */
    public static Animation size(Region region, Orientation orientation, double target) {
        boolean across = orientation == Orientation.HORIZONTAL;
        double now = across ? region.getWidth() : region.getHeight();
        if (!region.isVisible() || !region.isManaged()) {
            now = 0;
        }
        double to = target < 0 ? (across ? region.prefWidth(-1) : region.prefHeight(-1)) : target;
        DoubleProperty value = new SimpleDoubleProperty(now);
        Rectangle clip = new Rectangle();
        Runnable apply = () -> {
            double v = Math.max(0, value.get());
            if (across) {
                region.setMinWidth(v);
                region.setPrefWidth(v);
                region.setMaxWidth(v);
            } else {
                region.setMinHeight(v);
                region.setPrefHeight(v);
                region.setMaxHeight(v);
            }
            clip.setWidth(across ? v : Math.max(region.getWidth(), 1e6));
            clip.setHeight(across ? Math.max(region.getHeight(), 1e6) : v);
        };
        value.addListener(o -> apply.run());
        apply.run();
        region.setClip(clip);
        region.setVisible(true);
        region.setManaged(true);
        Timeline t = new Timeline(new KeyFrame(MEDIUM, new KeyValue(value, to, PANEL)));
        t.setOnFinished(e -> {
            region.setClip(null);
            double end = target < 0 ? Region.USE_COMPUTED_SIZE : target;
            if (across) {
                region.setMinWidth(target < 0 ? Region.USE_COMPUTED_SIZE : end);
                region.setPrefWidth(end);
                region.setMaxWidth(target < 0 ? Region.USE_COMPUTED_SIZE : end);
            } else {
                region.setMinHeight(target < 0 ? Region.USE_COMPUTED_SIZE : end);
                region.setPrefHeight(end);
                region.setMaxHeight(target < 0 ? Region.USE_COMPUTED_SIZE : end);
            }
            if (target == 0) {
                region.setVisible(false);
                region.setManaged(false);
            }
        });
        return play(region, "size", t);
    }

    /**
     * Makes {@code node} pulse, its opacity between full and a third, until the returned stop is run, which puts its
     * opacity back. With motion off it does not pulse. It stops by itself when the node leaves its window, and goes on
     * when it is shown again.
     */
    public static Runnable pulse(Node node) {
        double opacity = node.getOpacity();
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(node.opacityProperty(), opacity, Interpolator.EASE_BOTH)),
                new KeyFrame(LONG, new KeyValue(node.opacityProperty(), opacity / 3, Interpolator.EASE_BOTH)));
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        Runnable check = () -> {
            if (canAnimate(node)) {
                if (t.getStatus() != Animation.Status.RUNNING) {
                    node.getProperties().put(RUNNING + "opacity", t);
                    t.play();
                }
            } else {
                t.stop();
                node.setOpacity(opacity);
            }
        };
        javafx.beans.InvalidationListener watch = o -> check.run();
        javafx.beans.InvalidationListener onWindow = o -> {
            if (node.getScene() != null && node.getScene().getWindow() != null) {
                node.getScene().getWindow().showingProperty().removeListener(watch);
                node.getScene().getWindow().showingProperty().addListener(watch);
            }
            check.run();
        };
        stop(node, "opacity");
        node.sceneProperty().addListener(onWindow);
        ENABLED.addListener(watch);
        if (node.getScene() != null) {
            node.getScene().windowProperty().addListener(onWindow);
        }
        onWindow.invalidated(null);
        return () -> {
            node.sceneProperty().removeListener(onWindow);
            ENABLED.removeListener(watch);
            if (node.getScene() != null) {
                node.getScene().windowProperty().removeListener(onWindow);
                if (node.getScene().getWindow() != null) {
                    node.getScene().getWindow().showingProperty().removeListener(watch);
                }
            }
            node.getProperties().remove(RUNNING + "opacity", t);
            t.stop();
            node.setOpacity(opacity);
        };
    }
}
