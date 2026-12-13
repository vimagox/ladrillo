package co.vimagox.ladrillo.nav;

import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * A side trip in a {@link LadViewStack}: a view (a picker that needs room) takes the place of the one on show for a
 * moment, sliding in from the side, and gives it back. The view it replaced is kept as it was, with what was typed in it,
 * and gets the focus back where it was.
 *
 * <p>{@link #open} starts a trip and returns it; the trip's {@link Trip#use use(value)} closes it and hands the value to
 * the opener's handler; {@link Trip#close close}, {@link #close()} or Escape go back and change nothing. Trips nest; each
 * way back leaves the way its trip came in. The view's own default button is the one Enter presses while it is shown,
 * as the view it replaced is out of the scene.
 */
public final class Takeover {

    /** One trip: what the view calls to finish it. */
    public final class Trip<R> {
        private final Node back;
        private final Consumer<? super R> onUse;
        private boolean open = true;

        private Trip(Node back, Consumer<? super R> onUse) {
            this.back = back;
            this.onUse = onUse;
        }

        /** Goes back and hands {@code value} to the opener; nothing once the trip is over. */
        public void use(R value) {
            if (finish() && onUse != null) {
                onUse.accept(value);
            }
        }

        /** Goes back and changes nothing; nothing once the trip is over. */
        public void close() {
            finish();
        }

        /** Whether the trip is still open. */
        public boolean isOpen() {
            return open;
        }

        private boolean finish() {
            if (!open || trips.peek() != this) {
                return false;
            }
            open = false;
            trips.pop();
            depth.set(trips.size());
            stack.show(back, LadViewStack.Direction.BACKWARD, LadViewStack.Transition.SLIDE);
            return true;
        }
    }

    private final LadViewStack stack;
    private final Deque<Trip<?>> trips = new ArrayDeque<>();
    private final ReadOnlyIntegerWrapper depth = new ReadOnlyIntegerWrapper(this, "depth");

    public Takeover(LadViewStack stack) {
        this.stack = stack;
        stack.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && !trips.isEmpty()) {
                close();
                e.consume();
            }
        });
        stack.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("taken-over"), false);
        depth.addListener((o, was, now) -> stack.pseudoClassStateChanged(
                javafx.css.PseudoClass.getPseudoClass("taken-over"), now.intValue() > 0));
    }

    /** Starts a trip to {@code view}; {@code onUse} is given what the trip {@link Trip#use uses}. */
    public <R> Trip<R> open(Node view, Consumer<? super R> onUse) {
        Trip<R> trip = new Trip<>(stack.getView(), onUse);
        trips.push(trip);
        depth.set(trips.size());
        stack.show(view, LadViewStack.Direction.FORWARD, LadViewStack.Transition.SLIDE);
        return trip;
    }

    /** Ends the latest trip, changing nothing; nothing when none is open. */
    public void close() {
        Trip<?> t = trips.peek();
        if (t != null) {
            t.close();
        }
    }

    /** How many trips are open: a host shows its Back button while it is above zero. */
    public ReadOnlyIntegerProperty depthProperty() {
        return depth.getReadOnlyProperty();
    }

    public int getDepth() {
        return depth.get();
    }

    /** The stack the trips run in. */
    public LadViewStack getStack() {
        return stack;
    }
}
