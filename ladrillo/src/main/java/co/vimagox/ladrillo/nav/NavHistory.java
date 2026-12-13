package co.vimagox.ladrillo.nav;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Where a person has been: back and forward, as a browser has, the places seen lately, and the places they keep at hand.
 * No UI: a screen binds its back button's {@code disable} to {@link #canGoBackProperty()} and shows {@link #placeProperty()}.
 *
 * <p>{@link #go} adds a step and drops the steps forward; {@link #replace} changes the place without a step. Two places are
 * the same when their {@link #NavHistory(Function) keys} are equal. A place that goes away is taken out of every list by
 * {@link #remove} or {@link #retain}, so back never lands on it. Recent and pinned places can be saved as text and put
 * back ({@link #snapshot}, {@link #restore}); back and forward are not. Use it on the UI thread, as any property.
 *
 * @param <P> the app's places
 */
public class NavHistory<P> {

    private final Function<? super P, ?> key;
    private final ReadOnlyObjectWrapper<P> place = new ReadOnlyObjectWrapper<>(this, "place");
    private final ObservableList<P> back = FXCollections.observableArrayList();
    private final ObservableList<P> forward = FXCollections.observableArrayList();
    private final ObservableList<P> recent = FXCollections.observableArrayList();
    private final ObservableList<P> pinned = FXCollections.observableArrayList();
    private final IntegerProperty limit = new SimpleIntegerProperty(this, "limit", 50);
    private final IntegerProperty recentLimit = new SimpleIntegerProperty(this, "recentLimit", 10);
    private final BooleanBinding canGoBack = Bindings.isNotEmpty(back);
    private final BooleanBinding canGoForward = Bindings.isNotEmpty(forward);

    /** Places are the same when they are equal. */
    public NavHistory() {
        this(p -> p);
    }

    /** Places are the same when their keys are equal: two objects for one page count once. */
    public NavHistory(Function<? super P, ?> key) {
        this.key = key;
        limit.addListener(o -> trim(back, limit.get(), true));
        recentLimit.addListener(o -> trim(recent, recentLimit.get(), false));
    }

    /** Goes to {@code p}: the place on show becomes a step back, and the steps forward are dropped. */
    public void go(P p) {
        if (p == null || same(p, getPlace())) {
            if (p != null) {
                place.set(p);
                seen(p);
            }
            return;
        }
        if (getPlace() != null) {
            back.add(getPlace());
            trim(back, limit.get(), true);
        }
        forward.clear();
        place.set(p);
        seen(p);
    }

    /** Changes the place without a step (a page that stands in for another). */
    public void replace(P p) {
        place.set(p);
        if (p != null) {
            seen(p);
        }
    }

    /** Goes one step back; returns the place, or {@code null} when there is none. */
    public P back() {
        if (back.isEmpty()) {
            return null;
        }
        P p = back.remove(back.size() - 1);
        if (getPlace() != null) {
            forward.add(0, getPlace());
        }
        place.set(p);
        seen(p);
        return p;
    }

    /** Goes one step forward; returns the place, or {@code null} when there is none. */
    public P forward() {
        if (forward.isEmpty()) {
            return null;
        }
        P p = forward.remove(0);
        if (getPlace() != null) {
            back.add(getPlace());
        }
        place.set(p);
        seen(p);
        return p;
    }

    /** Adds {@code p} at the end of the pinned places, once. */
    public void pin(P p) {
        if (!isPinned(p)) {
            pinned.add(p);
        }
    }

    public void unpin(P p) {
        pinned.removeIf(q -> same(p, q));
    }

    public boolean isPinned(P p) {
        return pinned.stream().anyMatch(q -> same(p, q));
    }

    /** Moves a pinned place to {@code index}. */
    public void movePin(P p, int index) {
        int at = indexOf(pinned, p);
        if (at >= 0) {
            P q = pinned.remove(at);
            pinned.add(Math.max(0, Math.min(index, pinned.size())), q);
        }
    }

    /** Takes {@code p} out of every list. If it is on show, it stays on show, but is no longer a step. */
    public void remove(P p) {
        retain(q -> !same(p, q));
    }

    /** Keeps in every list only the places {@code keep} accepts. */
    public void retain(Predicate<? super P> keep) {
        back.removeIf(q -> !keep.test(q));
        forward.removeIf(q -> !keep.test(q));
        recent.removeIf(q -> !keep.test(q));
        pinned.removeIf(q -> !keep.test(q));
    }

    /** The recent and pinned places as text, for an app to keep between runs. */
    public Snapshot snapshot(Function<? super P, String> toText) {
        List<String> r = new ArrayList<>();
        recent.forEach(p -> r.add(toText.apply(p)));
        List<String> q = new ArrayList<>();
        pinned.forEach(p -> q.add(toText.apply(p)));
        return new Snapshot(r, q);
    }

    /** Puts back recent and pinned places; a text that {@code fromText} gives {@code null} for is skipped. */
    public void restore(Snapshot saved, Function<String, ? extends P> fromText) {
        recent.setAll(resolve(saved.getRecent(), fromText));
        trim(recent, recentLimit.get(), false);
        pinned.setAll(resolve(saved.getPinned(), fromText));
    }

    private List<P> resolve(Collection<String> texts, Function<String, ? extends P> fromText) {
        List<P> out = new ArrayList<>();
        for (String t : texts) {
            P p = fromText.apply(t);
            if (p != null && indexOf(out, p) < 0) {
                out.add(p);
            }
        }
        return out;
    }

    private void seen(P p) {
        int at = indexOf(recent, p);
        if (at >= 0) {
            recent.remove(at);
        }
        recent.add(0, p);
        trim(recent, recentLimit.get(), false);
    }

    private boolean same(P a, P b) {
        return a != null && b != null && Objects.equals(key.apply(a), key.apply(b));
    }

    private int indexOf(List<P> list, P p) {
        for (int i = 0; i < list.size(); i++) {
            if (same(p, list.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static <T> void trim(List<T> list, int max, boolean oldestFirst) {
        while (list.size() > Math.max(0, max)) {
            list.remove(oldestFirst ? 0 : list.size() - 1);
        }
    }

    /** The place on show, {@code null} at first. */
    public ReadOnlyObjectProperty<P> placeProperty() {
        return place.getReadOnlyProperty();
    }

    public P getPlace() {
        return place.get();
    }

    /** The steps back, the oldest first. Read-only. */
    public ObservableList<P> getBackList() {
        return FXCollections.unmodifiableObservableList(back);
    }

    /** The steps forward, the next first. Read-only. */
    public ObservableList<P> getForwardList() {
        return FXCollections.unmodifiableObservableList(forward);
    }

    /** The places seen lately, the latest first, each once. Read-only. */
    public ObservableList<P> getRecent() {
        return FXCollections.unmodifiableObservableList(recent);
    }

    /** The places kept at hand, in the order the person chose. The app may edit it. */
    public ObservableList<P> getPinned() {
        return pinned;
    }

    public BooleanBinding canGoBackProperty() {
        return canGoBack;
    }

    public BooleanBinding canGoForwardProperty() {
        return canGoForward;
    }

    /** How many steps back are kept: 50 by default; the oldest drop. */
    public IntegerProperty limitProperty() {
        return limit;
    }

    /** How many recent places are kept: 10 by default. */
    public IntegerProperty recentLimitProperty() {
        return recentLimit;
    }

    /** Recent and pinned places as text. */
    public static final class Snapshot {
        private final List<String> recent;
        private final List<String> pinned;

        public Snapshot(List<String> recent, List<String> pinned) {
            this.recent = java.util.Collections.unmodifiableList(new ArrayList<>(recent));
            this.pinned = java.util.Collections.unmodifiableList(new ArrayList<>(pinned));
        }

        public List<String> getRecent() {
            return recent;
        }

        public List<String> getPinned() {
            return pinned;
        }
    }
}
