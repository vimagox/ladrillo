package co.vimagox.ladrillo.field;

/**
 * Where a field's commits go in place of its own value: something slower than the screen, such as a submission
 * ({@code Submission.attach(field)}), or anything an app writes. A field with a handler never sets its value on a commit; the
 * handler does, when it has an answer, through {@link LadField#valueProperty()}, and holds the field
 * {@linkplain LadField#pendingProperty() pending} while it waits.
 *
 * @param <T> the value's type
 */
@FunctionalInterface
public interface CommitHandler<T> {

    /**
     * Takes {@code value}, an edit no check says error about and that differs from the field's value. Returns whether it was
     * taken; when it was not, the edit stays in the field as the person's.
     */
    boolean commit(T value);
}
