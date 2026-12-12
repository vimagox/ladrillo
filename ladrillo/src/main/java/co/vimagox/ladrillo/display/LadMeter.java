package co.vimagox.ladrillo.display;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.AccessibleRole;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.Function;

/**
 * A value read against its range: a bar with zones (good, warning, critical) and a tick where the value is, so where it
 * falls is seen at a glance. A value past the range keeps the tick at the end with an arrow beyond it; no value shows no
 * tick, not a zero. It takes no click and no focus.
 *
 * <p>{@link #kindProperty() kind} is the zone the value is in, also as a pseudo-class ({@code :good}, {@code :warning},
 * {@code :critical}, {@code :no-value}, and {@code :off-scale} past the range), so a read-out beside it can follow. The tick
 * slides to a new value through {@link Motion}. A screen reader reads the label, the value, the zone and the range.
 *
 * <p>Style class {@code lad-meter}, with {@code track}, {@code zone} (and the zone's kind), {@code tick} and
 * {@code off-scale}; colours {@code -lad-meter-good}, {@code -lad-meter-warning}, {@code -lad-meter-critical}.
 */
public class LadMeter extends Region {

    private static final PseudoClass NO_VALUE = PseudoClass.getPseudoClass("no-value");
    private static final PseudoClass OFF_SCALE = PseudoClass.getPseudoClass("off-scale");

    private final DoubleProperty value = new SimpleDoubleProperty(this, "value", Double.NaN);
    private final DoubleProperty minimum = new SimpleDoubleProperty(this, "minimum", 0);
    private final DoubleProperty maximum = new SimpleDoubleProperty(this, "maximum", 100);
    private final ObservableList<Zone> zones = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<Zone.Kind> kind = new ReadOnlyObjectWrapper<>(this, "kind");
    private final StringProperty label = new SimpleStringProperty(this, "label", "");
    private final ObjectProperty<Function<Double, String>> format = new SimpleObjectProperty<>(this, "format",
            v -> new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(v));

    private final Region track = new Region();
    private final Region tick = new Region();
    private final SVGPath arrow = new SVGPath();
    private final DoubleProperty shown = new SimpleDoubleProperty(Double.NaN);   // where the tick is drawn, sliding
    private final Timeline slide = new Timeline();

    public LadMeter() {
        getStyleClass().add("lad-meter");
        track.getStyleClass().add("track");
        tick.getStyleClass().add("tick");
        arrow.getStyleClass().add("off-scale");
        getChildren().addAll(track, tick, arrow);
        for (javafx.scene.Node n : getChildren()) {
            n.setManaged(false);
        }
        setFocusTraversable(false);
        setAccessibleRole(AccessibleRole.TEXT);
        InvalidationListener redo = o -> update();
        value.addListener(o -> {
            moveTick();
            update();
        });
        minimum.addListener(redo);
        maximum.addListener(redo);
        label.addListener(redo);
        format.addListener(redo);
        zones.addListener((javafx.collections.ListChangeListener<Zone>) c -> {
            getChildren().removeIf(n -> n.getStyleClass().contains("zone"));
            int i = 1;
            for (Zone z : zones) {
                Region r = new Region();
                r.getStyleClass().addAll("zone", z.getKind().styleClass());
                r.setManaged(false);
                getChildren().add(i++, r);
            }
            update();
        });
        shown.addListener(o -> requestLayout());
        update();
    }

    /** A meter over {@code min} to {@code max}, with these zones. */
    public LadMeter(double min, double max, java.util.Collection<Zone> zones) {
        this();
        setMinimum(min);
        setMaximum(max);
        this.zones.setAll(zones);
    }

    private void moveTick() {
        double to = value.get();
        Duration d = Motion.of(Duration.millis(200));
        if (Double.isNaN(to) || Double.isNaN(shown.get()) || d.lessThanOrEqualTo(Duration.ZERO) || getScene() == null) {
            slide.stop();
            shown.set(to);
            return;
        }
        slide.stop();
        slide.getKeyFrames().setAll(new KeyFrame(d, new KeyValue(shown, to)));
        slide.playFromStart();
    }

    private void update() {
        double v = value.get();
        boolean none = Double.isNaN(v);
        boolean off = !none && (v < getMinimum() || v > getMaximum());
        Zone.Kind was = kind.get();
        Zone.Kind now = none ? null : zoneOf(v);
        if (was != null) {
            pseudoClassStateChanged(PseudoClass.getPseudoClass(was.styleClass()), false);
        }
        if (now != null) {
            pseudoClassStateChanged(PseudoClass.getPseudoClass(now.styleClass()), true);
        }
        kind.set(now);
        pseudoClassStateChanged(NO_VALUE, none);
        pseudoClassStateChanged(OFF_SCALE, off);
        if (Double.isNaN(shown.get()) || none) {
            shown.set(v);
        }
        StringBuilder said = new StringBuilder();
        if (getLabel() != null && !getLabel().isEmpty()) {
            said.append(getLabel()).append(": ");
        }
        if (none) {
            said.append(Words.get("meter.noValue"));
        } else {
            said.append(getFormat().apply(v));
            if (off) {
                said.append(", ").append(Words.get(v < getMinimum() ? "meter.below" : "meter.above"));
            }
            if (now != null && now != Zone.Kind.NEUTRAL) {
                said.append(", ").append(Words.get("meter." + now.styleClass()));
            }
        }
        said.append(", ").append(Words.get("meter.range", getFormat().apply(getMinimum()), getFormat().apply(getMaximum())));
        setAccessibleText(said.toString());
        requestLayout();
    }

    /** The kind of the zone {@code v} is in; past the range, the zone at that end. */
    private Zone.Kind zoneOf(double v) {
        double at = Math.max(getMinimum(), Math.min(getMaximum(), v));
        Zone.Kind found = null;
        for (Zone z : zones) {
            if (at >= z.getFrom() && at <= z.getTo()) {
                found = z.getKind();
                if (at < z.getTo()) {
                    break;                  // on a shared edge, the upper zone's
                }
            }
        }
        return found;
    }

    private double xOf(double v, double x0, double w) {
        double span = getMaximum() - getMinimum();
        double f = span <= 0 ? 0 : (v - getMinimum()) / span;
        return x0 + Math.max(0, Math.min(1, f)) * w;
    }

    private double em() {
        javafx.scene.text.Font f = javafx.scene.text.Font.getDefault();
        return f.getSize();
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + em() * 12 + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return snappedLeftInset() + em() * 3 + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + Math.round(em() * 1.1) + snappedBottomInset();
    }

    @Override
    protected double computeMaxHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        double arrowRoom = Math.round(em() * 0.6);
        double x0 = snappedLeftInset() + arrowRoom;
        double w = Math.max(0, getWidth() - x0 - snappedRightInset() - arrowRoom);
        double h = getHeight() - snappedTopInset() - snappedBottomInset();
        double th = Math.round(h * 0.5);
        double ty = snappedTopInset() + Math.round((h - th) / 2);
        track.resizeRelocate(x0, ty, w, th);
        int i = 0;
        for (javafx.scene.Node n : getChildren()) {
            if (n.getStyleClass().contains("zone") && i < zones.size()) {
                Zone z = zones.get(i++);
                double a = xOf(z.getFrom(), x0, w);
                double b = xOf(z.getTo(), x0, w);
                ((Region) n).resizeRelocate(Math.round(a), ty, Math.max(0, Math.round(b) - Math.round(a)), th);
            }
        }
        double v = shown.get();
        tick.setVisible(!Double.isNaN(v));
        arrow.setVisible(false);
        if (!Double.isNaN(v)) {
            double tw = 2;
            double x = xOf(v, x0, w);
            tick.resizeRelocate(Math.round(x - tw / 2), snappedTopInset(), tw, h);
            boolean below = v < getMinimum();
            boolean above = v > getMaximum();
            if (below || above) {
                double s = arrowRoom * 0.8;
                arrow.setContent(below ? "M" + s + " 0L0 " + s / 2 + "L" + s + " " + s + "z"
                        : "M0 0L" + s + " " + s / 2 + "L0 " + s + "z");
                arrow.setVisible(true);
                double ax = below ? x0 - arrowRoom : x0 + w + arrowRoom - s;
                arrow.relocate(Math.round(ax), Math.round(snappedTopInset() + (h - s) / 2));
            }
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadMeter.class.getResource("lad-meter.css").toExternalForm();
    }

    // ---- properties

    /** The value; {@code NaN} for none (no tick, not a zero). */
    public DoubleProperty valueProperty() {
        return value;
    }

    public double getValue() {
        return value.get();
    }

    public void setValue(double v) {
        value.set(v);
    }

    public DoubleProperty minimumProperty() {
        return minimum;
    }

    public double getMinimum() {
        return minimum.get();
    }

    public void setMinimum(double v) {
        minimum.set(v);
    }

    public DoubleProperty maximumProperty() {
        return maximum;
    }

    public double getMaximum() {
        return maximum.get();
    }

    public void setMaximum(double v) {
        maximum.set(v);
    }

    /** The zones over the range, drawn in order. */
    public ObservableList<Zone> getZones() {
        return zones;
    }

    /** The kind of the zone the value is in; {@code null} with no value. */
    public ReadOnlyObjectProperty<Zone.Kind> kindProperty() {
        return kind.getReadOnlyProperty();
    }

    public Zone.Kind getKind() {
        return kind.get();
    }

    /** What a screen reader says first. */
    public StringProperty labelProperty() {
        return label;
    }

    public String getLabel() {
        return label.get();
    }

    public void setLabel(String v) {
        label.set(v);
    }

    /** How the value and the range are said: up to two decimals by default. */
    public ObjectProperty<Function<Double, String>> formatProperty() {
        return format;
    }

    public Function<Double, String> getFormat() {
        return format.get();
    }

    /** The tick, for tests. */
    Region tick() {
        return tick;
    }

    /** The off-scale arrow, for tests. */
    SVGPath arrow() {
        return arrow;
    }
}
