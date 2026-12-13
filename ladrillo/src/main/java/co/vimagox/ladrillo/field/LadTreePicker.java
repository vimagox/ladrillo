package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.search.LadSearchField;
import co.vimagox.ladrillo.search.TreeFilter;
import co.vimagox.ladrillo.tree.TreeSource;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PopupControl;
import javafx.scene.control.Skin;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * A field whose value is one leaf of a tree: an item in a group in a category. Only a leaf is a value; a branch opens its
 * level and is never chosen. Disabled items are shown greyed and cannot be chosen, nor can a leaf under a disabled branch.
 *
 * <p>It opens a pop-up with a search field on top, the last few picks ({@link #getRecent() recent}), and the tree. Typing
 * filters the tree ({@link TreeFilter}); Up and Down move through it while the focus stays in the text; Enter picks;
 * Escape closes and keeps the value. A small tree ({@link #cascadeBelowProperty() cascadeBelow}) opens as a cascading menu
 * instead, one level per sub-menu.
 *
 * <p>As every field: a value set by code is not a pick; checks and their messages; with a
 * {@linkplain #commitHandlerProperty() commit handler} a pick is the handler's to take, the field {@code :pending} meanwhile.
 * A value that is not an enabled leaf of the tree, after the tree is replaced, stays and is marked invalid ("Not one of the
 * choices"), as in {@link LadComboBox}. {@link #select(Object)} picks by value and says whether it could.
 *
 * <p>The field shows {@link #displayProperty() display} of the path to its leaf (the leaf's text, by default), and is as
 * wide as the widest text it can show ({@link #fitWidthToChoicesProperty() fitWidthToChoices}), so it does not resize from
 * one pick to the next.
 *
 * <p>Style class {@code lad-tree-picker} (and {@code button}); {@code :prompt} while it shows its prompt; the field's
 * {@code :invalid}, {@code :warning} and {@code :pending}.
 *
 * @param <T> the tree's items
 */
public class LadTreePicker<T> extends Button implements LadField<T> {

    private static final PseudoClass PROMPT = PseudoClass.getPseudoClass("prompt");
    // drawn for Ladrillo, in a 16-unit box: a chevron pointing down
    private static final String DOWN = "M3.4 5.6 2 7l6 6 6-6-1.4-1.4L8 10.2z";

    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ObjectProperty<TreeSource<T>> source = new SimpleObjectProperty<>(this, "source");
    private final ObjectProperty<Function<? super List<T>, String>> display = new SimpleObjectProperty<>(this,
            "display");
    private final StringProperty promptText = new SimpleStringProperty(this, "promptText", "");
    private final BooleanProperty fitWidthToChoices = new SimpleBooleanProperty(this, "fitWidthToChoices", true);
    private final IntegerProperty cascadeBelow = new SimpleIntegerProperty(this, "cascadeBelow", 0);
    private final IntegerProperty recentLimit = new SimpleIntegerProperty(this, "recentLimit", 5);
    private final ObservableList<T> recent = FXCollections.observableArrayList();
    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final FieldSupport<T> support = new FieldSupport<>(this, this::pseudoClassStateChanged, this::refresh);

    private boolean hasPendingValue;
    private T pendingValue;
    private PopupControl popup;
    private ContextMenu cascade;
    private TreeView<T> tree;

    public LadTreePicker() {
        getStyleClass().add("lad-tree-picker");
        SVGPath arrow = new SVGPath();
        arrow.setContent(DOWN);
        arrow.getStyleClass().add("arrow");
        arrow.setScaleX(0.7);
        arrow.setScaleY(0.7);
        setGraphic(arrow);
        setContentDisplay(ContentDisplay.RIGHT);
        setAlignment(Pos.CENTER_LEFT);
        setMnemonicParsing(false);
        setDisplay(leaf());
        value.addListener((o, was, now) -> {
            show();
            refresh();
        });
        source.addListener((o, was, now) -> {
            recent.removeIf(r -> pathTo(r) == null);
            show();
            refresh();
            fit();
        });
        display.addListener(o -> {
            show();
            fit();
        });
        promptText.addListener(o -> {
            show();
            fit();
        });
        fontProperty().addListener(o -> fit());
        skinProperty().addListener(o -> fit());
        fitWidthToChoices.addListener(o -> fit());
        pending.addListener((o, was, now) -> {
            if (now) {
                hidePopup();
            } else {
                hasPendingValue = false;
                pendingValue = null;
            }
            show();
            refresh();
        });
        commitHandler.addListener(support.recheck);
        addEventHandler(ActionEvent.ACTION, e -> {
            if (!isPending()) {
                open();
            }
        });
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if ((e.getCode() == KeyCode.DOWN && e.isAltDown()) || e.getCode() == KeyCode.F4) {
                open();
                e.consume();
            }
        });
        show();
        refresh();
    }

    public LadTreePicker(TreeSource<T> tree) {
        this();
        setSource(tree);
    }

    // ---- what it shows

    /** The leaf's text. */
    public Function<List<T>, String> leaf() {
        return p -> p.isEmpty() ? "" : getSource().label(p.get(p.size() - 1));
    }

    /** The parent's text, then the leaf's, with {@code separator} between ("Fruit › Apples"). */
    public Function<List<T>, String> parentAndLeaf(String separator) {
        return p -> p.size() < 2 ? leaf().apply(p)
                : getSource().label(p.get(p.size() - 2)) + separator + getSource().label(p.get(p.size() - 1));
    }

    /** The leaf's text, then its parent's ("Apples (Fruit)" with " (" and ")"). */
    public Function<List<T>, String> leafAndParent(String before, String after) {
        return p -> p.size() < 2 ? leaf().apply(p)
                : getSource().label(p.get(p.size() - 1)) + before + getSource().label(p.get(p.size() - 2)) + after;
    }

    private String text(T v) {
        List<T> path = pathTo(v);
        if (path == null) {
            return getSource() == null ? String.valueOf(v) : getSource().label(v);
        }
        String s = getDisplay() == null ? leaf().apply(path) : getDisplay().apply(path);
        return s == null ? "" : s;
    }

    private void show() {
        T v = hasPendingValue ? pendingValue : getValue();
        boolean prompt = v == null;
        setText(prompt ? getPromptText() : text(v));
        pseudoClassStateChanged(PROMPT, prompt);
    }

    /** As wide as the widest text it can show: every enabled leaf's, and the prompt. */
    private void fit() {
        if (!isFitWidthToChoices() || getSource() == null || getSkin() == null) {
            return;
        }
        double w = Fit.width(this, getPromptText());
        for (List<T> p : leaves()) {
            String s = getDisplay() == null ? leaf().apply(p) : getDisplay().apply(p);
            w = Math.max(w, Fit.width(this, s));
        }
        Node g = getGraphic();
        if (g != null) {
            w += g.prefWidth(-1) + getGraphicTextGap();
        }
        setMinWidth(Math.ceil(w));
        setPrefWidth(Math.ceil(w));
    }

    // ---- the tree

    /** The paths to every enabled leaf, from the top. */
    private List<List<T>> leaves() {
        List<List<T>> out = new ArrayList<>();
        if (getSource() != null) {
            walk(getSource().getRoot(), new ArrayList<>(), out);
        }
        return out;
    }

    private void walk(T parent, List<T> way, List<List<T>> out) {
        TreeSource<T> s = getSource();
        for (T c : s.children(parent)) {
            if (s.isDisabled(c)) {
                continue;
            }
            way.add(c);
            if (s.isLeaf(c)) {
                out.add(new ArrayList<>(way));
            } else {
                walk(c, way, out);
            }
            way.remove(way.size() - 1);
        }
    }

    /** The path from the top to the enabled leaf equal to {@code v}, or {@code null}. */
    private List<T> pathTo(T v) {
        if (v == null || getSource() == null) {
            return null;
        }
        for (List<T> p : leaves()) {
            if (Objects.equals(p.get(p.size() - 1), v)) {
                return p;
            }
        }
        return null;
    }

    /** Picks {@code v} as the person would, when it is an enabled leaf; returns whether it is. */
    public boolean select(T v) {
        List<T> p = pathTo(v);
        if (p == null) {
            return false;
        }
        pick(p.get(p.size() - 1));
        return true;
    }

    private void pick(T v) {
        hidePopup();
        remember(v);
        if (Objects.equals(v, getValue()) && !hasPendingValue) {
            return;
        }
        if (getCommitHandler() == null) {
            setValue(v);
            return;
        }
        hasPendingValue = true;
        pendingValue = v;
        show();
        boolean taken = getCommitHandler().commit(v);
        if (!isPending() || !taken) {
            hasPendingValue = false;
            pendingValue = null;
            show();
        }
        refresh();
    }

    private void remember(T v) {
        recent.removeIf(r -> Objects.equals(r, v));
        recent.add(0, v);
        while (recent.size() > Math.max(0, getRecentLimit())) {
            recent.remove(recent.size() - 1);
        }
    }

    // ---- the pop-up

    /** Opens the pop-up (or the cascading menu, for a small tree). */
    public void open() {
        if (getSource() == null || getScene() == null) {
            return;
        }
        if (getCascadeBelow() > 0 && leaves().size() < getCascadeBelow()) {
            openCascade();
            return;
        }
        PopupControl p = popup();
        javafx.geometry.Bounds b = localToScreen(getLayoutBounds());
        p.show(this, b.getMinX(), b.getMaxY());
    }

    private void openCascade() {
        cascade = new ContextMenu();
        cascade.getStyleClass().add("lad-tree-picker-menu");
        fill(cascade.getItems(), getSource().getRoot(), false);
        cascade.show(this, Side.BOTTOM, 0, 0);
    }

    private void fill(ObservableList<MenuItem> into, T parent, boolean disabledAbove) {
        TreeSource<T> s = getSource();
        for (T c : s.children(parent)) {
            boolean off = disabledAbove || s.isDisabled(c);
            MenuItem m;
            if (s.isLeaf(c)) {
                m = new MenuItem(s.label(c));
                m.setOnAction(e -> pick(c));
            } else {
                Menu sub = new Menu(s.label(c));
                fill(sub.getItems(), c, off);
                m = sub;
            }
            m.setMnemonicParsing(false);
            m.setDisable(off);
            into.add(m);
        }
    }

    private void hidePopup() {
        if (popup != null) {
            popup.hide();
        }
        if (cascade != null) {
            cascade.hide();
        }
    }

    /** Whether the pop-up or the menu is open. */
    public boolean isOpen() {
        return (popup != null && popup.isShowing()) || (cascade != null && cascade.isShowing());
    }

    private PopupControl popup() {
        LadSearchField search = new LadSearchField();
        search.setAccessibleText(Words.get("treePicker.search"));
        tree = new TreeView<>(build(getSource().getRoot(), false));
        tree.setShowRoot(false);
        tree.setAccessibleText(getLabel() == null ? Words.get("treePicker.choices") : getLabel());
        tree.setCellFactory(t -> new TreeCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : getSource().label(item));
                boolean off = !empty && getTreeItem() != null && unreachable(getTreeItem());
                setDisable(off);
                String d = empty || item == null ? null : getSource().description(item);
                setTooltip(d == null ? null : wrapping(d));
            }
        });
        TreeFilter<T> filter = TreeFilter.attach(tree);
        filter.setWords(i -> Collections.singletonList(getSource().label(i.getValue())));
        filter.bindTo(search.queryProperty());
        ListView<T> recentList = new ListView<>(recent.filtered(r -> pathTo(r) != null));
        recentList.setAccessibleText(Words.get("treePicker.recent"));
        recentList.setCellFactory(l -> new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text(item));
            }
        });
        recentList.setFixedCellSize(24);
        recentList.prefHeightProperty().bind(javafx.beans.binding.Bindings.size(recentList.getItems()).multiply(24)
                .add(2));
        Label recentTitle = new Label(Words.get("treePicker.recent"));
        recentTitle.getStyleClass().add("section-title");
        for (Node n : new Node[]{recentList, recentTitle}) {
            n.visibleProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(recentList.getItems()));
            n.managedProperty().bind(n.visibleProperty());
        }
        recentList.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            T r = recentList.getSelectionModel().getSelectedItem();
            if (r != null) {
                pick(r);
            }
        });
        tree.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getClickCount() >= 1 && e.isStillSincePress()) {
                pickSelected();
            }
        });
        tree.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                pickSelected();
                e.consume();
            }
        });
        search.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            int at = tree.getSelectionModel().getSelectedIndex();
            switch (e.getCode()) {
                case DOWN:
                    tree.getSelectionModel().select(Math.min(tree.getExpandedItemCount() - 1, at + 1));
                    tree.scrollTo(tree.getSelectionModel().getSelectedIndex());
                    e.consume();
                    break;
                case UP:
                    tree.getSelectionModel().select(Math.max(0, at - 1));
                    tree.scrollTo(tree.getSelectionModel().getSelectedIndex());
                    e.consume();
                    break;
                case ENTER:
                    pickSelected();
                    e.consume();
                    break;
                default:
                    break;
            }
        });
        VBox box = new VBox(6, search, recentTitle, recentList, tree) {
            @Override
            public String getUserAgentStylesheet() {
                return LadTreePicker.class.getResource("lad-tree-picker.css").toExternalForm();
            }
        };
        box.getStyleClass().add("lad-tree-picker-popup");
        box.setPrefWidth(Math.max(getWidth(), 260));
        tree.setPrefHeight(280);
        box.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                hidePopup();
                e.consume();
            }
        });
        reveal(tree);
        PopupControl p = new PopupControl();
        p.setAutoHide(true);
        p.setHideOnEscape(true);
        p.setSkin(new Skin<PopupControl>() {
            @Override
            public PopupControl getSkinnable() {
                return p;
            }

            @Override
            public Node getNode() {
                return box;
            }

            @Override
            public void dispose() {
            }
        });
        p.setOnShown(e -> search.requestFocus());
        popup = p;
        return p;
    }

    private static Tooltip wrapping(String text) {
        Tooltip t = new Tooltip(text);
        t.setWrapText(true);
        t.setMaxWidth(320);
        return t;
    }

    /** Shows the value's place in the tree, selected. */
    private void reveal(TreeView<T> view) {
        T v = getValue();
        if (v == null) {
            return;
        }
        TreeItem<T> found = find(view.getRoot(), v);
        if (found != null) {
            for (TreeItem<T> p = found.getParent(); p != null; p = p.getParent()) {
                p.setExpanded(true);
            }
            view.getSelectionModel().select(found);
            view.scrollTo(Math.max(0, view.getRow(found) - 3));
        }
    }

    private TreeItem<T> find(TreeItem<T> at, T v) {
        if (at.isLeaf() && Objects.equals(at.getValue(), v)) {
            return at;
        }
        for (TreeItem<T> c : at.getChildren()) {
            TreeItem<T> f = find(c, v);
            if (f != null) {
                return f;
            }
        }
        return null;
    }

    private void pickSelected() {
        TreeItem<T> item = tree.getSelectionModel().getSelectedItem();
        if (item != null && getSource().isLeaf(item.getValue()) && !unreachable(item)) {
            pick(item.getValue());
        }
    }

    private boolean unreachable(TreeItem<T> item) {
        for (TreeItem<T> p = item; p != null && p.getParent() != null; p = p.getParent()) {
            if (getSource().isDisabled(p.getValue())) {
                return true;
            }
        }
        return false;
    }

    private TreeItem<T> build(T value, boolean disabledAbove) {
        TreeSource<T> s = getSource();
        TreeItem<T> item = new TreeItem<T>(value) {
            @Override
            public boolean isLeaf() {
                return value != getSource().getRoot() && s.isLeaf(value);
            }
        };
        for (T c : s.children(value)) {
            item.getChildren().add(build(c, disabledAbove || s.isDisabled(c)));
        }
        return item;
    }

    // ---- the field

    /** Checks again what the field shows: after something a check reads changed in a way the field cannot see. */
    public void refresh() {
        T v = hasPendingValue ? pendingValue : getValue();
        List<Message> found = new ArrayList<>();
        if (v != null && getSource() != null && pathTo(v) == null) {
            found.add(Message.error(Words.get("field.notAChoice", text(v))));
        }
        support.check(v, found);
        support.show(found, false, isPending(), false);
    }

    /** Nothing to take: a pick is already a commit. Returns false. */
    @Override
    public boolean commit() {
        return false;
    }

    /** Nothing to drop: the field always shows its value. */
    @Override
    public void revert() {
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadTreePicker.class.getResource("lad-tree-picker.css").toExternalForm();
    }

    @Override
    public ObjectProperty<T> valueProperty() {
        return value;
    }

    @Override
    public ReadOnlyBooleanProperty editedProperty() {
        return support.edited.getReadOnlyProperty();
    }

    @Override
    public ReadOnlyBooleanProperty validProperty() {
        return support.valid.getReadOnlyProperty();
    }

    public boolean isValid() {
        return support.valid.get();
    }

    @Override
    public ObservableList<Message> getMessages() {
        return support.messagesView;
    }

    @Override
    public ObservableMap<String, Validator<? super T>> getValidators() {
        return support.validators;
    }

    @Override
    public ObjectProperty<CommitHandler<T>> commitHandlerProperty() {
        return commitHandler;
    }

    @Override
    public BooleanProperty pendingProperty() {
        return pending;
    }

    @Override
    public StringProperty labelProperty() {
        return support.label;
    }

    public String getLabel() {
        return support.label.get();
    }

    public void setLabel(String v) {
        support.label.set(v);
    }

    @Override
    public StringProperty helpProperty() {
        return support.help;
    }

    /** The tree. */
    public ObjectProperty<TreeSource<T>> sourceProperty() {
        return source;
    }

    public TreeSource<T> getSource() {
        return source.get();
    }

    public void setSource(TreeSource<T> v) {
        source.set(v);
    }

    /** The text shown for a value, given the path from the top to its leaf: the leaf's text by default. */
    public ObjectProperty<Function<? super List<T>, String>> displayProperty() {
        return display;
    }

    public Function<? super List<T>, String> getDisplay() {
        return display.get();
    }

    public void setDisplay(Function<? super List<T>, String> v) {
        display.set(v);
    }

    /** What it shows with no value. */
    public StringProperty promptTextProperty() {
        return promptText;
    }

    public String getPromptText() {
        return promptText.get();
    }

    public void setPromptText(String v) {
        promptText.set(v);
    }

    /** Whether it is as wide as the widest text it can show: yes by default. */
    public BooleanProperty fitWidthToChoicesProperty() {
        return fitWidthToChoices;
    }

    public boolean isFitWidthToChoices() {
        return fitWidthToChoices.get();
    }

    public void setFitWidthToChoices(boolean v) {
        fitWidthToChoices.set(v);
    }

    /** A tree with fewer enabled leaves than this opens as a cascading menu; 0 (the default): never. */
    public IntegerProperty cascadeBelowProperty() {
        return cascadeBelow;
    }

    public int getCascadeBelow() {
        return cascadeBelow.get();
    }

    public void setCascadeBelow(int v) {
        cascadeBelow.set(v);
    }

    /** How many recent picks are kept: 5 by default. */
    public IntegerProperty recentLimitProperty() {
        return recentLimit;
    }

    public int getRecentLimit() {
        return recentLimit.get();
    }

    public void setRecentLimit(int v) {
        recentLimit.set(v);
    }

    /** The last picks, the latest first, each once; an app may save and put them back. */
    public ObservableList<T> getRecent() {
        return recent;
    }
}
