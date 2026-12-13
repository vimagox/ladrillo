package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A password: a field whose text is hidden, with a button that shows it, a warning while Caps Lock is on, and the checks,
 * messages and commits of every Ladrillo field. Its value is the text.
 *
 * <p>Plain (no commit handler), the value follows the text as the person types, whenever no check says error about it.
 * With a {@linkplain #commitHandlerProperty() commit handler} the edit waits ({@code :edited}) until Enter or
 * {@link #commit()}; leaving the field does not commit, so a password is never sent by a Tab. Escape drops the edit. While
 * {@code :pending} it takes no input.
 *
 * <p>The {@linkplain #revealedProperty() shown} text goes back to hidden when the focus leaves the field and its button,
 * when the window loses the focus, and on {@link #forget()}. Copy and cut never work, shown or not. {@link #forget()}
 * clears the text and the value, for after a sign-in.
 *
 * <p>The field and its parts carry the node property {@link #SENSITIVE} ({@code true}): a tool that records or reports
 * what a person does should leave them out.
 *
 * <p>Style class {@code lad-password-field}; its inner fields are {@code lad-text-field}s, with the same states and looks
 * as {@link LadTextField} ({@code :edited}, {@code :invalid}, {@code :warning}, {@code :pending}); the button is
 * {@code reveal}, its picture {@code eye}, and {@code :revealed} is on the field while the text shows.
 */
public class LadPasswordField extends Control implements LadField<String> {

    /** The node property, set to {@code true}, that marks the field and its parts as holding a secret. */
    public static final String SENSITIVE = "ladrillo.sensitive";

    private static final PseudoClass REVEALED = PseudoClass.getPseudoClass("revealed");
    private static final Method IS_KEY_LOCKED = keyLocked();

    private final ObjectProperty<String> value = new SimpleObjectProperty<>(this, "value", "");
    private final StringProperty text = new SimpleStringProperty(this, "text", "");
    private final StringProperty promptText = new SimpleStringProperty(this, "promptText");
    private final ObjectProperty<CommitHandler<String>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final BooleanProperty revealable = new SimpleBooleanProperty(this, "revealable", true);
    private final BooleanProperty revealed = new SimpleBooleanProperty(this, "revealed");
    private final ReadOnlyBooleanWrapper capsLock = new ReadOnlyBooleanWrapper(this, "capsLock");
    private final FieldSupport<String> support = new FieldSupport<>(this, this::state, this::refresh);

    private final Hidden hidden = new Hidden();
    private final Shown shown = new Shown();
    private final ToggleButton reveal = new ToggleButton();
    private String pendingValue;
    private boolean settingText;

    public LadPasswordField() {
        getStyleClass().add("lad-password-field");
        getProperties().put(SENSITIVE, true);
        setFocusTraversable(false);
        for (TextInputControl f : new TextInputControl[]{hidden, shown}) {
            f.getStyleClass().add("lad-text-field");
            f.getProperties().put(SENSITIVE, true);
            f.textProperty().bindBidirectional(text);
            f.promptTextProperty().bind(promptText);
            f.accessibleTextProperty().bind(accessibleTextProperty());
            f.accessibleHelpProperty().bind(accessibleHelpProperty());
            f.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
            f.addEventFilter(KeyEvent.KEY_TYPED, this::onTyped);
            f.focusedProperty().addListener((o, was, now) -> refresh());
        }
        shown.setVisible(false);

        Region eye = new Region();
        eye.getStyleClass().add("eye");
        reveal.setGraphic(eye);
        reveal.getStyleClass().add("reveal");
        reveal.getProperties().put(SENSITIVE, true);
        reveal.selectedProperty().bindBidirectional(revealed);
        reveal.visibleProperty().bind(revealable);
        reveal.managedProperty().bind(revealable);
        reveal.accessibleTextProperty().bind(Bindings.createStringBinding(
                () -> Words.get(revealed.get() ? "password.hide" : "password.show"), revealed));
        reveal.setMnemonicParsing(false);

        revealable.addListener((o, was, now) -> {
            if (!now) {
                revealed.set(false);
            }
        });
        revealed.addListener((o, was, now) -> onRevealed(now));
        text.addListener((o, was, now) -> onText());
        value.addListener((o, was, now) -> onValue(was, now));
        pending.addListener((o, was, now) -> {
            if (!now) {
                pendingValue = null;
                setTextQuietly(getValue());
            }
            refresh();
        });
        commitHandler.addListener(support.recheck);
        sceneProperty().addListener((o, was, now) -> watchFocus(was, now));
        refresh();
    }

    // ---- showing and hiding

    private void onRevealed(boolean now) {
        TextInputControl from = now ? hidden : shown;
        TextInputControl to = now ? shown : hidden;
        boolean hadFocus = from.isFocused() || reveal.isFocused();
        int caret = from.getCaretPosition();
        to.setVisible(true);
        from.setVisible(false);
        to.positionCaret(caret);
        if (hadFocus && from.isFocused()) {
            to.requestFocus();
            to.deselect();
            to.positionCaret(caret);
        }
        pseudoClassStateChanged(REVEALED, now);
    }

    private final InvalidationListener focusMoved = o -> {
        Scene s = getScene();
        if (s == null || !revealed.get()) {
            return;
        }
        if (s.getWindow() != null && !s.getWindow().isFocused() || !holds(s.getFocusOwner())) {
            revealed.set(false);
        }
    };

    private void watchFocus(Scene was, Scene now) {
        if (was != null) {
            was.focusOwnerProperty().removeListener(focusMoved);
            if (was.getWindow() != null) {
                was.getWindow().focusedProperty().removeListener(focusMoved);
            }
        }
        if (now != null) {
            now.focusOwnerProperty().addListener(focusMoved);
            now.windowProperty().addListener((o, w, n) -> {
                if (w != null) {
                    w.focusedProperty().removeListener(focusMoved);
                }
                if (n != null) {
                    n.focusedProperty().addListener(focusMoved);
                }
            });
            if (now.getWindow() != null) {
                now.getWindow().focusedProperty().addListener(focusMoved);
            }
        }
    }

    private boolean holds(Node n) {
        for (Node p = n; p != null; p = p.getParent()) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    // ---- caps lock

    private static Method keyLocked() {
        try {
            return Platform.class.getMethod("isKeyLocked", KeyCode.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /** Asks JavaFX where it can (17 and later); else nothing, and the letters typed tell. */
    private void askCapsLock() {
        if (IS_KEY_LOCKED == null) {
            return;
        }
        try {
            Object known = IS_KEY_LOCKED.invoke(null, KeyCode.CAPS);
            if (known instanceof java.util.Optional && ((java.util.Optional<?>) known).isPresent()) {
                capsLock.set(Boolean.TRUE.equals(((java.util.Optional<?>) known).get()));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not known here: the letters typed tell
        }
    }

    private void onTyped(KeyEvent e) {
        String c = e.getCharacter();
        if (c != null && c.length() == 1 && Character.isLetter(c.charAt(0))
                && Character.isUpperCase(c.charAt(0)) != Character.isLowerCase(c.charAt(0))) {
            capsLock.set(Character.isUpperCase(c.charAt(0)) != e.isShiftDown());
            refresh();
        }
    }

    // ---- the edit and the value

    private void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.CAPS) {
            Platform.runLater(() -> {
                askCapsLock();
                refresh();
            });
            if (IS_KEY_LOCKED == null) {
                capsLock.set(!capsLock.get());
                refresh();
            }
            return;
        }
        askCapsLock();
        if (e.getCode() == KeyCode.ENTER && !isPending() && isEdited()) {
            if (!commit() && !isValid()) {
                e.consume();
            }
        } else if (e.getCode() == KeyCode.ESCAPE && isEdited()) {
            revert();
            e.consume();
        }
    }

    private void onText() {
        if (settingText) {
            return;
        }
        refresh();
        if (getCommitHandler() == null && !isPending() && isEdited() && isValid()) {
            take(text.get());
        }
    }

    private void onValue(String was, String now) {
        if (Objects.equals(text.get(), was == null ? "" : was) || isPending()) {
            setTextQuietly(now);
        }
        refresh();
    }

    private void setTextQuietly(String s) {
        settingText = true;
        try {
            text.set(s == null ? "" : s);
        } finally {
            settingText = false;
        }
    }

    private boolean take(String v) {
        CommitHandler<String> handler = getCommitHandler();
        if (handler == null) {
            value.set(v);
            refresh();
            return true;
        }
        pendingValue = v;
        boolean taken = handler.commit(v);
        if (!isPending()) {
            pendingValue = null;
        }
        refresh();
        return taken;
    }

    /** Takes the text as the value: true when it was taken; false when an error stops it, nothing changed, or pending. */
    @Override
    public boolean commit() {
        if (isPending() || !isEdited()) {
            return false;
        }
        refresh();
        return isValid() && take(text.get());
    }

    /** Drops the edit: the field shows the value again. */
    @Override
    public void revert() {
        if (!isPending()) {
            setTextQuietly(getValue());
            refresh();
        }
    }

    /** Clears the text and the value, and hides the text: after a sign-in, or when a dialog closes. */
    public void forget() {
        revealed.set(false);
        setTextQuietly("");
        value.set("");
        pendingValue = null;
        refresh();
    }

    /** Checks again what the field shows. */
    public void refresh() {
        boolean isPending = isPending();
        String v = isPending && pendingValue != null ? pendingValue : text.get();
        boolean isEdited = !isPending && !Objects.equals(text.get(), getValue() == null ? "" : getValue());
        List<Message> found = new ArrayList<>();
        support.check(v, found);
        if (capsLock.get() && (hidden.isFocused() || shown.isFocused())) {
            found.add(Message.warning(Words.get("password.capsLock")));
        }
        support.show(found, isEdited, isPending, false);
    }

    /** A state goes on the field and on both inner fields, so they look as a {@link LadTextField} does. */
    private void state(PseudoClass p, boolean on) {
        pseudoClassStateChanged(p, on);
        hidden.pseudoClassStateChanged(p, on);
        shown.pseudoClassStateChanged(p, on);
    }

    /** Focus goes to the field that shows. */
    @Override
    public void requestFocus() {
        (revealed.get() ? shown : hidden).requestFocus();
    }

    /** The inner field that shows now: for tests and an app's look-up, not to change. */
    TextInputControl editor() {
        return revealed.get() ? shown : hidden;
    }

    ToggleButton revealButton() {
        return reveal;
    }

    private final class Hidden extends PasswordField {
        @Override
        public void replaceText(int start, int end, String t) {
            if (!isPending()) {
                super.replaceText(start, end, t);
            }
        }

        @Override
        public void replaceSelection(String t) {
            if (!isPending()) {
                super.replaceSelection(t);
            }
        }
    }

    /** The text in sight: never copied or cut, as a password field. */
    private final class Shown extends TextField {
        @Override
        public void copy() {
        }

        @Override
        public void cut() {
        }

        @Override
        public void replaceText(int start, int end, String t) {
            if (!isPending()) {
                super.replaceText(start, end, t);
            }
        }

        @Override
        public void replaceSelection(String t) {
            if (!isPending()) {
                super.replaceSelection(t);
            }
        }
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new FieldSkin(this);
    }

    /** The two fields on one another, the button inside their right end. */
    private static final class FieldSkin extends SkinBase<LadPasswordField> {
        FieldSkin(LadPasswordField c) {
            super(c);
            getChildren().addAll(c.hidden, c.shown, c.reveal);
        }

        @Override
        protected void layoutChildren(double x, double y, double w, double h) {
            LadPasswordField c = getSkinnable();
            c.hidden.resizeRelocate(x, y, w, h);
            c.shown.resizeRelocate(x, y, w, h);
            if (c.reveal.isManaged()) {
                double bw = c.reveal.prefWidth(-1);
                double bh = Math.min(h, c.reveal.prefHeight(-1));
                c.reveal.resizeRelocate(x + w - bw - 2, y + (h - bh) / 2, bw, bh);
            }
        }

        @Override
        protected double computePrefWidth(double h, double top, double right, double bottom, double left) {
            return left + getSkinnable().hidden.prefWidth(h) + right;
        }

        @Override
        protected double computePrefHeight(double w, double top, double right, double bottom, double left) {
            LadPasswordField c = getSkinnable();
            return top + Math.max(c.hidden.prefHeight(w), c.reveal.isManaged() ? c.reveal.prefHeight(-1) : 0) + bottom;
        }

        @Override
        protected double computeMinHeight(double w, double top, double right, double bottom, double left) {
            return computePrefHeight(w, top, right, bottom, left);
        }

        @Override
        protected double computeMaxHeight(double w, double top, double right, double bottom, double left) {
            return computePrefHeight(w, top, right, bottom, left);
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadPasswordField.class.getResource("lad-password-field.css").toExternalForm();
    }

    // ---- properties

    @Override
    public ObjectProperty<String> valueProperty() {
        return value;
    }

    /** What the person typed, shown or not. */
    public StringProperty textProperty() {
        return text;
    }

    public String getText() {
        return text.get();
    }

    public void setText(String value) {
        text.set(value);
    }

    public StringProperty promptTextProperty() {
        return promptText;
    }

    public void setPromptText(String value) {
        promptText.set(value);
    }

    /** Whether the button that shows the text is there: yes by default. */
    public BooleanProperty revealableProperty() {
        return revealable;
    }

    public void setRevealable(boolean value) {
        revealable.set(value);
    }

    /** Whether the text shows now. */
    public BooleanProperty revealedProperty() {
        return revealed;
    }

    public boolean isRevealed() {
        return revealed.get();
    }

    public void setRevealed(boolean value) {
        revealed.set(value && revealable.get());
    }

    /** Whether Caps Lock seems on: asked of JavaFX where it can tell (17 and later), else read from the letters typed. */
    public ReadOnlyBooleanProperty capsLockProperty() {
        return capsLock.getReadOnlyProperty();
    }

    public boolean isCapsLock() {
        return capsLock.get();
    }

    @Override
    public ReadOnlyBooleanProperty editedProperty() {
        return support.edited.getReadOnlyProperty();
    }

    public boolean isEdited() {
        return support.edited.get();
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
    public ObservableMap<String, Validator<? super String>> getValidators() {
        return support.validators;
    }

    /** Adds the check {@code validator} under {@code name}, replacing one of that name; returns the field. */
    public LadPasswordField validate(String name, Validator<? super String> validator) {
        support.validators.put(name, validator);
        return this;
    }

    @Override
    public ObjectProperty<CommitHandler<String>> commitHandlerProperty() {
        return commitHandler;
    }

    @Override
    public BooleanProperty pendingProperty() {
        return pending;
    }

    public ObjectProperty<MessageDisplay> messageDisplayProperty() {
        return support.messageDisplay;
    }

    public void setMessageDisplay(MessageDisplay value) {
        support.messageDisplay.set(value);
    }

    @Override
    public StringProperty labelProperty() {
        return support.label;
    }

    public String getLabel() {
        return support.label.get();
    }

    public void setLabel(String value) {
        support.label.set(value);
    }

    @Override
    public StringProperty helpProperty() {
        return support.help;
    }

    public void setHelp(String value) {
        support.help.set(value);
    }
}
