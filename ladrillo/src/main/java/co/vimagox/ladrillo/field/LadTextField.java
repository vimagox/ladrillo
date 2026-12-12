package co.vimagox.ladrillo.field;

import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.MapChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.PseudoClass;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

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

    /** Where the field shows what its checks say. */
    public enum MessageDisplay {
        /** In the field's tooltip, in place of the app's own while there are messages (the default). */
        TOOLTIP,
        /** Nowhere but the accessible help: whoever lays the field out shows {@link #getMessages()}. */
        NONE
    }

    private static final PseudoClass EDITED = PseudoClass.getPseudoClass("edited");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private static final PseudoClass WARNING = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass PENDING = PseudoClass.getPseudoClass("pending");
    private static final PseudoClass READ_ONLY = PseudoClass.getPseudoClass("read-only");

    private final ObjectProperty<StringConverter<T>> converter;
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ReadOnlyBooleanWrapper edited = new ReadOnlyBooleanWrapper(this, "edited");
    private final ReadOnlyBooleanWrapper valid = new ReadOnlyBooleanWrapper(this, "valid", true);
    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private final ObservableList<Message> messagesView = FXCollections.unmodifiableObservableList(messages);
    private final ObservableMap<String, Validator<? super T>> validators = FXCollections.observableMap(new LinkedHashMap<>());
    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final ObjectProperty<CommitPolicy> commitPolicy = new SimpleObjectProperty<>(this, "commitPolicy", CommitPolicy.AUTO);
    private final ObjectProperty<MessageDisplay> messageDisplay = new SimpleObjectProperty<>(this, "messageDisplay", MessageDisplay.TOOLTIP);
    private final StringProperty label = new SimpleStringProperty(this, "label");
    private final StringProperty help = new SimpleStringProperty(this, "help");

    private final Tooltip messageTooltip = new Tooltip();
    // reads what changed, so that it tells again next time (an observable not read since its last change says nothing more)
    private final InvalidationListener recheck = o -> {
        if (o instanceof ObservableValue) {
            ((ObservableValue<?>) o).getValue();
        }
        refresh();
    };
    private final List<Observable> watched = new ArrayList<>();

    private T candidate;              // the text as a value, when it is one
    private T pendingValue;           // what was committed, while pending
    private boolean settingText;
    // what the app set itself: shown whenever the field has nothing of its own to show there
    private boolean settingOwn;
    private Tooltip appTooltip;
    private String appAccessibleText;
    private String appAccessibleHelp;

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
        validators.addListener((MapChangeListener<String, Validator<? super T>>) c -> {
            rewatch();
            refresh();
        });
        pending.addListener((o, was, now) -> onPending(now));
        commitHandler.addListener(recheck);
        editableProperty().addListener(recheck);
        messageDisplay.addListener(recheck);
        help.addListener(recheck);
        label.addListener(recheck);
        tooltipProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appTooltip = now;
            }
        });
        accessibleTextProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appAccessibleText = now;
            }
        });
        accessibleHelpProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appAccessibleHelp = now;
            }
        });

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

    /** A field for a decimal number, shown with {@code pattern} and {@code unit} ({@link Converters#decimal}). */
    public static LadTextField<Double> forDecimal(String pattern, String unit) {
        return new LadTextField<>(Converters.decimal(pattern, unit));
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

    private void rewatch() {
        for (Observable o : watched) {
            o.removeListener(recheck);
        }
        watched.clear();
        for (Validator<? super T> v : validators.values()) {
            for (Observable o : v.dependencies()) {
                o.addListener(recheck);
                watched.add(o);
            }
        }
    }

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
            check(candidate, found);
        } else if (text.equals(format(getValue()))) {
            isEdited = false;
            candidate = getValue();
            check(candidate, found);
        } else if (text.trim().isEmpty()) {
            isEdited = getValue() != null;
            check(null, found);
        } else {
            try {
                candidate = getConverter().fromString(text);
                isEdited = !Objects.equals(candidate, getValue());
                check(candidate, found);
            } catch (RuntimeException e) {
                isEdited = true;
                String m = e.getMessage();
                found.add(Message.error(m == null || m.isEmpty() ? "Not a valid value" : m));
            }
        }
        found.sort((a, b) -> a.getSeverity().compareTo(b.getSeverity()));
        if (!found.equals(messages)) {
            messages.setAll(found);
        }
        boolean hasError = found.stream().anyMatch(Message::isError);
        boolean hasWarning = found.stream().anyMatch(m -> m.getSeverity() == Message.Severity.WARNING);

        edited.set(isEdited);
        valid.set(!hasError);
        pseudoClassStateChanged(EDITED, isEdited);
        pseudoClassStateChanged(INVALID, hasError);
        pseudoClassStateChanged(WARNING, !hasError && hasWarning);
        pseudoClassStateChanged(PENDING, isPending);
        pseudoClassStateChanged(READ_ONLY, !isEditable());
        showOwn(found);
    }

    /** The messages in the tooltip and the accessible help, the label as the accessible text: the app's own wherever it set them. */
    private void showOwn(List<Message> found) {
        String said = found.stream().map(Message::getText).collect(Collectors.joining("\n"));
        settingOwn = true;
        try {
            if (appAccessibleText == null && !Objects.equals(getAccessibleText(), getLabel())) {
                setAccessibleText(getLabel());
            }
            String helpNow = !said.isEmpty() ? said : appAccessibleHelp != null ? appAccessibleHelp : getHelp();
            if (!Objects.equals(getAccessibleHelp(), helpNow)) {
                setAccessibleHelp(helpNow);
            }
            if (getMessageDisplay() == MessageDisplay.TOOLTIP && !said.isEmpty()) {
                messageTooltip.setText(said);
                if (getTooltip() != messageTooltip) {
                    setTooltip(messageTooltip);
                }
            } else if (getTooltip() == messageTooltip) {
                setTooltip(appTooltip);
            }
        } finally {
            settingOwn = false;
        }
    }

    private void check(T v, List<Message> found) {
        for (Validator<? super T> validator : validators.values()) {
            Message m = validator.validate(v);
            if (m != null) {
                found.add(m);
            }
        }
    }

    // ---- helpers

    private String format(T v) {
        String s = getConverter().toString(v);
        return s == null ? "" : s;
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
        if (text.trim().isEmpty()) {
            return v == null;
        }
        try {
            return Objects.equals(getConverter().fromString(text), v);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void setTextQuietly(String text) {
        settingText = true;
        try {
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
        return edited.getReadOnlyProperty();
    }

    public boolean isEdited() {
        return edited.get();
    }

    @Override
    public ReadOnlyBooleanProperty validProperty() {
        return valid.getReadOnlyProperty();
    }

    public boolean isValid() {
        return valid.get();
    }

    @Override
    public ObservableList<Message> getMessages() {
        return messagesView;
    }

    @Override
    public ObservableMap<String, Validator<? super T>> getValidators() {
        return validators;
    }

    /** Adds or replaces the check named {@code name}; returns this field. */
    public LadTextField<T> validate(String name, Validator<? super T> validator) {
        validators.put(name, validator);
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
        return messageDisplay;
    }

    public MessageDisplay getMessageDisplay() {
        return messageDisplay.get();
    }

    public void setMessageDisplay(MessageDisplay value) {
        messageDisplay.set(value);
    }

    @Override
    public StringProperty labelProperty() {
        return label;
    }

    public String getLabel() {
        return label.get();
    }

    public void setLabel(String value) {
        label.set(value);
    }

    @Override
    public StringProperty helpProperty() {
        return help;
    }

    public String getHelp() {
        return help.get();
    }

    public void setHelp(String value) {
        help.set(value);
    }
}
