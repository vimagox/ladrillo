package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;

/**
 * What every Ladrillo field offers, whatever its control: a typed value, the person's edit, the checks and what they say,
 * what describes it, and where its value goes (kept, or {@linkplain Submission submitted}). A form, a test or an agent handles
 * any field through this. Every entry is a JavaFX property or a call: nothing here is about a schema.
 *
 * @param <T> the value's type, the app's
 */
public interface LadField<T> {

    /** The value: the app's. With a submission, the answered value; set it through the submission. */
    ObjectProperty<T> valueProperty();

    default T getValue() {
        return valueProperty().get();
    }

    default void setValue(T value) {
        valueProperty().set(value);
    }

    /** Whether the person's edit differs from the value (and is not yet committed). */
    ReadOnlyBooleanProperty editedProperty();

    /** Whether no check says {@linkplain Message.Severity#ERROR error} about what the field shows now. */
    ReadOnlyBooleanProperty validProperty();

    /** What the checks say about what the field shows now, errors first. */
    ObservableList<Message> getMessages();

    /** The checks, by name, run in their order. */
    ObservableMap<String, Validator<? super T>> getValidators();

    /** Takes the edit as the value (or submits it): false when there is nothing to take or an error stops it. */
    boolean commit();

    /** Drops the edit: the field shows the value again. */
    void revert();

    /** Where the value goes: {@code null} (the field keeps it) or a submission. */
    ObjectProperty<Submission<T>> submissionProperty();

    /** The words that name the field, for whoever lays it out, and its accessible text. */
    StringProperty labelProperty();

    /** A sentence about the field, for whoever lays it out, and its accessible help when no message is shown. */
    StringProperty helpProperty();
}
