package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Settlement;
import co.vimagox.ladrillo.submit.Submission;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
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
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * A text field with a typed value: a {@link TextField} whose text is the person's edit of a value of the app's type, through
 * a converter, with checks and their messages.
 *
 * <p>The person types; the field says at once whether the text is a value and what the {@linkplain #getValidators() checks}
 * say about it ({@code :edited}, {@code :invalid}, {@code :warning}). Enter or leaving the field {@linkplain #commit()
 * commits} the edit when no check says error; Escape {@linkplain #revert() drops} it. Nothing is changed silently: a value
 * out of range is invalid, with its message, and stays as typed.
 *
 * <p>With a {@linkplain #submissionProperty() submission} the value is the other side's: a commit submits the edit, the field
 * shows {@code :submitting} and takes no input (it keeps the focus, and {@code editable} stays the app's) until the answer or
 * the timeout, then shows the answered
 * value. An answer that comes while the person is typing is taken as the value and leaves the typing alone.
 *
 * <p>Style class {@code lad-text-field} (and {@code text-field}); pseudo-classes {@code :edited}, {@code :invalid},
 * {@code :warning}, {@code :submitting}, {@code :read-only}; looked-up colours {@code -lad-edited}, {@code -lad-invalid},
 * {@code -lad-warning}, {@code -lad-pending}.
 *
 * <p>With a {@link MessageDisplay#TOOLTIP} (the default) the field owns its tooltip.
 *
 * @param <T> the value's type, the app's
 */
public class LadTextField<T> extends TextField implements LadField<T> {

    /** When the edit is taken as the value. */
    public enum CommitPolicy {
        /** On Enter, and when the field loses the focus (the default). */
        ENTER_OR_FOCUS_LOSS,
        /** At every change of the text that no check says error about. Meant for fields without a submission. */
        EVERY_CHANGE,
        /** Only when {@link #commit()} is called. */
        EXPLICIT
    }

    /** Where the field shows what its checks say. */
    public enum MessageDisplay {
        /** In the field's tooltip (the default). */
        TOOLTIP,
        /** Nowhere: whoever lays the field out shows {@link #getMessages()}. */
        NONE
    }

    private static final PseudoClass EDITED = PseudoClass.getPseudoClass("edited");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private static final PseudoClass WARNING = PseudoClass.getPseudoClass("warning");
    private static final PseudoClass SUBMITTING = PseudoClass.getPseudoClass("submitting");
    private static final PseudoClass READ_ONLY = PseudoClass.getPseudoClass("read-only");

    private final ObjectProperty<StringConverter<T>> converter;
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ReadOnlyBooleanWrapper edited = new ReadOnlyBooleanWrapper(this, "edited");
    private final ReadOnlyBooleanWrapper valid = new ReadOnlyBooleanWrapper(this, "valid", true);
    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private final ObservableList<Message> messagesView = FXCollections.unmodifiableObservableList(messages);
    private final ObservableMap<String, Validator<? super T>> validators = FXCollections.observableMap(new LinkedHashMap<>());
    private final ObjectProperty<Submission<T>> submission = new SimpleObjectProperty<>(this, "submission");
    private final ObjectProperty<CommitPolicy> commitPolicy = new SimpleObjectProperty<>(this, "commitPolicy", CommitPolicy.ENTER_OR_FOCUS_LOSS);
    private final ObjectProperty<MessageDisplay> messageDisplay = new SimpleObjectProperty<>(this, "messageDisplay", MessageDisplay.TOOLTIP);
    private final StringProperty label = new SimpleStringProperty(this, "label");
    private final StringProperty help = new SimpleStringProperty(this, "help");

    private final Tooltip messageTooltip = new Tooltip();
    private final InvalidationListener recheck = o -> refresh();
    private final List<Observable> watched = new ArrayList<>();
    private final ChangeListener<T> answeredListener = (o, was, now) -> value.set(now);
    private final ChangeListener<Submission.State> stateListener = (o, was, now) -> onSubmissionState(now);
    private final Consumer<Settlement<T>> settlementListener = this::onSettlement;

    private T candidate;              // the text as a value, when it is one
    private boolean settingText;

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
        submission.addListener((o, was, now) -> onSubmission(was, now));
        editableProperty().addListener(recheck);
        messageDisplay.addListener(recheck);
        help.addListener(recheck);
        accessibleTextProperty().bind(label);

        addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        focusedProperty().addListener((o, was, now) -> {
            if (!now && isEdited() && getCommitPolicy() != CommitPolicy.EXPLICIT) {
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

    @Override
    public boolean commit() {
        Submission<T> s = getSubmission();
        if (s != null && s.isSubmitting()) {
            return false;
        }
        refresh();
        if (!isEdited() || !isValid()) {
            return false;
        }
        T v = candidate;
        if (Objects.equals(v, getValue())) {        // another way to write the same value
            setTextQuietly(format(v));
            refresh();
            return false;
        }
        if (s != null) {
            setTextQuietly(format(v));
            boolean sent = s.submit(v);
            refresh();
            return sent;
        }
        value.set(v);
        setTextQuietly(format(v));
        refresh();
        return true;
    }

    @Override
    public void revert() {
        setTextQuietly(format(getValue()));
        refresh();
        selectAll();
    }

    private void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.ENTER && getCommitPolicy() != CommitPolicy.EXPLICIT && isEdited()) {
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
        if (getCommitPolicy() == CommitPolicy.EVERY_CHANGE && isEdited() && isValid()) {
            commit();
        }
    }

    private void onValue(T was, T now) {
        // the person's edit stays when the value changes under it; otherwise the field shows the new value
        if (getTextOrEmpty().equals(format(was)) || !isEditable() || isSubmitting()) {
            setTextQuietly(format(now));
        }
        refresh();
    }

    // ---- the submission

    private void onSubmission(Submission<T> was, Submission<T> now) {
        if (was != null) {
            was.answeredProperty().removeListener(answeredListener);
            was.stateProperty().removeListener(stateListener);
            was.removeSettlementListener(settlementListener);
        }
        if (now != null) {
            now.answeredProperty().addListener(answeredListener);
            now.stateProperty().addListener(stateListener);
            now.addSettlementListener(settlementListener);
            value.set(now.getAnswered());
            onSubmissionState(now.getState());
        } else {
            onSubmissionState(Submission.State.IDLE);
        }
    }

    private void onSubmissionState(Submission.State state) {
        refresh();
    }

    private boolean isSubmitting() {
        Submission<T> s = getSubmission();
        return s != null && s.isSubmitting();
    }

    /** Ignored while a request is out: typing, pasting and deleting all come here, and the field takes no input then. */
    @Override
    public void replaceText(int start, int end, String text) {
        if (!isSubmitting()) {
            super.replaceText(start, end, text);
        }
    }

    /** Ignored while a request is out, as {@link #replaceText}. */
    @Override
    public void replaceSelection(String replacement) {
        if (!isSubmitting()) {
            super.replaceSelection(replacement);
        }
    }

    private void onSettlement(Settlement<T> s) {
        if (s.getReason() != Settlement.Reason.UPDATED) {     // the end of a request: show the value as it is now
            setTextQuietly(format(getValue()));
        }
        refresh();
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
        Submission<T> s = getSubmission();
        boolean submitting = s != null && s.isSubmitting();
        String text = getTextOrEmpty();
        boolean isEdited = !submitting && !text.equals(format(getValue()));

        List<Message> found = new ArrayList<>();
        candidate = null;
        if (!isEdited) {
            candidate = submitting ? s.getRequested() : getValue();
            check(candidate, found);
        } else if (!text.trim().isEmpty()) {
            try {
                candidate = getConverter().fromString(text);
                check(candidate, found);
            } catch (RuntimeException e) {
                String m = e.getMessage();
                found.add(Message.error(m == null || m.isEmpty() ? "Not a valid value" : m));
            }
        } else {
            check(null, found);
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
        pseudoClassStateChanged(SUBMITTING, submitting);
        pseudoClassStateChanged(READ_ONLY, !isEditable());

        String said = found.stream().map(Message::getText).collect(Collectors.joining("\n"));
        setAccessibleHelp(said.isEmpty() ? getHelp() : said);
        if (getMessageDisplay() == MessageDisplay.TOOLTIP && !said.isEmpty()) {
            messageTooltip.setText(said);
            if (getTooltip() != messageTooltip) {
                setTooltip(messageTooltip);
            }
        } else if (getTooltip() == messageTooltip) {
            setTooltip(null);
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
    public ObjectProperty<Submission<T>> submissionProperty() {
        return submission;
    }

    public Submission<T> getSubmission() {
        return submission.get();
    }

    public void setSubmission(Submission<T> value) {
        submission.set(value);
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
