package co.vimagox.ladrillo.field;

import javafx.beans.Observable;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

/**
 * Steps that are numbered from 0: the built-ins of {@link Steps}. Each says how many steps there are, which one is at an
 * index, the index of a value that is a step, and where a value lies among them (a fractional index), when it can tell.
 */
abstract class IndexedSteps<T> implements Steps<T> {

    private static final double EPSILON = 1e-9;

    abstract int size();

    abstract T get(int index);

    /** The index of {@code value} among the steps, or -1. */
    abstract int indexOf(T value);

    /** Where {@code value} lies, as a fractional index (below 0 or above the last when outside); NaN when it cannot tell. */
    abstract double where(T value);

    @Override
    public T step(T from, int count) {
        int n = size();
        if (n == 0) {
            return null;
        }
        if (count == 0) {
            return from;
        }
        int at = from == null ? -1 : indexOf(from);
        long to;
        if (at >= 0) {
            to = clamp((long) at + count, n);
            if (to == at) {
                return null;
            }
        } else {
            double w = from == null ? Double.NaN : where(from);
            long land;
            if (Double.isNaN(w)) {
                land = count > 0 ? 0 : n - 1;
            } else {
                land = count > 0 ? (long) Math.ceil(w - EPSILON) : (long) Math.floor(w + EPSILON);
            }
            if (land > n - 1) {
                if (count > 0) {
                    return null;              // above the steps, going up
                }
                land = n - 1;
            }
            if (land < 0) {
                if (count < 0) {
                    return null;              // below the steps, going down
                }
                land = 0;
            }
            to = clamp(land + (count > 0 ? count - 1L : count + 1L), n);
        }
        return get((int) to);
    }

    private static long clamp(long index, int size) {
        return Math.max(0, Math.min(size - 1, index));
    }

    @Override
    public T first() {
        return size() == 0 ? null : get(0);
    }

    @Override
    public T last() {
        return size() == 0 ? null : get(size() - 1);
    }

    @Override
    public boolean contains(T value) {
        return value != null && indexOf(value) >= 0;
    }

    @Override
    public T nearest(T value) {
        double w = value == null ? Double.NaN : where(value);
        if (Double.isNaN(w) || size() == 0) {
            return null;
        }
        return get((int) clamp(Math.round(w), size()));
    }

    @Override
    public boolean inRange(T value) {
        double w = value == null ? Double.NaN : where(value);
        return Double.isNaN(w) || (w >= -EPSILON && w <= size() - 1 + EPSILON);
    }

    // ---- the built-ins

    static final class Integers extends IndexedSteps<Integer> {
        private final int min;
        private final int step;
        private final int size;

        Integers(int min, int max, int step) {
            if (step <= 0 || max < min) {
                throw new IllegalArgumentException("Steps need min <= max and step > 0");
            }
            this.min = min;
            this.step = step;
            this.size = (int) (((long) max - min) / step + 1);
        }

        @Override
        int size() {
            return size;
        }

        @Override
        Integer get(int index) {
            return (int) (min + (long) index * step);
        }

        @Override
        int indexOf(Integer value) {
            long offset = (long) value - min;
            if (offset < 0 || offset % step != 0 || offset / step >= size) {
                return -1;
            }
            return (int) (offset / step);
        }

        @Override
        double where(Integer value) {
            return ((double) value - min) / step;
        }
    }

    static final class Decimals extends IndexedSteps<Double> {
        private final BigDecimal min;
        private final BigDecimal step;
        private final int size;

        Decimals(double min, double max, double step) {
            if (!(step > 0) || !(max >= min) || Double.isInfinite(max) || Double.isInfinite(min)) {
                throw new IllegalArgumentException("Steps need min <= max and step > 0");
            }
            this.min = BigDecimal.valueOf(min);
            this.step = BigDecimal.valueOf(step);
            this.size = BigDecimal.valueOf(max).subtract(this.min).divide(this.step, 0, RoundingMode.FLOOR).intValueExact() + 1;
        }

        @Override
        int size() {
            return size;
        }

        @Override
        Double get(int index) {
            double d = min.add(step.multiply(BigDecimal.valueOf(index))).doubleValue();
            return d == 0 ? 0.0 : d;
        }

        @Override
        int indexOf(Double value) {
            if (value.isNaN() || value.isInfinite()) {
                return -1;
            }
            BigDecimal[] qr = BigDecimal.valueOf(value).subtract(min).divideAndRemainder(step);
            if (qr[1].signum() != 0 || qr[0].signum() < 0 || qr[0].compareTo(BigDecimal.valueOf(size)) >= 0) {
                return -1;
            }
            return qr[0].intValue();
        }

        @Override
        double where(Double value) {
            if (value.isNaN() || value.isInfinite()) {
                return value.isNaN() ? Double.NaN : value;
            }
            return BigDecimal.valueOf(value).subtract(min).divide(step, MathContext.DECIMAL64).doubleValue();
        }
    }

    static class Items<T> extends IndexedSteps<T> {
        final List<T> items;

        Items(List<T> items) {
            this.items = Objects.requireNonNull(items);
        }

        @Override
        int size() {
            return items.size();
        }

        @Override
        T get(int index) {
            return items.get(index);
        }

        @Override
        int indexOf(T value) {
            return items.indexOf(value);
        }

        @Override
        double where(T value) {
            return Double.NaN;
        }

        @Override
        public List<Observable> dependencies() {
            return items instanceof ObservableList
                    ? Collections.<Observable>singletonList((ObservableList<T>) items)
                    : Collections.<Observable>emptyList();
        }
    }

    static final class MeasuredItems<T> extends Items<T> {
        private final ToDoubleFunction<? super T> measure;

        MeasuredItems(List<T> items, ToDoubleFunction<? super T> measure) {
            super(items);
            this.measure = Objects.requireNonNull(measure);
        }

        /** Between the two items whose measures enclose the value's, by the list's direction (up or down by measure). */
        @Override
        double where(T value) {
            int n = size();
            if (n == 0) {
                return Double.NaN;
            }
            double m = measure.applyAsDouble(value);
            boolean up = measure.applyAsDouble(get(n - 1)) >= measure.applyAsDouble(get(0));
            for (int i = 0; i < n; i++) {
                double mi = measure.applyAsDouble(get(i));
                if (mi == m) {
                    return i;
                }
                if (up ? mi > m : mi < m) {
                    return i - 0.5;
                }
            }
            return n - 0.5;
        }

        @Override
        public T nearest(T value) {
            if (value == null || size() == 0) {
                return null;
            }
            double m = measure.applyAsDouble(value);
            T best = null;
            double distance = Double.POSITIVE_INFINITY;
            for (T item : items) {
                double d = Math.abs(measure.applyAsDouble(item) - m);
                if (d < distance) {
                    best = item;
                    distance = d;
                }
            }
            return best;
        }

        @Override
        public boolean inRange(T value) {
            if (value == null || size() == 0) {
                return true;
            }
            double m = measure.applyAsDouble(value);
            double lo = Double.POSITIVE_INFINITY;
            double hi = Double.NEGATIVE_INFINITY;
            for (T item : items) {
                double mi = measure.applyAsDouble(item);
                lo = Math.min(lo, mi);
                hi = Math.max(hi, mi);
            }
            return m >= lo && m <= hi;
        }
    }
}
