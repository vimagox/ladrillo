package co.vimagox.ladrillo.nav;

import co.vimagox.ladrillo.Motion;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * One view at a time, with a short move that says where you went: forward, the new view rises into place as the old one
 * drifts up and fades; back, the other way round, a little quicker. A {@link Transition#SLIDE slide} moves sideways, for a
 * side trip inside one step.
 *
 * <p>A view that implements {@link View} names the parts that move; the rest (a header two views share) stays still, as
 * the new view fades in over the old one, which stays drawn underneath until the move ends. No input reaches the views
 * during a move; a new {@link #show} first finishes the move still running; nothing moves when the stack is not in a
 * showing window or motion is off; showing the view on show does nothing. After a move, every node it touched is back at
 * full opacity and no offset, the old view is removed, and the focus goes to the new view: on the way back, where it was
 * when the view was left.
 *
 * <p>Style class {@code lad-view-stack}; pseudo-class {@code :moving}.
 */
public class LadViewStack extends StackPane {

    /** Which way a move goes. */
    public enum Direction {
        FORWARD, BACKWARD,
        /** Replaces the view at once. */
        NONE
    }

    /** How a view moves. */
    public enum Transition {
        /** Rises into place (the default): the next step. */
        LIFT,
        /** Comes from the side: a side trip. */
        SLIDE
    }

    /** What a view may tell the stack; both optional. */
    public interface View {
        /** The parts that move; empty (the default) means the whole view. */
        default List<Node> movingParts() {
            return Collections.emptyList();
        }

        /** What takes the focus when the view is shown going forward; {@code null} (the default): its first focusable. */
        default Node initialFocus() {
            return null;
        }
    }

    private static final PseudoClass MOVING = PseudoClass.getPseudoClass("moving");
    private static final String LEFT_FOCUS = "ladrillo.viewStack.focus";

    private final ReadOnlyObjectWrapper<Node> view = new ReadOnlyObjectWrapper<>(this, "view");
    private final ReadOnlyBooleanWrapper moving = new ReadOnlyBooleanWrapper(this, "moving") {
        @Override
        protected void invalidated() {
            pseudoClassStateChanged(MOVING, get());
        }
    };
    private final ObjectProperty<Transition> transition = new SimpleObjectProperty<>(this, "transition", Transition.LIFT);
    private Animation running;

    public LadViewStack() {
        getStyleClass().add("lad-view-stack");
        for (javafx.event.EventType<? extends Event> type : java.util.Arrays.asList(MouseEvent.ANY, KeyEvent.ANY,
                ScrollEvent.ANY)) {
            addEventFilter(type, e -> {
                if (isMoving()) {
                    e.consume();
                }
            });
        }
    }

    public LadViewStack(Node first) {
        this();
        show(first, Direction.NONE);
    }

    /** Shows {@code next}, moving the way {@code direction} says, with the stack's {@link #transitionProperty()}. */
    public void show(Node next, Direction direction) {
        show(next, direction, getTransition());
    }

    /** Shows {@code next}, moving the way {@code direction} says, with {@code how}. */
    public void show(Node next, Direction direction, Transition how) {
        skip();
        Node old = getView();
        if (next == old) {
            return;
        }
        if (old != null) {
            Node focus = getScene() == null ? null : getScene().getFocusOwner();
            old.getProperties().put(LEFT_FOCUS, focus != null && isInside(focus, old) ? focus : null);
        }
        view.set(next);
        if (next != null && !getChildren().contains(next)) {
            getChildren().add(next);
        }
        if (old == null || next == null || direction == Direction.NONE || !Motion.canAnimate(this)) {
            if (old != null) {
                getChildren().remove(old);
            }
            focus(next, direction);
            return;
        }
        boolean back = direction == Direction.BACKWARD;
        Duration length = back ? Motion.SHORT : Motion.MEDIUM;
        boolean side = how == Transition.SLIDE;
        double sign = back ? -1 : 1;
        if (side && getEffectiveNodeOrientation() == NodeOrientation.RIGHT_TO_LEFT) {
            sign = -sign;
        }
        double distance = side ? Motion.FAR : Motion.NEAR;
        ParallelTransition all = new ParallelTransition();
        List<Node> touched = new ArrayList<>();
        FadeTransition in = new FadeTransition(length, next);
        in.setFromValue(0);
        in.setToValue(1);
        all.getChildren().add(in);
        touched.add(next);
        for (Node part : parts(next)) {
            all.getChildren().add(move(part, length, side, sign * distance, 0));
            touched.add(part);
        }
        for (Node part : parts(old)) {
            all.getChildren().add(move(part, length, side, 0, -sign * distance));
            FadeTransition out = new FadeTransition(length, part);
            out.setToValue(0);
            all.getChildren().add(out);
            touched.add(part);
        }
        all.setInterpolator(Motion.EASE_OUT);
        all.setOnFinished(e -> {
            for (Node n : touched) {
                n.setOpacity(1);
                n.setTranslateX(0);
                n.setTranslateY(0);
            }
            getChildren().remove(old);
            running = null;
            moving.set(false);
            focus(next, direction);
        });
        running = all;
        moving.set(true);
        all.play();
    }

    /** Finishes the move still running, at once; nothing when none is. */
    public void skip() {
        Animation a = running;
        if (a != null) {
            a.jumpTo(a.getTotalDuration());
            a.stop();
            if (a.getOnFinished() != null) {
                a.getOnFinished().handle(null);
            }
        }
    }

    /**
     * Views chosen by key: the returned property's value is the key of the view on show. A view is built the first time
     * its key is chosen and kept; a key later in {@code order} moves forward, one earlier moves back.
     */
    public <K> ObjectProperty<K> keyed(Map<K, Supplier<? extends Node>> views, List<K> order) {
        Map<K, Node> built = new HashMap<>();
        ObjectProperty<K> key = new SimpleObjectProperty<>(this, "key");
        key.addListener((o, was, now) -> {
            if (now == null) {
                show(null, Direction.NONE);
                return;
            }
            Node v = built.computeIfAbsent(now, k -> views.get(k).get());
            Direction d = was == null ? Direction.NONE
                    : order.indexOf(now) < order.indexOf(was) ? Direction.BACKWARD : Direction.FORWARD;
            show(v, d);
        });
        return key;
    }

    private static TranslateTransition move(Node part, Duration length, boolean side, double from, double to) {
        TranslateTransition t = new TranslateTransition(length, part);
        if (side) {
            t.setFromX(from);
            t.setToX(to);
        } else {
            t.setFromY(from);
            t.setToY(to);
        }
        return t;
    }

    private static List<Node> parts(Node v) {
        List<Node> named = v instanceof View ? ((View) v).movingParts() : Collections.<Node>emptyList();
        return named == null || named.isEmpty() ? Collections.singletonList(v) : named;
    }

    private void focus(Node v, Direction direction) {
        if (v == null || getScene() == null) {
            return;
        }
        Object left = v.getProperties().remove(LEFT_FOCUS);
        Node target = direction == Direction.BACKWARD && left instanceof Node && isInside((Node) left, v)
                ? (Node) left : v instanceof View ? ((View) v).initialFocus() : null;
        if (target == null) {
            target = firstFocusable(v);
        }
        if (target != null) {
            target.requestFocus();
        }
    }

    private static boolean isInside(Node n, Node root) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (p == root) {
                return true;
            }
        }
        return false;
    }

    private static Node firstFocusable(Node n) {
        if (!n.isVisible() || n.isDisabled()) {
            return null;
        }
        if (n.isFocusTraversable()) {
            return n;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                Node f = firstFocusable(c);
                if (f != null) {
                    return f;
                }
            }
        }
        return null;
    }

    /** The view on show; during a move, the one coming in. */
    public ReadOnlyObjectProperty<Node> viewProperty() {
        return view.getReadOnlyProperty();
    }

    public Node getView() {
        return view.get();
    }

    /** Whether a move is running. */
    public ReadOnlyBooleanProperty movingProperty() {
        return moving.getReadOnlyProperty();
    }

    public boolean isMoving() {
        return moving.get();
    }

    /** How views move when {@link #show(Node, Direction)} does not say: {@link Transition#LIFT} by default. */
    public ObjectProperty<Transition> transitionProperty() {
        return transition;
    }

    public Transition getTransition() {
        return transition.get();
    }

    public void setTransition(Transition value) {
        transition.set(value);
    }
}
