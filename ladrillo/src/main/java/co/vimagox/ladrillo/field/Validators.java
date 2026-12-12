package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.Observable;
import javafx.beans.value.ObservableValue;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The common checks. Each has a default message, in English, and an overload that takes the message to show instead (a
 * function of the bound for the ones with a bound, so a translated message can name it).
 */
public final class Validators {

    private Validators() {
    }

    /** Not empty. */
    public static <T> Validator<T> required() {
        return v -> isEmpty(v) ? Message.error(Words.get("field.required")) : null;
    }

    private static boolean isEmpty(Object v) {
        return v == null || (v instanceof String && ((String) v).trim().isEmpty());
    }

    public static <T> Validator<T> required(String message) {
        return v -> isEmpty(v) ? Message.error(message) : null;
    }

    /** At least {@code min}. */
    public static <T extends Number> Validator<T> atLeast(Number min) {
        return atLeast(constant(min), b -> Words.get("field.atLeast", tidy(b)));
    }

    /** At least a bound that may change (another field's value, a value from the other side): {@code null} means none. */
    public static <T extends Number> Validator<T> atLeast(ObservableValue<? extends Number> min, Function<Number, String> message) {
        return bounded(min, (v, b) -> v.doubleValue() >= b.doubleValue(), message);
    }

    /** At most {@code max}. */
    public static <T extends Number> Validator<T> atMost(Number max) {
        return atMost(constant(max), b -> Words.get("field.atMost", tidy(b)));
    }

    /** At most a bound that may change; {@code null} means none. */
    public static <T extends Number> Validator<T> atMost(ObservableValue<? extends Number> max, Function<Number, String> message) {
        return bounded(max, (v, b) -> v.doubleValue() <= b.doubleValue(), message);
    }

    /** Text that matches {@code regex} as a whole. */
    public static Validator<String> pattern(String regex, String message) {
        Pattern p = Pattern.compile(regex);
        return v -> v == null || p.matcher(v).matches() ? null : Message.error(message);
    }

    /** Any rule of the app's: {@code ok} false gives {@code message}, with the {@code severity} it is given. */
    public static <T> Validator<T> rule(Predicate<? super T> ok, Message message) {
        return v -> v == null || ok.test(v) ? null : message;
    }

    private interface Bound {
        boolean holds(Number value, Number bound);
    }

    private static <T extends Number> Validator<T> bounded(ObservableValue<? extends Number> bound, Bound test,
                                                           Function<Number, String> message) {
        return new Validator<T>() {
            @Override
            public Message validate(T value) {
                Number b = bound.getValue();
                return value == null || b == null || test.holds(value, b) ? null : Message.error(message.apply(b));
            }

            @Override
            public List<Observable> dependencies() {
                return Collections.<Observable>singletonList(bound);
            }
        };
    }

    private static ObservableValue<Number> constant(Number n) {
        return new javafx.beans.property.ReadOnlyObjectWrapper<Number>(n).getReadOnlyProperty();
    }

    /** 6.0 as "6", 0.25 as "0.25". */
    static String tidy(Number n) {
        if (n instanceof Double || n instanceof Float) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                return String.valueOf(d);
            }
            return new BigDecimal(String.valueOf(d)).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(n);
    }
}
