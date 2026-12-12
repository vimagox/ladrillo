package co.vimagox.ladrillo.display;

import co.vimagox.ladrillo.Words;
import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.function.Function;

/**
 * A value shown, not typed: a measurement, a count, a total, the last answer to a request. It lines up with the fields
 * beside it (the same height, padding and baseline as a text field), its digits hold still as it changes
 * ({@link LadSteadyDigits}), its unit is drawn after it as a field's is, and it says whether the value is known:
 * {@link Freshness}, each with a pseudo-class.
 *
 * <p>It can be focused, and Shortcut+C (or its context menu) copies the text as shown. A screen reader reads its label,
 * value, unit and freshness. Style class {@code lad-readout}; the digits are {@code steady-digits}, the unit {@code unit}.
 */
public class LadReadout<T> extends Region {

    /** Whether the value shown is known. The app says so; a value set is fresh. */
    public enum Freshness {
        /** Never read: nothing to show yet. */
        UNKNOWN,
        /** A read is out; the last value, if any, still shows. */
        READING,
        /** The value is current. */
        FRESH,
        /** The value may be out of date (the app says so, or {@code staleAfter} passed). */
        STALE,
        /** The last read failed; the last good value, if any, still shows. */
        FAILED
    }

    private static final PseudoClass UNKNOWN = PseudoClass.getPseudoClass("unknown");
    private static final PseudoClass READING = PseudoClass.getPseudoClass("reading");
    private static final PseudoClass STALE = PseudoClass.getPseudoClass("stale");
    private static final PseudoClass FAILED = PseudoClass.getPseudoClass("failed");

    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ObjectProperty<Function<? super T, String>> format =
            new SimpleObjectProperty<Function<? super T, String>>(this, "format", String::valueOf);
    private final StringProperty unit = new SimpleStringProperty(this, "unit", "");
    private final StringProperty label = new SimpleStringProperty(this, "label");
    private final ObjectProperty<Freshness> freshness = new SimpleObjectProperty<>(this, "freshness", Freshness.UNKNOWN);
    private final ObjectProperty<Duration> staleAfter = new SimpleObjectProperty<>(this, "staleAfter");

    private final LadSteadyDigits digits = new LadSteadyDigits();
    private final Text unitText = new Text();
    private final PauseTransition ageing = new PauseTransition();

    public LadReadout() {
        this(String::valueOf);
    }

    /** A read-out that writes its value with {@code format}. */
    public LadReadout(Function<? super T, String> format) {
        getStyleClass().addAll("text-input", "text-field", "lad-readout");    // drawn as a read-only text field
        setAccessibleRole(AccessibleRole.TEXT);
        setFocusTraversable(true);
        this.format.set(format);
        unitText.getStyleClass().add("unit");
        unitText.setTextOrigin(VPos.BASELINE);
        unitText.setManaged(false);
        unitText.textProperty().bind(unit);
        unitText.fontProperty().bind(digits.fontProperty());
        digits.setEmptyText("");                     // no value: an empty box, as an empty field
        digits.setManaged(false);
        getChildren().addAll(digits, unitText);

        value.addListener((o, was, now) -> {
            setFreshness(Freshness.FRESH);
            age();
            show();
        });
        this.format.addListener(o -> show());
        unit.addListener(o -> {
            show();
            requestLayout();
        });
        label.addListener(o -> show());
        freshness.addListener((o, was, now) -> {
            pseudoClassStateChanged(UNKNOWN, now == Freshness.UNKNOWN);
            pseudoClassStateChanged(READING, now == Freshness.READING);
            pseudoClassStateChanged(STALE, now == Freshness.STALE);
            pseudoClassStateChanged(FAILED, now == Freshness.FAILED);
            if (now != Freshness.FRESH) {
                ageing.stop();
            }
            show();
        });
        staleAfter.addListener(o -> age());
        ageing.setOnFinished(e -> {
            if (getFreshness() == Freshness.FRESH) {
                setFreshness(Freshness.STALE);
            }
        });
        pseudoClassStateChanged(UNKNOWN, true);

        KeyCombination copy = KeyCombination.keyCombination("Shortcut+C");
        addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (copy.match(e)) {
                copy();
                e.consume();
            }
        });
        addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                requestFocus();
            }
        });
        setOnContextMenuRequested(e -> {
            MenuItem item = new MenuItem(Words.get("readout.copy"));
            item.setOnAction(a -> copy());
            new ContextMenu(item).show(this, e.getScreenX(), e.getScreenY());
            e.consume();
        });
        show();
    }

    /** A read-out of a decimal written with {@code pattern} (always with a {@code .}) and {@code unit} after it. */
    public static LadReadout<Double> forDecimal(String pattern, String unit) {
        LadReadout<Double> r = new LadReadout<>(v -> v == null ? null
                : new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT)).format(v));
        r.setUnit(unit);
        r.setWidestText(widest(pattern));
        return r;
    }

    /** A read-out of a whole number, with {@code unit} after it (empty for none). */
    public static LadReadout<Integer> forInteger(String unit) {
        LadReadout<Integer> r = new LadReadout<>(v -> v == null ? null : v.toString());
        r.setUnit(unit);
        return r;
    }

    /** The widest a pattern writes, as a sample: "0.00" gives "-0.00"; the app may set more digits. */
    private static String widest(String pattern) {
        String p = pattern.replace("#", "0").replace(",", "");
        return "-" + p;
    }

    private void show() {
        T v = getValue();
        String text = null;
        if (v != null) {
            Function<? super T, String> f = format.get();
            text = f == null ? String.valueOf(v) : f.apply(v);
        }
        digits.setText(text);
        StringBuilder said = new StringBuilder();
        if (getLabel() != null && !getLabel().isEmpty()) {
            said.append(getLabel()).append(": ");
        }
        said.append(text == null ? Words.get("readout.noValue") : text);
        if (text != null && getUnit() != null && !getUnit().isEmpty()) {
            said.append(' ').append(getUnit());
        }
        Freshness f = getFreshness();
        if (f != Freshness.FRESH && f != null && !(f == Freshness.UNKNOWN && text == null)) {
            said.append(", ").append(Words.get("readout." + f.name().toLowerCase(Locale.ROOT)));
        } else if (f == Freshness.UNKNOWN) {
            said.setLength(0);
            if (getLabel() != null && !getLabel().isEmpty()) {
                said.append(getLabel()).append(": ");
            }
            said.append(Words.get("readout.unknown"));
        }
        setAccessibleText(said.toString());
    }

    private void age() {
        ageing.stop();
        Duration d = getStaleAfter();
        if (d != null && d.greaterThan(Duration.ZERO) && getFreshness() == Freshness.FRESH) {
            ageing.setDuration(d);
            ageing.playFromStart();
        }
    }

    /** Puts the text as shown, with its unit, on the clipboard. */
    public void copy() {
        String t = getShownText();
        if (t != null) {
            ClipboardContent c = new ClipboardContent();
            c.putString(t);
            Clipboard.getSystemClipboard().setContent(c);
        }
    }

    /** The value as shown, with its unit; {@code null} when there is none. */
    public String getShownText() {
        String t = digits.getText();
        if (t == null) {
            return null;
        }
        return getUnit() == null || getUnit().isEmpty() ? t : t + " " + getUnit();
    }

    // ---- layout: as a text field's content, the digits then the unit

    private double gap() {
        return Math.round(digits.getFont().getSize() * 0.3);
    }

    private double unitWidth() {
        return getUnit() == null || getUnit().isEmpty() ? 0 : unitText.getLayoutBounds().getWidth() + gap();
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + digits.prefWidth(-1) + unitWidth() + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return computePrefWidth(height);
    }

    /** A text field's line, in each font: its height and baseline, read from a real one, so a read-out lines up with one. */
    private static final java.util.Map<javafx.scene.text.Font, double[]> LINES = new java.util.HashMap<>();

    private static double[] line(javafx.scene.text.Font font) {
        return LINES.computeIfAbsent(font, f -> {
            javafx.scene.control.TextField probe = new javafx.scene.control.TextField("0");
            probe.setFont(f);
            javafx.scene.Group g = new javafx.scene.Group(probe);
            new javafx.scene.Scene(g);
            g.applyCss();
            g.layout();
            javafx.scene.Node t = probe.lookup(".text");
            double h = t == null ? Math.ceil(probe.prefHeight(-1) - probe.snappedTopInset() - probe.snappedBottomInset())
                    : t.getLayoutBounds().getHeight();
            double b = probe.getBaselineOffset() - probe.snappedTopInset();
            return new double[]{h, b};
        });
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + Math.max(digits.prefHeight(-1), line(digits.getFont())[0]) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    public double getBaselineOffset() {
        return snappedTopInset() + line(digits.getFont())[1];
    }

    @Override
    protected void layoutChildren() {
        double left = snappedLeftInset();
        double w = getWidth() - left - snappedRightInset() - unitWidth();
        double shift = line(digits.getFont())[1] - digits.getBaselineOffset();    // the digits on a field's baseline
        digits.resizeRelocate(left, snappedTopInset() + shift, Math.max(0, w), digits.prefHeight(-1));
        unitText.setLayoutX(Math.round(left + w + gap()));
        unitText.setLayoutY(Math.round(getBaselineOffset()));
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadReadout.class.getResource("lad-readout.css").toExternalForm();
    }

    // ---- properties

    /** The value shown, {@code null} for none. Setting it makes the read-out fresh. */
    public ObjectProperty<T> valueProperty() {
        return value;
    }

    public T getValue() {
        return value.get();
    }

    public void setValue(T v) {
        if (java.util.Objects.equals(v, getValue())) {
            setFreshness(Freshness.FRESH);           // read again, the same: fresh again
            age();
        } else {
            value.set(v);
        }
    }

    /** How a value is written: one way, never read back. */
    public ObjectProperty<Function<? super T, String>> formatProperty() {
        return format;
    }

    /** The value's unit, drawn after it, paler; empty for none. */
    public StringProperty unitProperty() {
        return unit;
    }

    public String getUnit() {
        return unit.get();
    }

    public void setUnit(String value) {
        unit.set(value == null ? "" : value);
    }

    /** The words that name the value, for a screen reader (the visible label is the layout's). */
    public StringProperty labelProperty() {
        return label;
    }

    public String getLabel() {
        return label.get();
    }

    public void setLabel(String value) {
        label.set(value);
    }

    /** Whether the value is known: {@code UNKNOWN} until one is set. */
    public ObjectProperty<Freshness> freshnessProperty() {
        return freshness;
    }

    public Freshness getFreshness() {
        return freshness.get();
    }

    public void setFreshness(Freshness value) {
        freshness.set(value == null ? Freshness.UNKNOWN : value);
    }

    /** How long a value stays fresh before it is {@code STALE}; {@code null}, the default, for ever. */
    public ObjectProperty<Duration> staleAfterProperty() {
        return staleAfter;
    }

    public Duration getStaleAfter() {
        return staleAfter.get();
    }

    public void setStaleAfter(Duration value) {
        staleAfter.set(value);
    }

    /** A sample of the widest text expected, so the read-out does not resize as its value changes. */
    public StringProperty widestTextProperty() {
        return digits.widestTextProperty();
    }

    public void setWidestText(String value) {
        digits.setWidestText(value);
    }

    /** Where the digits sit: right by default. */
    public ObjectProperty<HPos> alignmentProperty() {
        return digits.alignmentProperty();
    }

    /** The digits, for tests. */
    LadSteadyDigits digits() {
        return digits;
    }

    /** The unit, for tests. */
    Text unitNode() {
        return unitText;
    }
}
