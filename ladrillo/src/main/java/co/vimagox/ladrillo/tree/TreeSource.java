package co.vimagox.ladrillo.tree;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A tree described by functions, not nodes: what is under an item, whether it is a leaf, its text, whether it can be
 * chosen and what it is. The children are asked for when a level is shown, never for the whole tree at once, and on the
 * UI thread, so they must be quick. Immutable: each {@code with...} gives a new source.
 *
 * <p>A branch with no children is still a branch: {@link #isLeaf} says what an item is, not whether it has children.
 *
 * @param <T> the app's items
 */
public final class TreeSource<T> {

    private final T root;
    private final Function<? super T, ? extends List<? extends T>> children;
    private final Predicate<? super T> leaf;
    private final Function<? super T, String> label;
    private final Predicate<? super T> disabled;
    private final Function<? super T, String> description;

    private TreeSource(T root, Function<? super T, ? extends List<? extends T>> children, Predicate<? super T> leaf,
                       Function<? super T, String> label, Predicate<? super T> disabled,
                       Function<? super T, String> description) {
        this.root = root;
        this.children = Objects.requireNonNull(children);
        this.leaf = leaf;
        this.label = label;
        this.disabled = disabled;
        this.description = description;
    }

    /** A tree from {@code root}, whose children make the first level; an item with no children is a leaf. */
    public static <T> TreeSource<T> of(T root, Function<? super T, ? extends List<? extends T>> children) {
        return new TreeSource<>(root, children, null, String::valueOf, t -> false, t -> null);
    }

    /** Says which items are leaves, so a branch with no children stays a branch. */
    public TreeSource<T> withLeaf(Predicate<? super T> isLeaf) {
        return new TreeSource<>(root, children, isLeaf, label, disabled, description);
    }

    /** The text of an item: {@code toString} by default. */
    public TreeSource<T> withLabel(Function<? super T, String> text) {
        return new TreeSource<>(root, children, leaf, text, disabled, description);
    }

    /** Which items cannot be chosen: shown, greyed. A leaf under a disabled branch cannot be reached either. */
    public TreeSource<T> withDisabled(Predicate<? super T> isDisabled) {
        return new TreeSource<>(root, children, leaf, label, isDisabled, description);
    }

    /** A longer text for an item, shown as its tooltip; {@code null} for none. */
    public TreeSource<T> withDescription(Function<? super T, String> text) {
        return new TreeSource<>(root, children, leaf, label, disabled, text);
    }

    public T getRoot() {
        return root;
    }

    /** What is under {@code item}; never {@code null}. */
    @SuppressWarnings("unchecked")
    public List<T> children(T item) {
        List<? extends T> c = children.apply(item);
        return c == null ? Collections.<T>emptyList() : (List<T>) c;
    }

    public boolean isLeaf(T item) {
        return leaf != null ? leaf.test(item) : children(item).isEmpty();
    }

    public String label(T item) {
        String s = label.apply(item);
        return s == null ? "" : s;
    }

    public boolean isDisabled(T item) {
        return disabled.test(item);
    }

    public String description(T item) {
        return description.apply(item);
    }
}
