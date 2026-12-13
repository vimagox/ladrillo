package co.vimagox.ladrillo.plot;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The samples of one series, in primitive arrays: never one object per sample. Either <b>fixed</b>, wrapping a
 * recording's arrays, or a <b>ring</b> of a set capacity that drops the oldest when full.
 *
 * <p>X is expected to grow from one sample to the next: the plot finds the part in view by binary search. A y of
 * {@code NaN} is a gap in the line.
 *
 * <p>A ring takes appends from any thread; the plot draws it under the same lock. A fixed series wraps the app's arrays
 * without copying them: an app that changes them while they are shown calls {@link #changed()} after, from the JavaFX
 * thread.
 */
public final class Samples {

    private final Object lock = new Object();
    private final boolean ring;
    private double[] xs;
    private double[] ys;
    private int start;
    private int size;
    private volatile long changes;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private Samples(double[] xs, double[] ys, int size, boolean ring) {
        this.xs = xs;
        this.ys = ys;
        this.size = size;
        this.ring = ring;
    }

    /** A fixed series over {@code x} and {@code y}, which must be as long as each other. The arrays are not copied. */
    public static Samples of(double[] x, double[] y) {
        if (x.length != y.length) {
            throw new IllegalArgumentException("x has " + x.length + " samples and y " + y.length);
        }
        return new Samples(x, y, x.length, false);
    }

    /** An empty ring that keeps the last {@code capacity} samples appended. */
    public static Samples ring(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("A ring needs room for one sample at least");
        }
        return new Samples(new double[capacity], new double[capacity], 0, true);
    }

    /** Whether this is a ring, which takes appends. */
    public boolean isRing() {
        return ring;
    }

    /** How many samples a ring keeps; a fixed series' length. */
    public int capacity() {
        return xs.length;
    }

    /** Adds a sample to a ring, from any thread; the oldest goes when it is full. */
    public void append(double x, double y) {
        requireRing();
        synchronized (lock) {
            put(x, y);
            changes++;
        }
        fire();
    }

    /** Adds many samples to a ring at once, from any thread: cheaper than one at a time. */
    public void append(double[] x, double[] y) {
        requireRing();
        if (x.length != y.length) {
            throw new IllegalArgumentException("x has " + x.length + " samples and y " + y.length);
        }
        synchronized (lock) {
            for (int i = 0; i < x.length; i++) {
                put(x[i], y[i]);
            }
            changes++;
        }
        fire();
    }

    private void put(double x, double y) {
        int cap = xs.length;
        int at = (start + size) % cap;
        xs[at] = x;
        ys[at] = y;
        if (size < cap) {
            size++;
        } else {
            start = (start + 1) % cap;
        }
    }

    private void requireRing() {
        if (!ring) {
            throw new IllegalStateException("A fixed series takes no appends: change its arrays and call changed()");
        }
    }

    /** Empties a ring, or a fixed series (which then shows nothing until given new arrays). */
    public void clear() {
        synchronized (lock) {
            start = 0;
            size = 0;
            changes++;
        }
        fire();
    }

    /** Puts new arrays in a fixed series, which must be as long as each other. */
    public void set(double[] x, double[] y) {
        if (ring) {
            throw new IllegalStateException("A ring is filled by append");
        }
        if (x.length != y.length) {
            throw new IllegalArgumentException("x has " + x.length + " samples and y " + y.length);
        }
        synchronized (lock) {
            xs = x;
            ys = y;
            size = x.length;
            changes++;
        }
        fire();
    }

    /** Tells the plot that the app changed a fixed series' arrays in place. */
    public void changed() {
        synchronized (lock) {
            changes++;
        }
        fire();
    }

    /** How many samples there are now. */
    public int size() {
        synchronized (lock) {
            return size;
        }
    }

    /** The x of sample {@code i}, the oldest being 0. */
    public double x(int i) {
        synchronized (lock) {
            return xAt(i);
        }
    }

    /** The y of sample {@code i}, the oldest being 0. */
    public double y(int i) {
        synchronized (lock) {
            return yAt(i);
        }
    }

    /** A count that grows with every change: equal counts, equal samples. */
    public long getChangeCount() {
        return changes;
    }

    /**
     * Runs {@code listener} after every change, on the thread that made it (any thread, for a ring). Returns what takes it
     * away again.
     */
    public Runnable addListener(Runnable listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void fire() {
        for (Runnable r : listeners) {
            r.run();
        }
    }

    // What the plot reads, holding lock().

    Object lock() {
        return lock;
    }

    int count() {
        return size;
    }

    double xAt(int i) {
        return ring ? xs[(start + i) % xs.length] : xs[i];
    }

    double yAt(int i) {
        return ring ? ys[(start + i) % ys.length] : ys[i];
    }

    /** The first index whose x is at least {@code x} ({@link #count()} when none is), x growing. */
    int indexAtOrAfter(double x) {
        int lo = 0;
        int hi = size;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (xAt(mid) < x) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }
}
