package co.vimagox.ladrillo.search;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Accordion;
import javafx.scene.control.Control;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Marks where a query is on a part of a screen: every text under a root that matches gets the style class
 * {@code search-match}, and one of them, the current match, {@code search-match-current}; the current one is shown: the
 * collapsed {@code TitledPane}s around it are opened, its tab is selected, and the scroll panes around it scroll it into
 * view. The focus does not move, so typing in a search box goes on.
 *
 * <p>The texts are a {@code Labeled}'s text (a label, a button, a check box, a titled pane's title) and {@code Text}
 * nodes; a field's own text only with {@link #includesFieldTextProperty()}. The walk reaches what controls hold in
 * properties (a titled pane's, a scroll pane's or a tab's content), so it finds what is not shown or not yet skinned, on a
 * page that is not in a scene yet. A match is marked on its {@link #targetProperty() target}: the text's own node, or the
 * nearest region around a {@code Text}, or what the app picks (a whole row).
 *
 * <p>A mark is drawn as a pale warm tint, and the current one as a stronger one, set as the node's background from code, so
 * that any stylesheet of the app's ({@code .search-match { -fx-background-color: ... }}) takes over. Neither is the
 * selection's colour, so a mark is never taken for a selection.
 */
public final class SearchHighlight {

    /** The style class of every mark. */
    public static final String MATCH = "search-match";
    /** The style class of the current mark. */
    public static final String CURRENT = "search-match-current";

    private static final Background MARK = tint(Color.web("#FFF1C2"));
    private static final Background MARK_CURRENT = tint(Color.web("#FFCF66"));

    private final ObjectProperty<Node> root = new SimpleObjectProperty<>(this, "root");
    private final ObjectProperty<Function<String, TextMatch>> rule =
            new SimpleObjectProperty<Function<String, TextMatch>>(this, "rule", TextMatch::of);
    private final ObjectProperty<Function<? super Node, ? extends Node>> target = new SimpleObjectProperty<>(this, "target");
    private final BooleanProperty includesFieldText = new SimpleBooleanProperty(this, "includesFieldText");
    private final ReadOnlyIntegerWrapper count = new ReadOnlyIntegerWrapper(this, "count");
    private final ReadOnlyIntegerWrapper current = new ReadOnlyIntegerWrapper(this, "current", -1);

    /** The marked nodes in the walk's order, and for each, the containers to open around it, outermost first. */
    private final List<Node> marks = new ArrayList<>();
    private final Map<Node, List<Object>> around = new IdentityHashMap<>();
    private final Map<Node, Background> backgrounds = new IdentityHashMap<>();
    private String query = "";
    /** What a match waits on before it is scrolled to: an observable and its listener, taken off when it fires. */
    private final List<Object[]> waiting = new ArrayList<>();
    private Node waitingOn;

    private SearchHighlight(Node root) {
        this.root.set(root);
        this.root.addListener((o, was, now) -> {
            unmarkAll();
            apply(query);
        });
    }

    /** Marks under {@code root}; set another root (another page) with {@link #rootProperty()}, and the marks follow it. */
    public static SearchHighlight over(Node root) {
        return new SearchHighlight(root);
    }

    /** Applies each change of {@code query} (a search field's {@code queryProperty()}). Returns what stops it. */
    public Runnable bindTo(ObservableValue<String> query) {
        ChangeListener<String> l = (o, was, now) -> apply(now);
        query.addListener(l);
        apply(query.getValue());
        return () -> query.removeListener(l);
    }

    /**
     * Marks every text under the root that matches {@code query}; the first is current and shown. A blank query clears.
     * Returns the marked nodes, in the order of the walk.
     */
    public List<Node> apply(String query) {
        this.query = query == null ? "" : query;
        unmarkAll();
        Node r = getRoot();
        if (!this.query.trim().isEmpty() && r != null) {
            walk(r, getRule().apply(this.query), new ArrayList<>());
        }
        count.set(marks.size());
        setCurrent(marks.isEmpty() ? -1 : 0);
        return Collections.unmodifiableList(new ArrayList<>(marks));
    }

    /** Applies the last query again, to a page whose texts or rows changed. */
    public List<Node> reapply() {
        return apply(query);
    }

    /** Takes every mark away. */
    public void clear() {
        query = "";
        unmarkAll();
        count.set(0);
        current.set(-1);
    }

    // ---- the walk

    private void walk(Node node, TextMatch m, List<Object> path) {
        if (node instanceof TitledPane) {
            TitledPane p = (TitledPane) node;
            check(p, p.getText(), m, path);
            List<Object> inside = with(path, p);
            if (p.getGraphic() != null) {
                walk(p.getGraphic(), m, path);
            }
            if (p.getContent() != null) {
                walk(p.getContent(), m, inside);
            }
            return;
        }
        if (node instanceof Labeled) {
            Labeled l = (Labeled) node;
            check(l, l.getText(), m, path);
            if (l.getGraphic() != null) {
                walk(l.getGraphic(), m, path);
            }
            return;
        }
        if (node instanceof TextInputControl) {
            if (isIncludesFieldText()) {
                check(node, ((TextInputControl) node).getText(), m, path);
            }
            return;
        }
        if (node instanceof Text) {
            check(node, ((Text) node).getText(), m, path);
            return;
        }
        if (node instanceof ScrollPane) {
            ScrollPane s = (ScrollPane) node;
            if (s.getContent() != null) {
                walk(s.getContent(), m, with(path, s));
            }
            return;
        }
        if (node instanceof TabPane) {
            TabPane t = (TabPane) node;
            for (Tab tab : t.getTabs()) {
                if (tab.getContent() != null) {
                    walk(tab.getContent(), m, with(path, tab));
                }
            }
            return;
        }
        if (node instanceof Accordion) {
            for (TitledPane p : ((Accordion) node).getPanes()) {
                walk(p, m, path);
            }
            return;
        }
        if (node instanceof SplitPane) {
            for (Node n : ((SplitPane) node).getItems()) {
                walk(n, m, path);
            }
            return;
        }
        if (node instanceof ToolBar) {
            for (Node n : ((ToolBar) node).getItems()) {
                walk(n, m, path);
            }
            return;
        }
        if (node instanceof Control) {
            return;                         // a control's children are its skin's: not the page's texts
        }
        if (node instanceof Parent) {
            for (Node c : ((Parent) node).getChildrenUnmodifiable()) {
                walk(c, m, path);
            }
        }
    }

    private static List<Object> with(List<Object> path, Object container) {
        List<Object> p = new ArrayList<>(path);
        p.add(container);
        return p;
    }

    private void check(Node node, String text, TextMatch m, List<Object> path) {
        if (text == null || text.isEmpty() || !m.matches(text)) {
            return;
        }
        Node t = targetOf(node);
        if (t == null || around.containsKey(t)) {
            return;                         // one mark per target: a row with two matching texts is one match
        }
        marks.add(t);
        around.put(t, path);
        mark(t, false);
    }

    private Node targetOf(Node node) {
        Function<? super Node, ? extends Node> f = target.get();
        Node t = f == null ? null : f.apply(node);
        if (t != null) {
            return t;
        }
        if (node instanceof Region) {
            return node;
        }
        for (Parent p = node.getParent(); p != null; p = p.getParent()) {
            if (p instanceof Region) {
                return p;                   // a Text: the region it is drawn in
            }
        }
        return node;
    }

    // ---- the marks

    private void mark(Node n, boolean isCurrent) {
        if (!n.getStyleClass().contains(MATCH)) {
            n.getStyleClass().add(MATCH);
        }
        if (isCurrent) {
            if (!n.getStyleClass().contains(CURRENT)) {
                n.getStyleClass().add(CURRENT);
            }
        } else {
            n.getStyleClass().remove(CURRENT);
        }
        if (n instanceof Region) {
            Region r = (Region) n;
            if (!backgrounds.containsKey(r)) {
                backgrounds.put(r, r.getBackground());
            }
            Background ours = isCurrent ? MARK_CURRENT : MARK;
            Background now = r.getBackground();
            if (now == null || now == backgrounds.get(r) || now == MARK || now == MARK_CURRENT) {
                r.setBackground(ours);     // from code: a stylesheet's rule for the style class takes over
            }
        }
    }

    private void unmark(Node n) {
        n.getStyleClass().removeAll(MATCH, CURRENT);
        if (n instanceof Region && backgrounds.containsKey(n)) {
            Region r = (Region) n;
            if (r.getBackground() == MARK || r.getBackground() == MARK_CURRENT) {
                r.setBackground(backgrounds.get(n));
            }
        }
    }

    private void unmarkAll() {
        for (Node n : marks) {
            unmark(n);
        }
        marks.clear();
        around.clear();
        backgrounds.clear();
        stopWaiting();
    }

    private static Background tint(Color c) {
        return new Background(new BackgroundFill(c, new CornerRadii(3), Insets.EMPTY));
    }

    // ---- the current match

    /** Makes match {@code index} the current one and shows it; {@code -1} for none. */
    public void setCurrent(int index) {
        int i = marks.isEmpty() ? -1 : Math.max(-1, Math.min(marks.size() - 1, index));
        int was = current.get();
        if (was >= 0 && was < marks.size()) {
            mark(marks.get(was), false);
        }
        current.set(i);
        if (i >= 0) {
            Node n = marks.get(i);
            mark(n, true);
            show(n);
        }
    }

    /** Moves to the next match; at the last it stays. Returns whether it moved. */
    public boolean next() {
        if (getCurrent() < 0 || getCurrent() >= marks.size() - 1) {
            return false;
        }
        setCurrent(getCurrent() + 1);
        return true;
    }

    /** Moves to the previous match; at the first it stays. Returns whether it moved. */
    public boolean previous() {
        if (getCurrent() <= 0) {
            return false;
        }
        setCurrent(getCurrent() - 1);
        return true;
    }

    /** Opens the sections and tabs around {@code n}, then scrolls it into view once it is in a laid-out scene. */
    private void show(Node n) {
        for (Object c : around.getOrDefault(n, Collections.emptyList())) {
            if (c instanceof TitledPane && !((TitledPane) c).isExpanded()) {
                TitledPane p = (TitledPane) c;
                boolean animated = p.isAnimated();
                p.setAnimated(false);           // opened at once, so it can be scrolled to now
                p.setExpanded(true);
                p.setAnimated(animated);
            } else if (c instanceof Tab) {
                Tab t = (Tab) c;
                if (t.getTabPane() != null) {
                    t.getTabPane().getSelectionModel().select(t);
                }
            }
        }
        stopWaiting();
        whenShowing(n);
    }

    /**
     * Scrolls to {@code n} once its window is showing and its scene has a size: a page not in a scene yet, or in a scene
     * not yet in a shown window, has no size to scroll by (on newer JavaFX the scene is sized only after it shows).
     */
    private void whenShowing(Node n) {
        javafx.scene.Scene scene = n.getScene();
        javafx.stage.Window window = scene == null ? null : scene.getWindow();
        if (window != null && window.isShowing() && scene.getHeight() > 0) {
            scrollTo(n);
            return;
        }
        waitingOn = n;
        javafx.beans.InvalidationListener again = o -> {
            stopWaiting();
            whenShowing(n);
        };
        if (scene == null) {
            waiting.add(new Object[]{n.sceneProperty(), again});
            n.sceneProperty().addListener(again);
        } else if (window == null) {
            waiting.add(new Object[]{scene.windowProperty(), again});
            scene.windowProperty().addListener(again);
        } else if (!window.isShowing()) {
            waiting.add(new Object[]{window.showingProperty(), again});
            window.showingProperty().addListener(again);
        } else {
            waiting.add(new Object[]{scene.heightProperty(), again});
            scene.heightProperty().addListener(again);
        }
    }

    private void stopWaiting() {
        for (Object[] w : waiting) {
            ((javafx.beans.Observable) w[0]).removeListener((javafx.beans.InvalidationListener) w[1]);
        }
        waiting.clear();
        waitingOn = null;
    }

    private static void scrollTo(Node n) {
        Parent top = n.getScene().getRoot();
        top.applyCss();
        top.layout();
        List<ScrollPane> panes = new ArrayList<>();
        for (Parent p = n.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                panes.add((ScrollPane) p);         // innermost first
            }
        }
        for (ScrollPane s : panes) {
            Node content = s.getContent();
            if (content == null) {
                continue;
            }
            Bounds b = content.sceneToLocal(n.localToScene(n.getBoundsInLocal()));
            Bounds view = s.getViewportBounds();
            Bounds all = content.getLayoutBounds();
            double extraY = all.getHeight() - view.getHeight();
            if (extraY > 0) {
                double top0 = (s.getVvalue() - s.getVmin()) / (s.getVmax() - s.getVmin()) * extraY;
                double y = top0;
                if (b.getMinY() - all.getMinY() < top0) {
                    y = b.getMinY() - all.getMinY() - 8;
                } else if (b.getMaxY() - all.getMinY() > top0 + view.getHeight()) {
                    y = b.getMaxY() - all.getMinY() - view.getHeight() + 8;
                }
                y = Math.max(0, Math.min(extraY, y));
                s.setVvalue(s.getVmin() + y / extraY * (s.getVmax() - s.getVmin()));
            }
            double extraX = all.getWidth() - view.getWidth();
            if (extraX > 0) {
                double left0 = (s.getHvalue() - s.getHmin()) / (s.getHmax() - s.getHmin()) * extraX;
                double x = left0;
                if (b.getMinX() - all.getMinX() < left0) {
                    x = b.getMinX() - all.getMinX() - 8;
                } else if (b.getMaxX() - all.getMinX() > left0 + view.getWidth()) {
                    x = b.getMaxX() - all.getMinX() - view.getWidth() + 8;
                }
                x = Math.max(0, Math.min(extraX, x));
                s.setHvalue(s.getHmin() + x / extraX * (s.getHmax() - s.getHmin()));
            }
            top.layout();
        }
    }

    // ---- properties

    /** The part of the screen marked: another page moves the marks to it. */
    public ObjectProperty<Node> rootProperty() {
        return root;
    }

    public Node getRoot() {
        return root.get();
    }

    public void setRoot(Node value) {
        root.set(value);
    }

    /** What a match is: {@code TextMatch::of} by default, as a search field's results and a tree filter. */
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

    /**
     * The node a matching text's mark goes on (given the label, a {@code Text}, a titled pane): a whole row, say. {@code null},
     * or a function that answers {@code null}, marks the text's own node, or the region a {@code Text} is drawn in.
     */
    public ObjectProperty<Function<? super Node, ? extends Node>> targetProperty() {
        return target;
    }

    public void setTarget(Function<? super Node, ? extends Node> value) {
        target.set(value);
    }

    /** Whether the text typed in fields is searched too, not only labels: off by default. */
    public BooleanProperty includesFieldTextProperty() {
        return includesFieldText;
    }

    public boolean isIncludesFieldText() {
        return includesFieldText.get();
    }

    public void setIncludesFieldText(boolean value) {
        includesFieldText.set(value);
    }

    /** How many marks there are. */
    public ReadOnlyIntegerProperty countProperty() {
        return count.getReadOnlyProperty();
    }

    public int getCount() {
        return count.get();
    }

    /** The current match's index, {@code -1} for none: for a screen that says "3 of 12". */
    public ReadOnlyIntegerProperty currentProperty() {
        return current.getReadOnlyProperty();
    }

    public int getCurrent() {
        return current.get();
    }
}
