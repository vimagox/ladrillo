package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A question asked inside the window: a scrim over everything in a host pane, and a card with a title, a message and up
 * to three buttons. No new window: it cannot open on another screen or behind the app.
 *
 * <p><b>Buttons</b>: {@link #primary}, {@link #secondary} (cancel) and {@link #destructive} (alone at the left), each
 * shown once set. The primary and destructive handlers decide when the card closes: they call {@link #close()} when their
 * work is done, or {@link #showError(String)} to keep it up with a line saying what went wrong. Cancel always closes,
 * then runs its handler.
 *
 * <p><b>Keys</b>: the focus starts on the primary button; Enter presses the focused button, or the primary one; Escape
 * and a click on the scrim cancel; Tab goes round the card only. No key reaches the app below. On close, the focus goes
 * back to where it was.
 *
 * <p>One at a time per host: {@link #show(Pane)} on a host with a card up returns that card. The card stays above nodes
 * added to the host while it is up. Style classes {@code lad-confirm-overlay}, {@code scrim}, {@code card},
 * {@code title}, {@code message}, {@code error}, and {@code primary}, {@code secondary}, {@code destructive} on the
 * buttons; pseudo-class {@code :error} on the card.
 */
public class LadConfirmOverlay extends StackPane {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");
    private static final Map<Pane, LadConfirmOverlay> UP = new WeakHashMap<>();
    // drawn for Ladrillo, in a 24-unit box
    private static final String ALERT = "M12 2 1 21h22zm0 4.2L19.5 19h-15zM11 10h2v5h-2zm0 6h2v2h-2z";
    private static final String QUESTION = "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 2a8 8 0 1 1 0 16 8 8 0 0 1 0-16z"
            + "M12 6.5a3.5 3.5 0 0 0-3.5 3.5h2a1.5 1.5 0 1 1 2.2 1.3c-.9.5-1.7 1.2-1.7 2.7v.5h2v-.4c0-.7.3-1 .9-1.4A3.5 3.5 0 0 0 12 6.5z"
            + "M11 16h2v2h-2z";

    private final StringProperty title = new SimpleStringProperty(this, "title", "");
    private final StringProperty message = new SimpleStringProperty(this, "message", "");
    private final ObjectProperty<Node> graphic = new SimpleObjectProperty<>(this, "graphic");
    private final ObjectProperty<Node> content = new SimpleObjectProperty<>(this, "content");
    private final BooleanProperty cancelOnScrim = new SimpleBooleanProperty(this, "cancelOnScrim", true);
    private final ReadOnlyBooleanWrapper showing = new ReadOnlyBooleanWrapper(this, "showing");

    private final Region scrim = new Region();
    private final VBox card = new VBox();
    private final Label titleLabel = new Label();
    private final Label messageLabel = new Label();
    private final Label errorLabel = new Label();
    private final StackPane graphicBox = new StackPane();
    private final StackPane contentBox = new StackPane();
    private final Button primaryButton = button("primary");
    private final Button secondaryButton = button("secondary");
    private final Button destructiveButton = button("destructive");
    private Consumer<LadConfirmOverlay> onPrimary;
    private Consumer<LadConfirmOverlay> onSecondary;
    private Consumer<LadConfirmOverlay> onDestructive;
    private Runnable onClosed;
    private boolean cancelled;
    private Pane host;
    private Node focusedBefore;
    private boolean raising;
    // the children cannot change inside their own change: the move waits for the next turn
    private final ListChangeListener<Node> onTop = c -> javafx.application.Platform.runLater(this::raise);
    private final javafx.beans.InvalidationListener onResize = o -> fit();

    public LadConfirmOverlay() {
        getStyleClass().add("lad-confirm-overlay");
        scrim.getStyleClass().add("scrim");
        card.getStyleClass().add("card");
        titleLabel.getStyleClass().add("title");
        messageLabel.getStyleClass().add("message");
        errorLabel.getStyleClass().add("error");
        graphicBox.getStyleClass().add("graphic");
        titleLabel.textProperty().bind(title);
        messageLabel.textProperty().bind(message);
        titleLabel.setWrapText(true);
        messageLabel.setWrapText(true);
        errorLabel.setWrapText(true);
        hideEmpty(titleLabel);
        hideEmpty(messageLabel);
        hideEmpty(errorLabel);
        graphic.addListener((o, was, now) -> {
            graphicBox.getChildren().setAll(now == null ? new ArrayList<>() : java.util.Collections.singletonList(now));
            graphicBox.setVisible(now != null);
            graphicBox.setManaged(now != null);
        });
        graphicBox.setVisible(false);
        graphicBox.setManaged(false);
        content.addListener((o, was, now) -> {
            contentBox.getChildren().setAll(now == null ? new ArrayList<>() : java.util.Collections.singletonList(now));
            contentBox.setVisible(now != null);
            contentBox.setManaged(now != null);
        });
        contentBox.setVisible(false);
        contentBox.setManaged(false);

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox buttons = new HBox(destructiveButton, gap, secondaryButton, primaryButton);
        buttons.getStyleClass().add("buttons");
        HBox head = new HBox(graphicBox, titleLabel);
        head.getStyleClass().add("head");
        head.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.getChildren().addAll(head, messageLabel, contentBox, errorLabel, buttons);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.accessibleTextProperty().bind(javafx.beans.binding.Bindings.concat(title, ". ", message));
        card.addEventHandler(MouseEvent.ANY, MouseEvent::consume);

        primaryButton.setDefaultButton(true);
        primaryButton.setOnAction(e -> run(onPrimary));
        destructiveButton.setOnAction(e -> run(onDestructive));
        secondaryButton.setOnAction(e -> cancel());

        scrim.setOnMouseClicked(e -> {
            if (isCancelOnScrim()) {
                cancel();
            }
        });
        scrim.addEventHandler(MouseEvent.ANY, MouseEvent::consume);
        addEventFilter(KeyEvent.KEY_PRESSED, this::key);
        addEventHandler(KeyEvent.ANY, KeyEvent::consume);       // nothing typed in the card reaches the app
        getChildren().addAll(scrim, card);
        setVisible(false);
    }

    private static Button button(String styleClass) {
        Button b = new Button();
        b.getStyleClass().add(styleClass);
        b.setVisible(false);
        b.setManaged(false);
        return b;
    }

    private static void hideEmpty(Label l) {
        l.visibleProperty().bind(l.textProperty().isNotEmpty());
        l.managedProperty().bind(l.visibleProperty());
    }

    private void run(Consumer<LadConfirmOverlay> handler) {
        clearError();
        if (handler != null) {
            handler.accept(this);
        } else {
            close();
        }
    }

    // ---- the buttons

    /** The main answer, at the right and pressed by Enter: its handler calls {@link #close()} when done. */
    public LadConfirmOverlay primary(String text, Consumer<LadConfirmOverlay> handler) {
        set(primaryButton, text);
        onPrimary = handler;
        return this;
    }

    /** Cancel: closes, then runs {@code handler} (may be null). Escape and a click on the scrim do the same. */
    public LadConfirmOverlay secondary(String text, Consumer<LadConfirmOverlay> handler) {
        set(secondaryButton, text);
        onSecondary = handler;
        return this;
    }

    /** An answer that destroys something, alone at the left: its handler calls {@link #close()} when done. */
    public LadConfirmOverlay destructive(String text, Consumer<LadConfirmOverlay> handler) {
        set(destructiveButton, text);
        onDestructive = handler;
        return this;
    }

    private static void set(Button b, String text) {
        b.setText(text);
        b.setVisible(text != null);
        b.setManaged(text != null);
    }

    /** Sets the title; returns this card. */
    public LadConfirmOverlay title(String words) {
        setTitle(words);
        return this;
    }

    /** Sets the message; returns this card. */
    public LadConfirmOverlay message(String words) {
        setMessage(words);
        return this;
    }

    // ---- showing

    /**
     * Shows the card over {@code host}, which should fill the window (a scene's root), and returns it; if the host has one
     * up already, returns that one instead.
     */
    public LadConfirmOverlay show(Pane host) {
        LadConfirmOverlay up = UP.get(host);
        if (up != null && up.isShowing()) {
            return up;
        }
        UP.put(host, this);
        this.host = host;
        cancelled = false;
        clearError();
        focusedBefore = host.getScene() == null ? null : host.getScene().getFocusOwner();
        setManaged(false);
        host.getChildren().add(this);
        host.getChildren().addListener(onTop);
        host.layoutBoundsProperty().addListener(onResize);
        fit();
        setVisible(true);
        showing.set(true);
        Duration d = Motion.of(Duration.millis(160));
        if (d.greaterThan(Duration.ZERO)) {
            FadeTransition fade = new FadeTransition(d, this);
            fade.setFromValue(0);
            fade.setToValue(1);
            ScaleTransition grow = new ScaleTransition(d, card);
            grow.setFromX(0.96);
            grow.setFromY(0.96);
            grow.setToX(1);
            grow.setToY(1);
            new ParallelTransition(fade, grow).play();
        }
        Button first = primaryButton.isVisible() ? primaryButton : secondaryButton.isVisible() ? secondaryButton
                : destructiveButton;
        first.requestFocus();
        return this;
    }

    /** Fills the host, the card at most its width less a margin on each side. */
    private void fit() {
        if (host == null) {
            return;
        }
        double w = host.getWidth();
        double h = host.getHeight();
        resizeRelocate(0, 0, w, h);
        double em = titleLabel.getFont().getSize();
        card.setMaxWidth(Math.max(0, Math.min(em * 32, w - em * 2.5)));
        layout();
    }

    /** Keeps the card above what the host is given while it is up: moved once, not in a loop. */
    private void raise() {
        if (raising || host == null || !showing.get()) {
            return;
        }
        List<Node> kids = host.getChildren();
        if (kids.indexOf(this) != kids.size() - 1) {
            raising = true;
            try {
                kids.remove(this);
                kids.add(this);
            } finally {
                raising = false;
            }
        }
    }

    /** Takes the card away and gives the focus back. */
    public void close() {
        if (!showing.get()) {
            return;
        }
        showing.set(false);
        host.getChildren().removeListener(onTop);
        host.layoutBoundsProperty().removeListener(onResize);
        host.getChildren().remove(this);
        UP.remove(host);
        setVisible(false);
        Node back = focusedBefore;
        focusedBefore = null;
        if (back != null && back.getScene() != null) {
            back.requestFocus();
        }
        host = null;
        if (onClosed != null) {
            Runnable r = onClosed;
            onClosed = null;
            if (!cancelled) {
                r.run();
            }
        }
    }

    /** Cancels: closes, then runs the secondary handler. */
    public void cancel() {
        cancelled = true;
        close();
        if (onSecondary != null) {
            onSecondary.accept(this);
        }
    }

    /** Whether the card was cancelled, by its secondary button, Escape or the scrim. */
    public boolean isCancelled() {
        return cancelled;
    }

    /** Keeps the card up with a line under the message saying what went wrong. */
    public void showError(String words) {
        errorLabel.setText(words == null ? "" : words);
        card.pseudoClassStateChanged(ERROR, words != null && !words.isEmpty());
    }

    /** Takes the error line away. */
    public void clearError() {
        showError(null);
    }

    /**
     * Runs {@code action} at once when there is nothing to ask ({@code needed} is false); otherwise shows the card, and runs
     * {@code action} after it closes, unless it was cancelled.
     */
    public static void ask(Pane host, BooleanSupplier needed, LadConfirmOverlay card, Runnable action) {
        if (!needed.getAsBoolean()) {
            action.run();
            return;
        }
        LadConfirmOverlay shown = card.show(host);
        if (shown == card) {
            card.onClosed = action;
        }
    }

    // ---- keys

    private void key(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE) {
            cancel();
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER) {
            Node owner = getScene() == null ? null : getScene().getFocusOwner();
            if (owner instanceof Button && isInside(owner)) {
                ((Button) owner).fire();
            } else if (primaryButton.isVisible()) {
                primaryButton.fire();
            }
            e.consume();
        } else if (e.getCode() == KeyCode.TAB) {
            List<Node> stops = new ArrayList<>();
            stops(card, stops);
            if (!stops.isEmpty()) {
                Node owner = getScene().getFocusOwner();
                int i = stops.indexOf(owner);
                int n = stops.size();
                int next = i < 0 ? 0 : (i + (e.isShiftDown() ? n - 1 : 1)) % n;     // round the card's stops
                stops.get(next).requestFocus();
            }
            e.consume();
        }
    }

    private boolean isInside(Node n) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (p == card) {
                return true;
            }
        }
        return false;
    }

    private static void stops(Node n, List<Node> out) {
        if (!n.isVisible() || n.isDisabled()) {
            return;
        }
        if (n.isFocusTraversable()) {
            out.add(n);
            return;
        }
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) {
                stops(c, out);
            }
        }
    }

    // ---- glyphs

    /** A warning glyph for the card, styled {@code alert-glyph}. */
    public static Node alertGlyph() {
        return glyph(ALERT, "alert-glyph");
    }

    /** A question glyph for the card, styled {@code question-glyph}. */
    public static Node questionGlyph() {
        return glyph(QUESTION, "question-glyph");
    }

    private static Node glyph(String path, String styleClass) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        p.getStyleClass().add(styleClass);
        return p;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadConfirmOverlay.class.getResource("lad-confirm-overlay.css").toExternalForm();
    }

    // ---- properties

    public StringProperty titleProperty() {
        return title;
    }

    public String getTitle() {
        return title.get();
    }

    public void setTitle(String value) {
        title.set(value == null ? "" : value);
    }

    /** The body: what is asked, and what follows from each answer. */
    public StringProperty messageProperty() {
        return message;
    }

    public String getMessage() {
        return message.get();
    }

    public void setMessage(String value) {
        message.set(value == null ? "" : value);
    }

    /** The icon before the title: any node, or {@link #alertGlyph()} or {@link #questionGlyph()}. */
    public ObjectProperty<Node> graphicProperty() {
        return graphic;
    }

    public void setGraphic(Node value) {
        graphic.set(value);
    }

    /** A node under the message, for more than words: a check box, a short field. */
    public ObjectProperty<Node> contentProperty() {
        return content;
    }

    public void setContent(Node value) {
        content.set(value);
    }

    /** Whether a click on the scrim cancels: on by default. */
    public BooleanProperty cancelOnScrimProperty() {
        return cancelOnScrim;
    }

    public boolean isCancelOnScrim() {
        return cancelOnScrim.get();
    }

    public void setCancelOnScrim(boolean value) {
        cancelOnScrim.set(value);
    }

    public ReadOnlyBooleanProperty showingProperty() {
        return showing.getReadOnlyProperty();
    }

    public boolean isShowing() {
        return showing.get();
    }

    /** The card, for tests. */
    VBox card() {
        return card;
    }

    /** A button, for tests: "primary", "secondary" or "destructive". */
    Button buttonFor(String which) {
        return "primary".equals(which) ? primaryButton : "secondary".equals(which) ? secondaryButton : destructiveButton;
    }

    /** The error line, for tests. */
    Label error() {
        return errorLabel;
    }
}
