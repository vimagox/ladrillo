package co.vimagox.ladrillo.field;

import javafx.beans.Observable;

import java.util.Collections;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * The steps of a {@link LadSpinner}: an ordered set of values, what comes a number of steps from a value, and, when the steps
 * can measure distance, which step is nearest to a value. A pure function of the value: it never holds or changes it.
 *
 * <p>The built-ins cover the common cases: whole numbers, decimals (exact in decimal) and the items of a list, with or
 * without a number to measure them by. An app writes its own for anything else, usually from a list
 * ({@link #items(List, ToDoubleFunction)} takes any {@code List}, including one that computes its items when asked).
 *
 * @param <T> the value's type
 */
public interface Steps<T> {

    /**
     * The value {@code count} steps from {@code from} (up when positive), or the last step that way when fewer remain;
     * {@code null} when {@code from} is already the last step that way, or there are no steps. From a value that is not a
     * step, the first of them is the nearest step in that direction; from {@code null}, the first step going up and the last
     * going down.
     */
    T step(T from, int count);

    /** The first step, or {@code null} when there are none. */
    T first();

    /** The last step, or {@code null} when there are none. */
    T last();

    /** Whether {@code value} is one of the steps. */
    boolean contains(T value);

    /** The step nearest to {@code value}, or {@code null} when these steps cannot measure distance (the default). */
    default T nearest(T value) {
        return null;
    }

    /** Whether {@code value} lies between the first and the last step; always true for steps that cannot measure distance. */
    default boolean inRange(T value) {
        return true;
    }

    /** What the steps also read (a list that may change): a spinner checks its value again when one changes. */
    default List<Observable> dependencies() {
        return Collections.emptyList();
    }

    /** {@code min}, {@code min + step}, … up to {@code max} at most. */
    static Steps<Integer> integers(int min, int max, int step) {
        return new IndexedSteps.Integers(min, max, step);
    }

    /** {@code min}, {@code min + step}, … up to {@code max} at most, computed in decimal: three steps of 0.1 are 0.3. */
    static Steps<Double> decimals(double min, double max, double step) {
        return new IndexedSteps.Decimals(min, max, step);
    }

    /** The items of {@code items}, in its order. An item matches or it does not: these steps cannot measure distance. */
    static <T> Steps<T> items(List<T> items) {
        return new IndexedSteps.Items<>(items);
    }

    /**
     * The items of {@code items}, in its order, measured by {@code measure}: the nearest item to a value is the one whose
     * measure is closest to the value's (the first in the list's order, when two are as close). The list goes up or down
     * by its measure.
     */
    static <T> Steps<T> items(List<T> items, ToDoubleFunction<? super T> measure) {
        return new IndexedSteps.MeasuredItems<>(items, measure);
    }
}
