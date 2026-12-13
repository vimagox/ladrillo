package co.vimagox.ladrillo.plot;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The part of an axis in view: a model with no UI. Two plots given the same range move together; an app's fields bound
 * to {@link #minProperty() min} and {@link #maxProperty() max} show it and set it.
 *
 * <p>While {@link #autoProperty() auto}, the range is the data's: the plots that share it each report the extent of
 * their own, and the range covers them all. A zoom or pan, {@link #show}, or a value set on min or max from outside turns
 * auto off; {@link #reset()} turns it on again. While {@link #lockedProperty() locked}, the person's zoom and pan and
 * {@link #show} leave it alone. Use it on the JavaFX thread.
 */
public final class AxisRange {

    private final DoubleProperty min = new SimpleDoubleProperty(this, "min", Double.NaN);
    private final DoubleProperty max = new SimpleDoubleProperty(this, "max", Double.NaN);
    private final BooleanProperty auto = new SimpleBooleanProperty(this, "auto", true);
    private final BooleanProperty locked = new SimpleBooleanProperty(this, "locked", false);
    private final Map<Object, double[]> extents = new LinkedHashMap<>();
    private boolean setting;

    public AxisRange() {
        min.addListener(o -> {
            if (!setting) {
                auto.set(false);
            }
        });
        max.addListener(o -> {
            if (!setting) {
                auto.set(false);
            }
        });
        auto.addListener((o, was, now) -> {
            if (now) {
                fit();
            }
        });
    }

    /** Shows {@code lo} to {@code hi} (in either order), and turns auto off; nothing while locked. */
    public void show(double lo, double hi) {
        if (isLocked() || Double.isNaN(lo) || Double.isNaN(hi)) {
            return;
        }
        auto.set(false);
        put(Math.min(lo, hi), Math.max(lo, hi));
    }

    /** Back to the data's range: auto on. Nothing while locked. */
    public void reset() {
        if (isLocked()) {
            return;
        }
        auto.set(true);
    }

    /** The data of {@code plot} spans {@code lo} to {@code hi}: the range covers it while auto. */
    void report(Object plot, double lo, double hi) {
        double[] was = extents.get(plot);
        if (was != null && was[0] == lo && was[1] == hi) {
            return;
        }
        extents.put(plot, new double[]{lo, hi});
        if (isAuto()) {
            fit();
        }
    }

    /** {@code plot} no longer shows this range. */
    void forget(Object plot) {
        if (extents.remove(plot) != null && isAuto()) {
            fit();
        }
    }

    /** Sets the range as a plot does (following the newest samples): auto stays as it is. */
    void put(double lo, double hi) {
        setting = true;
        try {
            min.set(lo);
            max.set(hi);
        } finally {
            setting = false;
        }
    }

    private void fit() {
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        for (double[] e : extents.values()) {
            if (!Double.isNaN(e[0])) {
                lo = Math.min(lo, e[0]);
                hi = Math.max(hi, e[1]);
            }
        }
        if (lo <= hi) {
            put(lo, hi);
        }
    }

    /** The lowest value in view; NaN until there is data or a range is set. */
    public DoubleProperty minProperty() {
        return min;
    }

    public double getMin() {
        return min.get();
    }

    /** The highest value in view; NaN until there is data or a range is set. */
    public DoubleProperty maxProperty() {
        return max;
    }

    public double getMax() {
        return max.get();
    }

    /** Whether the range follows the data (on at first). */
    public BooleanProperty autoProperty() {
        return auto;
    }

    public boolean isAuto() {
        return auto.get();
    }

    public void setAuto(boolean value) {
        auto.set(value);
    }

    /** Whether the person's zoom and pan leave this range alone. */
    public BooleanProperty lockedProperty() {
        return locked;
    }

    public boolean isLocked() {
        return locked.get();
    }

    public void setLocked(boolean value) {
        locked.set(value);
    }
}
