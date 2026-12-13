package co.vimagox.ladrillo;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Font;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Larger or smaller text for the whole window, as a browser has: Ctrl (Cmd on a Mac) with plus, minus, and zero for the
 * usual size. The root's font size is set and everything sized in {@code em} follows, Modena's paddings and Ladrillo's
 * components included, so the layout grows with the text.
 *
 * <p>One zoom is shared by the windows it is {@link #attach(Scene) attached} to, and remembered in a {@link StateStore}
 * when given one. The size is set in the root's own style, after what the app put there, and comes back if the app
 * sets the style again.
 */
public final class TextZoom {

    /** The steps, from the smallest to the largest. */
    public static final double[] STEPS = {0.8, 0.9, 1.0, 1.1, 1.25, 1.5, 1.75, 2.0};

    private final DoubleProperty scale = new SimpleDoubleProperty(this, "scale", 1);
    private final double base = Font.getDefault().getSize();
    private final List<Scene> scenes = new ArrayList<>();

    /** A zoom that is not remembered. */
    public TextZoom() {
        scale.addListener((o, was, now) -> {
            double clamped = Math.max(STEPS[0], Math.min(STEPS[STEPS.length - 1], now.doubleValue()));
            if (clamped != now.doubleValue()) {
                scale.set(clamped);
                return;
            }
            scenes.forEach(s -> apply(s.getRoot()));
        });
    }

    /** A zoom kept in {@code store} under {@code key}, read now and written on each change. */
    public TextZoom(StateStore store, String key) {
        this();
        String saved = store.get(key);
        if (saved != null) {
            try {
                scale.set(Double.parseDouble(saved));
            } catch (NumberFormatException e) {
                // a value that cannot be read: the usual size
            }
        }
        scale.addListener((o, was, now) -> store.put(key, String.format(Locale.ROOT, "%.2f", now.doubleValue())));
    }

    /** Gives {@code scene} this zoom and its keys. Returns what takes them away again. */
    public Runnable attach(Scene scene) {
        EventHandler<KeyEvent> keys = this::key;
        ChangeListener<Parent> roots = (o, was, now) -> {
            clear(was);
            apply(now);
        };
        scene.addEventFilter(KeyEvent.KEY_PRESSED, keys);
        scene.rootProperty().addListener(roots);
        scenes.add(scene);
        apply(scene.getRoot());
        return () -> {
            scene.removeEventFilter(KeyEvent.KEY_PRESSED, keys);
            scene.rootProperty().removeListener(roots);
            scenes.remove(scene);
            clear(scene.getRoot());
        };
    }

    private void key(KeyEvent e) {
        if (!e.isShortcutDown()) {
            return;
        }
        KeyCode c = e.getCode();
        if (c == KeyCode.PLUS || c == KeyCode.EQUALS || c == KeyCode.ADD) {
            zoomIn();
        } else if (c == KeyCode.MINUS || c == KeyCode.SUBTRACT) {
            zoomOut();
        } else if (c == KeyCode.DIGIT0 || c == KeyCode.NUMPAD0) {
            reset();
        } else {
            return;
        }
        e.consume();
    }

    /** The next larger step. */
    public void zoomIn() {
        for (double s : STEPS) {
            if (s > getScale() + 1e-6) {
                setScale(s);
                return;
            }
        }
    }

    /** The next smaller step. */
    public void zoomOut() {
        for (int i = STEPS.length - 1; i >= 0; i--) {
            if (STEPS[i] < getScale() - 1e-6) {
                setScale(STEPS[i]);
                return;
            }
        }
    }

    /** The usual size. */
    public void reset() {
        setScale(1);
    }

    private static final String MARK = "/*text-zoom*/";

    private void apply(Parent root) {
        if (root == null) {
            return;
        }
        String own = strip(root.getStyle());
        String size = getScale() == 1 ? "" : String.format(Locale.ROOT, "%s-fx-font-size: %.2fpx;", MARK, base * getScale());
        root.setStyle(own.isEmpty() || size.isEmpty() ? own + size : own + (own.trim().endsWith(";") ? " " : "; ") + size);
        if (root.getProperties().get(MARK) == null) {
            ChangeListener<String> back = (o, was, now) -> {
                if (scenes.stream().anyMatch(s -> s.getRoot() == root) && getScale() != 1
                        && (now == null || !now.contains(MARK))) {
                    apply(root);
                }
            };
            root.getProperties().put(MARK, back);
            root.styleProperty().addListener(back);
        }
    }

    @SuppressWarnings("unchecked")
    private static void clear(Parent root) {
        if (root == null) {
            return;
        }
        Object back = root.getProperties().remove(MARK);
        if (back != null) {
            root.styleProperty().removeListener((ChangeListener<String>) back);
        }
        root.setStyle(strip(root.getStyle()));
    }

    private static String strip(String style) {
        if (style == null) {
            return "";
        }
        int at = style.indexOf(MARK);
        if (at < 0) {
            return style;
        }
        int end = style.indexOf(';', at);
        String s = style.substring(0, at) + (end < 0 ? "" : style.substring(end + 1));
        s = s.trim();
        return s.endsWith(";;") ? s.substring(0, s.length() - 1) : s;
    }

    /** How much larger the text is: 1 is the usual size; kept within the {@link #STEPS}' range. */
    public DoubleProperty scaleProperty() {
        return scale;
    }

    public double getScale() {
        return scale.get();
    }

    public void setScale(double value) {
        scale.set(value);
    }
}
