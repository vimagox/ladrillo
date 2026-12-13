package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.beans.InvalidationListener;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;

/**
 * A small card that points at one control to say "start here" or "this is new", with an arrow toward it and a way to
 * dismiss it. It is drawn in the window's own scene, so it moves with it, follows the control when the window is resized,
 * hides while the control is hidden, and goes when the control leaves the scene. It covers nothing but itself: the
 * control it points at still works, and using it dismisses the mark ({@link #dismissOnTargetActionProperty()}).
 *
 * <p>It goes on the side asked for, or the opposite one when there is no room. The close button and Escape dismiss it;
 * {@link #onDismissProperty() onDismiss} runs once, so the app can remember it was seen. While it shows, the control's
 * accessible help is its text.
 *
 * <p>Style class {@code lad-coach-mark}, with {@code card}, {@code text}, {@code close} and {@code arrow} inside; the card's
 * edge and the arrow are {@code -lad-coach-mark-edge} (the accent, {@code -fx-accent}, by default).
 */
public class LadCoachMark extends Region {

    // drawn for Ladrillo, in a 16-unit box: a cross; and an arrow 14 wide and 7 tall pointing up
    private static final String CROSS = "M3.7 2.3 8 6.6l4.3-4.3 1.4 1.4L9.4 8l4.3 4.3-1.4 1.4L8 9.4l-4.3 4.3-1.4-1.4L6.6 8 2.3 3.7z";
    private static final String ARROW_UP = "M0 7 7 0l7 7z";
    private static final double ARROW = 7;
    private static final double GAP = 2;

    private final Label text = new Label();
    private final Button close = new Button();
    private final HBox card;
    private final SVGPath arrow = new SVGPath();
    private final ObjectProperty<Side> side = new SimpleObjectProperty<>(this, "side", Side.BOTTOM);
    private final BooleanProperty dismissOnTargetAction = new SimpleBooleanProperty(this, "dismissOnTargetAction", true);
    private final ObjectProperty<Runnable> onDismiss = new SimpleObjectProperty<>(this, "onDismiss");

    private Pane host;
    private Node target;
    private Side placed = Side.BOTTOM;
    private String helpBefore;
    private final InvalidationListener follow = o -> place();
    // the host's children may be changing when the control leaves: dismiss once that is over
    private final InvalidationListener leave = o -> javafx.application.Platform.runLater(() -> {
        if (target != null && target.getScene() == null) {
            dismiss();
        }
    });
    private final EventHandler<KeyEvent> escape = e -> {
        if (e.getCode() == KeyCode.ESCAPE) {
            dismiss();
            e.consume();
        }
    };
    private final EventHandler<ActionEvent> used = e -> {
        if (isDismissOnTargetAction()) {
            dismiss();
        }
    };

    public LadCoachMark() {
        getStyleClass().add("lad-coach-mark");
        text.getStyleClass().add("text");
        text.setWrapText(true);
        text.setMaxWidth(260);
        SVGPath cross = new SVGPath();
        cross.setContent(CROSS);
        cross.getStyleClass().add("close-glyph");
        cross.setScaleX(0.75);
        cross.setScaleY(0.75);
        close.setGraphic(cross);
        close.getStyleClass().add("close");
        close.setAccessibleText(Words.get("coachMark.close"));
        close.setOnAction(e -> dismiss());
        card = new HBox(6, text, close);
        card.setAlignment(Pos.TOP_LEFT);
        card.getStyleClass().add("card");
        card.setAccessibleRole(AccessibleRole.TEXT);
        card.accessibleTextProperty().bind(text.textProperty());
        arrow.setContent(ARROW_UP);
        arrow.getStyleClass().add("arrow");
        getChildren().addAll(card, arrow);
        setManaged(false);
        setPickOnBounds(false);
    }

    /** Points at {@code target} with {@code message}, in the scene's root, which must be a {@link Pane}. */
    public LadCoachMark show(Node target, String message) {
        if (target.getScene() == null || !(target.getScene().getRoot() instanceof Pane)) {
            throw new IllegalStateException("the target is not in a scene whose root is a Pane: use show(host, ...)");
        }
        return show((Pane) target.getScene().getRoot(), target, message);
    }

    /** Points at {@code target} with {@code message}, drawn in {@code host} (a pane that fills the window). */
    public LadCoachMark show(Pane host, Node target, String message) {
        if (this.target != null) {
            detach();
        }
        this.host = host;
        this.target = target;
        text.setText(message);
        helpBefore = target.getAccessibleHelp();
        target.setAccessibleHelp(message);
        host.getChildren().add(this);
        target.localToSceneTransformProperty().addListener(follow);
        target.layoutBoundsProperty().addListener(follow);
        target.visibleProperty().addListener(follow);
        host.layoutBoundsProperty().addListener(follow);
        target.sceneProperty().addListener(leave);
        target.addEventHandler(ActionEvent.ACTION, used);
        if (host.getScene() != null) {
            host.getScene().addEventFilter(KeyEvent.KEY_PRESSED, escape);
        }
        applyCss();
        place();
        Motion.reveal(this);
        return this;
    }

    /** Takes the mark away and runs {@link #onDismissProperty() onDismiss}; nothing when it is not showing. */
    public void dismiss() {
        if (target == null) {
            return;
        }
        detach();
        if (getOnDismiss() != null) {
            getOnDismiss().run();
        }
    }

    private void detach() {
        target.localToSceneTransformProperty().removeListener(follow);
        target.layoutBoundsProperty().removeListener(follow);
        target.visibleProperty().removeListener(follow);
        target.sceneProperty().removeListener(leave);
        target.removeEventHandler(ActionEvent.ACTION, used);
        target.setAccessibleHelp(helpBefore);
        host.layoutBoundsProperty().removeListener(follow);
        if (host.getScene() != null) {
            host.getScene().removeEventFilter(KeyEvent.KEY_PRESSED, escape);
        }
        host.getChildren().remove(this);
        target = null;
        host = null;
    }

    /** Whether the mark is up. */
    public boolean isShowing() {
        return target != null;
    }

    /** The side it went on: the one asked for, or the opposite when there was no room. */
    public Side getPlacedSide() {
        return placed;
    }

    private static boolean shown(Node n) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (!p.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private void place() {
        if (target == null || host == null) {
            return;
        }
        setVisible(shown(target));
        Bounds t = host.sceneToLocal(target.localToScene(target.getLayoutBounds()));
        double cw = card.prefWidth(-1);
        double ch = card.prefHeight(cw);
        double room = ARROW + GAP;
        Bounds area = host.getLayoutBounds();
        Side s = getSide();
        boolean fits;
        switch (s) {
            case TOP:
                fits = t.getMinY() - room - ch >= area.getMinY();
                break;
            case BOTTOM:
                fits = t.getMaxY() + room + ch <= area.getMaxY();
                break;
            case LEFT:
                fits = t.getMinX() - room - cw >= area.getMinX();
                break;
            default:
                fits = t.getMaxX() + room + cw <= area.getMaxX();
        }
        if (!fits) {
            s = s == Side.TOP ? Side.BOTTOM : s == Side.BOTTOM ? Side.TOP : s == Side.LEFT ? Side.RIGHT : Side.LEFT;
        }
        placed = s;
        boolean vertical = s == Side.TOP || s == Side.BOTTOM;
        double w = vertical ? cw : cw + ARROW;
        double h = vertical ? ch + ARROW : ch;
        double x;
        double y;
        if (vertical) {
            x = clamp(t.getMinX() + t.getWidth() / 2 - cw / 2, area.getMinX() + 4, area.getMaxX() - cw - 4);
            y = s == Side.BOTTOM ? t.getMaxY() + GAP : t.getMinY() - GAP - h;
        } else {
            y = clamp(t.getMinY() + t.getHeight() / 2 - ch / 2, area.getMinY() + 4, area.getMaxY() - ch - 4);
            x = s == Side.RIGHT ? t.getMaxX() + GAP : t.getMinX() - GAP - w;
        }
        resizeRelocate(Math.round(x), Math.round(y), Math.ceil(w), Math.ceil(h));
        double tip = vertical ? t.getMinX() + t.getWidth() / 2 - Math.round(x)
                : t.getMinY() + t.getHeight() / 2 - Math.round(y);
        arrowAt = tip;
        requestLayout();
        toFront();
    }

    private double arrowAt;

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(v, Math.max(min, max)));
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth();
        double h = getHeight();
        boolean vertical = placed == Side.TOP || placed == Side.BOTTOM;
        double a = ARROW * 2;
        switch (placed) {
            case BOTTOM:
                card.resizeRelocate(0, ARROW, w, h - ARROW);
                arrow.setRotate(0);
                break;
            case TOP:
                card.resizeRelocate(0, 0, w, h - ARROW);
                arrow.setRotate(180);
                break;
            case RIGHT:
                card.resizeRelocate(ARROW, 0, w - ARROW, h);
                arrow.setRotate(270);
                break;
            default:
                card.resizeRelocate(0, 0, w - ARROW, h);
                arrow.setRotate(90);
        }
        double along = clamp(arrowAt - a / 2, 6, (vertical ? w : h) - a - 6);
        Bounds b = arrow.getLayoutBounds();
        double ax;
        double ay;
        if (vertical) {
            ax = along;
            ay = placed == Side.BOTTOM ? 0.5 : h - ARROW - 0.5;
        } else {
            ax = placed == Side.RIGHT ? -ARROW / 2 + 0.5 : w - ARROW - ARROW / 2 - 0.5;
            ay = along + ARROW / 2;
        }
        arrow.relocate(ax - b.getMinX(), ay - b.getMinY());
    }

    @Override
    protected double computePrefWidth(double height) {
        return card.prefWidth(-1) + ARROW;
    }

    @Override
    protected double computePrefHeight(double width) {
        return card.prefHeight(-1) + ARROW;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadCoachMark.class.getResource("lad-coach-mark.css").toExternalForm();
    }

    /** The side it would rather go on: below the control by default. */
    public ObjectProperty<Side> sideProperty() {
        return side;
    }

    public Side getSide() {
        return side.get();
    }

    public void setSide(Side value) {
        side.set(value);
    }

    /** Whether using the control dismisses the mark: yes by default. */
    public BooleanProperty dismissOnTargetActionProperty() {
        return dismissOnTargetAction;
    }

    public boolean isDismissOnTargetAction() {
        return dismissOnTargetAction.get();
    }

    public void setDismissOnTargetAction(boolean value) {
        dismissOnTargetAction.set(value);
    }

    /** Runs once when the mark is dismissed, by the person or by code. */
    public ObjectProperty<Runnable> onDismissProperty() {
        return onDismiss;
    }

    public Runnable getOnDismiss() {
        return onDismiss.get();
    }

    public void setOnDismiss(Runnable value) {
        onDismiss.set(value);
    }

    /** The text, for tests. */
    Label text() {
        return text;
    }

    /** The control it points at, or {@code null} when it is not showing. */
    public Node getTarget() {
        return target;
    }
}
