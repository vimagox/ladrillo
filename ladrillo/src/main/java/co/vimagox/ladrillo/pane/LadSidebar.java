package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.StateStore;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

/**
 * A side panel that slides open and shut, pushing the content beside it rather than covering it. While it moves, its
 * content keeps its open width and stays against the window's edge, cut by the panel's inner edge, so its text does not
 * rewrap at every frame. Shut, the content is hidden, so Tab cannot reach it.
 *
 * <p>{@link #openProperty() open} is the one source of truth: a {@link LadSidebarToggle}, a shortcut, Escape
 * ({@link #closeOnEscapeProperty() closeOnEscape}) or code change it, and the panel follows. Nothing moves before it is
 * shown, or with {@link #setOpenImmediately(boolean)}; a change while it moves starts from where the edge is.
 * {@link #resizableProperty() Resizable}, a thin handle on the inner edge drags the width between its minimum and
 * maximum. {@link #remember(StateStore, String)} keeps open or shut and the width between runs.
 *
 * <p>Put it in a {@code BorderPane}'s left or right, or at either end of an {@code HBox}. Style class
 * {@code lad-sidebar}, with {@code lad-sidebar-handle}; pseudo-classes {@code :open}, {@code :moving}, {@code :left},
 * {@code :right}.
 */
public class LadSidebar extends Region {

    private static final PseudoClass OPEN = PseudoClass.getPseudoClass("open");
    private static final PseudoClass MOVING = PseudoClass.getPseudoClass("moving");
    private static final PseudoClass LEFT = PseudoClass.getPseudoClass("left");
    private static final PseudoClass RIGHT = PseudoClass.getPseudoClass("right");
    private static final double HANDLE = 6;

    private final ObjectProperty<Node> content = new SimpleObjectProperty<>(this, "content");
    private final ObjectProperty<Side> side = new SimpleObjectProperty<>(this, "side", Side.LEFT);
    private final BooleanProperty open = new SimpleBooleanProperty(this, "open", true);
    private final DoubleProperty openWidth = new SimpleDoubleProperty(this, "openWidth", 240);
    private final BooleanProperty resizable = new SimpleBooleanProperty(this, "resizable");
    private final DoubleProperty minOpenWidth = new SimpleDoubleProperty(this, "minOpenWidth", 160);
    private final DoubleProperty maxOpenWidth = new SimpleDoubleProperty(this, "maxOpenWidth", 480);
    private final BooleanProperty closeOnEscape = new SimpleBooleanProperty(this, "closeOnEscape");
    private final ReadOnlyBooleanWrapper moving = new ReadOnlyBooleanWrapper(this, "moving");
    private final DoubleProperty shown = new SimpleDoubleProperty(this, "shown", 1);
    private final Region handle = new Region();
    private final Rectangle clip = new Rectangle();
    private boolean immediately;

    public LadSidebar() {
        getStyleClass().add("lad-sidebar");
        handle.getStyleClass().add("lad-sidebar-handle");
        handle.setCursor(Cursor.H_RESIZE);
        handle.visibleProperty().bind(resizable.and(open));
        handle.setManaged(false);
        getChildren().add(handle);
        setClip(clip);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        content.addListener((o, was, now) -> {
            if (was != null) {
                getChildren().remove(was);
            }
            if (now != null) {
                getChildren().add(0, now);
                now.setVisible(shown.get() > 0);
            }
        });
        shown.addListener(o -> {
            if (getContent() != null) {
                getContent().setVisible(shown.get() > 0);
            }
            requestLayout();
            if (getParent() != null) {
                getParent().requestLayout();
            }
        });
        openWidth.addListener(o -> requestParentLayout());
        side.addListener(o -> sideChanged());
        sideChanged();
        open.addListener((o, was, now) -> move(now));
        pseudoClassStateChanged(OPEN, true);
        moving.addListener((o, was, now) -> pseudoClassStateChanged(MOVING, now));
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && isCloseOnEscape() && isOpen()) {
                setOpen(false);
                e.consume();
            }
        });
        double[] from = new double[2];
        handle.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            from[0] = e.getScreenX();
            from[1] = getOpenWidth();
            e.consume();
        });
        handle.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            double dx = e.getScreenX() - from[0];
            boolean outward = (getSide() == Side.LEFT)
                    == (getEffectiveNodeOrientation() == javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
            double w = from[1] + (outward ? dx : -dx);
            setOpenWidth(Math.max(getMinOpenWidth(), Math.min(getMaxOpenWidth(), w)));
            e.consume();
        });
    }

    public LadSidebar(Node content) {
        this();
        setContent(content);
    }

    private void sideChanged() {
        pseudoClassStateChanged(LEFT, getSide() != Side.RIGHT);
        pseudoClassStateChanged(RIGHT, getSide() == Side.RIGHT);
        requestLayout();
    }

    private void move(boolean toOpen) {
        pseudoClassStateChanged(OPEN, toOpen);
        double target = toOpen ? 1 : 0;
        if (immediately || !Motion.canAnimate(this)) {
            Motion.stop(this, "size");
            shown.set(target);
            moving.set(false);
            if (!toOpen) {
                moveFocusOut();
            }
            return;
        }
        Timeline t = new Timeline(new KeyFrame(Motion.MEDIUM, new KeyValue(shown, target, Motion.PANEL)));
        t.setOnFinished(e -> {
            shown.set(target);
            moving.set(false);
        });
        moving.set(true);
        if (!toOpen) {
            moveFocusOut();
        }
        Motion.play(this, "size", t);
    }

    private void moveFocusOut() {
        Node focus = getScene() == null ? null : getScene().getFocusOwner();
        for (Node p = focus; p != null; p = p.getParent()) {
            if (p == this) {
                if (getParent() != null) {
                    getParent().requestFocus();
                }
                return;
            }
        }
    }

    /** Opens or shuts it at once, with no motion: for putting back a saved state. */
    public void setOpenImmediately(boolean value) {
        immediately = true;
        try {
            setOpen(value);
            shown.set(value ? 1 : 0);
        } finally {
            immediately = false;
        }
    }

    /**
     * Keeps open or shut and the width in {@code store} under {@code key}, and puts them back now. A store that cannot be
     * read or written is ignored.
     */
    public void remember(StateStore store, String key) {
        String o = store.get(key + ".open");
        String w = store.get(key + ".width");
        if (w != null) {
            try {
                setOpenWidth(Math.max(getMinOpenWidth(), Math.min(getMaxOpenWidth(), Double.parseDouble(w))));
            } catch (NumberFormatException ignored) {
                // a value that does not read is left at the default
            }
        }
        if (o != null) {
            setOpenImmediately(Boolean.parseBoolean(o));
        }
        open.addListener((x, was, now) -> store.put(key + ".open", String.valueOf(now)));
        openWidth.addListener((x, was, now) -> store.put(key + ".width", String.valueOf(now.doubleValue())));
    }

    /** Makes {@code shortcut} open and shut it while {@code scene} is showing. */
    public void installShortcut(Scene scene, KeyCombination shortcut) {
        scene.getAccelerators().put(shortcut, () -> setOpen(!isOpen()));
    }

    @Override
    protected double computePrefWidth(double height) {
        return Math.ceil(getOpenWidth() * shown.get());
    }

    @Override
    protected double computeMinWidth(double height) {
        return computePrefWidth(height);
    }

    @Override
    protected double computeMaxWidth(double height) {
        return computePrefWidth(height);
    }

    @Override
    protected double computePrefHeight(double width) {
        Node c = getContent();
        Insets in = getInsets();
        return in.getTop() + in.getBottom() + (c == null ? 0 : c.prefHeight(getOpenWidth()));
    }

    @Override
    protected double computeMinHeight(double width) {
        return 0;
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        double full = getOpenWidth();
        boolean right = getSide() == Side.RIGHT;
        Node c = getContent();
        if (c != null) {
            // against the outer edge, at its open width: the inner edge cuts it as the panel moves
            layoutInArea(c, right ? w - full : 0, 0, full, h, 0, Insets.EMPTY, true, true, HPos.LEFT, VPos.TOP);
        }
        handle.resizeRelocate(right ? 0 : w - HANDLE, 0, HANDLE, h);
        handle.toFront();
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSidebar.class.getResource("lad-sidebar.css").toExternalForm();
    }

    /** What the panel holds. */
    public ObjectProperty<Node> contentProperty() {
        return content;
    }

    public Node getContent() {
        return content.get();
    }

    public void setContent(Node value) {
        content.set(value);
    }

    /** Which edge it is against: {@link Side#LEFT} (the default) or {@link Side#RIGHT}. */
    public ObjectProperty<Side> sideProperty() {
        return side;
    }

    public Side getSide() {
        return side.get();
    }

    public void setSide(Side value) {
        side.set(value);
    }

    /** Whether it is open: the one source of truth. Open by default. */
    public BooleanProperty openProperty() {
        return open;
    }

    public boolean isOpen() {
        return open.get();
    }

    public void setOpen(boolean value) {
        open.set(value);
    }

    /** Its width when open: 240 by default. */
    public DoubleProperty openWidthProperty() {
        return openWidth;
    }

    public double getOpenWidth() {
        return openWidth.get();
    }

    public void setOpenWidth(double value) {
        openWidth.set(value);
    }

    /** Whether its width can be dragged: no by default. */
    public BooleanProperty resizableProperty() {
        return resizable;
    }

    public void setResizable(boolean value) {
        resizable.set(value);
    }

    public DoubleProperty minOpenWidthProperty() {
        return minOpenWidth;
    }

    public double getMinOpenWidth() {
        return minOpenWidth.get();
    }

    public void setMinOpenWidth(double value) {
        minOpenWidth.set(value);
    }

    public DoubleProperty maxOpenWidthProperty() {
        return maxOpenWidth;
    }

    public double getMaxOpenWidth() {
        return maxOpenWidth.get();
    }

    public void setMaxOpenWidth(double value) {
        maxOpenWidth.set(value);
    }

    /** Whether Escape shuts it while the focus is inside: no by default. */
    public BooleanProperty closeOnEscapeProperty() {
        return closeOnEscape;
    }

    public boolean isCloseOnEscape() {
        return closeOnEscape.get();
    }

    public void setCloseOnEscape(boolean value) {
        closeOnEscape.set(value);
    }

    /** Whether it is moving. */
    public ReadOnlyBooleanProperty movingProperty() {
        return moving.getReadOnlyProperty();
    }

    public boolean isMoving() {
        return moving.get();
    }
}
