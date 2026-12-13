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
import javafx.geometry.Pos;
import javafx.scene.paint.Color;

/**
 * Something an app places on a {@link LadPlot}: a reference line across it with its name and value, a line at a moment
 * of interest, a labelled point, or a note in a corner. The colour is the plot's marker colour (style class
 * {@code marker}) unless one is set.
 */
public final class Marker {

    /** What the marker is. */
    public enum Kind {
        /** A line across the plot at a value of the vertical axis. */
        HORIZONTAL,
        /** A line from top to bottom at a value of the horizontal axis. */
        VERTICAL,
        /** A dot at a point, with its text beside it. */
        POINT,
        /** Text in a corner of the plot area. */
        NOTE
    }

    private final Kind kind;
    private final DoubleProperty x = new SimpleDoubleProperty(this, "x", Double.NaN);
    private final DoubleProperty y = new SimpleDoubleProperty(this, "y", Double.NaN);
    private final StringProperty text = new SimpleStringProperty(this, "text", "");
    private final ObjectProperty<Color> color = new SimpleObjectProperty<>(this, "color");
    private final BooleanProperty dashed = new SimpleBooleanProperty(this, "dashed", false);
    private final BooleanProperty showValue = new SimpleBooleanProperty(this, "showValue", true);
    private final BooleanProperty rightAxis = new SimpleBooleanProperty(this, "rightAxis", false);
    private final ObjectProperty<Pos> corner = new SimpleObjectProperty<>(this, "corner", Pos.TOP_RIGHT);

    private Marker(Kind kind, double x, double y, String text) {
        this.kind = kind;
        this.x.set(x);
        this.y.set(y);
        this.text.set(text == null ? "" : text);
    }

    /** A line across the plot at {@code y}, named {@code text}, with its value beside it. */
    public static Marker horizontal(double y, String text) {
        return new Marker(Kind.HORIZONTAL, Double.NaN, y, text);
    }

    /** A line from top to bottom at {@code x}, named {@code text}. */
    public static Marker vertical(double x, String text) {
        return new Marker(Kind.VERTICAL, x, Double.NaN, text);
    }

    /** A dot at {@code x}, {@code y}, with {@code text} beside it. */
    public static Marker point(double x, double y, String text) {
        return new Marker(Kind.POINT, x, y, text);
    }

    /** {@code text} in {@code corner} of the plot area. */
    public static Marker note(Pos corner, String text) {
        Marker m = new Marker(Kind.NOTE, Double.NaN, Double.NaN, text);
        m.setCorner(corner);
        return m;
    }

    void addListener(InvalidationListener l) {
        x.addListener(l);
        y.addListener(l);
        text.addListener(l);
        color.addListener(l);
        dashed.addListener(l);
        showValue.addListener(l);
        rightAxis.addListener(l);
        corner.addListener(l);
    }

    void removeListener(InvalidationListener l) {
        x.removeListener(l);
        y.removeListener(l);
        text.removeListener(l);
        color.removeListener(l);
        dashed.removeListener(l);
        showValue.removeListener(l);
        rightAxis.removeListener(l);
        corner.removeListener(l);
    }

    public Kind getKind() {
        return kind;
    }

    /** Where it is on the horizontal axis (a vertical line, a point). */
    public DoubleProperty xProperty() {
        return x;
    }

    public double getX() {
        return x.get();
    }

    public void setX(double value) {
        x.set(value);
    }

    /** Where it is on the vertical axis (a horizontal line, a point). */
    public DoubleProperty yProperty() {
        return y;
    }

    public double getY() {
        return y.get();
    }

    public void setY(double value) {
        y.set(value);
    }

    /** Its name, or a note's text. */
    public StringProperty textProperty() {
        return text;
    }

    public String getText() {
        return text.get();
    }

    public void setText(String value) {
        text.set(value);
    }

    /** A colour of its own; {@code null} (the default) for the plot's marker colour. */
    public ObjectProperty<Color> colorProperty() {
        return color;
    }

    public Color getColor() {
        return color.get();
    }

    public void setColor(Color value) {
        color.set(value);
    }

    /** Whether a line is dashed. */
    public BooleanProperty dashedProperty() {
        return dashed;
    }

    public boolean isDashed() {
        return dashed.get();
    }

    public void setDashed(boolean value) {
        dashed.set(value);
    }

    /** Whether a line's value is written after its name, in the axis's format (on by default). */
    public BooleanProperty showValueProperty() {
        return showValue;
    }

    public boolean isShowValue() {
        return showValue.get();
    }

    public void setShowValue(boolean value) {
        showValue.set(value);
    }

    /** Whether a horizontal line or a point is read on the axis at the right. */
    public BooleanProperty rightAxisProperty() {
        return rightAxis;
    }

    public boolean isRightAxis() {
        return rightAxis.get();
    }

    public void setRightAxis(boolean value) {
        rightAxis.set(value);
    }

    /** Which corner a note sits in (top right by default). */
    public ObjectProperty<Pos> cornerProperty() {
        return corner;
    }

    public Pos getCorner() {
        return corner.get() == null ? Pos.TOP_RIGHT : corner.get();
    }

    public void setCorner(Pos value) {
        corner.set(value);
    }
}
