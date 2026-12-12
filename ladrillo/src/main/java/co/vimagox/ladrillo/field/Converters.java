package co.vimagox.ladrillo.field;

import javafx.util.StringConverter;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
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
        return integer("Not a whole number");
    }

    public static StringConverter<Integer> integer(String message) {
        return new StringConverter<Integer>() {
            @Override
            public String toString(Integer value) {
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer fromString(String text) {
                String t = text.trim();
                if (!INTEGER.matcher(t).matches()) {
                    throw new IllegalArgumentException(message);
                }
                try {
                    return Integer.valueOf(t.startsWith("+") ? t.substring(1) : t);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(message);
                }
            }
        };
    }

    /**
     * A decimal number shown with {@code pattern} ({@link DecimalFormat}'s, always with a {@code .}) and {@code unit} after it
     * ("12.5 kg"); typing the unit is optional. {@code unit} may be empty.
     */
    public static StringConverter<Double> decimal(String pattern, String unit) {
        return decimal(pattern, unit, "Not a number");
    }

    public static StringConverter<Double> decimal(String pattern, String unit, String message) {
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
                    throw new IllegalArgumentException(message);
                }
                double d = Double.parseDouble(t);
                if (Double.isInfinite(d)) {
                    throw new IllegalArgumentException(message);
                }
                return d == 0 ? 0.0 : d;   // no -0
            }
        };
    }
}
