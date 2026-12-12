package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.MapChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.css.PseudoClass;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/**
 * What every field does the same way, whatever its control: the checks and what they say, the states' pseudo-classes, the
 * label and the help, and keeping the app's own tooltip, accessible text and accessible help. Each field holds one, and
 * says what it shows through {@link #show}; the field keeps its value, its edit and its commits.
 */
final class FieldSupport<T> {

    static final PseudoClass EDITED = PseudoClass.getPseudoClass("edited");
    static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    static final PseudoClass WARNING = PseudoClass.getPseudoClass("warning");
    static final PseudoClass PENDING = PseudoClass.getPseudoClass("pending");
    static final PseudoClass READ_ONLY = PseudoClass.getPseudoClass("read-only");

    private final Control control;
    private final BiConsumer<PseudoClass, Boolean> pseudoClass;

    final ReadOnlyBooleanWrapper edited;
    final ReadOnlyBooleanWrapper valid;
    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    final ObservableList<Message> messagesView = FXCollections.unmodifiableObservableList(messages);
    final ObservableMap<String, Validator<? super T>> validators = FXCollections.observableMap(new LinkedHashMap<>());
    final ObjectProperty<MessageDisplay> messageDisplay;
    final StringProperty label;
    final StringProperty help;
    final StringProperty unit;

    // reads what changed, so that it tells again next time (an observable not read since its last change says nothing more)
    final InvalidationListener recheck;
    private final List<Observable> watched = new ArrayList<>();

    private final Tooltip messageTooltip = new Tooltip();
    // what the app set itself: shown whenever the field has nothing of its own to show there
    private boolean settingOwn;
    private Tooltip appTooltip;
    private String appAccessibleText;
    private String appAccessibleHelp;

    /**
     * @param control     the field
     * @param pseudoClass the field's {@code pseudoClassStateChanged}
     * @param refresh     the field's own refresh: it checks what it shows and calls {@link #show}
     */
    FieldSupport(Control control, BiConsumer<PseudoClass, Boolean> pseudoClass, Runnable refresh) {
        this.control = control;
        this.pseudoClass = pseudoClass;
        edited = new ReadOnlyBooleanWrapper(control, "edited");
        valid = new ReadOnlyBooleanWrapper(control, "valid", true);
        messageDisplay = new SimpleObjectProperty<>(control, "messageDisplay", MessageDisplay.TOOLTIP);
        label = new SimpleStringProperty(control, "label");
        help = new SimpleStringProperty(control, "help");
        unit = new SimpleStringProperty(control, "unit", "");
        recheck = o -> {
            if (o instanceof ObservableValue) {
                ((ObservableValue<?>) o).getValue();
            }
            refresh.run();
        };

        validators.addListener((MapChangeListener<String, Validator<? super T>>) c -> {
            rewatch();
            refresh.run();
        });
        messageDisplay.addListener(recheck);
        help.addListener(recheck);
        label.addListener(recheck);
        unit.addListener(recheck);
        control.tooltipProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appTooltip = now;
            }
        });
        control.accessibleTextProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appAccessibleText = now;
            }
        });
        control.accessibleHelpProperty().addListener((o, was, now) -> {
            if (!settingOwn) {
                appAccessibleHelp = now;
            }
        });
    }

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

    /** Adds what the checks say about {@code v} to {@code found}. */
    void check(T v, List<Message> found) {
        for (Validator<? super T> validator : validators.values()) {
            Message m = validator.validate(v);
            if (m != null) {
                found.add(m);
            }
        }
    }

    /** Shows what the field found: its messages, errors first, and every state as a pseudo-class. */
    void show(List<Message> found, boolean isEdited, boolean isPending, boolean isReadOnly) {
        found.sort((a, b) -> a.getSeverity().compareTo(b.getSeverity()));
        if (!found.equals(messages)) {
            messages.setAll(found);
        }
        boolean hasError = found.stream().anyMatch(Message::isError);
        boolean hasWarning = found.stream().anyMatch(m -> m.getSeverity() == Message.Severity.WARNING);

        edited.set(isEdited);
        valid.set(!hasError);
        pseudoClass.accept(EDITED, isEdited);
        pseudoClass.accept(INVALID, hasError);
        pseudoClass.accept(WARNING, !hasError && hasWarning);
        pseudoClass.accept(PENDING, isPending);
        pseudoClass.accept(READ_ONLY, isReadOnly);
        showOwn(found);
    }

    /** The label, and the unit after it ("Weight, kg"), so a screen reader says the unit wherever it is shown. */
    private String accessibleText() {
        String u = unit.get() == null ? "" : unit.get().trim();
        if (u.isEmpty()) {
            return label.get();
        }
        return label.get() == null || label.get().isEmpty() ? u : Words.get("field.labelAndUnit", label.get(), u);
    }

    /** The messages in the tooltip and the accessible help, the label as the accessible text: the app's own wherever it set them. */
    private void showOwn(List<Message> found) {
        String said = found.stream().map(Message::getText).collect(Collectors.joining("\n"));
        settingOwn = true;
        try {
            String text = accessibleText();
            if (appAccessibleText == null && !Objects.equals(control.getAccessibleText(), text)) {
                control.setAccessibleText(text);
            }
            String helpNow = !said.isEmpty() ? said : appAccessibleHelp != null ? appAccessibleHelp : help.get();
            if (!Objects.equals(control.getAccessibleHelp(), helpNow)) {
                control.setAccessibleHelp(helpNow);
            }
            if (messageDisplay.get() == MessageDisplay.TOOLTIP && !said.isEmpty()) {
                messageTooltip.setText(said);
                if (control.getTooltip() != messageTooltip) {
                    control.setTooltip(messageTooltip);
                }
            } else if (control.getTooltip() == messageTooltip) {
                control.setTooltip(appTooltip);
            }
        } finally {
            settingOwn = false;
        }
    }
}
