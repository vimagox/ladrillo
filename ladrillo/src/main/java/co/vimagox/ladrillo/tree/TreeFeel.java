package co.vimagox.ladrillo.tree;

import co.vimagox.ladrillo.Motion;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.event.EventTarget;
import javafx.scene.Node;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.util.Callback;

/**
 * How a {@link TreeView} is clicked, walked and opened, attached to any tree with {@link #install(TreeView)}.
 *
 * <p>{@link #rowClickTogglesProperty() rowClickToggles} (on): a plain click anywhere on a section's row opens or shuts
 * it, not only on its arrow; a click with Shift, Ctrl or Cmd only selects, a click that became a drag does nothing, and a
 * double click does not open and shut again. The arrow is a chevron that turns as the section opens, through
 * {@link Motion}.
 *
 * <p>{@link #navigationProperty() navigation} (off): the page and the focus are two things. The {@link #pageProperty()
 * page} is the leaf last chosen (a click, Enter or Space); the arrow keys move only the focus, so walking the tree loads
 * nothing on the way. Up and Down, Home and End move the focus; a letter goes to the next row starting with it; Right
 * opens a section or goes into it, Left shuts it or goes to the parent; Enter and Space open or shut a section and choose
 * a page. Shutting the section that holds the page keeps the page (the section is marked {@code holds-page});
 * {@link #revealPage()} opens the way to it, scrolls to it and focuses it.
 *
 * <p>Rows get the style classes {@code section-row}, {@code page-row} and {@code holds-page}; the tree gets
 * {@code lad-tree}, and its stylesheet. Add {@code dense} for shorter rows. The app's cell factory is kept: set it before
 * installing, as the feel wraps it.
 *
 * @param <T> the tree's items
 */
public final class TreeFeel<T> {

    /** The stylesheet installed on the tree. */
    public static final String STYLESHEET = TreeFeel.class.getResource("lad-tree.css").toExternalForm();
    private static final String KEY = "ladrillo.treeFeel";

    private final TreeView<T> tree;
    private final BooleanProperty rowClickToggles = new SimpleBooleanProperty(this, "rowClickToggles", true);
    private final BooleanProperty navigation = new SimpleBooleanProperty(this, "navigation");
    private final ReadOnlyObjectWrapper<TreeItem<T>> page = new ReadOnlyObjectWrapper<>(this, "page");
    private final ReadOnlyBooleanWrapper pageHidden = new ReadOnlyBooleanWrapper(this, "pageHidden");
    private boolean settingSelection;

    private TreeFeel(TreeView<T> tree) {
        this.tree = tree;
    }

    /** Attaches the feel to {@code tree}, once; returns it. */
    @SuppressWarnings("unchecked")
    public static <T> TreeFeel<T> install(TreeView<T> tree) {
        Object had = tree.getProperties().get(KEY);
        if (had instanceof TreeFeel) {
            return (TreeFeel<T>) had;
        }
        TreeFeel<T> feel = new TreeFeel<>(tree);
        tree.getProperties().put(KEY, feel);
        feel.attach();
        return feel;
    }

    private void attach() {
        if (!tree.getStyleClass().contains("lad-tree")) {
            tree.getStyleClass().add("lad-tree");
        }
        if (!tree.getStylesheets().contains(STYLESHEET)) {
            tree.getStylesheets().add(STYLESHEET);
        }
        Callback<TreeView<T>, TreeCell<T>> own = tree.getCellFactory();
        tree.setCellFactory(t -> decorate(own == null ? plainCell() : own.call(t)));
        tree.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            TreeCell<T> cell = cellOf(e.getTarget());
            if (rowClickToggles.get() && cell != null && isSection(cell.getTreeItem()) && e.getClickCount() > 1
                    && !onArrow(e, cell) && !modified(e)) {
                e.consume();     // the first click opened or shut it: a double click must not undo that
            }
        });
        tree.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            TreeCell<T> cell = cellOf(e.getTarget());
            if (cell == null || cell.isEmpty() || e.getButton() != MouseButton.PRIMARY || !e.isStillSincePress()
                    || modified(e) || e.getClickCount() != 1 || onArrow(e, cell)) {
                return;
            }
            TreeItem<T> item = cell.getTreeItem();
            if (isSection(item) && rowClickToggles.get()) {
                item.setExpanded(!item.isExpanded());
            } else if (navigation.get() && item != null && item.isLeaf()) {
                choose(item);
            }
        });
        tree.addEventFilter(KeyEvent.KEY_PRESSED, this::key);
        tree.addEventFilter(KeyEvent.KEY_TYPED, this::typed);
        tree.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
            if (!navigation.get() || settingSelection) {
                return;
            }
            if (page.get() != null && now != page.get()) {
                // a plain tree selects the section it shut: put the page back, after this change is over
                Platform.runLater(this::selectPage);
            }
        });
        tree.expandedItemCountProperty().addListener(o -> updatePageHidden());
        page.addListener(o -> {
            updatePageHidden();
            tree.refresh();
        });
    }

    private static boolean modified(MouseEvent e) {
        return e.isShiftDown() || e.isControlDown() || e.isMetaDown() || e.isShortcutDown();
    }

    private TreeCell<T> plainCell() {
        return new TreeCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
                setGraphic(empty || getTreeItem() == null ? null : getTreeItem().getGraphic());
            }
        };
    }

    private TreeCell<T> decorate(TreeCell<T> cell) {
        ChangeListener<Boolean> turn = (o, was, now) -> turn(cell, now, true);
        cell.treeItemProperty().addListener((o, was, now) -> {
            if (was != null) {
                was.expandedProperty().removeListener(turn);
            }
            if (now != null) {
                now.expandedProperty().addListener(turn);
            }
            mark(cell);
            turn(cell, now != null && now.isExpanded(), false);
        });
        cell.emptyProperty().addListener(o -> mark(cell));
        cell.indexProperty().addListener(o -> mark(cell));
        cell.skinProperty().addListener(o -> turn(cell, cell.getTreeItem() != null && cell.getTreeItem().isExpanded(),
                false));
        return cell;
    }

    private void turn(TreeCell<T> cell, boolean open, boolean animate) {
        Node disclosure = cell.getDisclosureNode();
        Node arrow = disclosure == null ? null : disclosure.lookup(".arrow");
        if (arrow == null) {
            return;
        }
        if (animate) {
            Motion.turn(arrow, open ? 90 : 0);
        } else {
            Motion.stop(arrow, "rotate");
            arrow.setRotate(open ? 90 : 0);
        }
    }

    private void mark(TreeCell<T> cell) {
        TreeItem<T> item = cell.isEmpty() ? null : cell.getTreeItem();
        set(cell, "section-row", isSection(item));
        set(cell, "page-row", item != null && item == page.get());
        set(cell, "holds-page", item != null && !item.isExpanded() && holdsPage(item));
    }

    private static void set(Node n, String styleClass, boolean on) {
        if (on && !n.getStyleClass().contains(styleClass)) {
            n.getStyleClass().add(styleClass);
        } else if (!on) {
            n.getStyleClass().remove(styleClass);
        }
    }

    private boolean holdsPage(TreeItem<T> section) {
        for (TreeItem<T> p = page.get() == null ? null : page.get().getParent(); p != null; p = p.getParent()) {
            if (p == section) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSection(TreeItem<?> item) {
        return item != null && !item.isLeaf();
    }

    @SuppressWarnings("unchecked")
    private TreeCell<T> cellOf(EventTarget target) {
        for (Node n = target instanceof Node ? (Node) target : null; n != null && n != tree; n = n.getParent()) {
            if (n instanceof TreeCell) {
                return (TreeCell<T>) n;
            }
        }
        return null;
    }

    /** Whether the click is on the arrow, judged by where it is, as the tree itself judges. */
    private static boolean onArrow(MouseEvent e, TreeCell<?> cell) {
        Node disclosure = cell.getDisclosureNode();
        if (disclosure == null || !disclosure.isVisible() || disclosure.getParent() == null) {
            return false;
        }
        javafx.geometry.Point2D p = cell.sceneToLocal(e.getSceneX(), e.getSceneY());
        javafx.geometry.Bounds b = cell.sceneToLocal(disclosure.localToScene(disclosure.getLayoutBounds()));
        return p != null && b != null && p.getX() <= b.getMaxX();
    }

    // ---- navigation

    private void key(KeyEvent e) {
        if (!navigation.get() || e.isShortcutDown() || e.isAltDown()) {
            return;
        }
        int at = tree.getFocusModel().getFocusedIndex();
        TreeItem<T> item = at < 0 ? null : tree.getTreeItem(at);
        int last = tree.getExpandedItemCount() - 1;
        boolean rtl = tree.getEffectiveNodeOrientation() == javafx.geometry.NodeOrientation.RIGHT_TO_LEFT;
        KeyCode code = e.getCode();
        if (rtl && code == KeyCode.LEFT) {
            code = KeyCode.RIGHT;
        } else if (rtl && code == KeyCode.RIGHT) {
            code = KeyCode.LEFT;
        }
        switch (code) {
            case UP:
                focus(Math.max(0, at - 1));
                break;
            case DOWN:
                focus(Math.min(last, at + 1));
                break;
            case HOME:
                focus(0);
                break;
            case END:
                focus(last);
                break;
            case RIGHT:
                if (isSection(item) && !item.isExpanded()) {
                    item.setExpanded(true);
                } else if (isSection(item) && !item.getChildren().isEmpty()) {
                    focus(at + 1);
                }
                break;
            case LEFT:
                if (isSection(item) && item.isExpanded()) {
                    item.setExpanded(false);
                } else if (item != null && item.getParent() != null
                        && (item.getParent() != tree.getRoot() || tree.isShowRoot())) {
                    focus(tree.getRow(item.getParent()));
                }
                break;
            case ENTER:
            case SPACE:
                if (isSection(item)) {
                    item.setExpanded(!item.isExpanded());
                } else if (item != null) {
                    choose(item);
                }
                break;
            default:
                return;
        }
        e.consume();
    }

    private void typed(KeyEvent e) {
        if (!navigation.get() || e.getCharacter().isEmpty() || e.isShortcutDown()
                || !Character.isLetterOrDigit(e.getCharacter().charAt(0))) {
            return;
        }
        String c = e.getCharacter().toLowerCase();
        int count = tree.getExpandedItemCount();
        int at = tree.getFocusModel().getFocusedIndex();
        for (int i = 1; i <= count; i++) {
            int row = (at + i) % count;
            TreeItem<T> item = tree.getTreeItem(row);
            if (item != null && item.getValue() != null && item.getValue().toString().toLowerCase().startsWith(c)) {
                focus(row);
                break;
            }
        }
        e.consume();
    }

    /** Moves the focus ring to {@code row}, scrolling only as far as needed. */
    private void focus(int row) {
        if (row < 0) {
            return;
        }
        tree.getFocusModel().focus(row);
        scrollToShow(row);
    }

    private void scrollToShow(int row) {
        // a row already in view does not scroll; one outside it is brought to the nearer edge
        javafx.scene.control.IndexedCell<?> first = null;
        javafx.scene.control.IndexedCell<?> lastCell = null;
        for (Node n : tree.lookupAll(".tree-cell")) {
            if (n instanceof TreeCell && n.isVisible() && !((TreeCell<?>) n).isEmpty()) {
                javafx.geometry.Bounds b = tree.sceneToLocal(n.localToScene(n.getLayoutBounds()));
                if (b.getMinY() >= -0.5 && b.getMaxY() <= tree.getHeight() + 0.5) {
                    TreeCell<?> c = (TreeCell<?>) n;
                    if (first == null || c.getIndex() < first.getIndex()) {
                        first = c;
                    }
                    if (lastCell == null || c.getIndex() > lastCell.getIndex()) {
                        lastCell = c;
                    }
                }
            }
        }
        if (first != null && row >= first.getIndex() && row <= lastCell.getIndex()) {
            return;
        }
        if (first != null && row > lastCell.getIndex()) {
            tree.scrollTo(Math.max(0, row - (lastCell.getIndex() - first.getIndex())));
        } else {
            tree.scrollTo(row);
        }
    }

    /** Makes {@code item} the page: selects it, and remembers it as the page. */
    public void choose(TreeItem<T> item) {
        page.set(item);
        selectPage();
    }

    private void selectPage() {
        settingSelection = true;
        try {
            TreeItem<T> p = page.get();
            if (p == null || !isShown(p)) {
                tree.getSelectionModel().clearSelection();
            } else {
                tree.getSelectionModel().select(p);
            }
        } finally {
            settingSelection = false;
        }
        tree.refresh();
    }

    private boolean isShown(TreeItem<T> item) {
        for (TreeItem<T> p = item.getParent(); p != null; p = p.getParent()) {
            if (!p.isExpanded()) {
                return false;
            }
        }
        return true;
    }

    private void updatePageHidden() {
        pageHidden.set(page.get() != null && !isShown(page.get()));
        if (navigation.get() && page.get() != null && isShown(page.get())
                && tree.getSelectionModel().getSelectedItem() != page.get()) {
            Platform.runLater(this::selectPage);
        }
    }

    /** Opens the sections on the way to the page, scrolls to it and puts the focus on it. */
    public void revealPage() {
        TreeItem<T> p = page.get();
        if (p == null) {
            return;
        }
        expandTo(p);
        selectPage();
        int row = tree.getRow(p);
        focus(row);
        tree.requestFocus();
    }

    // ---- opening

    /** Opens {@code item} and every section under it. */
    public static void expandAll(TreeItem<?> item) {
        if (item == null || item.isLeaf()) {
            return;
        }
        item.setExpanded(true);
        for (TreeItem<?> c : item.getChildren()) {
            expandAll(c);
        }
    }

    /** Shuts {@code item} and every section under it. */
    public static void collapseAll(TreeItem<?> item) {
        if (item == null || item.isLeaf()) {
            return;
        }
        for (TreeItem<?> c : item.getChildren()) {
            collapseAll(c);
        }
        item.setExpanded(false);
    }

    /** Opens the sections on the way to {@code item}. */
    public static void expandTo(TreeItem<?> item) {
        for (TreeItem<?> p = item == null ? null : item.getParent(); p != null; p = p.getParent()) {
            p.setExpanded(true);
        }
    }

    // ---- properties

    /** Whether a plain click on a section's row opens or shuts it: yes by default. */
    public BooleanProperty rowClickTogglesProperty() {
        return rowClickToggles;
    }

    public void setRowClickToggles(boolean value) {
        rowClickToggles.set(value);
    }

    /** Whether the page and the focus are two things, the arrow keys moving only the focus: no by default. */
    public BooleanProperty navigationProperty() {
        return navigation;
    }

    public boolean isNavigation() {
        return navigation.get();
    }

    public void setNavigation(boolean value) {
        navigation.set(value);
    }

    /** The leaf last chosen, in navigation mode. */
    public ReadOnlyObjectProperty<TreeItem<T>> pageProperty() {
        return page.getReadOnlyProperty();
    }

    public TreeItem<T> getPage() {
        return page.get();
    }

    /** Whether the page is inside a shut section. */
    public ReadOnlyBooleanProperty pageHiddenProperty() {
        return pageHidden.getReadOnlyProperty();
    }

    public boolean isPageHidden() {
        return pageHidden.get();
    }

    /** The tree it is attached to. */
    public TreeView<T> getTree() {
        return tree;
    }
}
