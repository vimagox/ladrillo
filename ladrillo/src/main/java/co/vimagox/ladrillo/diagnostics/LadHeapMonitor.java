package co.vimagox.ladrillo.diagnostics;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.pane.LadStatusPill;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.util.Duration;

/**
 * How much memory is in use, as a status pill: "320 of 2048 MB", refreshed every few seconds while it is in a scene. A
 * warning above {@link #highAtProperty() highAt} of the most (and the pseudo-class {@code :high}). With
 * {@link #collectOnClickProperty() collectOnClick}, a click asks the runtime to collect, on a thread of its own so the UI
 * never waits, then refreshes, to see how much is really in use. Its tooltip counts the collections and the time they
 * took; {@link #getHistory()} keeps the last readings, for a {@code LadSparkline} beside it.
 *
 * <p>Style class {@code lad-heap-monitor} (and {@code lad-status-pill}).
 */
public class LadHeapMonitor extends LadStatusPill {

    private static final PseudoClass HIGH = PseudoClass.getPseudoClass("high");
    private static final long MB = 1024 * 1024;

    /** How many readings {@link #getHistory()} keeps. */
    public static final int HISTORY = 60;

    private final ReadOnlyLongWrapper used = new ReadOnlyLongWrapper(this, "used");
    private final ReadOnlyLongWrapper max = new ReadOnlyLongWrapper(this, "max");
    private final ObjectProperty<Duration> interval = new SimpleObjectProperty<>(this, "interval", Duration.seconds(5));
    private final DoubleProperty highAt = new SimpleDoubleProperty(this, "highAt", 0.85);
    private final BooleanProperty collectOnClick = new SimpleBooleanProperty(this, "collectOnClick");
    private final ReadOnlyLongWrapper collections = new ReadOnlyLongWrapper(this, "collections");
    private final ReadOnlyLongWrapper collectingMillis = new ReadOnlyLongWrapper(this, "collectingMillis");
    private final ObservableList<Number> history = FXCollections.observableArrayList();
    private final ObservableList<Number> historyView = FXCollections.unmodifiableObservableList(history);
    private final Timeline timer = new Timeline();

    public LadHeapMonitor() {
        getStyleClass().add("lad-heap-monitor");
        pulseProperty().unbind();
        pulseProperty().set(false);
        timer.setCycleCount(Animation.INDEFINITE);
        interval.addListener(o -> restart());
        sceneProperty().addListener((o, was, now) -> restart());
        highAt.addListener(o -> show());
        collectOnClick.addListener((o, was, now) -> setOnAction(now ? e -> collect() : null));
        refresh();
    }

    private void restart() {
        timer.stop();
        timer.getKeyFrames().setAll(new KeyFrame(getInterval(), e -> refresh()));
        if (getScene() != null) {
            refresh();
            timer.play();
        }
    }

    /** Reads the memory in use now. */
    public void refresh() {
        Runtime r = Runtime.getRuntime();
        max.set(r.maxMemory());
        used.set(r.totalMemory() - r.freeMemory());
        long n = 0;
        long ms = 0;
        for (Jvm.Collector c : Jvm.collectors()) {
            n += c.count;
            ms += c.millis;
        }
        collections.set(n);
        collectingMillis.set(ms);
        history.add(used.get() / (double) MB);
        if (history.size() > HISTORY) {
            history.remove(0, history.size() - HISTORY);
        }
        show();
    }

    private void show() {
        long m = Math.max(1, max.get());
        boolean high = used.get() >= getHighAt() * m;
        setLabel(Words.get("monitor.heap", used.get() / MB, m / MB));
        setStatus(high ? Status.WARNING : Status.NEUTRAL);
        pseudoClassStateChanged(HIGH, high);
        setDetails(Words.get("monitor.heapDetails") + "\n" + Words.get("monitor.collections", collections.get(),
                collectingMillis.get()));
    }

    /** Asks the runtime to collect, off the UI thread, then refreshes. */
    public void collect() {
        setStatus(Status.BUSY);
        Thread t = new Thread(() -> {
            System.gc();
            Platform.runLater(this::refresh);
        }, "ladrillo-heap-collect");
        t.setDaemon(true);
        t.start();
    }

    /** The memory in use at the last refresh, in bytes. */
    public ReadOnlyLongProperty usedProperty() {
        return used.getReadOnlyProperty();
    }

    /**
     * How many collections the runtime has made since it started, of every collector, at the last refresh; 0 where the
     * runtime does not say.
     */
    public ReadOnlyLongProperty collectionsProperty() {
        return collections.getReadOnlyProperty();
    }

    /** How long the collections took in all, in milliseconds, at the last refresh. */
    public ReadOnlyLongProperty collectingMillisProperty() {
        return collectingMillis.getReadOnlyProperty();
    }

    /** The memory in use at each refresh, in MB, the oldest first: the last {@link #HISTORY}, for a {@code LadSparkline}. */
    public ObservableList<Number> getHistory() {
        return historyView;
    }

    /** The most memory the runtime will use, in bytes. */
    public ReadOnlyLongProperty maxProperty() {
        return max.getReadOnlyProperty();
    }

    /** How often it refreshes while in a scene: five seconds by default. Not motion: it does not ask {@code Motion}. */
    public ObjectProperty<Duration> intervalProperty() {
        return interval;
    }

    public Duration getInterval() {
        return interval.get();
    }

    public void setInterval(Duration value) {
        interval.set(value);
    }

    /** The share of the most above which it warns: 0.85 by default. */
    public DoubleProperty highAtProperty() {
        return highAt;
    }

    public double getHighAt() {
        return highAt.get();
    }

    public void setHighAt(double value) {
        highAt.set(value);
    }

    /** Whether a click asks the runtime to collect: no by default, as it is only a hint to the runtime. */
    public BooleanProperty collectOnClickProperty() {
        return collectOnClick;
    }

    public void setCollectOnClick(boolean value) {
        collectOnClick.set(value);
    }
}
