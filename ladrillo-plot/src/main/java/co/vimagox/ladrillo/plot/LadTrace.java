package co.vimagox.ladrillo.plot;

import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.paint.Color;

import java.util.Objects;

/**
 * One series of a {@link LadPlot}: its {@link Samples} and how they are drawn. The id tells series apart where their
 * shown names are the same.
 *
 * <p>The colour is the plot's palette colour for the series' place in the list (style classes {@code series-1} to
 * {@code series-8}, the built-in charts' colours by default), unless one is set. Between a {@link #lowerLimitProperty()
 * lower} and an {@link #upperLimitProperty() upper limit}, the line is drawn only inside them, and stops exactly where it
 * crosses one.
 */
public final class LadTrace {

    /** What is drawn for the samples. */
    public enum Style {
        /** A line joining them. */
        LINE,
        /** A small square at each. */
        POINTS,
        /** Both. */
        LINE_AND_POINTS
    }

    private final String id;
    private final Samples samples;
    private final StringProperty name = new SimpleStringProperty(this, "name", "");
    private final ObjectProperty<Style> style = new SimpleObjectProperty<>(this, "style", Style.LINE);
    private final ObjectProperty<Color> color = new SimpleObjectProperty<>(this, "color");
    private final DoubleProperty width = new SimpleDoubleProperty(this, "width", 1.5);
    private final BooleanProperty dashed = new SimpleBooleanProperty(this, "dashed", false);
    private final BooleanProperty rightAxis = new SimpleBooleanProperty(this, "rightAxis", false);
    private final BooleanProperty visible = new SimpleBooleanProperty(this, "visible", true);
    private final BooleanProperty emphasised = new SimpleBooleanProperty(this, "emphasised", false);
    private final DoubleProperty lowerLimit = new SimpleDoubleProperty(this, "lowerLimit", Double.NaN);
    private final DoubleProperty upperLimit = new SimpleDoubleProperty(this, "upperLimit", Double.NaN);

    /** A series called {@code name}, whose id is its name. */
    public LadTrace(String name, Samples samples) {
        this(name, name, samples);
    }

    /** A series with an id of its own, shown as {@code name}. */
    public LadTrace(String id, String name, Samples samples) {
        this.id = Objects.requireNonNull(id, "id");
        this.samples = Objects.requireNonNull(samples, "samples");
        this.name.set(name);
    }

    void addListener(InvalidationListener l) {
        name.addListener(l);
        style.addListener(l);
        color.addListener(l);
        width.addListener(l);
        dashed.addListener(l);
        rightAxis.addListener(l);
        visible.addListener(l);
        emphasised.addListener(l);
        lowerLimit.addListener(l);
        upperLimit.addListener(l);
    }

    void removeListener(InvalidationListener l) {
        name.removeListener(l);
        style.removeListener(l);
        color.removeListener(l);
        width.removeListener(l);
        dashed.removeListener(l);
        rightAxis.removeListener(l);
        visible.removeListener(l);
        emphasised.removeListener(l);
        lowerLimit.removeListener(l);
        upperLimit.removeListener(l);
    }

    /** What tells this series apart from the others, as given. */
    public String getId() {
        return id;
    }

    public Samples getSamples() {
        return samples;
    }

    /** The name shown for the series. */
    public StringProperty nameProperty() {
        return name;
    }

    public String getName() {
        return name.get();
    }

    public void setName(String value) {
        name.set(value);
    }

    /** A line (the default), points, or both. */
    public ObjectProperty<Style> styleProperty() {
        return style;
    }

    public Style getStyle() {
        return style.get() == null ? Style.LINE : style.get();
    }

    public void setStyle(Style value) {
        style.set(value);
    }

    /** A colour of its own; {@code null} (the default) takes the plot's palette colour for its place. */
    public ObjectProperty<Color> colorProperty() {
        return color;
    }

    public Color getColor() {
        return color.get();
    }

    public void setColor(Color value) {
        color.set(value);
    }

    /** The line's width in pixels: 1.5 by default, twice that while emphasised. */
    public DoubleProperty widthProperty() {
        return width;
    }

    public double getWidth() {
        return width.get();
    }

    public void setWidth(double value) {
        width.set(value);
    }

    /** Whether the line is dashed (on JavaFX 9 and later; solid on 8). */
    public BooleanProperty dashedProperty() {
        return dashed;
    }

    public boolean isDashed() {
        return dashed.get();
    }

    public void setDashed(boolean value) {
        dashed.set(value);
    }

    /** Whether the series is read on the axis at the right, whose range is its own. */
    public BooleanProperty rightAxisProperty() {
        return rightAxis;
    }

    public boolean isRightAxis() {
        return rightAxis.get();
    }

    public void setRightAxis(boolean value) {
        rightAxis.set(value);
    }

    /** Whether the series is drawn (a legend hides and shows it). */
    public BooleanProperty visibleProperty() {
        return visible;
    }

    public boolean isVisible() {
        return visible.get();
    }

    public void setVisible(boolean value) {
        visible.set(value);
    }

    /** Whether the series is drawn heavier, over the others: the one chosen. */
    public BooleanProperty emphasisedProperty() {
        return emphasised;
    }

    public boolean isEmphasised() {
        return emphasised.get();
    }

    public void setEmphasised(boolean value) {
        emphasised.set(value);
    }

    /** Below this the line is not drawn; NaN (the default) for no limit. */
    public DoubleProperty lowerLimitProperty() {
        return lowerLimit;
    }

    public double getLowerLimit() {
        return lowerLimit.get();
    }

    public void setLowerLimit(double value) {
        lowerLimit.set(value);
    }

    /** Above this the line is not drawn; NaN (the default) for no limit. */
    public DoubleProperty upperLimitProperty() {
        return upperLimit;
    }

    public double getUpperLimit() {
        return upperLimit.get();
    }

    public void setUpperLimit(double value) {
        upperLimit.set(value);
    }

    @Override
    public String toString() {
        return "LadTrace[" + id + "]";
    }
}
