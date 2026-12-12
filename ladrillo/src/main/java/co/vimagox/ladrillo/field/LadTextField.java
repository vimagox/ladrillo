package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.scene.control.TextField;
import javafx.geometry.VPos;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A text field with a typed value: a {@link TextField} whose text is the person's edit of a value of the app's type, through
 * a converter, with checks and their messages.
 *
 * <p>Used as a plain field (no commit handler, the default {@link CommitPolicy#AUTO}), it acts as a {@code TextField} does:
 * the value follows the text as the person types, whenever the text is a value no check says error about, and the text is
 * written in the value's own way only when the person presses Enter or leaves. {@code textProperty()}, {@code onAction} and
 * the rest work as they do on a {@code TextField}. What it adds: the {@linkplain #valueProperty() typed value}, the
 * {@linkplain #getValidators() checks} and their {@linkplain #getMessages() messages}, a look for each state, and Escape,
 * which drops text that is not the value. Nothing is changed silently: a value out of range is invalid, with its message,
 * and stays as typed.
 *
 * <p>With a {@linkplain #commitHandlerProperty() commit handler} (a submission attaches one: {@code Submission.attach(field)})
 * the person's edit waits ({@code :edited}) until Enter or leaving the field commits it to the handler; the field then shows
 * {@code :pending} and takes no input (it keeps the focus, and {@code editable} stays the app's) until the handler has its
 * answer. An answer that comes while the person is typing is taken as the value and leaves the typing alone.
 *
 * <p>The app's own tooltip, accessible text and accessible help are kept: the field shows its messages in the tooltip and
 * the accessible help while there are any, and the app's again after; the label is the accessible text unless the app sets one.
 *
 * <p>Style class {@code lad-text-field} (and {@code text-field}); pseudo-classes {@code :edited}, {@code :invalid},
 * {@code :warning}, {@code :pending}, {@code :read-only}; looked-up colours {@code -lad-edited}, {@code -lad-invalid},
 * {@code -lad-invalid-tint}, {@code -lad-warning}, {@code -lad-pending}.
 *
 * @param <T> the value's type, the app's
 */
public class LadTextField<T> extends TextField implements LadField<T> {

    /** When the edit is taken as the value. */
    public enum CommitPolicy {
        /** {@link #EVERY_CHANGE} without a commit handler, {@link #ENTER_OR_FOCUS_LOSS} with one (the default). */
        AUTO,
        /** On Enter, and when the field loses the focus. */
        ENTER_OR_FOCUS_LOSS,
        /**
         * At every change of the text that no check says error about, without rewriting what the person types (Enter or
         * leaving writes it in the value's way). With a commit handler, every such change is committed to it.
         */
        EVERY_CHANGE,
        /** Only when {@link #commit()} is called. */
        EXPLICIT
    }

    private final ObjectProperty<StringConverter<T>> converter;
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final ObjectProperty<CommitPolicy> commitPolicy = new SimpleObjectProperty<>(this, "commitPolicy", CommitPolicy.AUTO);
    private final FieldSupport<T> support = new FieldSupport<>(this, this::pseudoClassStateChanged, this::refresh);
    private final ObjectProperty<UnitPlacement> unitPlacement =
            new SimpleObjectProperty<>(this, "unitPlacement", UnitPlacement.INSIDE);
    private final Text unitText = new Text();

    private T candidate;              // the text as a value, when it is one
    private T pendingValue;           // what was committed, while pending
    private boolean settingText;
    private String written;           // the text as the field last wrote it

    /** A field whose value goes to and from text through {@code converter}. */
    public LadTextField(StringConverter<T> converter) {
        this(converter, null);
    }

    public LadTextField(StringConverter<T> converter, T value) {
        this.converter = new SimpleObjectProperty<>(this, "converter", Objects.requireNonNull(converter));
        getStyleClass().add("lad-text-field");
        this.value.set(value);
        setTextQuietly(format(value));

        textProperty().addListener((o, was, now) -> onText());
        this.value.addListener((o, was, now) -> onValue(was, now));
        this.converter.addListener((o, was, now) -> {
            setTextQuietly(format(getValue()));
            refresh();
        });
        pending.addListener((o, was, now) -> onPending(now));
        support.unit.addListener((o, was, now) -> onUnit());
        unitPlacement.addListener((o, was, now) -> onUnit());
        unitText.getStyleClass().add("unit");
        unitText.setManaged(false);
        unitText.setTextOrigin(VPos.BASELINE);
        unitText.fontProperty().bind(fontProperty());
        unitText.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {     // the unit is not text: a press puts the caret at the end
            e.consume();
            requestFocus();
            end();
        });
        skinProperty().addListener((o, was, now) -> adoptUnit());
        commitHandler.addListener(support.recheck);
        editableProperty().addListener(support.recheck);

        addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        focusedProperty().addListener((o, was, now) -> {
            if (!now && !isPending() && policy() != CommitPolicy.EXPLICIT && !textIsTheValue()) {
                commit();
            }
        });
        refresh();
    }

    /** A field for text as it is. */
    public static LadTextField<String> forText() {
        return new LadTextField<>(Converters.text());
    }

    /** A field for a whole number. */
    public static LadTextField<Integer> forInteger() {
        return new LadTextField<>(Converters.integer());
    }

    /**
     * A field for a decimal number, written with {@code pattern} ({@link Converters#decimal}), whose unit is {@code unit}
     * (none when empty), shown {@linkplain #unitPlacementProperty() inside the box} by default.
     */
    public static LadTextField<Double> forDecimal(String pattern, String unit) {
        LadTextField<Double> f = new LadTextField<>(Converters.decimal(pattern, ""));
        f.setUnit(unit);
        return f;
    }

    // ---- the edit

    /**
     * Takes the edit: sets the value, or gives it to the commit handler. Text that is another way to write the value is
     * written in the value's way, and false is returned, as when an error stops it or the field is pending.
     */
    @Override
    public boolean commit() {
        if (isPending()) {
            return false;
        }
        refresh();
        if (textIsTheValue() || !isValid()) {
            return false;
        }
        T v = candidate;
        if (Objects.equals(v, getValue())) {        // another way to write the same value
            setTextQuietly(format(v));
            refresh();
            return false;
        }
        return take(v, true);
    }

    /**
     * Commits {@code v} as if the person had typed it (a spinner's step): refused while pending, and when a check says error
     * about it, in which case the field shows it as the person's edit, with its message. Returns whether it was taken.
     */
    boolean commitValue(T v) {
        if (isPending()) {
            return false;
        }
        List<Message> found = new ArrayList<>();
        support.check(v, found);
        if (Objects.equals(v, getValue()) || found.stream().anyMatch(Message::isError)) {
            setTextQuietly(format(v));
            refresh();
            return false;
        }
        return take(v, true);
    }

    private boolean take(T v, boolean rewrite) {
        CommitHandler<T> handler = getCommitHandler();
        if (handler == null) {
            value.set(v);
            if (rewrite) {
                setTextQuietly(format(v));
            }
            refresh();
            return true;
        }
        pendingValue = v;
        if (rewrite) {
            setTextQuietly(format(v));
        }
        boolean taken = handler.commit(v);
        if (!isPending()) {
            pendingValue = null;
        }
        refresh();
        return taken;
    }

    @Override
    public void revert() {
        if (isPending()) {
            return;
        }
        setTextQuietly(format(getValue()));
        refresh();
        selectAll();
    }

    private CommitPolicy policy() {
        CommitPolicy p = getCommitPolicy();
        if (p == CommitPolicy.AUTO) {
            return getCommitHandler() == null ? CommitPolicy.EVERY_CHANGE : CommitPolicy.ENTER_OR_FOCUS_LOSS;
        }
        return p;
    }

    private void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.ENTER && policy() != CommitPolicy.EXPLICIT && !isPending() && !textIsTheValue()) {
            if (!commit() && !isValid()) {
                e.consume();                  // a default button does not act on what is not a value
            }
        } else if (e.getCode() == KeyCode.ESCAPE && isEdited()) {
            revert();
            e.consume();                      // otherwise Escape goes on (it closes a dialog)
        }
    }

    private void onText() {
        if (settingText) {
            return;
        }
        refresh();
        if (policy() == CommitPolicy.EVERY_CHANGE && !isPending() && isEdited() && isValid()) {
            take(candidate, false);
        }
    }

    private void onValue(T was, T now) {
        // the person's edit stays when the value changes under it; otherwise the field shows the new value
        if (textIs(was) || !isEditable() || isPending()) {
            setTextQuietly(format(now));
        }
        refresh();
    }

    private void onPending(boolean now) {
        if (!now) {                           // the wait is over: show the value as it is now
            pendingValue = null;
            setTextQuietly(format(getValue()));
        }
        refresh();
    }

    /** Ignored while pending: typing, pasting and deleting all come here, and the field takes no input then. */
    @Override
    public void replaceText(int start, int end, String text) {
        if (!isPending()) {
            super.replaceText(start, end, text);
        }
    }

    /** Ignored while pending, as {@link #replaceText}. */
    @Override
    public void replaceSelection(String replacement) {
        if (!isPending()) {
            super.replaceSelection(replacement);
        }
    }

    // ---- the checks

    /** Checks again what the field shows: after something a check reads changed in a way the field cannot see. */
    public void refresh() {
        boolean isPending = isPending();
        String text = getTextOrEmpty();
        boolean isEdited;
        List<Message> found = new ArrayList<>();
        candidate = null;
        if (isPending) {
            isEdited = false;
            candidate = pendingValue != null ? pendingValue : getValue();
            support.check(candidate, found);
        } else if (text.equals(format(getValue()))) {
            isEdited = false;
            candidate = getValue();
            support.check(candidate, found);
        } else if (withoutUnit(text).isEmpty()) {
            isEdited = getValue() != null;
            support.check(null, found);
        } else {
            try {
                candidate = parse(text);
                isEdited = !Objects.equals(candidate, getValue());
                support.check(candidate, found);
            } catch (RuntimeException e) {
                isEdited = true;
                String m = e.getMessage();
                found.add(Message.error(m == null || m.isEmpty() ? Words.get("field.notAValue") : m));
            }
        }
        support.show(found, isEdited, isPending, !isEditable());
    }

    // ---- helpers

    /** {@code v} as the text shows it: the converter's, and the unit after it when the unit is in the text. */
    private String format(T v) {
        String s = getConverter().toString(v);
        if (s == null || s.isEmpty()) {
            return "";
        }
        return getUnitPlacement() == UnitPlacement.IN_TEXT && !unit().isEmpty() ? s + " " + unit() : s;
    }

    /** Typed text as a value: the unit, typed or not, is the field's to take off; the rest is the converter's. */
    private T parse(String text) {
        return getConverter().fromString(unit().isEmpty() ? text : withoutUnit(text));      // no unit: the text as typed
    }

    /** {@code text} trimmed, without the field's unit at its end (typed with a space or without, exactly as the unit is). */
    private String withoutUnit(String text) {
        String t = text == null ? "" : text.trim();
        String u = unit();
        if (!u.isEmpty() && t.endsWith(u)) {
            t = t.substring(0, t.length() - u.length()).trim();
        }
        return t;
    }

    private String unit() {
        String u = support.unit.get();
        return u == null ? "" : u.trim();
    }

    // ---- the unit, inside the box

    private void onUnit() {
        unitText.setText(unit());
        if (Objects.equals(getText(), written) || !isEditable() || isPending()) {     // the field's own text, not the person's
            setTextQuietly(format(getValue()));
        }
        unitRoom();
        refresh();
    }

    private boolean unitInside() {
        return getUnitPlacement() == UnitPlacement.INSIDE && !unit().isEmpty();
    }

    /**
     * Makes room for the unit inside the box: a transparent border on the right as wide as the unit and a gap, which
     * narrows the text area as the field's padding does, and leaves the padding to the stylesheet.
     */
    private void unitRoom() {
        if (unitInside()) {
            double w = Math.ceil(unitText.getLayoutBounds().getWidth() + unitGap());
            setBorder(new Border(new BorderStroke(Color.TRANSPARENT, BorderStrokeStyle.SOLID, CornerRadii.EMPTY,
                    new BorderWidths(0, w, 0, 0))));
        } else if (getBorder() != null && getBorder().getStrokes().size() == 1
                && getBorder().getStrokes().get(0).getRightStroke() == Color.TRANSPARENT) {
            setBorder(null);
        }
        requestLayout();
    }

    private double unitGap() {
        return Math.round(getFont().getSize() * 0.3);
    }

    /** Keeps the unit among the field's children, whatever skin it has. */
    private void adoptUnit() {
        getChildren().remove(unitText);
        if (getSkin() != null) {
            getChildren().add(unitText);
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (getSkin() != null && !getChildren().contains(unitText)) {
            adoptUnit();
        }
        boolean inside = unitInside();
        unitText.setVisible(inside);
        if (inside) {
            double room = getBorder() == null ? 0 : getBorder().getInsets().getRight();
            double needed = Math.ceil(unitText.getLayoutBounds().getWidth() + unitGap());
            if (Math.abs(room - needed) > 0.5) {         // the font changed: the unit's room with it
                unitRoom();
            }
            double x = getWidth() - getPadding().getRight() - unitText.getLayoutBounds().getWidth();
            unitText.relocate(Math.round(x), 0);
            unitText.setLayoutY(Math.round(getBaselineOffset()));
        }
    }

    /**
     * A label showing this field's unit, for a layout to place beside it when the unit is shown {@link UnitPlacement#OUTSIDE}:
     * style class {@code lad-unit}, {@code labelFor} this field. It follows the unit.
     */
    public Label unitLabel() {
        Label l = new Label();
        l.textProperty().bind(support.unit);
        l.getStyleClass().add("lad-unit");
        l.setLabelFor(this);
        return l;
    }

    private String getTextOrEmpty() {
        String t = getText();
        return t == null ? "" : t;
    }

    /** Whether the text is exactly the value as the converter writes it. */
    private boolean textIsTheValue() {
        return getTextOrEmpty().equals(format(getValue()));
    }

    /** Whether the text is {@code v}: written the converter's way, or another way to write it. */
    private boolean textIs(T v) {
        String text = getTextOrEmpty();
        if (text.equals(format(v))) {
            return true;
        }
        if (withoutUnit(text).isEmpty()) {
            return v == null;
        }
        try {
            return Objects.equals(parse(text), v);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void setTextQuietly(String text) {
        settingText = true;
        try {
            written = text;
            setText(text);
        } finally {
            settingText = false;
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadTextField.class.getResource("lad-text-field.css").toExternalForm();
    }

    // ---- properties

    @Override
    public ObjectProperty<T> valueProperty() {
        return value;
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
    public ObservableMap<String, Validator<? super T>> getValidators() {
        return support.validators;
    }

    /** Adds or replaces the check named {@code name}; returns this field. */
    public LadTextField<T> validate(String name, Validator<? super T> validator) {
        support.validators.put(name, validator);
        return this;
    }

    @Override
    public ObjectProperty<CommitHandler<T>> commitHandlerProperty() {
        return commitHandler;
    }

    @Override
    public BooleanProperty pendingProperty() {
        return pending;
    }

    public ObjectProperty<StringConverter<T>> converterProperty() {
        return converter;
    }

    public StringConverter<T> getConverter() {
        return converter.get();
    }

    public void setConverter(StringConverter<T> value) {
        converter.set(Objects.requireNonNull(value));
    }

    /** The value's unit ("kg", "%"), empty for none: shown as {@link #unitPlacementProperty() placed}, and said to a screen reader. */
    public StringProperty unitProperty() {
        return support.unit;
    }

    public String getUnit() {
        return support.unit.get();
    }

    public void setUnit(String value) {
        support.unit.set(value == null ? "" : value);
    }

    /** Where the unit is shown: {@link UnitPlacement#INSIDE} the box after the text, by default. */
    public ObjectProperty<UnitPlacement> unitPlacementProperty() {
        return unitPlacement;
    }

    public UnitPlacement getUnitPlacement() {
        return unitPlacement.get();
    }

    public void setUnitPlacement(UnitPlacement value) {
        unitPlacement.set(Objects.requireNonNull(value));
    }

    /** The unit, drawn inside the box: for tests and an app's look-up. */
    Text unitNode() {
        return unitText;
    }

    public ObjectProperty<CommitPolicy> commitPolicyProperty() {
        return commitPolicy;
    }

    public CommitPolicy getCommitPolicy() {
        return commitPolicy.get();
    }

    public void setCommitPolicy(CommitPolicy value) {
        commitPolicy.set(value);
    }

    public ObjectProperty<MessageDisplay> messageDisplayProperty() {
        return support.messageDisplay;
    }

    public MessageDisplay getMessageDisplay() {
        return support.messageDisplay.get();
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

    public String getHelp() {
        return support.help.get();
    }

    public void setHelp(String value) {
        support.help.set(value);
    }
}
