package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import javafx.animation.FadeTransition;
import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * A scroll pane whose content fades out at an edge where there is more, instead of being cut by a hard line: at the top
 * once it is scrolled, at the bottom until its end. Content that fits shows no fade. The fades take no clicks.
 *
 * <p>Put the {@code ScrollFades} where the scroll pane would go. The scroll pane gets the pseudo-classes
 * {@code :more-above} and {@code :more-below}. {@link #fit(ScrollPane)} is the common set-up of a page that scrolls down
 * only; {@link #quiet(Control)} gives any scroll pane, list, tree or table slim, quiet scroll bars.
 *
 * <p>Style class {@code lad-scroll-fades}; the fades are {@code lad-scroll-fade} with {@code top} or {@code bottom}, drawn
 * from {@code -lad-fade-color} (the pane's background, {@code -fx-background}, by default) to transparent.
 */
public class ScrollFades extends StackPane {

    /** The quiet scroll bars' stylesheet, for a scene where every scroll bar should be quiet. */
    public static final String QUIET_STYLESHEET = ScrollFades.class.getResource("lad-quiet-scroll.css").toExternalForm();

    private static final PseudoClass MORE_ABOVE = PseudoClass.getPseudoClass("more-above");
    private static final PseudoClass MORE_BELOW = PseudoClass.getPseudoClass("more-below");

    private final ScrollPane pane;
    private final Region top = new Region();
    private final Region bottom = new Region();
    private final DoubleProperty fadeSize = new SimpleDoubleProperty(this, "fadeSize", 14);

    public ScrollFades(ScrollPane pane) {
        this.pane = pane;
        getStyleClass().add("lad-scroll-fades");
        top.getStyleClass().addAll("lad-scroll-fade", "top");
        bottom.getStyleClass().addAll("lad-scroll-fade", "bottom");
        for (Region f : new Region[]{top, bottom}) {
            f.setManaged(false);
            f.setMouseTransparent(true);
            f.setVisible(false);
            f.setOpacity(0);
        }
        getChildren().addAll(pane, top, bottom);
        InvalidationListener check = o -> update();
        pane.vvalueProperty().addListener(check);
        pane.vminProperty().addListener(check);
        pane.vmaxProperty().addListener(check);
        pane.viewportBoundsProperty().addListener(check);
        pane.contentProperty().addListener((o, was, now) -> {
            if (was != null) {
                was.layoutBoundsProperty().removeListener(check);
            }
            if (now != null) {
                now.layoutBoundsProperty().addListener(check);
            }
            update();
        });
        if (pane.getContent() != null) {
            pane.getContent().layoutBoundsProperty().addListener(check);
        }
        fadeSize.addListener(o -> requestLayout());
        update();
    }

    /** Whether there is content above the viewport. */
    public boolean isMoreAbove() {
        return pane.getPseudoClassStates().contains(MORE_ABOVE);
    }

    /** Whether there is content below the viewport. */
    public boolean isMoreBelow() {
        return pane.getPseudoClassStates().contains(MORE_BELOW);
    }

    private void update() {
        Node content = pane.getContent();
        Bounds view = pane.getViewportBounds();
        boolean scrolls = content != null && view != null
                && content.getLayoutBounds().getHeight() > view.getHeight() + 0.5;
        double range = pane.getVmax() - pane.getVmin();
        double at = range <= 0 ? 0 : (pane.getVvalue() - pane.getVmin()) / range;
        boolean above = scrolls && at > 0.001;
        boolean below = scrolls && at < 0.999;
        pane.pseudoClassStateChanged(MORE_ABOVE, above);
        pane.pseudoClassStateChanged(MORE_BELOW, below);
        show(top, above);
        show(bottom, below);
        requestLayout();
    }

    private static void show(Region fade, boolean on) {
        if (on == (fade.isVisible() && fade.getOpacity() > 0)) {
            return;
        }
        fade.setVisible(true);
        FadeTransition t = new FadeTransition(Motion.SHORT, fade);
        t.setToValue(on ? 1 : 0);
        t.setOnFinished(e -> {
            fade.setOpacity(on ? 1 : 0);
            fade.setVisible(on);
        });
        Motion.play(fade, "opacity", t);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        Bounds view = pane.getViewportBounds();
        Insets in = pane.getInsets();
        double x = pane.getLayoutX() + in.getLeft();
        double y = pane.getLayoutY() + in.getTop();
        double w = view == null ? 0 : view.getWidth();
        double h = view == null ? 0 : view.getHeight();
        double size = Math.min(getFadeSize(), h / 3);
        top.resizeRelocate(x, y, w, size);
        bottom.resizeRelocate(x, y + h - size, w, size);
    }

    @Override
    public String getUserAgentStylesheet() {
        return ScrollFades.class.getResource("lad-scroll-fades.css").toExternalForm();
    }

    /** The scroll pane inside. */
    public ScrollPane getScrollPane() {
        return pane;
    }

    /** How tall a fade is, in pixels: 14 by default, never more than a third of the viewport. */
    public DoubleProperty fadeSizeProperty() {
        return fadeSize;
    }

    public double getFadeSize() {
        return fadeSize.get();
    }

    public void setFadeSize(double value) {
        fadeSize.set(value);
    }

    /** A page that scrolls down only: its content as wide as the viewport, and no horizontal bar. Returns the pane. */
    public static ScrollPane fit(ScrollPane pane) {
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return pane;
    }

    /**
     * Slim, quiet scroll bars on {@code control} (a scroll pane, list, tree or table): a transparent track, no arrows, a
     * thin rounded thumb that darkens on hover and while dragged. Adds the style class {@code lad-quiet-scroll} and the
     * stylesheet, to the control only. Returns the control.
     */
    public static <C extends Control> C quiet(C control) {
        if (!control.getStyleClass().contains("lad-quiet-scroll")) {
            control.getStyleClass().add("lad-quiet-scroll");
        }
        if (!control.getStylesheets().contains(QUIET_STYLESHEET)) {
            control.getStylesheets().add(QUIET_STYLESHEET);
        }
        return control;
    }
}
