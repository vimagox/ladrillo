package co.vimagox.ladrillo.display;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.AccessibleRole;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;

import java.util.List;
import java.util.Locale;

/**
 * A small line of recent values, read at a glance beside a number: whether it climbs, falls or holds. No axes and no
 * labels; the last value is a dot. A screen reader hears the last, lowest and highest values.
 *
 * <p>The {@link #valuesProperty() values} are a list the app keeps (a monitor's history), drawn oldest first, left to
 * right, across the width; the range is the values' own, or {@link #minProperty() min} and {@link #maxProperty() max}
 * where set (not NaN). Style class {@code lad-sparkline}, with {@code line} and {@code end}.
 */
public class LadSparkline extends Region {

    static {
        // JavaFX loads Modena, where -fx-accent is, when the first control class loads: a scene of sparklines alone
        // has none
        try {
            Class.forName("javafx.scene.control.Control", true, LadSparkline.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private final ObjectProperty<ObservableList<Number>> values = new SimpleObjectProperty<>(this, "values",
            FXCollections.observableArrayList());
    private final DoubleProperty min = new SimpleDoubleProperty(this, "min", Double.NaN);
    private final DoubleProperty max = new SimpleDoubleProperty(this, "max", Double.NaN);
    private final Polyline line = new Polyline();
    private final Circle end = new Circle(2);
    private final ListChangeListener<Number> changed = c -> changed();

    public LadSparkline() {
        getStyleClass().add("lad-sparkline");
        line.getStyleClass().add("line");
        end.getStyleClass().add("end");
        line.setManaged(false);
        end.setManaged(false);
        getChildren().addAll(line, end);
        setAccessibleRole(AccessibleRole.TEXT);
        values.addListener((o, was, now) -> {
            if (was != null) {
                was.removeListener(changed);
            }
            if (now != null) {
                now.addListener(changed);
            }
            changed();
        });
        values.get().addListener(changed);
        min.addListener(o -> changed());
        max.addListener(o -> changed());
        changed();
    }

    /** A sparkline of {@code values}, which the app keeps. */
    public LadSparkline(ObservableList<Number> values) {
        this();
        setValues(values);
    }

    private void changed() {
        List<Number> v = getValues();
        if (v == null || v.isEmpty()) {
            setAccessibleText("");
        } else {
            double[] r = range(v);
            setAccessibleText(String.format(Locale.ROOT, "%s, %s to %s", num(v.get(v.size() - 1).doubleValue()),
                    num(r[0]), num(r[1])));
        }
        requestLayout();
    }

    private static String num(double d) {
        return d == Math.rint(d) && Math.abs(d) < 1e12 ? String.valueOf((long) d) : String.format(Locale.ROOT, "%.1f", d);
    }

    private double[] range(List<Number> v) {
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        for (Number n : v) {
            lo = Math.min(lo, n.doubleValue());
            hi = Math.max(hi, n.doubleValue());
        }
        if (!Double.isNaN(min.get())) {
            lo = min.get();
        }
        if (!Double.isNaN(max.get())) {
            hi = max.get();
        }
        return new double[]{lo, hi};
    }

    @Override
    protected void layoutChildren() {
        List<Number> v = getValues();
        line.getPoints().clear();
        end.setVisible(v != null && !v.isEmpty());
        if (v == null || v.isEmpty()) {
            return;
        }
        Insets in = getInsets();
        double r = end.getRadius();
        double x0 = in.getLeft() + r;
        double y0 = in.getTop() + r;
        double w = Math.max(0, getWidth() - in.getLeft() - in.getRight() - 2 * r);
        double h = Math.max(0, getHeight() - in.getTop() - in.getBottom() - 2 * r);
        double[] range = range(v);
        double span = range[1] - range[0];
        int n = v.size();
        double lastX = x0;
        double lastY = y0 + h / 2;
        for (int i = 0; i < n; i++) {
            double x = n == 1 ? x0 + w : x0 + w * i / (n - 1);
            double f = span <= 0 ? 0.5 : (v.get(i).doubleValue() - range[0]) / span;
            double y = y0 + h * (1 - Math.max(0, Math.min(1, f)));
            line.getPoints().addAll(x, y);
            lastX = x;
            lastY = y;
        }
        end.setCenterX(lastX);
        end.setCenterY(lastY);
    }

    @Override
    protected double computePrefWidth(double height) {
        return getInsets().getLeft() + getInsets().getRight() + 64;
    }

    @Override
    protected double computePrefHeight(double width) {
        return getInsets().getTop() + getInsets().getBottom() + 18;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSparkline.class.getResource("lad-sparkline.css").toExternalForm();
    }

    /** The values, oldest first: a list the app keeps and changes. */
    public ObjectProperty<ObservableList<Number>> valuesProperty() {
        return values;
    }

    public ObservableList<Number> getValues() {
        return values.get();
    }

    public void setValues(ObservableList<Number> value) {
        values.set(value);
    }

    /** The bottom of the range; NaN (the default) for the values' lowest. */
    public DoubleProperty minProperty() {
        return min;
    }

    public void setMin(double value) {
        min.set(value);
    }

    /** The top of the range; NaN (the default) for the values' highest. */
    public DoubleProperty maxProperty() {
        return max;
    }

    public void setMax(double value) {
        max.set(value);
    }
}
