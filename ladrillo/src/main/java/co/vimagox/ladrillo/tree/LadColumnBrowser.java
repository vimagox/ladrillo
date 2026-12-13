package co.vimagox.ladrillo.tree;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Picks an item out of a tree one column at a time (Miller columns): the first column lists the root's children; choosing
 * a branch lists its children in the next column, to the right; a leaf can be previewed after the last column. The view
 * scrolls so the last column shows.
 *
 * <p>Selecting and choosing are two things. Selecting a branch opens its column ({@link OpenOn#SELECT}, the default), or
 * only marks it until it is activated by a double click or Enter ({@link OpenOn#ACTIVATE}). Choosing (a double click or
 * Enter on a leaf, or on a branch with {@link #pickBranchesProperty() pickBranches}) sets the {@link #valueProperty()
 * value} and runs {@link #onChosenProperty() onChosen}; Escape runs {@link #onCancelledProperty() onCancelled}. The
 * browser never applies anything itself.
 *
 * <p>Keys: Up and Down in a column, Right goes into the next column, Left back to the one before, Enter chooses, Escape
 * cancels, a letter goes to the next row starting with it. {@link #reveal(List)} opens the way to an item.
 *
 * <p>Style class {@code lad-column-browser}; columns {@code lad-column}; rows have {@code :on-path} (chosen in a column that
 * is not the last), {@code :leaf} and {@code :branch}.
 *
 * @param <T> the tree's items
 */
public class LadColumnBrowser<T> extends Region {

    /** When a branch opens its column. */
    public enum OpenOn {
        /** As soon as it is selected (the default). */
        SELECT,
        /** On a double click or Enter. */
        ACTIVATE
    }

    private static final PseudoClass ON_PATH = PseudoClass.getPseudoClass("on-path");
    private static final PseudoClass LEAF = PseudoClass.getPseudoClass("leaf");
    private static final PseudoClass BRANCH = PseudoClass.getPseudoClass("branch");
    // drawn for Ladrillo, in a 16-unit box: a chevron pointing to the end
    private static final String CHEVRON = "M5.6 3.4 7 2l6 6-6 6-1.4-1.4L10.2 8z";

    private final ObjectProperty<TreeSource<T>> source = new SimpleObjectProperty<>(this, "source");
    private final ObjectProperty<OpenOn> openOn = new SimpleObjectProperty<>(this, "openOn", OpenOn.SELECT);
    private final BooleanProperty pickBranches = new SimpleBooleanProperty(this, "pickBranches");
    private final ObjectProperty<Function<? super T, ? extends Node>> preview = new SimpleObjectProperty<>(this,
            "preview");
    private final ObjectProperty<Function<? super T, ? extends Node>> rowGraphic = new SimpleObjectProperty<>(this,
            "rowGraphic");
    private final DoubleProperty columnWidth = new SimpleDoubleProperty(this, "columnWidth", 200);
    private final ReadOnlyObjectWrapper<T> value = new ReadOnlyObjectWrapper<>(this, "value");
    private final ObjectProperty<Consumer<? super T>> onChosen = new SimpleObjectProperty<>(this, "onChosen");
    private final ObjectProperty<Runnable> onCancelled = new SimpleObjectProperty<>(this, "onCancelled");

    private final ObservableList<T> path = FXCollections.observableArrayList();
    private final List<ListView<T>> columns = new ArrayList<>();
    private final HBox row = new HBox();
    private final ScrollPane scroll = new ScrollPane(row);
    private Node previewNode;
    private boolean building;

    public LadColumnBrowser() {
        getStyleClass().add("lad-column-browser");
        row.getStyleClass().add("columns");
        row.setFillHeight(true);
        scroll.setFitToHeight(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        getChildren().add(scroll);
        source.addListener(o -> rebuild());
        openOn.addListener(o -> rebuild());
        preview.addListener(o -> rebuild());
        columnWidth.addListener(o -> columns.forEach(c -> c.setPrefWidth(getColumnWidth())));
    }

    public LadColumnBrowser(TreeSource<T> tree) {
        this();
        setSource(tree);
    }

    private void rebuild() {
        row.getChildren().clear();
        columns.clear();
        path.clear();
        previewNode = null;
        if (getSource() != null) {
            addColumn(getSource().getRoot());
        }
    }

    private ListView<T> addColumn(T parent) {
        int level = columns.size();
        ListView<T> list = new ListView<>(FXCollections.observableArrayList(getSource().children(parent)));
        list.getStyleClass().add("lad-column");
        list.setPrefWidth(getColumnWidth());
        list.setMinWidth(Region.USE_PREF_SIZE);
        list.setAccessibleText(Words.get("columnBrowser.level", level + 1));
        list.setCellFactory(l -> new Row(level));
        list.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
            if (!building) {
                selected(level, now);
            }
        });
        list.addEventFilter(KeyEvent.KEY_PRESSED, e -> key(level, e));
        list.addEventHandler(KeyEvent.KEY_TYPED, e -> typed(list, e));
        list.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                activate(level);
            }
        });
        columns.add(list);
        row.getChildren().add(list);
        Motion.reveal(list);
        scrollToEnd();
        return list;
    }

    private void scrollToEnd() {
        Platform.runLater(() -> {
            layout();
            scroll.setHvalue(scroll.getHmax());
        });
    }

    private void dropAfter(int level) {
        while (columns.size() > level + 1) {
            ListView<T> gone = columns.remove(columns.size() - 1);
            row.getChildren().remove(gone);
        }
        if (previewNode != null) {
            row.getChildren().remove(previewNode);
            previewNode = null;
        }
        while (path.size() > level) {
            path.remove(path.size() - 1);
        }
    }

    private void selected(int level, T item) {
        dropAfter(level);
        if (item == null) {
            refreshRows();
            return;
        }
        path.add(item);
        TreeSource<T> s = getSource();
        if (!s.isLeaf(item) && getOpenOn() == OpenOn.SELECT && !s.isDisabled(item)) {
            addColumn(item);
        } else if (s.isLeaf(item) && getPreview() != null) {
            Node p = getPreview().apply(item);
            if (p != null) {
                StackPane box = new StackPane(p);
                box.getStyleClass().add("lad-column-preview");
                box.setPrefWidth(getColumnWidth() * 1.5);
                box.setMinWidth(Region.USE_PREF_SIZE);
                box.setAlignment(Pos.TOP_LEFT);
                previewNode = box;
                row.getChildren().add(box);
                Motion.reveal(box);
                scrollToEnd();
            }
        }
        refreshRows();
    }

    private void refreshRows() {
        for (ListView<T> c : columns) {
            c.refresh();
        }
    }

    private void activate(int level) {
        T item = columns.get(level).getSelectionModel().getSelectedItem();
        if (item == null || getSource().isDisabled(item)) {
            return;
        }
        boolean leaf = getSource().isLeaf(item);
        if (!leaf && getOpenOn() == OpenOn.ACTIVATE && columns.size() == level + 1) {
            addColumn(item);
            refreshRows();
        }
        if (leaf || isPickBranches()) {
            value.set(item);
            if (getOnChosen() != null) {
                getOnChosen().accept(item);
            }
        } else if (columns.size() > level + 1) {
            enter(level + 1);
        }
    }

    private void enter(int level) {
        ListView<T> next = columns.get(level);
        if (next.getItems().isEmpty()) {
            return;
        }
        if (next.getSelectionModel().isEmpty()) {
            next.getSelectionModel().select(0);
        }
        next.requestFocus();
    }

    private void key(int level, KeyEvent e) {
        boolean rtl = getEffectiveNodeOrientation() == javafx.geometry.NodeOrientation.RIGHT_TO_LEFT;
        switch (e.getCode()) {
            case RIGHT:
            case LEFT:
                boolean forward = (e.getCode() == javafx.scene.input.KeyCode.RIGHT) != rtl;
                if (forward) {
                    T item = columns.get(level).getSelectionModel().getSelectedItem();
                    if (item != null && !getSource().isLeaf(item) && !getSource().isDisabled(item)) {
                        if (columns.size() == level + 1) {
                            addColumn(item);
                            refreshRows();
                        }
                        enter(level + 1);
                    }
                } else if (level > 0) {
                    columns.get(level - 1).requestFocus();
                }
                e.consume();
                break;
            case ENTER:
                activate(level);
                e.consume();
                break;
            case ESCAPE:
                if (getOnCancelled() != null) {
                    getOnCancelled().run();
                }
                e.consume();
                break;
            default:
                break;
        }
    }

    private void typed(ListView<T> list, KeyEvent e) {
        String c = e.getCharacter();
        if (c.isEmpty() || !Character.isLetterOrDigit(c.charAt(0)) || e.isShortcutDown()) {
            return;
        }
        String low = c.toLowerCase();
        int n = list.getItems().size();
        int at = list.getSelectionModel().getSelectedIndex();
        for (int i = 1; i <= n; i++) {
            int r = (at + i) % n;
            if (getSource().label(list.getItems().get(r)).toLowerCase().startsWith(low)) {
                list.getSelectionModel().select(r);
                list.scrollTo(r);
                break;
            }
        }
        e.consume();
    }

    /**
     * Opens the columns on the way to the last item of {@code pathFromTop} (the root's child first) and selects it, for
     * "open where I was". Items not found stop the way there.
     */
    public void reveal(List<? extends T> pathFromTop) {
        rebuild();
        for (int i = 0; i < pathFromTop.size(); i++) {
            ListView<T> col = columns.get(columns.size() - 1);
            T item = pathFromTop.get(i);
            int at = col.getItems().indexOf(item);
            if (at < 0) {
                break;
            }
            col.getSelectionModel().select(at);
            col.scrollTo(at);
            if (getOpenOn() == OpenOn.ACTIVATE && i < pathFromTop.size() - 1 && !getSource().isLeaf(item)) {
                addColumn(item);
            }
            if (columns.size() <= i + 1) {
                break;
            }
        }
        refreshRows();
    }

    /** Asks again for what is under {@code item}, if its column is open; what was selected there stays, if still there. */
    public void refresh(T item) {
        int level = path.indexOf(item) + 1;
        if (getSource() == null || (level == 0 && item != getSource().getRoot()) || level >= columns.size()) {
            return;
        }
        ListView<T> col = columns.get(level);
        T was = col.getSelectionModel().getSelectedItem();
        building = true;
        try {
            col.getItems().setAll(getSource().children(item));
            if (was != null && col.getItems().contains(was)) {
                col.getSelectionModel().select(was);
            }
        } finally {
            building = false;
        }
        if (was != null && !col.getItems().contains(was)) {
            selected(level, null);
        }
    }

    @Override
    protected void layoutChildren() {
        scroll.resizeRelocate(0, 0, getWidth(), getHeight());
    }

    @Override
    protected double computePrefWidth(double height) {
        return scroll.prefWidth(height);
    }

    @Override
    protected double computePrefHeight(double width) {
        return Math.max(160, scroll.prefHeight(width));
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadColumnBrowser.class.getResource("lad-column-browser.css").toExternalForm();
    }

    /** A row: the item's text, the app's graphic, and a chevron for a branch. */
    private final class Row extends ListCell<T> {
        private final int level;
        private final Label text = new Label();
        private final StackPane extra = new StackPane();
        private final SVGPath chevron = new SVGPath();
        private final HBox box;

        Row(int level) {
            this.level = level;
            chevron.setContent(CHEVRON);
            chevron.getStyleClass().add("chevron");
            chevron.setScaleX(0.6);
            chevron.setScaleY(0.6);
            text.setMaxWidth(Double.MAX_VALUE);
            text.setMinWidth(0);
            HBox.setHgrow(text, Priority.ALWAYS);
            box = new HBox(6, text, extra, chevron);
            box.setAlignment(Pos.CENTER_LEFT);
            text.textFillProperty().bind(textFillProperty());
        }

        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty);
            TreeSource<T> s = getSource();
            if (empty || item == null || s == null) {
                setGraphic(null);
                setText(null);
                setDisable(false);
                setTooltip(null);
                pseudoClassStateChanged(ON_PATH, false);
                pseudoClassStateChanged(LEAF, false);
                pseudoClassStateChanged(BRANCH, false);
                return;
            }
            boolean leaf = s.isLeaf(item);
            text.setText(s.label(item));
            Node g = getRowGraphic() == null ? null : getRowGraphic().apply(item);
            extra.getChildren().setAll(g == null ? java.util.Collections.<Node>emptyList()
                    : java.util.Collections.singletonList(g));
            chevron.setVisible(!leaf);
            setText(null);
            setGraphic(box);
            setDisable(s.isDisabled(item));
            String d = s.description(item);
            setTooltip(d == null ? null : new javafx.scene.control.Tooltip(d));
            setAccessibleText(s.label(item));
            boolean onPath = level < path.size() && path.get(level) == item && level < columns.size() - 1;
            pseudoClassStateChanged(ON_PATH, onPath);
            pseudoClassStateChanged(LEAF, leaf);
            pseudoClassStateChanged(BRANCH, !leaf);
        }
    }

    /** The columns, for tests and for an app that styles them. */
    public List<ListView<T>> getColumns() {
        return java.util.Collections.unmodifiableList(columns);
    }

    /** The tree. */
    public ObjectProperty<TreeSource<T>> sourceProperty() {
        return source;
    }

    public TreeSource<T> getSource() {
        return source.get();
    }

    public void setSource(TreeSource<T> value) {
        source.set(value);
    }

    /** When a branch opens its column: on select by default. */
    public ObjectProperty<OpenOn> openOnProperty() {
        return openOn;
    }

    public OpenOn getOpenOn() {
        return openOn.get();
    }

    public void setOpenOn(OpenOn value) {
        openOn.set(value);
    }

    /** Whether a branch can be chosen too: no by default. */
    public BooleanProperty pickBranchesProperty() {
        return pickBranches;
    }

    public boolean isPickBranches() {
        return pickBranches.get();
    }

    public void setPickBranches(boolean value) {
        pickBranches.set(value);
    }

    /** What a selected leaf shows after the last column; {@code null} for no preview. */
    public ObjectProperty<Function<? super T, ? extends Node>> previewProperty() {
        return preview;
    }

    public Function<? super T, ? extends Node> getPreview() {
        return preview.get();
    }

    public void setPreview(Function<? super T, ? extends Node> value) {
        preview.set(value);
    }

    /** A node the app draws on a row, after its text (a count, a mark); {@code null} for none. */
    public ObjectProperty<Function<? super T, ? extends Node>> rowGraphicProperty() {
        return rowGraphic;
    }

    public Function<? super T, ? extends Node> getRowGraphic() {
        return rowGraphic.get();
    }

    public void setRowGraphic(Function<? super T, ? extends Node> value) {
        rowGraphic.set(value);
    }

    /** Each column's width: 200 by default. */
    public DoubleProperty columnWidthProperty() {
        return columnWidth;
    }

    public double getColumnWidth() {
        return columnWidth.get();
    }

    public void setColumnWidth(double value) {
        columnWidth.set(value);
    }

    /** The selected items, from the first column to the last. Read-only. */
    public ObservableList<T> getPath() {
        return FXCollections.unmodifiableObservableList(path);
    }

    /** The item last chosen. */
    public ReadOnlyObjectProperty<T> valueProperty() {
        return value.getReadOnlyProperty();
    }

    public T getValue() {
        return value.get();
    }

    /** Runs with the item chosen. */
    public ObjectProperty<Consumer<? super T>> onChosenProperty() {
        return onChosen;
    }

    public Consumer<? super T> getOnChosen() {
        return onChosen.get();
    }

    public void setOnChosen(Consumer<? super T> value) {
        onChosen.set(value);
    }

    /** Runs on Escape. */
    public ObjectProperty<Runnable> onCancelledProperty() {
        return onCancelled;
    }

    public Runnable getOnCancelled() {
        return onCancelled.get();
    }

    public void setOnCancelled(Runnable value) {
        onCancelled.set(value);
    }
}
