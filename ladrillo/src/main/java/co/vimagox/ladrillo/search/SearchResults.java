package co.vimagox.ladrillo.search;

import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Popup;
import javafx.stage.PopupWindow;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The matches of a {@link LadSearchField}'s query, in a list under it: previewed with the keys while the focus stays in
 * the text, taken with Enter or a click. Attached to a field by {@link #attach(LadSearchField)}, as a submission is; a
 * field without results pays nothing.
 *
 * <p>The rows are the app's: {@link #getItems()}, which it fills when the query changes, or {@link #setFind(Function)}
 * (called at each query) or {@link #setSource(Collection, Function)} (a list filtered by the {@linkplain #ruleProperty()
 * rule}). A row is drawn by {@link #cellFactoryProperty() cellFactory}; by default it is its text, with the matched
 * letters in bold.
 *
 * <p>The keys, with the focus in the text: Down and Up move the highlight (Up from the first goes back to none), Page Down
 * and Page Up by a page, Enter takes the highlighted row, Escape closes the list and keeps the text, Tab closes it and
 * goes on. Down past the last row stays on it. Enter with nothing highlighted takes nothing and goes on to the field's
 * {@code onAction}. The highlighted row is {@link #highlightedProperty() highlighted} (a preview); a take calls
 * {@link #onTakeProperty() onTake} and closes the list.
 *
 * <p>It is open while the field has the focus, the query is not blank and there are rows; after Escape it stays closed
 * until the text changes, or Down opens it. The highlight is cleared whenever the rows change.
 *
 * <p>The list has style class {@code lad-search-results}; a default row's text is {@code result-text}, its matched parts
 * {@code result-match}. It takes the scene's stylesheets.
 */
public final class SearchResults<R> {

    private final LadSearchField field;
    private final ObservableList<R> items = FXCollections.observableArrayList();
    private final ListView<R> list;
    private final Popup popup = new Popup();

    private final ObjectProperty<Callback<ListView<R>, ListCell<R>>> cellFactory =
            new SimpleObjectProperty<>(this, "cellFactory");
    private final ObjectProperty<Function<String, TextMatch>> rule =
            new SimpleObjectProperty<Function<String, TextMatch>>(this, "rule", TextMatch::of);
    private final ObjectProperty<Function<? super R, String>> text =
            new SimpleObjectProperty<Function<? super R, String>>(this, "text", String::valueOf);
    private final ReadOnlyObjectWrapper<R> highlighted = new ReadOnlyObjectWrapper<>(this, "highlighted");
    private final ObjectProperty<Consumer<? super R>> onTake = new SimpleObjectProperty<>(this, "onTake");
    private final IntegerProperty visibleRows = new SimpleIntegerProperty(this, "visibleRows", 10);
    private final DoubleProperty maxWidth = new SimpleDoubleProperty(this, "maxWidth", 600);
    private final ReadOnlyIntegerWrapper resultCount = new ReadOnlyIntegerWrapper(this, "resultCount");
    private final ReadOnlyBooleanWrapper showing = new ReadOnlyBooleanWrapper(this, "showing");

    private Function<String, ? extends Collection<? extends R>> find;
    private Node anchor;
    private Side side = Side.BOTTOM;
    private boolean closedByPerson;      // Escape or a take: closed until the text changes

    private final EventHandler<KeyEvent> keys = this::onKey;
    private final ChangeListener<String> onQuery = (o, was, now) -> search(now);
    private final ChangeListener<String> onText = (o, was, now) -> {
        closedByPerson = false;
        update();
    };
    private final ChangeListener<Boolean> onFocus = (o, was, now) -> update();
    private final InvalidationListener onWidth = o -> place();

    private SearchResults(LadSearchField field) {
        this.field = field;
        list = new ListView<R>(items) {
            @Override
            public String getUserAgentStylesheet() {
                return SearchResults.class.getResource("lad-search-results.css").toExternalForm();
            }
        };
        list.getStyleClass().add("lad-search-results");
        list.setFocusTraversable(false);            // the focus stays in the text: the keys reach the field
        // a press would give the list the focus, and with it the keys: the row is taken on the click instead
        list.addEventFilter(MouseEvent.MOUSE_PRESSED, MouseEvent::consume);
        list.addEventFilter(MouseEvent.MOUSE_RELEASED, MouseEvent::consume);
        list.setCellFactory(lv -> rowFor(lv));
        cellFactory.addListener(o -> list.setCellFactory(lv -> rowFor(lv)));
        list.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> highlighted.set(now));
        popup.getContent().add(list);
        popup.setAutoFix(true);
        popup.setAutoHide(false);
        popup.setHideOnEscape(false);               // Escape is the field's to handle: it closes and keeps the text

        items.addListener((ListChangeListener<R>) c -> {
            list.getSelectionModel().clearSelection();     // a reused row never shows another match's highlight
            resultCount.set(items.size());
            update();
        });
        visibleRows.addListener(o -> place());
        maxWidth.addListener(o -> place());
    }

    /** Results under {@code field}: one per field; attach again after {@link #detach()}. */
    public static <R> SearchResults<R> attach(LadSearchField field) {
        SearchResults<R> r = new SearchResults<>(Objects.requireNonNull(field));
        field.addEventFilter(KeyEvent.KEY_PRESSED, r.keys);
        field.queryProperty().addListener(r.onQuery);
        field.textProperty().addListener(r.onText);
        field.focusedProperty().addListener(r.onFocus);
        field.widthProperty().addListener(r.onWidth);
        return r;
    }

    /** Takes the results away from the field: the list closes and the keys are the field's again. */
    public void detach() {
        close();
        field.removeEventFilter(KeyEvent.KEY_PRESSED, keys);
        field.queryProperty().removeListener(onQuery);
        field.textProperty().removeListener(onText);
        field.focusedProperty().removeListener(onFocus);
        field.widthProperty().removeListener(onWidth);
    }

    // ---- the rows

    /** The rows, the app's to fill. */
    public ObservableList<R> getItems() {
        return items;
    }

    /** Called with the query each time it changes; its answer becomes the rows ({@code null}: none). */
    public void setFind(Function<String, ? extends Collection<? extends R>> find) {
        this.find = find;
        search(field.getQuery());
    }

    /**
     * The rows are those of {@code all} whose {@code text} matches the query by the {@linkplain #ruleProperty() rule}, in
     * their order; a blank query shows none. {@code text} also writes the default rows.
     */
    public void setSource(Collection<? extends R> all, Function<? super R, String> text) {
        this.text.set(text);
        setFind(q -> {
            List<R> found = new ArrayList<>();
            TextMatch m = getRule().apply(q);
            for (R r : all) {
                if (m.matches(text.apply(r))) {
                    found.add(r);
                }
            }
            return found;
        });
    }

    private void search(String query) {
        if (find == null) {
            return;
        }
        Collection<? extends R> found = query == null || query.trim().isEmpty() ? null : find.apply(query);
        items.setAll(found == null ? new ArrayList<R>() : found);
    }

    // ---- open and closed

    private void update() {
        boolean open = !closedByPerson && field.isFocused() && !field.getQuery().isEmpty() && !items.isEmpty()
                && field.getScene() != null && field.getScene().getWindow() != null
                && field.getScene().getWindow().isShowing();
        if (open && !popup.isShowing()) {
            Node at = anchor != null ? anchor : field;
            popup.show(at, 0, 0);
            place();
        } else if (open) {
            place();
        } else if (!open && popup.isShowing()) {
            popup.hide();
            list.getSelectionModel().clearSelection();
        }
        showing.set(popup.isShowing());
    }

    /** Closes the list; it opens again when the text changes. */
    public void close() {
        closedByPerson = true;
        update();
    }

    /** Sizes the list and puts it beside its anchor. */
    private void place() {
        if (!popup.isShowing()) {
            return;
        }
        list.applyCss();
        list.layout();
        double row = rowHeight();
        int rows = Math.max(1, Math.min(items.size(), Math.max(1, getVisibleRows())));
        double insets = list.snappedTopInset() + list.snappedBottomInset();
        list.setPrefHeight(Math.ceil(rows * row + insets));
        double width = Math.max(field.getWidth(), 120);
        list.setPrefWidth(Math.min(width, getMaxWidth()));
        list.resize(list.getPrefWidth(), list.getPrefHeight());
        popup.sizeToScene();
        Node at = anchor != null ? anchor : field;
        Bounds b = at.localToScreen(at.getBoundsInLocal());
        if (b == null) {
            return;
        }
        switch (side) {
            case TOP:
                popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_BOTTOM_LEFT);
                popup.setAnchorX(b.getMinX());
                popup.setAnchorY(b.getMinY());
                break;
            case LEFT:
                popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_RIGHT);
                popup.setAnchorX(b.getMinX());
                popup.setAnchorY(b.getMinY());
                break;
            case RIGHT:
                popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_LEFT);
                popup.setAnchorX(b.getMaxX());
                popup.setAnchorY(b.getMinY());
                break;
            default:
                popup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_LEFT);
                popup.setAnchorX(b.getMinX());
                popup.setAnchorY(b.getMaxY());
        }
    }

    /** A row's height, as drawn; before any is drawn, the field's. */
    private double rowHeight() {
        for (Node n : list.lookupAll(".list-cell")) {
            if (n instanceof ListCell && !((ListCell<?>) n).isEmpty() && ((ListCell<?>) n).getHeight() > 0) {
                return ((ListCell<?>) n).getHeight();
            }
        }
        return Math.max(field.getHeight(), 24);
    }

    /** Opens the list beside {@code node}, on {@code side}, rather than under the field ({@code null}: under the field). */
    public void setAnchor(Node node, Side side) {
        this.anchor = node;
        this.side = node == null || side == null ? Side.BOTTOM : side;
        if (popup.isShowing()) {
            popup.hide();
            update();
        }
    }

    // ---- the keys

    private void onKey(KeyEvent e) {
        if (!field.isEditable() || field.isDisabled()) {
            return;
        }
        switch (e.getCode()) {
            case DOWN:
                if (!popup.isShowing()) {
                    if (closedByPerson && !field.getQuery().isEmpty()) {
                        closedByPerson = false;
                        update();
                        e.consume();
                    }
                    return;
                }
                move(1);
                e.consume();
                break;
            case UP:
                if (popup.isShowing()) {
                    move(-1);
                    e.consume();
                }
                break;
            case PAGE_DOWN:
                if (popup.isShowing()) {
                    move(Math.max(1, getVisibleRows() - 1));
                    e.consume();
                }
                break;
            case PAGE_UP:
                if (popup.isShowing()) {
                    move(-Math.max(1, getVisibleRows() - 1));
                    e.consume();
                }
                break;
            case ENTER:
                if (popup.isShowing() && getHighlighted() != null) {
                    take(getHighlighted());
                    e.consume();
                }
                break;
            case ESCAPE:
                if (popup.isShowing()) {
                    close();
                    e.consume();
                }
                break;
            case TAB:
                if (popup.isShowing()) {
                    close();
                }
                break;
            default:
        }
    }

    /** Moves the highlight by {@code by} rows: stops at the last, and Up from the first goes back to none. */
    private void move(int by) {
        int at = list.getSelectionModel().getSelectedIndex();
        int to;
        if (at < 0) {
            to = by > 0 ? Math.min(items.size() - 1, by - 1) : -1;
        } else {
            to = at + by;
            to = to < 0 ? (at == 0 ? -1 : 0) : Math.min(items.size() - 1, to);
        }
        if (to < 0) {
            list.getSelectionModel().clearSelection();
        } else {
            list.getSelectionModel().clearAndSelect(to);
            int first = firstShown();
            int page = Math.max(1, getVisibleRows());
            if (to < first) {
                list.scrollTo(to);
            } else if (to > first + page - 1) {
                list.scrollTo(to - page + 1);
            }
        }
    }

    private int firstShown() {
        int first = Integer.MAX_VALUE;
        for (Node n : list.lookupAll(".list-cell")) {
            if (n instanceof ListCell && n.isVisible() && !((ListCell<?>) n).isEmpty()) {
                first = Math.min(first, ((ListCell<?>) n).getIndex());
            }
        }
        return first == Integer.MAX_VALUE ? 0 : first;
    }

    /** Takes {@code row}: closes the list and calls {@code onTake}. */
    private void take(R row) {
        close();
        Consumer<? super R> handler = getOnTake();
        if (handler != null) {
            handler.accept(row);
        }
    }

    // ---- the rows' cells

    private ListCell<R> rowFor(ListView<R> lv) {
        Callback<ListView<R>, ListCell<R>> factory = getCellFactory();
        ListCell<R> cell = factory != null ? factory.call(lv) : new MatchCell();
        cell.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            if (!cell.isEmpty() && cell.getIndex() != list.getSelectionModel().getSelectedIndex()) {
                list.getSelectionModel().clearAndSelect(cell.getIndex());
            }
        });
        cell.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY && !cell.isEmpty()) {
                take(cell.getItem());
            }
        });
        return cell;
    }

    /** The default row: its text, with the matched parts in bold. */
    private final class MatchCell extends ListCell<R> {
        @Override
        protected void updateItem(R item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            String t = textOf(item);
            TextFlow flow = new TextFlow();
            int at = 0;
            for (TextMatch.Span s : getRule().apply(field.getQuery()).spans(t)) {
                if (s.getStart() > at) {
                    flow.getChildren().add(part(t.substring(at, s.getStart()), false));
                }
                flow.getChildren().add(part(t.substring(s.getStart(), s.getEnd()), true));
                at = s.getEnd();
            }
            if (at < t.length()) {
                flow.getChildren().add(part(t.substring(at), false));
            }
            setGraphic(flow);
            setAccessibleText(t);
        }

        private Text part(String s, boolean match) {
            Text t = new Text(s);
            t.getStyleClass().add(match ? "result-match" : "result-text");
            return t;
        }
    }

    private String textOf(R item) {
        Function<? super R, String> f = text.get();
        String s = f == null ? String.valueOf(item) : f.apply(item);
        return s == null ? "" : s;
    }

    // ---- properties

    /** How a row is drawn: a {@code ListView} cell factory; {@code null}, the default, draws its text with the matched parts in bold. */
    public ObjectProperty<Callback<ListView<R>, ListCell<R>>> cellFactoryProperty() {
        return cellFactory;
    }

    public Callback<ListView<R>, ListCell<R>> getCellFactory() {
        return cellFactory.get();
    }

    public void setCellFactory(Callback<ListView<R>, ListCell<R>> value) {
        cellFactory.set(value);
    }

    /** What a match is, for {@link #setSource} and the default rows' bold parts: {@code TextMatch::of} by default. */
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

    /** A row's text, for the default rows: {@code String.valueOf} by default; {@link #setSource} sets it. */
    public ObjectProperty<Function<? super R, String>> textProperty() {
        return text;
    }

    /** The highlighted row, {@code null} for none: a preview, not a take. */
    public ReadOnlyObjectProperty<R> highlightedProperty() {
        return highlighted.getReadOnlyProperty();
    }

    public R getHighlighted() {
        return highlighted.get();
    }

    /** Called with the row taken (Enter or a click); the list has closed. */
    public ObjectProperty<Consumer<? super R>> onTakeProperty() {
        return onTake;
    }

    public Consumer<? super R> getOnTake() {
        return onTake.get();
    }

    public void setOnTake(Consumer<? super R> value) {
        onTake.set(value);
    }

    /** How many rows show before the list scrolls: 10 by default. A page is one fewer. */
    public IntegerProperty visibleRowsProperty() {
        return visibleRows;
    }

    public int getVisibleRows() {
        return visibleRows.get();
    }

    public void setVisibleRows(int value) {
        visibleRows.set(value);
    }

    /** The widest the list grows: 600 by default; it is as wide as the field otherwise. */
    public DoubleProperty maxWidthProperty() {
        return maxWidth;
    }

    public double getMaxWidth() {
        return maxWidth.get();
    }

    public void setMaxWidth(double value) {
        maxWidth.set(value);
    }

    /** How many rows there are, open or not: for a screen that says "12 results" elsewhere. */
    public ReadOnlyIntegerProperty resultCountProperty() {
        return resultCount.getReadOnlyProperty();
    }

    public int getResultCount() {
        return resultCount.get();
    }

    /** Whether the list is open. */
    public ReadOnlyBooleanProperty showingProperty() {
        return showing.getReadOnlyProperty();
    }

    public boolean isShowing() {
        return showing.get();
    }

    /** The list, for tests. */
    ListView<R> list() {
        return list;
    }
}
