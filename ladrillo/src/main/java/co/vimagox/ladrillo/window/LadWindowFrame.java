package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.Motion;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.CssMetaData;
import javafx.css.PseudoClass;
import javafx.css.Styleable;
import javafx.css.StyleableDoubleProperty;
import javafx.css.StyleableProperty;
import javafx.css.StyleConverter;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A window without the system's title bar that looks like a card: rounded corners, a thin border and a soft shadow. The
 * frame is the scene's root and holds the content.
 *
 * <p>{@link #install(Stage, Parent)} sets the stage's style (transparent where the platform supports it, undecorated
 * where it does not), makes the scene, and returns the frame; call it before the stage shows. Where transparent windows
 * are not supported the frame draws a square card with a border and no margin ({@code :unsupported}), so the app has one
 * code path. The content is clipped to the rounded card; the border is drawn above it, so a header that fills the top
 * cannot paint over the edge. The margin for the shadow is the frame's padding, from CSS, so a theme with a larger
 * shadow gets a larger margin.
 *
 * <p>{@link #getMoveHandles() Move handles} are the nodes the person drags to move the window (a header); a double click
 * on one maximizes or restores it, when the stage can be resized. A resizable stage is resized by its card's edges.
 * Maximized, the frame draws no margin, no radius and no shadow. The window fades in when shown, through {@link Motion}.
 *
 * <p>Style class {@code lad-window-frame}, with {@code surface} (the fill and the shadow) and {@code edge} (the border);
 * {@code -lad-window-radius} for the corners; pseudo-classes {@code :maximized}, {@code :window-focused} and
 * {@code :unsupported}.
 */
public class LadWindowFrame extends Region {

    private static final PseudoClass MAXIMIZED = PseudoClass.getPseudoClass("maximized");
    private static final PseudoClass WINDOW_FOCUSED = PseudoClass.getPseudoClass("window-focused");
    private static final PseudoClass UNSUPPORTED = PseudoClass.getPseudoClass("unsupported");
    private static final double GRIP = 6;

    private static final CssMetaData<LadWindowFrame, Number> RADIUS = new CssMetaData<LadWindowFrame, Number>(
            "-lad-window-radius", StyleConverter.getSizeConverter(), 10.0) {
        @Override
        public boolean isSettable(LadWindowFrame f) {
            return !f.radius.isBound();
        }

        @Override
        @SuppressWarnings("unchecked")
        public StyleableProperty<Number> getStyleableProperty(LadWindowFrame f) {
            return (StyleableProperty<Number>) f.radius;
        }
    };
    private static final List<CssMetaData<? extends Styleable, ?>> CSS;

    static {
        List<CssMetaData<? extends Styleable, ?>> all = new ArrayList<>(Region.getClassCssMetaData());
        all.add(RADIUS);
        CSS = Collections.unmodifiableList(all);
    }

    private final DoubleProperty radius = new StyleableDoubleProperty(10) {
        @Override
        public Object getBean() {
            return LadWindowFrame.this;
        }

        @Override
        public String getName() {
            return "radius";
        }

        @Override
        public CssMetaData<LadWindowFrame, Number> getCssMetaData() {
            return RADIUS;
        }

        @Override
        protected void invalidated() {
            shape();
        }
    };

    private final Region surface = new Region();
    private final StackPane card = new StackPane();
    private final Region edge = new Region();
    private final Rectangle clip = new Rectangle();
    private final ObservableList<Node> moveHandles = FXCollections.observableArrayList();
    private final BooleanProperty supported = new SimpleBooleanProperty(this, "supported", true);
    private Stage stage;
    private Cursor grip = Cursor.DEFAULT;
    private double[] pressed;

    public LadWindowFrame(Parent content) {
        getStyleClass().add("lad-window-frame");
        surface.getStyleClass().add("surface");
        edge.getStyleClass().add("edge");
        edge.setMouseTransparent(true);
        card.getStyleClass().add("card");
        card.getChildren().add(content);
        card.setClip(clip);
        getChildren().addAll(surface, card, edge);
        supported.addListener((o, was, now) -> pseudoClassStateChanged(UNSUPPORTED, !now));
        moveHandles.addListener((javafx.collections.ListChangeListener<Node>) c -> {
            while (c.next()) {
                c.getAddedSubList().forEach(this::moveBy);
            }
        });
        addEventFilter(MouseEvent.MOUSE_MOVED, e -> grip = gripAt(e.getX(), e.getY()));
        addEventFilter(MouseEvent.MOUSE_MOVED, e -> setCursor(grip));
        addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (grip != Cursor.DEFAULT && stage != null) {
                pressed = new double[]{e.getScreenX(), e.getScreenY(), stage.getX(), stage.getY(), stage.getWidth(),
                        stage.getHeight()};
                e.consume();
            }
        });
        addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            if (pressed != null) {
                resizeBy(e.getScreenX() - pressed[0], e.getScreenY() - pressed[1]);
                e.consume();
            }
        });
        addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            if (pressed != null) {
                pressed = null;
                e.consume();
            }
        });
        shape();
    }

    /**
     * Makes {@code stage} a frameless window holding {@code content}: the stage's style, a scene with a transparent fill,
     * and a size from the content plus the margins. Call it before the stage shows. Returns the frame.
     */
    public static LadWindowFrame install(Stage stage, Parent content) {
        boolean transparent = Platform.isSupported(ConditionalFeature.TRANSPARENT_WINDOW);
        stage.initStyle(transparent ? StageStyle.TRANSPARENT : StageStyle.UNDECORATED);
        LadWindowFrame frame = new LadWindowFrame(content);
        frame.supported.set(transparent);
        Scene scene = new Scene(frame);
        scene.setFill(transparent ? Color.TRANSPARENT : null);
        stage.setScene(scene);
        frame.attach(stage);
        return frame;
    }

    private void attach(Stage s) {
        stage = s;
        s.maximizedProperty().addListener((o, was, now) -> pseudoClassStateChanged(MAXIMIZED, now));
        s.focusedProperty().addListener((o, was, now) -> pseudoClassStateChanged(WINDOW_FOCUSED, now));
        s.addEventHandler(javafx.stage.WindowEvent.WINDOW_SHOWING, e -> {
            if (Motion.isEnabled()) {
                s.setOpacity(0);
            }
        });
        s.addEventHandler(javafx.stage.WindowEvent.WINDOW_SHOWN, e -> {
            if (Motion.isEnabled()) {
                new Timeline(new KeyFrame(Motion.SHORT, new KeyValue(s.opacityProperty(), 1, Motion.EASE_OUT))).play();
            } else {
                s.setOpacity(1);
            }
        });
    }

    private void moveBy(Node handle) {
        double[] from = new double[4];
        handle.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (stage != null && e.getButton() == MouseButton.PRIMARY) {
                from[0] = e.getScreenX();
                from[1] = e.getScreenY();
                from[2] = stage.getX();
                from[3] = stage.getY();
            }
        });
        handle.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (stage != null && !stage.isMaximized() && moveHandles.contains(handle)) {
                stage.setX(from[2] + e.getScreenX() - from[0]);
                stage.setY(from[3] + e.getScreenY() - from[1]);
            }
        });
        handle.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (stage != null && stage.isResizable() && e.getClickCount() == 2 && moveHandles.contains(handle)) {
                stage.setMaximized(!stage.isMaximized());
            }
        });
    }

    /** Which edge or corner of the card is at {@code (x, y)}, as a resize cursor; the default cursor for none. */
    private Cursor gripAt(double x, double y) {
        if (stage == null || !stage.isResizable() || stage.isMaximized()) {
            return Cursor.DEFAULT;
        }
        Bounds c = card.getBoundsInParent();
        boolean w = Math.abs(x - c.getMinX()) < GRIP;
        boolean e = Math.abs(x - c.getMaxX()) < GRIP;
        boolean n = Math.abs(y - c.getMinY()) < GRIP;
        boolean s = Math.abs(y - c.getMaxY()) < GRIP;
        if (n && w) {
            return Cursor.NW_RESIZE;
        } else if (n && e) {
            return Cursor.NE_RESIZE;
        } else if (s && w) {
            return Cursor.SW_RESIZE;
        } else if (s && e) {
            return Cursor.SE_RESIZE;
        } else if (w) {
            return Cursor.W_RESIZE;
        } else if (e) {
            return Cursor.E_RESIZE;
        } else if (n) {
            return Cursor.N_RESIZE;
        } else if (s) {
            return Cursor.S_RESIZE;
        }
        return Cursor.DEFAULT;
    }

    private void resizeBy(double dx, double dy) {
        double x = pressed[2];
        double y = pressed[3];
        double w = pressed[4];
        double h = pressed[5];
        double minW = Math.max(stage.getMinWidth(), 2 * GRIP + getInsets().getLeft() + getInsets().getRight());
        double minH = Math.max(stage.getMinHeight(), 2 * GRIP + getInsets().getTop() + getInsets().getBottom());
        if (grip == Cursor.E_RESIZE || grip == Cursor.NE_RESIZE || grip == Cursor.SE_RESIZE) {
            w = Math.max(minW, w + dx);
        }
        if (grip == Cursor.S_RESIZE || grip == Cursor.SW_RESIZE || grip == Cursor.SE_RESIZE) {
            h = Math.max(minH, h + dy);
        }
        if (grip == Cursor.W_RESIZE || grip == Cursor.NW_RESIZE || grip == Cursor.SW_RESIZE) {
            double nw = Math.max(minW, w - dx);
            x += w - nw;
            w = nw;
        }
        if (grip == Cursor.N_RESIZE || grip == Cursor.NW_RESIZE || grip == Cursor.NE_RESIZE) {
            double nh = Math.max(minH, h - dy);
            y += h - nh;
            h = nh;
        }
        stage.setX(x);
        stage.setY(y);
        stage.setWidth(w);
        stage.setHeight(h);
    }

    private void shape() {
        double r = radius.get();
        clip.setArcWidth(2 * r);
        clip.setArcHeight(2 * r);
        String style = String.format(java.util.Locale.ROOT, "-fx-background-radius: %.1f; -fx-border-radius: %.1f;",
                r, r);
        surface.setStyle(style);
        edge.setStyle(style);
    }

    /** Where the card is inside the window, for an app that sizes the window from its content. */
    public Bounds contentBounds() {
        return card.getBoundsInParent();
    }

    @Override
    protected void layoutChildren() {
        Insets in = getInsets();
        double x = in.getLeft();
        double y = in.getTop();
        double w = getWidth() - in.getLeft() - in.getRight();
        double h = getHeight() - in.getTop() - in.getBottom();
        surface.resizeRelocate(x, y, w, h);
        card.resizeRelocate(x, y, w, h);
        edge.resizeRelocate(x, y, w, h);
        clip.setWidth(w);
        clip.setHeight(h);
    }

    @Override
    protected double computePrefWidth(double height) {
        Insets in = getInsets();
        return in.getLeft() + in.getRight() + card.prefWidth(-1);
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets in = getInsets();
        return in.getTop() + in.getBottom() + card.prefHeight(-1);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadWindowFrame.class.getResource("lad-window-frame.css").toExternalForm();
    }

    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return CSS;
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return CSS;
    }

    /** The nodes dragged to move the window: none by default. */
    public ObservableList<Node> getMoveHandles() {
        return moveHandles;
    }

    /** Whether the rounded form is in use: false where transparent windows are not supported. */
    public boolean isSupported() {
        return supported.get();
    }

    /** The corners' radius: {@code -lad-window-radius} in CSS, 10 by default, none while maximized. */
    public DoubleProperty radiusProperty() {
        return radius;
    }
}
