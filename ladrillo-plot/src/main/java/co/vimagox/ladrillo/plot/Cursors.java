package co.vimagox.ladrillo.plot;

import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;

/**
 * The two pairs of measurement lines of a {@link LadPlot}: two vertical lines at {@link #x1Property() x1} and
 * {@link #x2Property() x2}, and two horizontal ones at {@link #y1Property() y1} and {@link #y2Property() y2} (on the
 * left axis). The person drags them; an app reads and sets them as properties. A pair shown before it has a place is
 * put at a third and two thirds of what is in view.
 */
public final class Cursors {

    private final BooleanProperty xShown = new SimpleBooleanProperty(this, "xShown", false);
    private final BooleanProperty yShown = new SimpleBooleanProperty(this, "yShown", false);
    private final DoubleProperty x1 = new SimpleDoubleProperty(this, "x1", Double.NaN);
    private final DoubleProperty x2 = new SimpleDoubleProperty(this, "x2", Double.NaN);
    private final DoubleProperty y1 = new SimpleDoubleProperty(this, "y1", Double.NaN);
    private final DoubleProperty y2 = new SimpleDoubleProperty(this, "y2", Double.NaN);
    private final DoubleBinding dx = Bindings.createDoubleBinding(() -> x2.get() - x1.get(), x1, x2);
    private final DoubleBinding dy = Bindings.createDoubleBinding(() -> y2.get() - y1.get(), y1, y2);

    void addListener(InvalidationListener l) {
        xShown.addListener(l);
        yShown.addListener(l);
        x1.addListener(l);
        x2.addListener(l);
        y1.addListener(l);
        y2.addListener(l);
    }

    /** Whether the vertical pair is shown. */
    public BooleanProperty xShownProperty() {
        return xShown;
    }

    public boolean isXShown() {
        return xShown.get();
    }

    public void setXShown(boolean value) {
        xShown.set(value);
    }

    /** Whether the horizontal pair is shown. */
    public BooleanProperty yShownProperty() {
        return yShown;
    }

    public boolean isYShown() {
        return yShown.get();
    }

    public void setYShown(boolean value) {
        yShown.set(value);
    }

    public DoubleProperty x1Property() {
        return x1;
    }

    public double getX1() {
        return x1.get();
    }

    public void setX1(double value) {
        x1.set(value);
    }

    public DoubleProperty x2Property() {
        return x2;
    }

    public double getX2() {
        return x2.get();
    }

    public void setX2(double value) {
        x2.set(value);
    }

    public DoubleProperty y1Property() {
        return y1;
    }

    public double getY1() {
        return y1.get();
    }

    public void setY1(double value) {
        y1.set(value);
    }

    public DoubleProperty y2Property() {
        return y2;
    }

    public double getY2() {
        return y2.get();
    }

    public void setY2(double value) {
        y2.set(value);
    }

    /** {@code x2 - x1}. */
    public DoubleBinding dxProperty() {
        return dx;
    }

    public double getDx() {
        return dx.get();
    }

    /** {@code y2 - y1}. */
    public DoubleBinding dyProperty() {
        return dy;
    }

    public double getDy() {
        return dy.get();
    }
}
