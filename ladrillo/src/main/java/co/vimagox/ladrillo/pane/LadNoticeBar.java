package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.display.LadInfoLabel;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/**
 * A slim message at the top of a pane: a kind, a line of text, a few actions and a close button, for as long as it
 * matters. One notice at a time; showing another replaces it. A hidden bar takes no room.
 *
 * <p>{@link #show(Kind, String, Node...)} shows it; the close button, Escape while the focus is in it, an action (with
 * {@link #closeOnActionProperty() closeOnAction}) or {@link #autoHideProperty() autoHide} close it, and
 * {@link #onCloseProperty() onClose} runs each time. The auto-hide time stops while the pointer is over the bar or the
 * focus is in it. The text is one line, cut with its whole in a tooltip, unless {@link #wrapProperty() wrap}.
 *
 * <p>Style class {@code lad-notice-bar}, with {@code glyph}, {@code text}, {@code actions} and {@code close} inside;
 * pseudo-classes {@code :info}, {@code :success}, {@code :warning}, {@code :error}; each kind's colours are
 * {@code -lad-info}, {@code -lad-success}, ... (the fill) and {@code -lad-info-edge}, ... (the edge and the glyph).
 */
public class LadNoticeBar extends HBox {

    // drawn for Ladrillo, in a 16-unit box: a cross
    private static final String CROSS = "M3.7 2.3 8 6.6l4.3-4.3 1.4 1.4L9.4 8l4.3 4.3-1.4 1.4L8 9.4l-4.3 4.3-1.4-1.4L6.6 8 2.3 3.7z";

    private final ObjectProperty<Kind> kind = new SimpleObjectProperty<>(this, "kind", Kind.INFO);
    private final StringProperty text = new SimpleStringProperty(this, "text", "");
    private final BooleanProperty wrap = new SimpleBooleanProperty(this, "wrap");
    private final BooleanProperty closable = new SimpleBooleanProperty(this, "closable", true);
    private final BooleanProperty closeOnAction = new SimpleBooleanProperty(this, "closeOnAction", true);
    private final ObjectProperty<Duration> autoHide = new SimpleObjectProperty<>(this, "autoHide");
    private final ObjectProperty<EventHandler<ActionEvent>> onClose = new SimpleObjectProperty<>(this, "onClose");

    private final SVGPath glyph = new SVGPath();
    private final LadInfoLabel line = new LadInfoLabel();
    private final Label lines = new Label();
    private final HBox actions = new HBox();
    private final Button close = new Button();
    private final PauseTransition timer = new PauseTransition();
    private final DoubleProperty reveal = new SimpleDoubleProperty(this, "reveal", 1);
    private final Timeline grow = new Timeline();
    private final Rectangle clip = new Rectangle();

    public LadNoticeBar() {
        getStyleClass().add("lad-notice-bar");
        setAlignment(Pos.CENTER_LEFT);
        glyph.getStyleClass().add("glyph");
        line.getStyleClass().add("text");
        lines.getStyleClass().add("text");
        lines.setWrapText(true);
        lines.setMinHeight(USE_PREF_SIZE);
        line.textProperty().bind(text);
        lines.textProperty().bind(text);
        HBox.setHgrow(line, Priority.ALWAYS);
        HBox.setHgrow(lines, Priority.ALWAYS);
        lines.setMaxWidth(Double.MAX_VALUE);
        actions.getStyleClass().add("actions");
        actions.setAlignment(Pos.CENTER_RIGHT);
        SVGPath cross = new SVGPath();
        cross.setContent(CROSS);
        cross.getStyleClass().add("close-glyph");
        close.setGraphic(cross);
        close.getStyleClass().add("close");
        close.setAccessibleText(Words.get("notice.close"));
        close.visibleProperty().bind(closable);
        close.managedProperty().bind(closable);
        close.setOnAction(e -> hide());
        getChildren().addAll(glyph, line, actions, close);
        wrap.addListener((o, was, now) -> getChildren().set(1, now ? lines : line));
        kind.addListener((o, was, now) -> kindChanged(was));
        kindChanged(null);
        setAccessibleRole(AccessibleRole.TEXT);
        accessibleTextProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> Words.get(getKind().wordKey()) + ": " + (text.get() == null ? "" : text.get()), kind, text));
        timer.setOnFinished(e -> hide());
        hoverProperty().addListener(o -> holdTimer());
        focusWithin();
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && isClosable()) {
                hide();
                e.consume();
            }
        });
        addEventHandler(ActionEvent.ACTION, e -> {
            if (isCloseOnAction() && e.getTarget() != close && e.getTarget() instanceof ButtonBase
                    && actions.getChildren().contains(e.getTarget())) {
                hide();
            }
        });
        reveal.addListener(o -> requestLayout());
        setClip(clip);
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setVisible(false);
        setManaged(false);
    }

    /** The timer stops while the focus is in the bar: a listener on the scene's focus owner, while in a scene. */
    private void focusWithin() {
        javafx.beans.value.ChangeListener<Node> onFocus = (o, was, now) -> holdTimer();
        sceneProperty().addListener((o, was, now) -> {
            if (was != null) {
                was.focusOwnerProperty().removeListener(onFocus);
            }
            if (now != null) {
                now.focusOwnerProperty().addListener(onFocus);
            } else {
                timer.stop();
            }
        });
    }

    private boolean hasFocusWithin() {
        Node f = getScene() == null ? null : getScene().getFocusOwner();
        for (Node p = f; p != null; p = p.getParent()) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    private void holdTimer() {
        if (!isVisible() || getAutoHide() == null) {
            return;
        }
        if (isHover() || hasFocusWithin()) {
            timer.stop();
        } else if (timer.getStatus() != javafx.animation.Animation.Status.RUNNING) {
            timer.playFromStart();
        }
    }

    private void kindChanged(Kind was) {
        if (was != null) {
            pseudoClassStateChanged(was.pseudoClass, false);
        }
        pseudoClassStateChanged(getKind().pseudoClass, true);
        glyph.setContent(getKind().glyph());
    }

    /** Shows a notice, in place of the one shown. */
    public void show(Kind kind, String text, Node... actionNodes) {
        setKind(kind);
        setText(text);
        actions.getChildren().setAll(actionNodes);
        boolean wasShown = isVisible();
        setVisible(true);
        setManaged(true);
        if (!wasShown) {
            animate(0, 1, null);
        }
        timer.stop();
        Duration d = getAutoHide();
        if (d != null && d.greaterThan(Duration.ZERO) && !d.isIndefinite()) {
            timer.setDuration(d);
            holdTimer();
        }
    }

    /** Closes the bar, and runs {@code onClose}. */
    public void hide() {
        if (!isVisible()) {
            return;
        }
        timer.stop();
        boolean focusWasIn = hasFocusWithin();
        animate(reveal.get(), 0, () -> {
            setVisible(false);
            setManaged(false);
        });
        if (focusWasIn && getParent() != null) {
            getParent().requestFocus();
        }
        if (getOnClose() != null) {
            getOnClose().handle(new ActionEvent(this, this));
        }
    }

    private void animate(double from, double to, Runnable then) {
        grow.stop();
        Duration d = Motion.of(Duration.millis(160));
        if (d.lessThanOrEqualTo(Duration.ZERO) || getScene() == null) {
            reveal.set(to);
            if (then != null) {
                then.run();
            }
            return;
        }
        reveal.set(from);
        grow.getKeyFrames().setAll(new KeyFrame(d, new KeyValue(reveal, to)));
        grow.setOnFinished(e -> {
            if (then != null) {
                then.run();
            }
        });
        grow.playFromStart();
    }

    @Override
    protected double computePrefHeight(double width) {
        return super.computePrefHeight(width) * reveal.get();
    }

    @Override
    protected double computeMinHeight(double width) {
        return super.computeMinHeight(width) * reveal.get();
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadNoticeBar.class.getResource("lad-notice-bar.css").toExternalForm();
    }

    // ---- properties

    public ObjectProperty<Kind> kindProperty() {
        return kind;
    }

    public Kind getKind() {
        return kind.get();
    }

    public void setKind(Kind value) {
        kind.set(value == null ? Kind.INFO : value);
    }

    public StringProperty textProperty() {
        return text;
    }

    public String getText() {
        return text.get();
    }

    public void setText(String value) {
        text.set(value == null ? "" : value);
    }

    /** The actions at the right, before the close button: buttons or hyperlinks the app makes. */
    public ObservableList<Node> getActions() {
        return actions.getChildren();
    }

    /** Whether the text wraps to as many lines as it needs: off by default (one line, the rest in a tooltip). */
    public BooleanProperty wrapProperty() {
        return wrap;
    }

    public void setWrap(boolean value) {
        wrap.set(value);
    }

    /** Whether it has a close button, and Escape closes it: on by default. */
    public BooleanProperty closableProperty() {
        return closable;
    }

    public boolean isClosable() {
        return closable.get();
    }

    public void setClosable(boolean value) {
        closable.set(value);
    }

    /** Whether a button among the actions closes the bar after it runs: on by default. */
    public BooleanProperty closeOnActionProperty() {
        return closeOnAction;
    }

    public boolean isCloseOnAction() {
        return closeOnAction.get();
    }

    public void setCloseOnAction(boolean value) {
        closeOnAction.set(value);
    }

    /** After this long shown (not counting while pointed at or focused), the bar closes itself; none by default. */
    public ObjectProperty<Duration> autoHideProperty() {
        return autoHide;
    }

    public Duration getAutoHide() {
        return autoHide.get();
    }

    public void setAutoHide(Duration value) {
        autoHide.set(value);
    }

    /** Runs each time the bar closes: by its button, Escape, an action or the time. */
    public ObjectProperty<EventHandler<ActionEvent>> onCloseProperty() {
        return onClose;
    }

    public EventHandler<ActionEvent> getOnClose() {
        return onClose.get();
    }

    public void setOnClose(EventHandler<ActionEvent> value) {
        onClose.set(value);
    }

    /** The close button, for tests. */
    Button closeButton() {
        return close;
    }

    /** The glyph, for tests. */
    SVGPath glyph() {
        return glyph;
    }
}
