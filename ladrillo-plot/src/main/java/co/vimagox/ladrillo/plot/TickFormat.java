package co.vimagox.ladrillo.plot;

import co.vimagox.ladrillo.Words;

/**
 * How an axis writes its numbers: the labels of its ticks, all at once so they can share a precision or a prefix, and a
 * single value read off the plot (a hover, a measurement line). Numbers are written in the language of
 * {@link Words#getLocale()}.
 */
public interface TickFormat {

    /**
     * The labels of {@code ticks}, which are {@code step} apart ({@code NaN} when the distance grows, as between decades on
     * a logarithmic axis).
     */
    String[] labels(double[] ticks, double step);

    /** One value, read off the plot where a pixel is {@code resolution} wide in the axis's units. */
    String value(double value, double resolution);

    /** Plain decimals, as many as the distance between ticks needs. */
    static TickFormat decimal() {
        return decimal("");
    }

    /** Plain decimals followed by {@code unit} ("12.5 kg"); an empty unit writes the number alone. */
    static TickFormat decimal(String unit) {
        return new TickFormat() {
            @Override
            public String[] labels(double[] ticks, double step) {
                String[] out = new String[ticks.length];
                for (int i = 0; i < ticks.length; i++) {
                    double s = Double.isNaN(step) ? Math.abs(ticks[i]) : step;
                    out[i] = Formats.number(ticks[i], Formats.decimalsFor(s)) + Formats.suffix("", unit);
                }
                return out;
            }

            @Override
            public String value(double value, double resolution) {
                return Formats.number(value, Formats.decimalsFor(resolution)) + Formats.suffix("", unit);
            }
        };
    }

    /**
     * Engineering notation: a prefix for each power of a thousand, one shared by every label of an axis ("50 ms, 100 ms,
     * 150 ms"), while a single value carries its own. {@code unit} follows the prefix; it is only a word to the plot.
     * Decades on a logarithmic axis each take their own prefix ("1 mm, 10 mm, 100 mm, 1 m").
     */
    static TickFormat engineering(String unit) {
        return new TickFormat() {
            @Override
            public String[] labels(double[] ticks, double step) {
                String[] out = new String[ticks.length];
                if (Double.isNaN(step)) {
                    for (int i = 0; i < ticks.length; i++) {
                        out[i] = value(ticks[i], Math.abs(ticks[i]));
                    }
                    return out;
                }
                double largest = 0;
                for (double t : ticks) {
                    largest = Math.max(largest, Math.abs(t));
                }
                int exp = Formats.engineeringExponent(largest);
                double scale = Math.pow(10, exp);
                int decimals = Formats.decimalsFor(step / scale);
                for (int i = 0; i < ticks.length; i++) {
                    out[i] = Formats.number(ticks[i] / scale, decimals) + Formats.suffix(Formats.prefix(exp), unit);
                }
                return out;
            }

            @Override
            public String value(double value, double resolution) {
                int exp = Formats.engineeringExponent(Math.abs(value));
                double scale = Math.pow(10, exp);
                return Formats.number(value / scale, Formats.decimalsFor(resolution / scale))
                        + Formats.suffix(Formats.prefix(exp), unit);
            }
        };
    }
}
