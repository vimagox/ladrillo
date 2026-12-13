package co.vimagox.ladrillo.diagnostics;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a bug report needs to say about where the app ran, as one block of text: the Java and JavaFX versions, the
 * system, the screens and their scale, memory and the collectors, the windows and their nodes, and the app's own lines.
 * It holds nothing about the person: no user name, no home folder, no paths.
 *
 * <p>{@link #collect()} reads it now; the screens and the windows are read only on the UI thread. {@link #add(String,
 * String)} adds a section of the app's; {@link #add(PulseWatch)} adds a pulse watch's gaps and stalls.
 */
public final class DiagnosticReport {

    private static final long MB = 1024 * 1024;

    private final Map<String, List<String>> sections = new LinkedHashMap<>();

    private DiagnosticReport() {
    }

    /** A report of now. */
    public static DiagnosticReport collect() {
        DiagnosticReport r = new DiagnosticReport();
        r.line("Java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ", "
                + System.getProperty("java.vm.name") + ")");
        String fx = System.getProperty("javafx.runtime.version", System.getProperty("javafx.version", "unknown"));
        r.line("JavaFX", fx);
        r.line("System", System.getProperty("os.name") + " " + System.getProperty("os.version") + ", "
                + System.getProperty("os.arch") + ", " + Runtime.getRuntime().availableProcessors() + " processors");
        r.line("System", "Locale " + Locale.getDefault() + ", words in " + Words.getLocale() + ", motion "
                + (Motion.isEnabled() ? "on" : "off"));
        long up = Jvm.uptime();
        int threads = Jvm.threads();
        if (up >= 0) {
            r.line("System", "Up " + up / 1000 + " s" + (threads >= 0 ? ", " + threads + " threads" : ""));
        }
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        r.line("Memory", String.format(Locale.ROOT, "%d MB in use, %d MB taken, %d MB at most", used / MB,
                rt.totalMemory() / MB, rt.maxMemory() / MB));
        for (Jvm.Collector c : Jvm.collectors()) {
            r.line("Memory", String.format(Locale.ROOT, "%s: %d collections, %d ms", c.name, c.count, c.millis));
        }
        if (Platform.isFxApplicationThread()) {
            for (Screen s : Screen.getScreens()) {
                Rectangle2D b = s.getBounds();
                r.line("Screens", String.format(Locale.ROOT, "%.0f x %.0f at %.0f, %.0f; %.0f dpi; scale %s%s",
                        b.getWidth(), b.getHeight(), b.getMinX(), b.getMinY(), s.getDpi(), scale(s),
                        s.equals(Screen.getPrimary()) ? "; primary" : ""));
            }
            for (String l : SceneCensus.take().toString().split("\\R")) {
                r.line("Windows", l.trim());
            }
        } else {
            r.line("Screens", "read on the UI thread only");
        }
        return r;
    }

    /** The screen's output scale (JavaFX 9 and later), or "unknown". */
    private static String scale(Screen s) {
        try {
            Object x = Screen.class.getMethod("getOutputScaleX").invoke(s);
            return String.format(Locale.ROOT, "%.2f", ((Number) x).doubleValue());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "unknown";
        }
    }

    private void line(String section, String text) {
        sections.computeIfAbsent(section, k -> new ArrayList<>()).add(text);
    }

    /** Adds the app's own {@code text} under {@code section}, one line per line. Returns this report. */
    public DiagnosticReport add(String section, String text) {
        for (String l : (text == null ? "" : text).split("\\R")) {
            line(section, l);
        }
        return this;
    }

    /** Adds the watch's last and largest gap and its stalls. Returns this report. */
    public DiagnosticReport add(PulseWatch watch) {
        return add("Pulse", String.format(Locale.ROOT, "Last gap %.0f ms, largest %.0f ms, %d stalls%s",
                watch.getGap(), watch.getMaxGap(), watch.getStallCount(), watch.isRunning() ? "" : " (stopped)"));
    }

    /** The sections' names, in order. */
    public List<String> getSections() {
        return Collections.unmodifiableList(new ArrayList<>(sections.keySet()));
    }

    /** The lines of {@code section}; none when it is not there. */
    public List<String> getLines(String section) {
        List<String> l = sections.get(section);
        return l == null ? Collections.emptyList() : Collections.unmodifiableList(l);
    }

    /** Puts the report on the clipboard; call it on the UI thread. */
    public void copyToClipboard() {
        ClipboardContent c = new ClipboardContent();
        c.putString(toString());
        Clipboard.getSystemClipboard().setContent(c);
    }

    @Override
    public String toString() {
        StringBuilder b = new StringBuilder();
        String nl = System.lineSeparator();
        for (Map.Entry<String, List<String>> e : sections.entrySet()) {
            b.append(e.getKey()).append(nl);
            for (String l : e.getValue()) {
                b.append("  ").append(l).append(nl);
            }
        }
        return b.toString();
    }
}
