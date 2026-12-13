package co.vimagox.ladrillo.nav;

import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Where a page is: a path of steps, the parents faint and the current one bold, each clickable step a link reached with
 * Tab and pressed with Enter or Space, Left and Right moving between them.
 *
 * <p>When the path does not fit, its first steps give way to an ellipsis that lists them in a menu, so the current step
 * always shows; it is cut itself only when it alone does not fit. The whole path is the tooltip, and is copied with
 * Ctrl/Cmd+C. A {@link #leadingProperty() leading} node (a coloured mark) sits before the first step, centred on the
 * text, and stays when the path changes.
 *
 * <p>Style class {@code lad-breadcrumb}; steps {@code lad-breadcrumb-step} with {@code :current} and {@code :clickable};
 * {@code lad-breadcrumb-separator}; {@code lad-breadcrumb-overflow}. The parents' colour is {@code -lad-breadcrumb-faint}.
 *
 * @param <T> the items of the path
 */
public class LadBreadcrumb<T> extends Region {

    /** Which steps can be clicked. */
    public enum Clickable {
        /** Every step but the current one (the default): the way back up. */
        ALL_BUT_LAST,
        ALL,
        /** Only the current step, as an action on the page shown. */
        LAST_ONLY,
        /** None: only where the page is. */
        NONE
    }

    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");
    private static final PseudoClass CLICKABLE = PseudoClass.getPseudoClass("clickable");
    // drawn for Ladrillo, in a 16-unit box: a chevron pointing to the end
    private static final String CHEVRON = "M5.6 3.4 7 2l6 6-6 6-1.4-1.4L10.2 8z";
    private static final String SEPARATOR = " › ";

    private final ObservableList<T> path = FXCollections.observableArrayList();
    private final ObjectProperty<Function<? super T, String>> label =
            new SimpleObjectProperty<>(this, "label", String::valueOf);
    private final ObjectProperty<Consumer<? super T>> onStep = new SimpleObjectProperty<>(this, "onStep");
    private final ObjectProperty<Clickable> clickable = new SimpleObjectProperty<>(this, "clickable",
            Clickable.ALL_BUT_LAST);
    private final ObjectProperty<Node> leading = new SimpleObjectProperty<>(this, "leading");

    private final List<Labeled> steps = new ArrayList<>();
    private final List<Node> separators = new ArrayList<>();
    private final Hyperlink overflow = new Hyperlink("…");
    private final Node overflowSeparator = separator();
    private final ContextMenu hidden = new ContextMenu();
    private int firstShown;

    public LadBreadcrumb() {
        getStyleClass().add("lad-breadcrumb");
        overflow.getStyleClass().addAll("lad-breadcrumb-step", "lad-breadcrumb-overflow");
        overflow.setAccessibleText(Words.get("breadcrumb.more"));
        overflow.setOnAction(e -> {
            overflow.setVisited(false);
            hidden.show(overflow, javafx.geometry.Side.BOTTOM, 0, 0);
        });
        path.addListener((ListChangeListener<T>) c -> rebuild());
        label.addListener(o -> rebuild());
        clickable.addListener(o -> rebuild());
        onStep.addListener(o -> rebuild());
        leading.addListener((o, was, now) -> rebuild());
        Tooltips.install(this, Bindings.createStringBinding(this::pathText, path, label));
        setAccessibleRole(AccessibleRole.LIST_VIEW);
        setAccessibleText(Words.get("breadcrumb.name"));
        addEventHandler(KeyEvent.KEY_PRESSED, this::key);
        rebuild();
    }

    @SafeVarargs
    public LadBreadcrumb(T... steps) {
        this();
        for (T step : steps) {
            path.add(step);
        }
    }

    /** The whole path as one line of text. */
    public String pathText() {
        StringBuilder b = new StringBuilder();
        for (T t : path) {
            if (b.length() > 0) {
                b.append(SEPARATOR);
            }
            b.append(text(t));
        }
        return b.toString();
    }

    private String text(T t) {
        String s = label.get() == null ? String.valueOf(t) : label.get().apply(t);
        return s == null ? "" : s;
    }

    private boolean isClickable(int i) {
        int last = path.size() - 1;
        switch (getClickable()) {
            case ALL:
                return true;
            case LAST_ONLY:
                return i == last;
            case NONE:
                return false;
            default:
                return i < last;
        }
    }

    private void rebuild() {
        steps.clear();
        separators.clear();
        hidden.getItems().clear();
        List<Node> kids = new ArrayList<>();
        if (getLeading() != null) {
            kids.add(getLeading());
        }
        kids.add(overflow);
        kids.add(overflowSeparator);
        for (int i = 0; i < path.size(); i++) {
            T item = path.get(i);
            boolean current = i == path.size() - 1;
            Labeled step;
            if (isClickable(i)) {
                Hyperlink link = new Hyperlink(text(item));
                link.setOnAction(e -> {
                    link.setVisited(false);
                    if (getOnStep() != null) {
                        getOnStep().accept(item);
                    }
                });
                link.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
                    if (e.getCode() == KeyCode.ENTER) {
                        link.fire();
                        e.consume();
                    }
                });
                step = link;
            } else {
                step = new Label(text(item));
                step.setAccessibleRole(AccessibleRole.TEXT);
            }
            step.getStyleClass().add("lad-breadcrumb-step");
            step.setTextOverrun(OverrunStyle.ELLIPSIS);
            step.setMinWidth(current ? 0 : Region.USE_PREF_SIZE);
            step.pseudoClassStateChanged(CURRENT, current);
            step.pseudoClassStateChanged(CLICKABLE, isClickable(i));
            if (current) {
                step.setAccessibleText(Words.get("breadcrumb.current", text(item)));
            }
            if (i > 0) {
                Node sep = separator();
                separators.add(sep);
                kids.add(sep);
            }
            steps.add(step);
            kids.add(step);
        }
        getChildren().setAll(kids);
        requestLayout();
    }

    private static Node separator() {
        SVGPath chevron = new SVGPath();
        chevron.setContent(CHEVRON);
        chevron.getStyleClass().add("lad-breadcrumb-separator");
        chevron.setScaleX(0.6);
        chevron.setScaleY(0.6);
        chevron.setMouseTransparent(true);
        javafx.scene.Group g = new javafx.scene.Group(chevron);
        g.setMouseTransparent(true);
        g.setAccessibleRole(AccessibleRole.NODE);
        return g;
    }

    private void key(KeyEvent e) {
        if (e.getCode() == KeyCode.C && e.isShortcutDown()) {
            ClipboardContent c = new ClipboardContent();
            c.putString(pathText());
            Clipboard.getSystemClipboard().setContent(c);
            e.consume();
            return;
        }
        if (e.getCode() != KeyCode.LEFT && e.getCode() != KeyCode.RIGHT) {
            return;
        }
        List<Node> stops = new ArrayList<>();
        if (overflow.isVisible()) {
            stops.add(overflow);
        }
        for (int i = firstShown; i < steps.size(); i++) {
            if (steps.get(i).isFocusTraversable()) {
                stops.add(steps.get(i));
            }
        }
        Node focus = getScene() == null ? null : getScene().getFocusOwner();
        int at = stops.indexOf(focus);
        if (at < 0) {
            return;
        }
        boolean toEnd = (e.getCode() == KeyCode.RIGHT)
                != (getEffectiveNodeOrientation() == javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);
        int to = Math.max(0, Math.min(stops.size() - 1, at + (toEnd ? 1 : -1)));
        stops.get(to).requestFocus();
        e.consume();
    }

    private double gap() {
        return 4;
    }

    private double width(Node n) {
        return n.prefWidth(-1);
    }

    @Override
    protected double computePrefWidth(double height) {
        Insets in = getInsets();
        double w = in.getLeft() + in.getRight();
        if (getLeading() != null) {
            w += width(getLeading()) + gap() * 2;
        }
        for (int i = 0; i < steps.size(); i++) {
            w += width(steps.get(i)) + (i > 0 ? width(separators.get(i - 1)) + gap() * 2 : 0);
        }
        return w;
    }

    @Override
    protected double computeMinWidth(double height) {
        Insets in = getInsets();
        double w = in.getLeft() + in.getRight() + width(overflow) + width(overflowSeparator) + gap() * 2;
        if (getLeading() != null) {
            w += width(getLeading()) + gap() * 2;
        }
        return w + 24;
    }

    @Override
    protected double computePrefHeight(double width) {
        Insets in = getInsets();
        double h = overflow.prefHeight(-1);
        for (Node n : getChildren()) {
            h = Math.max(h, n.prefHeight(-1));
        }
        return in.getTop() + in.getBottom() + h;
    }

    @Override
    protected void layoutChildren() {
        Insets in = getInsets();
        double room = getWidth() - in.getLeft() - in.getRight();
        double top = in.getTop();
        double h = getHeight() - in.getTop() - in.getBottom();
        double x = in.getLeft();
        if (getLeading() != null) {
            Node lead = getLeading();
            double lw = width(lead);
            place(lead, x, top, lw, h);
            x += lw + gap() * 2;
            room -= lw + gap() * 2;
        }
        double needed = 0;
        for (int i = 0; i < steps.size(); i++) {
            needed += width(steps.get(i)) + (i > 0 ? width(separators.get(i - 1)) + gap() * 2 : 0);
        }
        firstShown = 0;
        double overflowWidth = width(overflow) + width(overflowSeparator) + gap() * 2;
        while (needed > room && firstShown < steps.size() - 1) {
            needed -= width(steps.get(firstShown)) + width(separators.get(firstShown)) + gap() * 2;
            if (firstShown == 0) {
                needed += overflowWidth;
            }
            firstShown++;
        }
        boolean cut = firstShown > 0;
        overflow.setVisible(cut);
        overflowSeparator.setVisible(cut);
        hidden.getItems().clear();
        for (int i = 0; i < firstShown; i++) {
            T item = path.get(i);
            MenuItem m = new MenuItem(text(item));
            m.setDisable(!isClickable(i));
            m.setOnAction(e -> {
                if (getOnStep() != null) {
                    getOnStep().accept(item);
                }
            });
            hidden.getItems().add(m);
        }
        if (cut) {
            double ow = width(overflow);
            place(overflow, x, top, ow, h);
            x += ow + gap();
            double sw = width(overflowSeparator);
            place(overflowSeparator, x, top, sw, h);
            x += sw + gap();
        }
        double end = in.getLeft() + room + (getLeading() == null ? 0 : width(getLeading()) + gap() * 2);
        for (int i = 0; i < steps.size(); i++) {
            Labeled step = steps.get(i);
            boolean shown = i >= firstShown;
            step.setVisible(shown);
            if (i > 0) {
                separators.get(i - 1).setVisible(shown && i > firstShown);
            }
            if (!shown) {
                continue;
            }
            if (i > firstShown) {
                Node sep = separators.get(i - 1);
                double sw = width(sep);
                place(sep, x + gap(), top, sw, h);
                x += sw + gap() * 2;
            }
            double w = i == steps.size() - 1 ? Math.min(width(step), Math.max(0, end - x)) : width(step);
            place(step, x, top, w, h);
            x += w;
        }
    }

    private void place(Node n, double x, double top, double w, double h) {
        double ph = Math.min(h, n.prefHeight(w));
        n.resizeRelocate(snapPositionX(x), snapPositionY(top + (h - ph) / 2), snapSizeX(w), snapSizeY(ph));
    }

    // Region.snapPositionX and friends are on 9+ only
    private double snapPositionX(double v) {
        return isSnapToPixel() ? Math.round(v) : v;
    }

    private double snapPositionY(double v) {
        return isSnapToPixel() ? Math.round(v) : v;
    }

    private double snapSizeX(double v) {
        return isSnapToPixel() ? Math.ceil(v) : v;
    }

    private double snapSizeY(double v) {
        return isSnapToPixel() ? Math.ceil(v) : v;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadBreadcrumb.class.getResource("lad-breadcrumb.css").toExternalForm();
    }

    /** The steps, from the top to the current one. */
    public ObservableList<T> getPath() {
        return path;
    }

    /** The text of a step: {@code toString} by default. */
    public ObjectProperty<Function<? super T, String>> labelProperty() {
        return label;
    }

    public void setLabel(Function<? super T, String> value) {
        label.set(value);
    }

    /** What a click on a step does, given its item. */
    public ObjectProperty<Consumer<? super T>> onStepProperty() {
        return onStep;
    }

    public Consumer<? super T> getOnStep() {
        return onStep.get();
    }

    public void setOnStep(Consumer<? super T> value) {
        onStep.set(value);
    }

    /** Which steps can be clicked: every step but the current one by default. */
    public ObjectProperty<Clickable> clickableProperty() {
        return clickable;
    }

    public Clickable getClickable() {
        return clickable.get();
    }

    public void setClickable(Clickable value) {
        clickable.set(value);
    }

    /** A node before the first step (a coloured mark), kept when the path changes. */
    public ObjectProperty<Node> leadingProperty() {
        return leading;
    }

    public Node getLeading() {
        return leading.get();
    }

    public void setLeading(Node value) {
        leading.set(value);
    }

    /** The steps shown now, for tests: the index of the first one that is not behind the ellipsis. */
    int firstShown() {
        return firstShown;
    }
}
