package co.vimagox.ladrillo.display;

import java.util.ArrayList;
import java.util.List;

/** A stretch of a meter's range and what a value in it means. */
public final class Zone {

    /** What a value in a zone means; each a style class and a pseudo-class on the meter. */
    public enum Kind {
        GOOD, WARNING, CRITICAL, NEUTRAL;

        String styleClass() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final double from;
    private final double to;
    private final Kind kind;

    public Zone(double from, double to, Kind kind) {
        this.from = Math.min(from, to);
        this.to = Math.max(from, to);
        this.kind = kind;
    }

    public double getFrom() {
        return from;
    }

    public double getTo() {
        return to;
    }

    public Kind getKind() {
        return kind;
    }

    /**
     * The zones from up to four marks ({@code NaN} for one not set, or one outside the range): critical below
     * {@code criticalLow}, warning up to {@code warningLow}, good in the middle, warning from {@code warningHigh}, critical
     * from {@code criticalHigh}.
     */
    public static List<Zone> fromMarks(double min, double max, double criticalLow, double warningLow, double warningHigh,
                                       double criticalHigh) {
        double cl = inside(criticalLow, min, max);
        double wl = inside(warningLow, min, max);
        double wh = inside(warningHigh, min, max);
        double ch = inside(criticalHigh, min, max);
        List<Zone> zones = new ArrayList<>();
        double at = min;
        if (!Double.isNaN(cl)) {
            zones.add(new Zone(at, cl, Kind.CRITICAL));
            at = cl;
        }
        if (!Double.isNaN(wl)) {
            zones.add(new Zone(at, wl, Kind.WARNING));
            at = wl;
        }
        double goodTo = !Double.isNaN(wh) ? wh : !Double.isNaN(ch) ? ch : max;
        zones.add(new Zone(at, goodTo, Kind.GOOD));
        at = goodTo;
        if (!Double.isNaN(wh)) {
            double end = !Double.isNaN(ch) ? ch : max;
            zones.add(new Zone(at, end, Kind.WARNING));
            at = end;
        }
        if (!Double.isNaN(ch)) {
            zones.add(new Zone(at, max, Kind.CRITICAL));
        }
        zones.removeIf(z -> z.to - z.from <= 0);
        return zones;
    }

    private static double inside(double mark, double min, double max) {
        return Double.isNaN(mark) || mark <= min || mark >= max ? Double.NaN : mark;
    }

    @Override
    public String toString() {
        return kind + "[" + from + ", " + to + "]";
    }
}
