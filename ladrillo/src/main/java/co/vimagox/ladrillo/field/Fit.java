package co.vimagox.ladrillo.field;

import javafx.beans.InvalidationListener;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Control;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Widths from texts: a text field as wide as its text, or a field or a combo box as wide as the widest text it could hold,
 * so choosing another does not resize it. Measured with the font the control has after its stylesheet, with its own
 * insets (and a combo box's arrow), again whenever they change. The measure is the preferred and the minimum width; the
 * maximum is left alone, so a row can still grow it.
 */
public final class Fit {

    private static final String KEY = Fit.class.getName();

    private Fit() {
    }

    /** The preferred width of {@code control} to show {@code text}: the text in its font, its insets and any arrow. */
    public static double width(Control control, String text) {
        if (control instanceof ComboBoxBase && control.getScene() != null) {
            control.applyCss();                 // a cell or an arrow just made has no padding or font from CSS yet
        }
        Font font = font(control);
        Text t = new Text(text == null ? "" : text);
        t.setFont(font);
        double w = Math.ceil(t.getLayoutBounds().getWidth()) + 2;      // the caret's room
        Region box = control;
        if (control instanceof ComboBoxBase) {
            Node display = control.lookup(".list-cell");
            if (display instanceof Region) {
                box = (Region) display;
                w += control.snappedLeftInset() + control.snappedRightInset();
            }
            Node arrow = control.lookup(".arrow-button");
            if (arrow instanceof Region) {
                w += ((Region) arrow).prefWidth(-1);
            }
        }
        return Math.ceil(w + box.snappedLeftInset() + box.snappedRightInset());
    }

    private static Font font(Control control) {
        if (control instanceof TextInputControl) {
            return ((TextInputControl) control).getFont();
        }
        Node cell = control.lookup(".list-cell");
        if (cell instanceof javafx.scene.control.Labeled) {
            return ((javafx.scene.control.Labeled) cell).getFont();
        }
        return Font.getDefault();
    }

    /** {@code field} is as wide as its text (or its prompt when empty), at least {@code minimumChars} characters. */
    public static void toText(TextInputControl field, int minimumChars) {
        follow(field, () -> {
            String t = field.getText() == null || field.getText().isEmpty() ? field.getPromptText() : field.getText();
            return Math.max(width(field, t), width(field, repeat(minimumChars)));
        }, null, field.textProperty(), field.promptTextProperty(), field.fontProperty());
    }

    /** {@code control} is as wide as the widest of {@code samples}, whatever it shows. */
    public static void toSamples(Control control, String... samples) {
        List<String> all = Arrays.asList(samples);
        follow(control, () -> {
            double w = 0;
            for (String s : all) {
                w = Math.max(w, width(control, s));
            }
            return w;
        }, () -> Arrays.asList(all, font(control)));
    }

    /** A combo box is as wide as the widest of its items' words and its prompt, as its items change. */
    public static <T> void toItems(javafx.scene.control.ComboBox<T> box) {
        follow(box, () -> {
            double w = width(box, box.getPromptText());
            ObservableList<T> items = box.getItems();
            for (T item : items) {
                String s = box.getConverter() != null ? box.getConverter().toString(item) : String.valueOf(item);
                w = Math.max(w, width(box, s));
            }
            return w;
        }, () -> Arrays.asList(new java.util.ArrayList<>(box.getItems()), box.getPromptText(), font(box)),
                box.itemsProperty(), box.getItems(), box.promptTextProperty());
    }

    /** Takes {@code control}'s width back to JavaFX's. */
    public static void stop(Control control) {
        Object old = control.getProperties().remove(KEY);
        if (old instanceof Runnable) {
            ((Runnable) old).run();
        }
        control.setPrefWidth(Region.USE_COMPUTED_SIZE);
        control.setMinWidth(Region.USE_COMPUTED_SIZE);
    }

    private static String repeat(int chars) {
        char[] c = new char[Math.max(0, chars)];
        Arrays.fill(c, 'n');
        return new String(c);
    }

    /**
     * Keeps {@code control}'s width at {@code measure}. With a {@code key} (what the width is for: the samples, the items,
     * the font), the width only grows while the key is the same, so the skin's own small changes as another item is
     * shown never move it; a new key measures afresh.
     */
    private static void follow(Control control, Supplier<Double> measure, Supplier<Object> key,
                               javafx.beans.Observable... also) {
        stop(control);
        Object[] lastKey = {null};
        double[] kept = {0};
        InvalidationListener fit = o -> {
            // a combo box is measured once its skin has made the cell that shows the value
            boolean ready = control.getSkin() != null
                    && (!(control instanceof ComboBoxBase) || control.lookup(".list-cell") != null);
            if (ready) {
                double w = measure.get();
                if (key != null) {
                    Object k = key.get();
                    if (k.equals(lastKey[0])) {
                        w = Math.max(w, kept[0]);
                    }
                    lastKey[0] = k;
                    kept[0] = w;
                }
                if (control.getPrefWidth() != w) {
                    control.setPrefWidth(w);
                }
                if (control.getMinWidth() != w) {
                    control.setMinWidth(w);         // a skin's own minimum would otherwise win when it is wider
                }
            }
            if (o instanceof javafx.beans.value.ObservableValue) {
                ((javafx.beans.value.ObservableValue<?>) o).getValue();     // read, so the next change is heard too
            }
        };
        List<javafx.beans.Observable> on = new java.util.ArrayList<>(Arrays.asList(also));
        on.add(control.skinProperty());
        on.add(control.insetsProperty());
        on.add(control.needsLayoutProperty());           // a stylesheet applied, a font resolved
        on.add(control.getChildrenUnmodifiable());       // a combo box's skin adds the cell that shows the value
        for (javafx.beans.Observable o : on) {
            o.addListener(fit);
        }
        control.getProperties().put(KEY, (Runnable) () -> on.forEach(o -> o.removeListener(fit)));
        fit.invalidated(null);
    }
}
