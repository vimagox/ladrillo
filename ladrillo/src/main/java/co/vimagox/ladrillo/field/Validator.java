package co.vimagox.ladrillo.field;

import javafx.beans.Observable;

import java.util.Collections;
import java.util.List;

/**
 * A check of a value: nothing ({@code null}) when it is fine, else a {@link Message}. A field holds its checks by name
 * ({@link LadField#getValidators()}), so a form, an app or an agent adds, replaces or removes one.
 *
 * <p>A check gets {@code null} for an empty field; only a check about emptiness ({@link Validators#required()}) should say
 * anything about it.
 *
 * @param <T> the value's type
 */
@FunctionalInterface
public interface Validator<T> {

    Message validate(T value);

    /** What the check also reads (a bound that is another field's value): the field checks again when one changes. */
    default List<Observable> dependencies() {
        return Collections.emptyList();
    }
}
