package co.vimagox.ladrillo.plot;

import javafx.beans.InvalidationListener;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * How one axis of a {@link LadPlot} reads: linear or logarithmic, its title, how its numbers are written and how many
 * ticks it aims for. What is in view is its {@link AxisRange}, which plots may share.
 */
public final class PlotAxis {

    /** How values are spread along the axis. */
    public enum Scale {
        /** Equal steps take equal room. */
        LINEAR,
        /** Each power of ten takes equal room; values at or below zero are not drawn. */
        LOG
    }

    private final ObjectProperty<Scale> scale = new SimpleObjectProperty<>(this, "scale", Scale.LINEAR);
    private final StringProperty title = new SimpleStringProperty(this, "title", "");
    private final ObjectProperty<TickFormat> format = new SimpleObjectProperty<>(this, "format", TickFormat.decimal());
    private final IntegerProperty tickCount = new SimpleIntegerProperty(this, "tickCount", 0);

    void addListener(InvalidationListener l) {
        scale.addListener(l);
        title.addListener(l);
        format.addListener(l);
        tickCount.addListener(l);
    }

    boolean isLog() {
        return getScale() == Scale.LOG;
    }

    /** Linear (the default) or logarithmic. */
    public ObjectProperty<Scale> scaleProperty() {
        return scale;
    }

    public Scale getScale() {
        return scale.get();
    }

    public void setScale(Scale value) {
        scale.set(value == null ? Scale.LINEAR : value);
    }

    /** The words beside the axis; empty for none. */
    public StringProperty titleProperty() {
        return title;
    }

    public String getTitle() {
        return title.get();
    }

    public void setTitle(String value) {
        title.set(value);
    }

    /** How the axis writes its numbers: plain decimals by default. */
    public ObjectProperty<TickFormat> formatProperty() {
        return format;
    }

    public TickFormat getFormat() {
        return format.get() == null ? TickFormat.decimal() : format.get();
    }

    public void setFormat(TickFormat value) {
        format.set(value);
    }

    /** How many ticks the axis aims for; 0 (the default) for as many as its length holds comfortably. */
    public IntegerProperty tickCountProperty() {
        return tickCount;
    }

    public int getTickCount() {
        return tickCount.get();
    }

    public void setTickCount(int value) {
        tickCount.set(value);
    }
}
