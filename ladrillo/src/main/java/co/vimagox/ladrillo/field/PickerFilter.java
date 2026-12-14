package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.search.TextMatch;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * {@link LadTreePicker}'s filter of its tree by text: shows the items that match and the branches that lead to them, opened, and gives
 * the tree back as it was when the query is cleared (the same items, the same branches open and closed, the selection).
 *
 * <p>An item matches when its words, all together, match the query by the {@linkplain #ruleProperty() rule}: its
 * {@linkplain #wordsProperty() words} are a function the app gives, called at each query, so they may be words the tree
 * does not show, and may change at any time. A branch whose own words match shows all its children (unless
 * {@link #keepsChildrenOfMatchProperty()} is off).
 *
 * <p>The filter moves the tree's own {@code TreeItem}s in and out of their parents' children: nothing is created, so an
 * item keeps its graphic and whatever the app holds on to. While it filters, {@link #find(Predicate)} and
 * {@link #isShown(TreeItem)} see the whole tree. An app changes a tree that may be filtered through
 * {@link #changeTree(Runnable)}.
 *
 * <p>{@link #matches(String, int)} gives one match per matching word: a page found by three of its words is three results.
 */
final class PickerFilter<T> {

    /** One word of an item that matches a query, with where it matches. */
    public static final class Match<T> {
        private final TreeItem<T> item;
        private final String word;
        private final List<TextMatch.Span> spans;

        Match(TreeItem<T> item, String word, List<TextMatch.Span> spans) {
            this.item = item;
            this.word = word;
            this.spans = Collections.unmodifiableList(new ArrayList<>(spans));
        }

        public TreeItem<T> getItem() {
            return item;
        }

        public String getWord() {
            return word;
        }

        /** Where the query matches in the word, for marking it. */
        public List<TextMatch.Span> getSpans() {
            return spans;
        }

        @Override
        public String toString() {
            return word;
        }
    }

    private final TreeView<T> tree;
    private final ObjectProperty<Function<? super TreeItem<T>, ? extends Collection<String>>> words =
            new SimpleObjectProperty<>(this, "words");
    private final ObjectProperty<Function<String, TextMatch>> rule =
            new SimpleObjectProperty<Function<String, TextMatch>>(this, "rule", TextMatch::of);
    private final BooleanProperty keepsChildrenOfMatch = new SimpleBooleanProperty(this, "keepsChildrenOfMatch", true);
    private final BooleanProperty selectsFirstMatch = new SimpleBooleanProperty(this, "selectsFirstMatch", true);
    private final ReadOnlyBooleanWrapper filtering = new ReadOnlyBooleanWrapper(this, "filtering");

    // the tree as it was before the first filter: each item's children and whether it was open
    private Map<TreeItem<T>, List<TreeItem<T>>> children;
    private Map<TreeItem<T>, Boolean> expanded;
    private Map<TreeItem<T>, TreeItem<T>> parents;
    private TreeItem<T> root;
    private TreeItem<T> selectedBefore;
    private TreeItem<T> chosen;                 // selected by the person while filtered
    private boolean changing;                   // the filter is changing the tree or the selection
    private String lastQuery = "";

    private PickerFilter(TreeView<T> tree) {
        this.tree = tree;
        // a selection made while filtered is the person's, unless the filter made it, or the tree moved it on a removal
        tree.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
            if (children != null && !changing) {
                chosen = now;
            }
        });
    }

    /** A filter for {@code tree}. */
    public static <T> PickerFilter<T> attach(TreeView<T> tree) {
        return new PickerFilter<>(Objects.requireNonNull(tree));
    }

    /**
     * Filters at each change of {@code query} (a search field's {@code queryProperty()}), and then selects the first
     * match if {@link #selectsFirstMatchProperty()} is on. Returns what stops it; the tree stays as it is then.
     */
    public Runnable bindTo(ObservableValue<String> query) {
        ChangeListener<String> l = (o, was, now) -> follow(now);
        query.addListener(l);
        follow(query.getValue());
        return () -> query.removeListener(l);
    }

    private void follow(String query) {
        TreeItem<T> first = filter(query);
        if (first != null && isSelectsFirstMatch()) {
            changing = true;
            try {
                select(first);
            } finally {
                changing = false;
            }
        }
    }

    /**
     * Shows the items that match {@code query} and the branches that lead to them, opened; returns the first match in the
     * tree's order, or {@code null}. A blank query is {@link #clear()}.
     */
    public TreeItem<T> filter(String query) {
        lastQuery = query == null ? "" : query;
        if (lastQuery.trim().isEmpty()) {
            clear();
            return null;
        }
        if (children == null) {
            remember();
        }
        TextMatch m = getRule().apply(lastQuery);
        List<TreeItem<T>> first = new ArrayList<>(1);
        changing = true;
        try {
            apply(root, m, false, first);
        } finally {
            changing = false;
        }
        return first.isEmpty() ? null : first.get(0);
    }

    /** Whether {@code item} or one of its descendants matches; sets its shown children and whether it is open. */
    private boolean apply(TreeItem<T> item, TextMatch m, boolean insideMatch, List<TreeItem<T>> first) {
        boolean self = item != root && m.matches(String.join(" ", wordsOf(item)));
        if (self && first.isEmpty()) {
            first.add(item);
        }
        boolean keepAll = insideMatch || (self && isKeepsChildrenOfMatch());
        List<TreeItem<T>> kept = new ArrayList<>();
        boolean leadsToMatch = false;
        for (TreeItem<T> child : children.get(item)) {
            boolean has = apply(child, m, keepAll, first);
            if (has) {
                leadsToMatch = true;
            }
            if (has || keepAll) {
                kept.add(child);
            }
        }
        if (!item.getChildren().equals(kept)) {
            item.getChildren().setAll(kept);
        }
        if (leadsToMatch || (self && keepAll && !kept.isEmpty())) {
            item.setExpanded(true);
        } else {
            item.setExpanded(expanded.get(item));
        }
        return self || leadsToMatch;
    }

    /** Gives the tree back as it was before the first filter: its items, its open and closed branches; keeps a row chosen
     * while it was filtered, else selects again what was selected before. */
    public void clear() {
        lastQuery = "";
        if (children == null) {
            return;
        }
        TreeItem<T> chosen = this.chosen != null && this.chosen == tree.getSelectionModel().getSelectedItem() ? this.chosen : null;
        this.chosen = null;
        changing = true;
        for (Map.Entry<TreeItem<T>, List<TreeItem<T>>> e : children.entrySet()) {
            if (!e.getKey().getChildren().equals(e.getValue())) {
                e.getKey().getChildren().setAll(e.getValue());
            }
        }
        for (Map.Entry<TreeItem<T>, Boolean> e : expanded.entrySet()) {
            e.getKey().setExpanded(e.getValue());
        }
        TreeItem<T> before = selectedBefore;
        children = null;
        expanded = null;
        parents = null;
        filtering.set(false);
        try {
            if (chosen != null) {
                select(chosen);                         // a row chosen in the filtered tree stays, in sight
            } else if (before != null) {
                tree.getSelectionModel().select(before); // as it was, its branches as they were
            } else {
                tree.getSelectionModel().clearSelection();
            }
        } finally {
            changing = false;
        }
    }

    /**
     * Changes the tree safely while it may be filtered: gives the tree back, runs {@code change} (which adds, removes or
     * moves items), and filters again with the same query. A change made to a filtered tree in any other way is lost at
     * the next {@link #clear()}.
     */
    public void changeTree(Runnable change) {
        String q = lastQuery;
        TreeItem<T> before = selectedBefore;
        boolean was = children != null;
        TreeItem<T> person = chosen;
        clear();
        change.run();
        if (was) {
            tree.getSelectionModel().select(before);
            filter(q);
            if (person != null && isShown(person)) {
                tree.getSelectionModel().select(person);
            }
        }
    }

    private void remember() {
        root = tree.getRoot();
        children = new IdentityHashMap<>();
        expanded = new IdentityHashMap<>();
        parents = new IdentityHashMap<>();
        selectedBefore = tree.getSelectionModel().getSelectedItem();
        if (root != null) {
            walk(root);
        }
        filtering.set(root != null);
    }

    private void walk(TreeItem<T> item) {
        children.put(item, new ArrayList<>(item.getChildren()));
        expanded.put(item, item.isExpanded());
        for (TreeItem<T> c : item.getChildren()) {
            parents.put(c, item);
            walk(c);
        }
    }

    // ---- the whole tree, shown or not

    /** The first item, in the tree's order, whose value passes {@code test}, shown or filtered out; {@code null} if none. */
    public TreeItem<T> find(Predicate<? super T> test) {
        TreeItem<T> r = children != null ? root : tree.getRoot();
        return r == null ? null : find(r, test);
    }

    private TreeItem<T> find(TreeItem<T> item, Predicate<? super T> test) {
        if (test.test(item.getValue())) {
            return item;
        }
        for (TreeItem<T> c : childrenOf(item)) {
            TreeItem<T> found = find(c, test);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private List<TreeItem<T>> childrenOf(TreeItem<T> item) {
        List<TreeItem<T>> c = children == null ? null : children.get(item);
        return c != null ? c : item.getChildren();
    }

    /** Whether {@code item} is in the tree as it is shown now (its branches may be closed). */
    public boolean isShown(TreeItem<T> item) {
        TreeItem<T> r = tree.getRoot();
        for (TreeItem<T> i = item; i != null; ) {
            if (i == r) {
                return true;
            }
            TreeItem<T> p = parents != null ? parents.get(i) : i.getParent();
            if (p == null || !p.getChildren().contains(i)) {
                return false;
            }
            i = p;
        }
        return false;
    }

    /** Selects {@code item} and scrolls to it, if it is shown; opens the branches above it. Returns whether it did. */
    public boolean select(TreeItem<T> item) {
        if (item == null || !isShown(item)) {
            return false;
        }
        for (TreeItem<T> p = item.getParent(); p != null; p = p.getParent()) {
            p.setExpanded(true);
        }
        tree.getSelectionModel().select(item);
        int row = tree.getRow(item);
        if (row >= 0) {
            tree.scrollTo(Math.max(0, row - 2));
        }
        return true;
    }

    /** What was selected before the first filter, which may be filtered out now; {@code null} when not filtering. */
    public TreeItem<T> getSelectionBefore() {
        return filtering.get() ? selectedBefore : null;
    }

    /**
     * Every word of every item, shown or not, that matches {@code query}, in the tree's order, at most {@code limit}
     * ({@code 0}: no limit): one per word, so a page found by three of its words gives three.
     */
    public List<Match<T>> matches(String query, int limit) {
        List<Match<T>> found = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) {
            return found;
        }
        TreeItem<T> r = children != null ? root : tree.getRoot();
        if (r != null) {
            collect(r, getRule().apply(query), limit <= 0 ? Integer.MAX_VALUE : limit, found);
        }
        return found;
    }

    private void collect(TreeItem<T> item, TextMatch m, int limit, List<Match<T>> found) {
        if (item != (children != null ? root : tree.getRoot())) {
            for (String w : wordsOf(item)) {
                if (found.size() >= limit) {
                    return;
                }
                if (m.matches(w)) {
                    found.add(new Match<>(item, w, m.spans(w)));
                }
            }
        }
        for (TreeItem<T> c : childrenOf(item)) {
            if (found.size() >= limit) {
                return;
            }
            collect(c, m, limit, found);
        }
    }

    private Collection<String> wordsOf(TreeItem<T> item) {
        Function<? super TreeItem<T>, ? extends Collection<String>> f = words.get();
        if (f == null) {
            return Collections.singletonList(String.valueOf(item.getValue()));
        }
        Collection<String> w = f.apply(item);
        return w == null ? Collections.<String>emptyList() : w;
    }

    // ---- properties

    /**
     * An item's words, what it is found by: called at each query, so they may change at any time and need not be shown in
     * the tree. {@code null}, the default, is the item's value as text.
     */
    public ObjectProperty<Function<? super TreeItem<T>, ? extends Collection<String>>> wordsProperty() {
        return words;
    }

    public void setWords(Function<? super TreeItem<T>, ? extends Collection<String>> value) {
        words.set(value);
    }

    /** What a match is: {@code TextMatch::of} by default, the same rule as a search field's results. */
    public ObjectProperty<Function<String, TextMatch>> ruleProperty() {
        return rule;
    }

    public Function<String, TextMatch> getRule() {
        Function<String, TextMatch> r = rule.get();
        return r == null ? TextMatch::of : r;
    }

    public void setRule(Function<String, TextMatch> value) {
        rule.set(value);
    }

    /** Whether a branch whose own words match shows all its children, open: on by default. */
    public BooleanProperty keepsChildrenOfMatchProperty() {
        return keepsChildrenOfMatch;
    }

    public boolean isKeepsChildrenOfMatch() {
        return keepsChildrenOfMatch.get();
    }

    public void setKeepsChildrenOfMatch(boolean value) {
        keepsChildrenOfMatch.set(value);
    }

    /** Whether {@link #bindTo} selects the first match after each query: on by default. */
    public BooleanProperty selectsFirstMatchProperty() {
        return selectsFirstMatch;
    }

    public boolean isSelectsFirstMatch() {
        return selectsFirstMatch.get();
    }

    public void setSelectsFirstMatch(boolean value) {
        selectsFirstMatch.set(value);
    }

    /** Whether the tree is filtered now. */
    public ReadOnlyBooleanProperty filteringProperty() {
        return filtering.getReadOnlyProperty();
    }

    public boolean isFiltering() {
        return filtering.get();
    }
}
