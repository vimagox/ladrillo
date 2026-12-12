package co.vimagox.ladrillo.field;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;

/**
 * What every Ladrillo field offers, whatever its control: a typed value, the person's edit, the checks and what they say,
 * what describes it, and where its commits go. A form, a test or an agent handles any field through this. Every entry is a
 * JavaFX property or a call: nothing here is about a schema, or about how a value is sent anywhere.
 *
 * <p>Where the value goes is two hooks, the same for every field: a {@linkplain #commitHandlerProperty() commit handler},
 * which takes the person's commits in place of the field's value, and {@linkplain #pendingProperty() pending}, while the
 * field waits and takes no input. A submission attaches through them ({@code Submission.attach(field)}); so can anything else.
 *
 * @param <T> the value's type, the app's
 */
public interface LadField<T> {

    /** The value: the app's. With a commit handler, the handler's (the answer it last had). */
    ObjectProperty<T> valueProperty();

    default T getValue() {
        return valueProperty().get();
    }

    default void setValue(T value) {
        valueProperty().set(value);
    }

    /** Whether the field shows an edit: text that is not the value (another way to write the same value is not an edit). */
    ReadOnlyBooleanProperty editedProperty();

    /** Whether no check says {@linkplain Message.Severity#ERROR error} about what the field shows now. */
    ReadOnlyBooleanProperty validProperty();

    /** What the checks say about what the field shows now, errors first. */
    ObservableList<Message> getMessages();

    /** The checks, by name, run in their order. */
    ObservableMap<String, Validator<? super T>> getValidators();

    /** Takes the edit as the value, or gives it to the commit handler: false when there is nothing to take or an error stops it. */
    boolean commit();

    /** Drops the edit: the field shows the value again. */
    void revert();

    /** Where commits go: {@code null}, the field's own value (the default), or a handler that takes them in its place. */
    ObjectProperty<CommitHandler<T>> commitHandlerProperty();

    default CommitHandler<T> getCommitHandler() {
        return commitHandlerProperty().get();
    }

    default void setCommitHandler(CommitHandler<T> handler) {
        commitHandlerProperty().set(handler);
    }

    /**
     * Whether a commit is out and the field waits: it shows what was committed, takes no input (its {@code editable} stays the
     * app's) and shows {@code :pending}. When it stops waiting the field shows its value again. Set by a commit handler, or by
     * the app for any wait of its own.
     */
    BooleanProperty pendingProperty();

    default boolean isPending() {
        return pendingProperty().get();
    }

    default void setPending(boolean pending) {
        pendingProperty().set(pending);
    }

    /** The words that name the field, for whoever lays it out, and its accessible text unless the app sets its own. */
    StringProperty labelProperty();

    /** A sentence about the field, for whoever lays it out, and its accessible help when no message is shown and the app set none. */
    StringProperty helpProperty();
}
