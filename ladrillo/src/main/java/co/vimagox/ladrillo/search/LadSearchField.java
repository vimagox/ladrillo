package co.vimagox.ladrillo.search;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.field.Converters;
import co.vimagox.ladrillo.field.LadTextField;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.AccessibleAction;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.Objects;

/**
 * A text field that reads as search: a magnifier at the start, the prompt "Search", and a clear button at the end that
 * shows when there is text. Its value is the text as typed; {@link #queryProperty() query} is the text trimmed, at once or
 * after a {@linkplain #debounceProperty() pause}, for the app to search with. The field does not search: what is searched,
 * and how, is the app's ({@link TextMatch} gives one rule for what a match is).
 *
 * <p>Escape empties the text, and with no text it goes on (a dialog closes). The clear button empties the text and leaves the focus in the field.
 * {@link #focusOn(KeyCombination, Node)} gives a part of a window a key that puts the focus here.
 *
 * <p>A {@link LadTextField}, so a field like the others: label, help, checks, the look of each state. Style classes
 * {@code lad-search-field} (and {@code lad-text-field}, {@code text-field}); the magnifier is {@code search-glyph}, the
 * clear button {@code clear-button} with its {@code clear-glyph}.
 */
public class LadSearchField extends LadTextField<String> {

    // drawn for Ladrillo, in a 16-unit box: a ring with a handle, and a cross
    private static final String MAGNIFIER = "M6.5 1a5.5 5.5 0 1 0 3.36 9.86l3.64 3.64 1.06-1.06-3.64-3.64A5.5 5.5 0 0 0 6.5 1z"
            + "m0 1.5a4 4 0 1 1 0 8 4 4 0 0 1 0-8z";
    private static final String CROSS = "M4.5 3.44L8 6.94l3.5-3.5 1.06 1.06L9.06 8l3.5 3.5-1.06 1.06L8 9.06l-3.5 3.5"
            + "-1.06-1.06L6.94 8l-3.5-3.5z";
    private static final double TARGET = 24;

    private final ReadOnlyStringWrapper query = new ReadOnlyStringWrapper(this, "query", "");
    private final ObjectProperty<Duration> debounce = new SimpleObjectProperty<>(this, "debounce", Duration.ZERO);
    private final PauseTransition pause = new PauseTransition();

    private final SVGPath magnifier = new SVGPath();
    private final StackPane clear;

    /** An empty search field. */
    public LadSearchField() {
        this("");
    }

    /** A search field showing {@code text}. */
    public LadSearchField(String text) {
        super(Converters.text(), text == null ? "" : text);
        getStyleClass().add("lad-search-field");
        setPromptText(Words.get("search.prompt"));

        magnifier.setContent(MAGNIFIER);
        magnifier.getStyleClass().add("search-glyph");
        magnifier.setMouseTransparent(true);
        magnifier.setManaged(false);

        SVGPath cross = new SVGPath();
        cross.setContent(CROSS);
        cross.getStyleClass().add("clear-glyph");
        clear = new StackPane(cross) {
            @Override
            public void executeAccessibleAction(AccessibleAction action, Object... parameters) {
                if (action == AccessibleAction.FIRE) {
                    clearQuery();
                } else {
                    super.executeAccessibleAction(action, parameters);
                }
            }
        };
        clear.getStyleClass().add("clear-button");
        clear.setManaged(false);
        clear.setCursor(Cursor.DEFAULT);
        clear.setAccessibleRole(AccessibleRole.BUTTON);
        clear.setAccessibleText(Words.get("search.clear"));
        clear.visibleProperty().bind(textProperty().isNotEmpty().and(editableProperty()).and(disabledProperty().not()));
        // the field's own mouse handling (caret, selection) never sees a press on the button
        EventHandler<MouseEvent> swallow = MouseEvent::consume;
        clear.addEventHandler(MouseEvent.MOUSE_PRESSED, swallow);
        clear.addEventHandler(MouseEvent.MOUSE_RELEASED, swallow);
        clear.addEventHandler(MouseEvent.MOUSE_DRAGGED, swallow);
        clear.addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            e.consume();
            if (e.getButton() == MouseButton.PRIMARY) {
                clearQuery();
                requestFocus();
            }
        });

        skinProperty().addListener((o, was, now) -> adopt());
        textProperty().addListener((o, was, now) -> onText());
        query.set(trim(getText()));
        addEventHandler(KeyEvent.KEY_PRESSED, this::onEscape);
    }

    // ---- the query

    private void onText() {
        Duration wait = getDebounce();
        if (wait == null || wait.lessThanOrEqualTo(Duration.ZERO) || trim(getText()).isEmpty()) {
            pause.stop();
            query.set(trim(getText()));     // emptied: at once, so a list shows everything again without a wait
        } else {
            pause.stop();
            pause.setDuration(wait);
            pause.setOnFinished(e -> query.set(trim(getText())));
            pause.playFromStart();
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** Empties the text, and with it the query. */
    public void clearQuery() {
        if (!isEditable() || isDisabled()) {
            return;
        }
        setText("");
    }

    /** Escape empties the text, else goes on. A handler, so a filter (a list open under the field) has it first. */
    private void onEscape(KeyEvent e) {
        if (e.getCode() != KeyCode.ESCAPE) {
            return;
        }
        if (!getText().isEmpty() && isEditable() && !isPending()) {
            clearQuery();
            e.consume();
        }
    }

    // ---- the focus key

    /**
     * Gives the part of a window under {@code scope} a key ({@code KeyCombination.keyCombination("Shortcut+F")}) that puts
     * the focus in this field and selects its text, while the focus is inside {@code scope}. With two such parts one in the
     * other, the inner one takes the key. Returns what removes it.
     */
    public Runnable focusOn(KeyCombination key, Node scope) {
        return focusOn(key, scope, null);
    }

    /**
     * As {@link #focusOn(KeyCombination, Node)}, running {@code reveal} first, for a field that may not be shown when the
     * key is pressed (in a closed pane): {@code reveal} shows it.
     */
    public Runnable focusOn(KeyCombination key, Node scope, Runnable reveal) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(scope);
        EventHandler<KeyEvent> handler = e -> {
            if (key.match(e)) {
                e.consume();
                if (reveal != null) {
                    reveal.run();
                }
                takeFocus();
            }
        };
        // a handler, not a filter: a key bubbles up from the focus, so the innermost part's handler has it first
        scope.addEventHandler(KeyEvent.KEY_PRESSED, handler);
        return () -> scope.removeEventHandler(KeyEvent.KEY_PRESSED, handler);
    }

    private void takeFocus() {
        requestFocus();
        selectAll();
        if (!isFocused()) {                   // not shown yet (just revealed): once the pulse has laid it out
            Platform.runLater(() -> {
                requestFocus();
                selectAll();
            });
        }
    }

    // ---- the glyphs

    /** Keeps the magnifier and the clear button among the field's children, whatever skin it has. */
    private void adopt() {
        getChildren().remove(magnifier);
        getChildren().remove(clear);
        if (getSkin() != null) {
            getChildren().addAll(magnifier, clear);
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (!getChildren().contains(clear) && getSkin() != null) {
            adopt();
        }
        Insets in = getInsets();
        double h = getHeight();
        magnifier.autosize();
        double mw = magnifier.getLayoutBounds().getWidth();
        double mh = magnifier.getLayoutBounds().getHeight();
        double left = in.getLeft();
        magnifier.relocate(Math.round(Math.max(0, (left - mw) / 2) - magnifier.getLayoutBounds().getMinX()),
                Math.round((h - mh) / 2 - magnifier.getLayoutBounds().getMinY()));
        double side = Math.min(TARGET, h);
        double right = in.getRight();
        clear.resizeRelocate(Math.round(getWidth() - Math.max(side, (right + side) / 2)), Math.round((h - side) / 2),
                side, side);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSearchField.class.getResource("lad-search-field.css").toExternalForm();
    }

    /** The clear button: for tests and an app's look-up. */
    Node clearButton() {
        return clear;
    }

    /** The magnifier: for tests and an app's look-up. */
    Node magnifier() {
        return magnifier;
    }

    // ---- properties

    /** The text, trimmed: what to search for. Follows the text at once, or after {@link #debounceProperty() a pause}. */
    public ReadOnlyStringProperty queryProperty() {
        return query.getReadOnlyProperty();
    }

    public String getQuery() {
        return query.get();
    }

    /**
     * How long the typing must pause before the query follows the text: none by default. For a search that takes time. An
     * emptied field empties the query at once.
     */
    public ObjectProperty<Duration> debounceProperty() {
        return debounce;
    }

    public Duration getDebounce() {
        return debounce.get();
    }

    public void setDebounce(Duration value) {
        debounce.set(value);
    }
}
