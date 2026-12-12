package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.util.StringConverter;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Converters between a value and its text, for {@link LadTextField}. A converter's {@code fromString} throws an
 * {@link IllegalArgumentException} with a message for a person when the text is not a value; it is never given empty text
 * (an empty field is {@code null}).
 */
public final class Converters {

    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d+");
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?");

    private Converters() {
    }

    /** Text as it is. */
    public static StringConverter<String> text() {
        return new StringConverter<String>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : value;
            }

            @Override
            public String fromString(String text) {
                return text;
            }
        };
    }

    /** A whole number: digits with an optional sign, nothing else. */
    public static StringConverter<Integer> integer() {
        return integer(() -> Words.get("field.notAWholeNumber"));
    }

    public static StringConverter<Integer> integer(String message) {
        return integer(() -> message);
    }

    private static StringConverter<Integer> integer(Supplier<String> message) {
        return new StringConverter<Integer>() {
            @Override
            public String toString(Integer value) {
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer fromString(String text) {
                String t = text.trim();
                if (!INTEGER.matcher(t).matches()) {
                    throw new IllegalArgumentException(message.get());
                }
                try {
                    return Integer.valueOf(t.startsWith("+") ? t.substring(1) : t);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(message.get());
                }
            }
        };
    }

    /**
     * A decimal number shown with {@code pattern} ({@link DecimalFormat}'s, always with a {@code .}) and {@code unit} after it
     * ("12.5 kg"); typing the unit is optional. {@code unit} may be empty.
     */
    public static StringConverter<Double> decimal(String pattern, String unit) {
        return decimal(pattern, unit, () -> Words.get("field.notANumber"));
    }

    public static StringConverter<Double> decimal(String pattern, String unit, String message) {
        return decimal(pattern, unit, () -> message);
    }

    private static StringConverter<Double> decimal(String pattern, String unit, Supplier<String> message) {
        String u = unit == null ? "" : unit.trim();
        return new StringConverter<Double>() {
            @Override
            public String toString(Double value) {
                if (value == null) {
                    return "";
                }
                String n = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
                return u.isEmpty() ? n : n + " " + u;
            }

            @Override
            public Double fromString(String text) {
                String t = text.trim();
                if (!u.isEmpty() && t.endsWith(u)) {
                    t = t.substring(0, t.length() - u.length()).trim();
                }
                if (!DECIMAL.matcher(t).matches()) {
                    throw new IllegalArgumentException(message.get());
                }
                double d = Double.parseDouble(t);
                if (Double.isInfinite(d)) {
                    throw new IllegalArgumentException(message.get());
                }
                return d == 0 ? 0.0 : d;   // no -0
            }
        };
    }

    /**
     * A decimal number written and read the way {@code locale} writes it: {@code pattern} is {@link DecimalFormat}'s, its
     * {@code .} and {@code ,} standing for the language's decimal and grouping marks ("2,5" and "1.250,5" in Spanish).
     * The person may type the grouping or leave it out; anything else is not a number. Its unit is the field's.
     */
    public static StringConverter<Double> decimal(String pattern, Locale locale) {
        DecimalFormatSymbols marks = DecimalFormatSymbols.getInstance(locale);
        char point = marks.getDecimalSeparator();
        char groupMark = marks.getGroupingSeparator();
        return new StringConverter<Double>() {
            @Override
            public String toString(Double value) {
                return value == null ? "" : new DecimalFormat(pattern, marks).format(value);
            }

            @Override
            public Double fromString(String text) {
                String t = text.trim();
                char group = groupMark;
                if (Character.isSpaceChar(group)) {               // a no-break space: a typed space counts
                    t = t.replaceAll("\\p{Zs}", " ");
                    group = ' ';
                }
                int at = t.indexOf(point);
                String whole = at < 0 ? t : t.substring(0, at);
                String fraction = at < 0 ? "" : t.substring(at + 1);
                if (whole.indexOf(group) >= 0) {                  // grouping typed: only in threes ("1.250", never "2.5")
                    String digits = whole.replaceFirst("^[+-]", "");
                    if (!digits.matches("\\d{1,3}(" + Pattern.quote(String.valueOf(group)) + "\\d{3})+")) {
                        throw new IllegalArgumentException(Words.get("field.notANumber"));
                    }
                    whole = whole.replace(String.valueOf(group), "");
                }
                if (fraction.indexOf(point) >= 0 || fraction.indexOf(group) >= 0 || whole.indexOf('.') >= 0
                        || whole.indexOf(',') >= 0 || fraction.indexOf('.') >= 0 || fraction.indexOf(',') >= 0) {
                    throw new IllegalArgumentException(Words.get("field.notANumber"));
                }
                StringBuilder plain = new StringBuilder(whole);
                if (at >= 0) {
                    plain.append('.').append(fraction);
                }
                String n = plain.toString();
                if (!DECIMAL.matcher(n).matches()) {
                    throw new IllegalArgumentException(Words.get("field.notANumber"));
                }
                double d = Double.parseDouble(n);
                if (Double.isInfinite(d)) {
                    throw new IllegalArgumentException(Words.get("field.notANumber"));
                }
                return d == 0 ? 0.0 : d;
            }
        };
    }
}
