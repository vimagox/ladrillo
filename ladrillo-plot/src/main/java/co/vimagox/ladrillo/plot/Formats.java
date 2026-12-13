package co.vimagox.ladrillo.plot;

import co.vimagox.ladrillo.Words;

import java.text.NumberFormat;

/** The number writing the formats share. */
final class Formats {

    private static final String[] PREFIXES = {"f", "p", "n", "µ", "m", "", "k", "M", "G", "T"};

    private Formats() {
    }

    static String number(double value, int decimals) {
        if (Double.isNaN(value)) {
            return "–";
        }
        NumberFormat f = NumberFormat.getNumberInstance(Words.getLocale());
        f.setGroupingUsed(false);
        f.setMinimumFractionDigits(decimals);
        f.setMaximumFractionDigits(decimals);
        String s = f.format(value);
        // "-0" reads as a mistake
        return s.matches("-0([.,]0*)?") ? s.substring(1) : s;
    }

    /** As many decimals as a distance of {@code step} needs: 0 for 5, 1 for 0.5, 2 for 0.25 ... at most 9. */
    static int decimalsFor(double step) {
        if (!(step > 0) || Double.isInfinite(step)) {
            return 0;
        }
        int d = (int) Math.ceil(-Math.log10(step) - 1e-9);
        return Math.max(0, Math.min(9, d));
    }

    /** The power of a thousand (as a power of ten, from -15 to 12) that puts {@code largest} between 1 and 1000. */
    static int engineeringExponent(double largest) {
        if (!(largest > 0) || Double.isInfinite(largest)) {
            return 0;
        }
        int exp = (int) Math.floor(Math.log10(largest) / 3 + 1e-9) * 3;
        return Math.max(-15, Math.min(12, exp));
    }

    static String prefix(int exponent) {
        return PREFIXES[exponent / 3 + 5];
    }

    static String suffix(String prefix, String unit) {
        String word = prefix + (unit == null ? "" : unit);
        return word.isEmpty() ? "" : " " + word;
    }
}
