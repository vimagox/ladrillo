package co.vimagox.ladrillo.plot;

import java.util.ArrayList;
import java.util.List;

/** Where an axis puts its ticks: round values from the 1-2-5 sequence, or decades on a logarithmic axis. */
final class Ticks {

    /** The values that carry a label. */
    final double[] major;
    /** Fainter lines between them, without labels. */
    final double[] minor;
    /** The distance between major ticks; NaN for decades, whose distance grows. */
    final double step;

    private Ticks(double[] major, double[] minor, double step) {
        this.major = major;
        this.minor = minor;
        this.step = step;
    }

    /** About {@code count} round ticks between {@code lo} and {@code hi}. */
    static Ticks linear(double lo, double hi, int count) {
        if (!(hi > lo) || Double.isInfinite(hi - lo)) {
            return new Ticks(new double[0], new double[0], Double.NaN);
        }
        double step = niceStep((hi - lo) / Math.max(1, count));
        double first = Math.ceil(lo / step - 1e-9) * step;
        List<Double> out = new ArrayList<>();
        for (int i = 0; ; i++) {
            double v = first + i * step;
            if (v > hi + step * 1e-9) {
                break;
            }
            // a value next to zero is zero, not 1e-17
            out.add(Math.abs(v) < step * 1e-9 ? 0 : v);
            if (i > 1000) {
                break;
            }
        }
        return new Ticks(toArray(out), new double[0], step);
    }

    /**
     * Ticks for a logarithmic axis from {@code lo} to {@code hi} (both above zero): a tick at each power of ten and a
     * minor line at 2 to 9 times it, or round ticks when less than two decades are in view.
     */
    static Ticks log(double lo, double hi, int count) {
        if (!(lo > 0) || !(hi > lo)) {
            return new Ticks(new double[0], new double[0], Double.NaN);
        }
        double decades = Math.log10(hi / lo);
        if (decades < 2) {
            Ticks round = linear(lo, hi, count);
            List<Double> keep = new ArrayList<>();
            for (double v : round.major) {
                if (v > 0) {
                    keep.add(v);
                }
            }
            return new Ticks(toArray(keep), new double[0], round.step);
        }
        int from = (int) Math.ceil(Math.log10(lo) - 1e-9);
        int to = (int) Math.floor(Math.log10(hi) + 1e-9);
        // many decades: a label on every second, third ... so they do not crowd
        int every = Math.max(1, (int) Math.ceil((to - from + 1) / (double) Math.max(2, count)));
        List<Double> major = new ArrayList<>();
        List<Double> minor = new ArrayList<>();
        for (int d = from - 1; d <= to; d++) {
            double base = Math.pow(10, d);
            if (d >= from && (d - from) % every == 0) {
                major.add(base);
            }
            if (every == 1) {
                for (int m = 2; m <= 9; m++) {
                    double v = m * base;
                    if (v >= lo && v <= hi) {
                        minor.add(v);
                    }
                }
            } else if (d >= from && (d - from) % every != 0) {
                minor.add(base);
            }
        }
        return new Ticks(toArray(major), toArray(minor), Double.NaN);
    }

    /** The round step (1, 2 or 5 times a power of ten) nearest above {@code raw}. */
    static double niceStep(double raw) {
        double exp = Math.floor(Math.log10(raw));
        double base = Math.pow(10, exp);
        double f = raw / base;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10;
        return nice * base;
    }

    private static double[] toArray(List<Double> list) {
        double[] a = new double[list.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = list.get(i);
        }
        return a;
    }
}
