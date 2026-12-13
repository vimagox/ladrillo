package co.vimagox.ladrillo.diagnostics;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.function.Consumer;

/**
 * Whether the UI thread is keeping up: the gap between its frames, the largest gap seen, and how many stalls. No UI: a
 * {@link LadPulseMonitor} shows one.
 *
 * <p>Every frame updates the {@link #gapProperty() gap}. A gap over {@link #slowAfterProperty() slowAfter} (50 ms) is
 * {@link Level#SLOW}, over {@link #stallAfterProperty() stallAfter} (200 ms) {@link Level#STALLED}, and counted. While the
 * UI thread is blocked nothing updates, on purpose; the largest gap stays afterwards, so a stall is still seen when the
 * window wakes. With {@link #onStall(Consumer)}, a watchdog thread looks while the UI thread is blocked and reports the
 * stall once, with the UI thread's stack, taken from outside.
 *
 * <p>A running watch makes JavaFX draw every frame: run it while it is wanted. Use it on the UI thread; the handler is
 * called on the watchdog's.
 */
public final class PulseWatch {

    /** How many seconds {@link #getHistory()} keeps. */
    public static final int HISTORY = 60;

    /** How the UI thread is doing. */
    public enum Level {
        OK, SLOW, STALLED
    }

    /** A stall the watchdog saw: how long the UI thread had not drawn, and where it was. */
    public static final class Stall {
        private final double millis;
        private final StackTraceElement[] stack;

        Stall(double millis, StackTraceElement[] stack) {
            this.millis = millis;
            this.stack = stack;
        }

        /** How long the UI thread had not drawn when it was seen, in milliseconds. */
        public double getMillis() {
            return millis;
        }

        /** Where the UI thread was. */
        public StackTraceElement[] getStack() {
            return stack.clone();
        }

        @Override
        public String toString() {
            StringBuilder b = new StringBuilder(String.format("UI thread stalled for %.0f ms%n", millis));
            for (StackTraceElement e : stack) {
                b.append("    at ").append(e).append(System.lineSeparator());
            }
            return b.toString();
        }
    }

    private final ReadOnlyDoubleWrapper gap = new ReadOnlyDoubleWrapper(this, "gap");
    private final ReadOnlyDoubleWrapper maxGap = new ReadOnlyDoubleWrapper(this, "maxGap");
    private final ReadOnlyIntegerWrapper stallCount = new ReadOnlyIntegerWrapper(this, "stallCount");
    private final ReadOnlyObjectWrapper<Level> level = new ReadOnlyObjectWrapper<>(this, "level", Level.OK);
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running");
    private final DoubleProperty slowAfter = new SimpleDoubleProperty(this, "slowAfter", 50);
    private final DoubleProperty stallAfter = new SimpleDoubleProperty(this, "stallAfter", 200);

    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            frame(now);
        }
    };
    private final ObservableList<Number> history = FXCollections.observableArrayList();
    private final ObservableList<Number> historyView = FXCollections.unmodifiableObservableList(history);
    private long secondStart = -1;
    private double secondMax;
    private volatile long lastFrame = -1;
    private volatile boolean reported;
    private volatile Thread uiThread;
    private volatile Consumer<Stall> onStall;
    private Thread watchdog;

    /** Starts counting; nothing when it is already running. Call it on the UI thread. */
    public void start() {
        if (running.get()) {
            return;
        }
        uiThread = Thread.currentThread();
        lastFrame = -1;
        secondStart = -1;
        secondMax = 0;
        timer.start();
        running.set(true);
        startWatchdog();
    }

    /** Stops counting, and the watchdog with it. */
    public void stop() {
        timer.stop();
        running.set(false);
        lastFrame = -1;
        if (watchdog != null) {
            watchdog.interrupt();
            watchdog = null;
        }
    }

    /** Clears the largest gap and the count, without stopping. */
    public void reset() {
        history.clear();
        maxGap.set(0);
        stallCount.set(0);
        level.set(Level.OK);
    }

    /** Takes a frame at {@code now} nanoseconds: what the timer does each frame. */
    void frame(long now) {
        if (lastFrame >= 0) {
            double ms = (now - lastFrame) / 1e6;
            gap.set(ms);
            if (ms > maxGap.get()) {
                maxGap.set(ms);
            }
            secondMax = Math.max(secondMax, ms);
            if (now - secondStart >= 1_000_000_000L) {
                history.add(secondMax);
                if (history.size() > HISTORY) {
                    history.remove(0, history.size() - HISTORY);
                }
                secondStart = now;
                secondMax = 0;
            }
            if (ms > stallAfter.get()) {
                stallCount.set(stallCount.get() + 1);
                level.set(Level.STALLED);
            } else if (ms > slowAfter.get()) {
                level.set(Level.SLOW);
            } else {
                level.set(Level.OK);
            }
        }
        if (secondStart < 0) {
            secondStart = now;
        }
        lastFrame = now;
        reported = false;
    }

    /**
     * Has a watchdog report each stall once, with the UI thread's stack, on the watchdog's thread; {@code null} stops it.
     * Nothing is logged by Ladrillo itself.
     */
    public void onStall(Consumer<Stall> handler) {
        onStall = handler;
        if (handler == null && watchdog != null) {
            watchdog.interrupt();
            watchdog = null;
        } else if (running.get()) {
            startWatchdog();
        }
    }

    private void startWatchdog() {
        if (onStall == null || watchdog != null) {
            return;
        }
        long limit = (long) (stallAfter.get() * 1e6);
        Thread t = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(Math.max(10, limit / 2_000_000));
                } catch (InterruptedException e) {
                    return;
                }
                long last = lastFrame;
                if (last < 0 || reported) {
                    continue;
                }
                long late = System.nanoTime() - last;
                Consumer<Stall> h = onStall;
                Thread ui = uiThread;
                if (late > limit && h != null && ui != null) {
                    reported = true;
                    h.accept(new Stall(late / 1e6, ui.getStackTrace()));
                }
            }
        }, "ladrillo-pulse-watchdog");
        t.setDaemon(true);
        watchdog = t;
        t.start();
    }

    /** Whether it is on the UI thread now: for code that must not wait. */
    public static boolean onUiThread() {
        return Platform.isFxApplicationThread();
    }

    /** The gap between the last two frames, in milliseconds. */
    public ReadOnlyDoubleProperty gapProperty() {
        return gap.getReadOnlyProperty();
    }

    public double getGap() {
        return gap.get();
    }

    /**
     * The largest gap of each second while running, in milliseconds, the oldest first: the last {@link #HISTORY}
     * seconds, for a {@code LadSparkline}. A stall is the second it ended in.
     */
    public ObservableList<Number> getHistory() {
        return historyView;
    }

    /** The largest gap since the start or the last {@link #reset()}, in milliseconds. */
    public ReadOnlyDoubleProperty maxGapProperty() {
        return maxGap.getReadOnlyProperty();
    }

    public double getMaxGap() {
        return maxGap.get();
    }

    /** How many gaps were stalls. */
    public ReadOnlyIntegerProperty stallCountProperty() {
        return stallCount.getReadOnlyProperty();
    }

    public int getStallCount() {
        return stallCount.get();
    }

    /** How the last gap was. */
    public ReadOnlyObjectProperty<Level> levelProperty() {
        return level.getReadOnlyProperty();
    }

    public Level getLevel() {
        return level.get();
    }

    public ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    public boolean isRunning() {
        return running.get();
    }

    /** Above this many milliseconds a gap is slow: 50 by default. */
    public DoubleProperty slowAfterProperty() {
        return slowAfter;
    }

    /** Above this many milliseconds a gap is a stall: 200 by default. */
    public DoubleProperty stallAfterProperty() {
        return stallAfter;
    }
}
