package co.vimagox.ladrillo.pane;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.VPos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;

import java.util.ArrayList;
import java.util.List;

/**
 * Cards in as many columns as the width allows: each column at least {@link #minColumnWidthProperty() minColumnWidth}
 * wide, every column the same width, stretched so the row has no ragged gap at its end. Each row is as tall as its
 * tallest card ({@link #uniformRowsProperty() uniformRows}: every row as tall as the tallest of all), and its cards are
 * that tall, so a card's footer sits at the same height across the row.
 *
 * <p>With a {@link #selectionModeProperty() selection mode}, a click or Space chooses a card, the arrow keys move between
 * cards by row and column, Home and End go to the first and the last; the cards become focusable, and the chosen ones
 * get {@code :selected}. Children that are not managed are skipped.
 *
 * <p>Style class {@code lad-card-grid}; any node may be a card, {@link LadCard} lines its parts up.
 */
public class LadCardGrid extends Region {

    /** How many cards can be chosen. */
    public enum SelectionMode {
        NONE, SINGLE, MULTIPLE
    }

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private static final PseudoClass SELECTABLE = PseudoClass.getPseudoClass("selectable");

    private final DoubleProperty minColumnWidth = new SimpleDoubleProperty(this, "minColumnWidth", 200);
    private final IntegerProperty maxColumns = new SimpleIntegerProperty(this, "maxColumns", 0);
    private final DoubleProperty hgap = new SimpleDoubleProperty(this, "hgap", 12);
    private final DoubleProperty vgap = new SimpleDoubleProperty(this, "vgap", 12);
    private final BooleanProperty uniformRows = new SimpleBooleanProperty(this, "uniformRows");
    private final ObjectProperty<SelectionMode> selectionMode = new SimpleObjectProperty<>(this, "selectionMode",
            SelectionMode.NONE);
    private final ObservableList<Node> selected = FXCollections.observableArrayList();
    private final ReadOnlyObjectWrapper<Node> selectedCard = new ReadOnlyObjectWrapper<>(this, "selectedCard");
    private int columns = 1;

    public LadCardGrid() {
        getStyleClass().add("lad-card-grid");
        setAccessibleRole(AccessibleRole.LIST_VIEW);
        for (javafx.beans.Observable o : new javafx.beans.Observable[]{minColumnWidth, maxColumns, hgap, vgap,
                uniformRows}) {
            o.addListener(x -> requestLayout());
        }
        getChildren().addListener((ListChangeListener<Node>) c -> {
            while (c.next()) {
                for (Node gone : c.getRemoved()) {
                    selected.remove(gone);
                }
                for (Node card : c.getAddedSubList()) {
                    prepare(card);
                }
            }
        });
        selected.addListener((ListChangeListener<Node>) c -> {
            for (Node n : getChildren()) {
                n.pseudoClassStateChanged(SELECTED, selected.contains(n));
            }
            selectedCard.set(selected.isEmpty() ? null : selected.get(selected.size() - 1));
        });
        selectionMode.addListener((o, was, now) -> {
            if (now == SelectionMode.NONE) {
                selected.clear();
            } else if (now == SelectionMode.SINGLE && selected.size() > 1) {
                selected.setAll(selected.get(selected.size() - 1));
            }
            getChildren().forEach(this::prepare);
        });
        addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            Node card = cardOf(e.getTarget());
            if (card != null && getSelectionMode() != SelectionMode.NONE && e.isStillSincePress()) {
                choose(card, e.isShortcutDown());
            }
        });
        addEventHandler(KeyEvent.KEY_PRESSED, this::key);
    }

    public LadCardGrid(Node... cards) {
        this();
        getChildren().addAll(cards);
    }

    private void prepare(Node card) {
        boolean on = getSelectionMode() != SelectionMode.NONE;
        card.setFocusTraversable(on);
        card.pseudoClassStateChanged(SELECTABLE, on);
        if (card.getAccessibleRole() == AccessibleRole.NODE || card.getAccessibleRole() == AccessibleRole.PARENT) {
            card.setAccessibleRole(AccessibleRole.LIST_ITEM);
        }
    }

    private Node cardOf(Object target) {
        for (Node n = target instanceof Node ? (Node) target : null; n != null; n = n.getParent()) {
            if (n.getParent() == this) {
                return n;
            }
        }
        return null;
    }

    /** Chooses {@code card}; with {@code add} in multiple mode it is added to the choice, or taken out if chosen. */
    public void choose(Node card, boolean add) {
        if (getSelectionMode() == SelectionMode.NONE || !getChildren().contains(card)) {
            return;
        }
        if (getSelectionMode() == SelectionMode.MULTIPLE && add) {
            if (!selected.remove(card)) {
                selected.add(card);
            }
        } else {
            selected.setAll(card);
        }
    }

    private void key(KeyEvent e) {
        List<Node> cards = cards();
        Node focus = cardOf(getScene() == null ? null : getScene().getFocusOwner());
        int at = cards.indexOf(focus);
        if (at < 0 || getSelectionMode() == SelectionMode.NONE) {
            return;
        }
        int to = at;
        boolean rtl = getEffectiveNodeOrientation() == javafx.geometry.NodeOrientation.RIGHT_TO_LEFT;
        switch (e.getCode()) {
            case SPACE:
            case ENTER:
                choose(focus, e.isShortcutDown());
                e.consume();
                return;
            case LEFT:
                to = at + (rtl ? 1 : -1);
                break;
            case RIGHT:
                to = at + (rtl ? -1 : 1);
                break;
            case UP:
                to = at - columns;
                break;
            case DOWN:
                to = at + columns < cards.size() ? at + columns
                        : at / columns < (cards.size() - 1) / columns ? cards.size() - 1 : at;
                break;
            case HOME:
                to = 0;
                break;
            case END:
                to = cards.size() - 1;
                break;
            default:
                return;
        }
        if (to >= 0 && to < cards.size()) {
            cards.get(to).requestFocus();
        }
        e.consume();
    }

    private List<Node> cards() {
        List<Node> out = new ArrayList<>();
        for (Node n : getChildren()) {
            if (n.isManaged()) {
                out.add(n);
            }
        }
        return out;
    }

    /** How many columns fit in {@code width}. */
    public int columnsFor(double width) {
        Insets in = getInsets();
        double room = width - in.getLeft() - in.getRight();
        int n = (int) Math.floor((room + getHgap()) / (getMinColumnWidth() + getHgap()));
        n = Math.max(1, n);
        if (getMaxColumns() > 0) {
            n = Math.min(n, getMaxColumns());
        }
        return n;
    }

    private double columnWidth(double width, int cols) {
        Insets in = getInsets();
        double room = width - in.getLeft() - in.getRight();
        return Math.max(0, (room - getHgap() * (cols - 1)) / cols);
    }

    private double[] rowHeights(List<Node> cards, int cols, double colWidth) {
        int rows = (cards.size() + cols - 1) / cols;
        double[] h = new double[rows];
        double tallest = 0;
        for (int i = 0; i < cards.size(); i++) {
            double ph = cards.get(i).prefHeight(colWidth);
            h[i / cols] = Math.max(h[i / cols], ph);
            tallest = Math.max(tallest, ph);
        }
        if (isUniformRows()) {
            java.util.Arrays.fill(h, tallest);
        }
        return h;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computeMinWidth(double height) {
        Insets in = getInsets();
        return in.getLeft() + in.getRight() + getMinColumnWidth();
    }

    @Override
    protected double computePrefWidth(double height) {
        Insets in = getInsets();
        int n = Math.max(1, cards().size());
        int cols = getMaxColumns() > 0 ? Math.min(n, getMaxColumns()) : Math.min(n, 3);
        return in.getLeft() + in.getRight() + cols * getMinColumnWidth() + (cols - 1) * getHgap();
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets in = getInsets();
        double w = width < 0 ? prefWidth(-1) : width;
        List<Node> cards = cards();
        if (cards.isEmpty()) {
            return in.getTop() + in.getBottom();
        }
        int cols = columnsFor(w);
        double[] rows = rowHeights(cards, cols, columnWidth(w, cols));
        double total = 0;
        for (double r : rows) {
            total += r;
        }
        return in.getTop() + in.getBottom() + total + getVgap() * (rows.length - 1);
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        Insets in = getInsets();
        List<Node> cards = cards();
        columns = columnsFor(getWidth());
        double cw = columnWidth(getWidth(), columns);
        double[] rows = rowHeights(cards, columns, cw);
        double y = in.getTop();
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < columns; c++) {
                int i = r * columns + c;
                if (i >= cards.size()) {
                    break;
                }
                double x = in.getLeft() + c * (cw + getHgap());
                layoutInArea(cards.get(i), x, y, cw, rows[r], 0, Insets.EMPTY, true, true, HPos.LEFT, VPos.TOP);
            }
            y += rows[r] + getVgap();
        }
    }

    /** The cards, in reading order. */
    @Override
    public ObservableList<Node> getChildren() {
        return super.getChildren();
    }

    /** The columns laid out now. */
    public int getColumns() {
        return columns;
    }

    /** The narrowest a column may be: 200 by default. */
    public DoubleProperty minColumnWidthProperty() {
        return minColumnWidth;
    }

    public double getMinColumnWidth() {
        return minColumnWidth.get();
    }

    public void setMinColumnWidth(double value) {
        minColumnWidth.set(value);
    }

    /** The most columns; 0 (the default) for as many as fit. */
    public IntegerProperty maxColumnsProperty() {
        return maxColumns;
    }

    public int getMaxColumns() {
        return maxColumns.get();
    }

    public void setMaxColumns(int value) {
        maxColumns.set(value);
    }

    public DoubleProperty hgapProperty() {
        return hgap;
    }

    public double getHgap() {
        return hgap.get();
    }

    public void setHgap(double value) {
        hgap.set(value);
    }

    public DoubleProperty vgapProperty() {
        return vgap;
    }

    public double getVgap() {
        return vgap.get();
    }

    public void setVgap(double value) {
        vgap.set(value);
    }

    /** Whether every row is as tall as the tallest card of all: no by default, each row as its tallest. */
    public BooleanProperty uniformRowsProperty() {
        return uniformRows;
    }

    public boolean isUniformRows() {
        return uniformRows.get();
    }

    public void setUniformRows(boolean value) {
        uniformRows.set(value);
    }

    /** How many cards can be chosen: none by default. */
    public ObjectProperty<SelectionMode> selectionModeProperty() {
        return selectionMode;
    }

    public SelectionMode getSelectionMode() {
        return selectionMode.get();
    }

    public void setSelectionMode(SelectionMode value) {
        selectionMode.set(value);
    }

    /** The chosen cards, in the order chosen. */
    public ObservableList<Node> getSelected() {
        return selected;
    }

    /** The card chosen last, or {@code null}. */
    public ReadOnlyObjectProperty<Node> selectedCardProperty() {
        return selectedCard.getReadOnlyProperty();
    }

    public Node getSelectedCard() {
        return selectedCard.get();
    }
}
