package co.vimagox.ladrillo.plot;

import co.vimagox.ladrillo.Words;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Text;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * A plot for many samples: series of hundreds of thousands of samples, shown whole and examined closely, or appended as
 * they arrive with the plot following the newest. Drawn on a canvas, so the samples are never nodes.
 *
 * <p>The person zooms with the wheel (around the pointer), with a dragged box, and with the plus and minus keys; pans
 * with a drag while holding Shift (or the middle button) and with the arrow keys; and goes back to the whole data with a
 * double click or Home. A {@link #zoomAxesProperty() zoom} can be kept to one axis, and a {@link AxisRange#lockedProperty()
 * locked} range does not move. While {@link #followingProperty() following}, the horizontal range is the last
 * {@link #followSpanProperty() span} of x; a zoom or pan stops it, {@link #reset()} starts it again.
 *
 * <p>Where a series has more samples in view than about twice the plot's width, each column of pixels keeps its first,
 * lowest, highest and last sample, so peaks are never lost. The look is CSS: the plot area is a styled region, the
 * numbers and titles are text nodes, and the colours the canvas draws in are read from style classes
 * ({@code series-1} to {@code series-8}, {@code grid}, {@code minor-grid}, {@code cursor}, {@code marker}), by default
 * from Modena and its chart palette. Style class {@code lad-plot}.
 */
public class LadPlot extends Region {

    static {
        // Modena, with its chart palette, loads with the first control class: a scene of plots alone has none
        try {
            Class.forName("javafx.scene.control.Control", true, LadPlot.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Which axes a zoom or pan by the person moves. */
    public enum ZoomAxes {
        BOTH, X, Y
    }

    /** How many palette colours there are, {@code series-1} to {@code series-8}; the ninth series takes the first again. */
    public static final int PALETTE = 8;

    private static final double GAP = 4;
    private static final double GRAB = 5;
    private static final double TINY = 4;
    private static final double PAD = 0.05;
    private static final Method SET_LINE_DASHES = lineDashes();

    private final ObservableList<LadTrace> traces = FXCollections.observableArrayList();
    private final ObservableList<Marker> markers = FXCollections.observableArrayList();
    private final PlotAxis xAxis = new PlotAxis();
    private final PlotAxis yAxis = new PlotAxis();
    private final PlotAxis y2Axis = new PlotAxis();
    private final ObjectProperty<AxisRange> xRange = new SimpleObjectProperty<>(this, "xRange", new AxisRange());
    private final ObjectProperty<AxisRange> yRange = new SimpleObjectProperty<>(this, "yRange", new AxisRange());
    private final Cursors cursors = new Cursors();
    private final StringProperty title = new SimpleStringProperty(this, "title", "");
    private final BooleanProperty hoverReadout = new SimpleBooleanProperty(this, "hoverReadout", false);
    private final ObjectProperty<ZoomAxes> zoomAxes = new SimpleObjectProperty<>(this, "zoomAxes", ZoomAxes.BOTH);
    private final DoubleProperty followSpan = new SimpleDoubleProperty(this, "followSpan", Double.NaN);
    private final BooleanProperty following = new SimpleBooleanProperty(this, "following", true);
    private final ObjectProperty<Consumer<LadTrace>> onTraceClicked = new SimpleObjectProperty<>(this, "onTraceClicked");
    private final ReadOnlyDoubleWrapper drawMillis = new ReadOnlyDoubleWrapper(this, "drawMillis", 0);

    private final Region area = part(new Region(), "plot-area");
    private final Canvas data = new Canvas();
    private final Canvas overlay = new Canvas();
    private final Region zoomBox = part(new Region(), "zoom-box");
    private final Text xTitle = part(new Text(), "axis-title");
    private final Text yTitle = part(new Text(), "axis-title");
    private final Text y2Title = part(new Text(), "axis-title");
    private final List<Text> xLabels = new ArrayList<>();
    private final List<Text> yLabels = new ArrayList<>();
    private final List<Text> y2Labels = new ArrayList<>();
    private final List<Label> markerLabels = new ArrayList<>();
    private final VBox hoverBox = part(new VBox(), "hover");
    private final Label cursorSummary = part(new Label(), "cursor-summary");
    private final Region[] seriesColors = new Region[PALETTE];
    private final Region gridColor = proxy("grid");
    private final Region minorColor = proxy("minor-grid");
    private final Region cursorColor = proxy("cursor");
    private final Region markerColor = proxy("marker");

    private final Map<LadTrace, Runnable> sampleListeners = new IdentityHashMap<>();
    private final Map<LadTrace, double[]> extentCache = new IdentityHashMap<>();
    private final AtomicBoolean pending = new AtomicBoolean();
    private final InvalidationListener redraw = o -> markDirty();
    private final InvalidationListener redrawOverlay = o -> {
        overlayDirty = true;
        requestLayout();
    };
    private boolean dirty = true;
    private boolean overlayDirty = true;
    private boolean inLayout;

    // what the last layout worked out: the plot area in pixels, and the transformed ranges in view
    private double ax, ay, aw, ah;
    private double tx0, tx1, ty0 = 0, ty1 = 1, ty20 = 0, ty21 = 1;
    private boolean hasRight;
    private Ticks xTicks, yTicks, y2Ticks;
    private double drawnW = -1, drawnH = -1;

    // the pointer and what it drags
    private enum Drag { NONE, BOX, PAN, X1, X2, Y1, Y2 }

    private Drag drag = Drag.NONE;
    private double pressX, pressY, pointerX = Double.NaN, pointerY = Double.NaN;
    private double[] pressRanges;

    public LadPlot() {
        getStyleClass().add("lad-plot");
        setFocusTraversable(true);
        setAccessibleRole(AccessibleRole.TEXT);
        for (int i = 0; i < PALETTE; i++) {
            seriesColors[i] = proxy("series-" + (i + 1));
        }
        for (Region r : new Region[]{area, zoomBox}) {
            r.setManaged(false);
        }
        data.setManaged(false);
        overlay.setManaged(false);
        zoomBox.setVisible(false);
        zoomBox.setMouseTransparent(true);
        hoverBox.setManaged(false);
        hoverBox.setVisible(false);
        hoverBox.setMouseTransparent(true);
        cursorSummary.setManaged(false);
        cursorSummary.setVisible(false);
        cursorSummary.setMouseTransparent(true);
        for (Text t : new Text[]{xTitle, yTitle, y2Title}) {
            t.setManaged(false);
            t.setTextOrigin(VPos.TOP);
        }
        yTitle.setRotate(-90);
        y2Title.setRotate(90);
        getChildren().addAll(area, data, overlay, xTitle, yTitle, y2Title);
        getChildren().addAll(seriesColors);
        getChildren().addAll(gridColor, minorColor, cursorColor, markerColor);
        getChildren().addAll(cursorSummary, hoverBox, zoomBox);

        traces.addListener((ListChangeListener<LadTrace>) c -> {
            while (c.next()) {
                for (LadTrace t : c.getRemoved()) {
                    t.removeListener(redraw);
                    Runnable off = sampleListeners.remove(t);
                    if (off != null) {
                        off.run();
                    }
                    extentCache.remove(t);
                }
                for (LadTrace t : c.getAddedSubList()) {
                    t.addListener(redraw);
                    sampleListeners.put(t, t.getSamples().addListener(this::markDirty));
                }
            }
            markDirty();
        });
        markers.addListener((ListChangeListener<Marker>) c -> {
            while (c.next()) {
                for (Marker m : c.getRemoved()) {
                    m.removeListener(redraw);
                }
                for (Marker m : c.getAddedSubList()) {
                    m.addListener(redraw);
                }
            }
            markDirty();
        });
        xAxis.addListener(redraw);
        yAxis.addListener(redraw);
        y2Axis.addListener(redraw);
        listenTo(xRange.get());
        listenTo(yRange.get());
        xRange.addListener((o, was, now) -> rangeReplaced(was, now));
        yRange.addListener((o, was, now) -> rangeReplaced(was, now));
        sceneProperty().addListener((o, was, now) -> {
            if (now == null) {
                getXRange().forget(this);
                getYRange().forget(this);
            }
            markDirty();
        });
        cursors.addListener(redrawOverlay);
        hoverReadout.addListener(redrawOverlay);
        title.addListener(redraw);
        followSpan.addListener(redraw);
        following.addListener(redraw);

        addEventHandler(MouseEvent.MOUSE_PRESSED, this::pressed);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::dragged);
        addEventHandler(MouseEvent.MOUSE_RELEASED, this::released);
        addEventHandler(MouseEvent.MOUSE_MOVED, this::moved);
        addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            pointerX = Double.NaN;
            pointerY = Double.NaN;
            overlayDirty = true;
            requestLayout();
        });
        addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && inArea(e.getX(), e.getY())) {
                reset();
                e.consume();
            }
        });
        addEventHandler(ScrollEvent.SCROLL, this::scrolled);
        addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
    }

    private static <T extends javafx.scene.Node> T part(T node, String styleClass) {
        node.getStyleClass().add(styleClass);
        return node;
    }

    /** A region never seen, whose background CSS sets: a colour the canvas draws in. */
    private static Region proxy(String styleClass) {
        Region r = part(new Region(), styleClass);
        r.setManaged(false);
        r.setVisible(false);
        return r;
    }

    private void listenTo(AxisRange r) {
        r.minProperty().addListener(redraw);
        r.maxProperty().addListener(redraw);
        r.autoProperty().addListener(redraw);
    }

    private void rangeReplaced(AxisRange was, AxisRange now) {
        if (was != null) {
            was.minProperty().removeListener(redraw);
            was.maxProperty().removeListener(redraw);
            was.autoProperty().removeListener(redraw);
            was.forget(this);
        }
        if (now != null) {
            listenTo(now);
        }
        markDirty();
    }

    /** Marks the data for drawing at the next pulse; from any thread, many times, drawn once. */
    private void markDirty() {
        if (Platform.isFxApplicationThread()) {
            if (!inLayout) {
                dirty = true;
                requestLayout();
            }
        } else if (pending.compareAndSet(false, true)) {
            Platform.runLater(() -> {
                pending.set(false);
                dirty = true;
                requestLayout();
            });
        }
    }

    /** Goes back to the whole data on both axes, and follows the newest samples again. */
    public void reset() {
        getXRange().reset();
        getYRange().reset();
        following.set(true);
        markDirty();
    }

    // ---- the ranges in view

    private static double tf(PlotAxis a, double v) {
        return a.isLog() ? (v > 0 ? Math.log10(v) : Double.NaN) : v;
    }

    private static double itf(PlotAxis a, double t) {
        return a.isLog() ? Math.pow(10, t) : t;
    }

    private boolean followsNow() {
        return isFollowing() && getFollowSpan() > 0;
    }

    private void computeRanges() {
        double xlo = Double.POSITIVE_INFINITY;
        double xhi = Double.NEGATIVE_INFINITY;
        for (LadTrace t : traces) {
            if (!t.isVisible()) {
                continue;
            }
            Samples s = t.getSamples();
            synchronized (s.lock()) {
                int n = s.count();
                int i = xAxis.isLog() ? s.indexAtOrAfter(Double.MIN_VALUE) : 0;
                if (i < n) {
                    xlo = Math.min(xlo, s.xAt(i));
                    xhi = Math.max(xhi, s.xAt(n - 1));
                }
            }
        }
        AxisRange xr = getXRange();
        if (followsNow() && xhi >= xlo) {
            xr.put(xhi - getFollowSpan(), xhi);
        } else if (xhi >= xlo) {
            xr.report(this, xlo, xhi);
        } else {
            xr.forget(this);
        }
        double[] tx = usable(xAxis, xr.getMin(), xr.getMax());
        tx0 = tx[0];
        tx1 = tx[1];

        double[] left = yExtent(false);
        double[] right = yExtent(true);
        hasRight = !Double.isNaN(right[0]);
        AxisRange yr = getYRange();
        if (!Double.isNaN(left[0])) {
            yr.report(this, itf(yAxis, left[0]), itf(yAxis, left[1]));
        } else {
            yr.forget(this);
        }
        double[] ty = usable(yAxis, yr.getMin(), yr.getMax());
        ty0 = ty[0];
        ty1 = ty[1];
        if (hasRight) {
            // the right axis shows the same part of its own data as the left one shows of the left's
            double a = 0;
            double b = 1;
            if (!yr.isAuto() && !Double.isNaN(left[0]) && left[1] > left[0]) {
                a = (ty0 - left[0]) / (left[1] - left[0]);
                b = (ty1 - left[0]) / (left[1] - left[0]);
            }
            ty20 = right[0] + a * (right[1] - right[0]);
            ty21 = right[0] + b * (right[1] - right[0]);
        }
    }

    /** {@code lo} to {@code hi} transformed, made drawable: never empty, never NaN. */
    private static double[] usable(PlotAxis a, double lo, double hi) {
        if (a.isLog()) {
            if (!(hi > 0)) {
                return new double[]{0, 1};
            }
            if (!(lo > 0)) {
                lo = hi / 1000;
            }
        }
        double t0 = tf(a, lo);
        double t1 = tf(a, hi);
        if (Double.isNaN(t0) || Double.isNaN(t1)) {
            return new double[]{0, 1};
        }
        if (t1 - t0 <= Math.max(Math.abs(t0), Math.abs(t1)) * 1e-12) {
            double half = a.isLog() ? 0.5 : Math.max(Math.abs(t0) * 0.1, 0.5);
            return new double[]{t0 - half, t1 + half};
        }
        return new double[]{t0, t1};
    }

    /** The transformed and padded extent of the series on one side within the x in view; NaNs when none. */
    private double[] yExtent(boolean rightSide) {
        PlotAxis a = rightSide ? y2Axis : yAxis;
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        double x0 = itf(xAxis, tx0);
        double x1 = itf(xAxis, tx1);
        for (LadTrace t : traces) {
            if (!t.isVisible() || t.isRightAxis() != rightSide) {
                continue;
            }
            double[] e = extent(t, a, x0, x1);
            if (!Double.isNaN(e[0])) {
                lo = Math.min(lo, e[0]);
                hi = Math.max(hi, e[1]);
            }
        }
        if (!(hi >= lo)) {
            return new double[]{Double.NaN, Double.NaN};
        }
        if (hi - lo <= Math.max(Math.abs(lo), Math.abs(hi)) * 1e-12) {
            double half = a.isLog() ? 0.5 : Math.max(Math.abs(lo) * 0.1, 0.5);
            return new double[]{lo - half, hi + half};
        }
        double pad = (hi - lo) * PAD;
        return new double[]{lo - pad, hi + pad};
    }

    /** The transformed lowest and highest y of {@code t} between x0 and x1, remembered while nothing changes. */
    private double[] extent(LadTrace t, PlotAxis a, double x0, double x1) {
        Samples s = t.getSamples();
        synchronized (s.lock()) {
            int n = s.count();
            int i0 = Math.max(0, s.indexAtOrAfter(x0) - 1);
            int i1 = Math.min(n - 1, s.indexAtOrAfter(x1));
            double[] c = extentCache.get(t);
            double key = a.isLog() ? 1 : 0;
            if (c != null && c[0] == s.getChangeCount() && c[1] == i0 && c[2] == i1 && c[3] == key) {
                return new double[]{c[4], c[5]};
            }
            double lo = Double.POSITIVE_INFINITY;
            double hi = Double.NEGATIVE_INFINITY;
            for (int i = i0; i <= i1; i++) {
                double v = tf(a, s.yAt(i));
                if (v < lo) {
                    lo = v;
                }
                if (v > hi) {
                    hi = v;
                }
            }
            if (!(hi >= lo)) {
                lo = Double.NaN;
                hi = Double.NaN;
            }
            extentCache.put(t, new double[]{s.getChangeCount(), i0, i1, key, lo, hi});
            return new double[]{lo, hi};
        }
    }

    // ---- pixels

    private double px(double x) {
        return ax + (tf(xAxis, x) - tx0) / (tx1 - tx0) * aw;
    }

    private double py(double y, boolean right) {
        PlotAxis a = right ? y2Axis : yAxis;
        double b0 = right ? ty20 : ty0;
        double b1 = right ? ty21 : ty1;
        return ay + ah - (tf(a, y) - b0) / (b1 - b0) * ah;
    }

    private double xAt(double pixel) {
        return itf(xAxis, tx0 + (pixel - ax) / aw * (tx1 - tx0));
    }

    private double yAt(double pixel, boolean right) {
        PlotAxis a = right ? y2Axis : yAxis;
        double b0 = right ? ty20 : ty0;
        double b1 = right ? ty21 : ty1;
        return itf(a, b0 + (ay + ah - pixel) / ah * (b1 - b0));
    }

    /** How wide a pixel is on an axis at {@code value}, in the axis's units: the precision a read-out needs. */
    private double resolution(PlotAxis a, double value, double t0, double t1, double pixels) {
        double perPixel = (t1 - t0) / Math.max(1, pixels);
        return a.isLog() ? Math.abs(value) * Math.log(10) * perPixel : perPixel;
    }

    private double xResolution(double x) {
        return resolution(xAxis, x, tx0, tx1, aw);
    }

    private double yResolution(double y, boolean right) {
        return right ? resolution(y2Axis, y, ty20, ty21, ah) : resolution(yAxis, y, ty0, ty1, ah);
    }

    private boolean inArea(double x, double y) {
        return x >= ax && x <= ax + aw && y >= ay && y <= ay + ah;
    }

    // ---- layout

    @Override
    protected void layoutChildren() {
        inLayout = true;
        try {
            lay();
        } finally {
            inLayout = false;
        }
    }

    private void lay() {
        computeRanges();
        Insets in = getInsets();
        double w = getWidth() - in.getLeft() - in.getRight();
        double h = getHeight() - in.getTop() - in.getBottom();
        double line = lineHeight();

        boolean xTitled = !xAxis.getTitle().isEmpty();
        boolean yTitled = !yAxis.getTitle().isEmpty();
        boolean y2Titled = hasRight && !y2Axis.getTitle().isEmpty();
        double top = Math.ceil(line / 2);
        double bottom = line + GAP + (xTitled ? line + GAP : 0);
        ah = Math.max(1, h - top - bottom);

        yTicks = ticks(yAxis, ty0, ty1, ah, 40);
        double leftLabels = labels(yLabels, yAxis, yTicks);
        y2Ticks = hasRight ? ticks(y2Axis, ty20, ty21, ah, 40) : null;
        double rightLabels = hasRight ? labels(y2Labels, y2Axis, y2Ticks) : labels(y2Labels, y2Axis, null);
        double left = leftLabels + GAP + (yTitled ? line + GAP : 0);
        double right = hasRight ? rightLabels + GAP + (y2Titled ? line + GAP : 0) : 0;

        // the x labels decide the right margin when nothing is at the right: half the last one sticks out
        double guessW = Math.max(1, w - left - Math.max(right, line));
        xTicks = ticks(xAxis, tx0, tx1, guessW, 90);
        labels(xLabels, xAxis, xTicks);
        if (!hasRight) {
            right = xLabels.isEmpty() ? GAP : Math.max(GAP, xLabels.get(xLabels.size() - 1).getLayoutBounds().getWidth() / 2);
        }
        aw = Math.max(1, w - left - right);
        ax = snapPosition(in.getLeft() + left);
        ay = snapPosition(in.getTop() + top);
        aw = Math.floor(aw);
        ah = Math.floor(ah);

        area.resizeRelocate(ax, ay, aw, ah);
        data.relocate(ax, ay);
        overlay.relocate(ax, ay);
        if (data.getWidth() != aw || data.getHeight() != ah) {
            data.setWidth(aw);
            data.setHeight(ah);
            overlay.setWidth(aw);
            overlay.setHeight(ah);
        }

        placeLabels(xLabels, xTicks, true, false);
        placeLabels(yLabels, yTicks, false, false);
        if (hasRight) {
            placeLabels(y2Labels, y2Ticks, false, true);
        }
        placeTitle(xTitle, xAxis.getTitle(), ax + aw / 2, ay + ah + GAP + line + GAP + line / 2);
        placeTitle(yTitle, yAxis.getTitle(), in.getLeft() + line / 2, ay + ah / 2);
        placeTitle(y2Title, hasRight ? y2Axis.getTitle() : "", ax + aw + right - line / 2, ay + ah / 2);

        placeCursorsDefault();
        if (dirty || drawnW != aw || drawnH != ah) {
            long start = System.nanoTime();
            drawData();
            drawMillis.set((System.nanoTime() - start) / 1e6);
            dirty = false;
            drawnW = aw;
            drawnH = ah;
            overlayDirty = true;
        }
        placeMarkerLabels();
        if (overlayDirty) {
            drawOverlay();
            overlayDirty = false;
        }
        describe();
    }

    private double lineHeight() {
        xTitle.applyCss();
        Text probe = xTitle;
        String was = probe.getText();
        probe.setText("0");
        double h = probe.getLayoutBounds().getHeight();
        probe.setText(was);
        return h;
    }

    private static Ticks ticks(PlotAxis a, double t0, double t1, double pixels, double room) {
        int count = a.getTickCount() > 0 ? a.getTickCount() : (int) Math.max(2, Math.floor(pixels / room));
        if (a.isLog()) {
            return Ticks.log(itf(a, t0), itf(a, t1), count);
        }
        return Ticks.linear(t0, t1, count);
    }

    /** Puts the ticks' labels in {@code pool} and returns the widest. */
    private double labels(List<Text> pool, PlotAxis a, Ticks t) {
        String[] words = t == null ? new String[0] : a.getFormat().labels(t.major, t.step);
        while (pool.size() < words.length) {
            Text text = part(new Text(), "tick-label");
            text.setManaged(false);
            text.setTextOrigin(VPos.TOP);
            pool.add(text);
            getChildren().add(getChildren().indexOf(cursorSummary), text);
        }
        while (pool.size() > words.length) {
            getChildren().remove(pool.remove(pool.size() - 1));
        }
        double widest = 0;
        for (int i = 0; i < words.length; i++) {
            Text text = pool.get(i);
            text.setText(words[i]);
            text.applyCss();
            widest = Math.max(widest, text.getLayoutBounds().getWidth());
        }
        return Math.ceil(widest);
    }

    private void placeLabels(List<Text> pool, Ticks t, boolean horizontal, boolean right) {
        for (int i = 0; i < pool.size(); i++) {
            Text text = pool.get(i);
            double tw = text.getLayoutBounds().getWidth();
            double th = text.getLayoutBounds().getHeight();
            double v = t.major[i];
            if (horizontal) {
                text.relocate(px(v) - tw / 2, ay + ah + GAP);
            } else {
                double y = py(v, right) - th / 2;
                text.relocate(right ? ax + aw + GAP : ax - GAP - tw, y);
            }
        }
    }

    private static void placeTitle(Text t, String words, double cx, double cy) {
        t.setText(words);
        t.setVisible(!words.isEmpty());
        double w = t.getLayoutBounds().getWidth();
        double h = t.getLayoutBounds().getHeight();
        t.setLayoutX(cx - w / 2 - t.getLayoutBounds().getMinX());
        t.setLayoutY(cy - h / 2 - t.getLayoutBounds().getMinY());
    }

    private void placeCursorsDefault() {
        if (cursors.isXShown() && (Double.isNaN(cursors.getX1()) || Double.isNaN(cursors.getX2()))) {
            cursors.setX1(itf(xAxis, tx0 + (tx1 - tx0) / 3));
            cursors.setX2(itf(xAxis, tx0 + (tx1 - tx0) * 2 / 3));
        }
        if (cursors.isYShown() && (Double.isNaN(cursors.getY1()) || Double.isNaN(cursors.getY2()))) {
            cursors.setY1(itf(yAxis, ty0 + (ty1 - ty0) / 3));
            cursors.setY2(itf(yAxis, ty0 + (ty1 - ty0) * 2 / 3));
        }
    }

    private void describe() {
        StringBuilder names = new StringBuilder();
        for (LadTrace t : traces) {
            if (t.isVisible()) {
                names.append(names.length() == 0 ? "" : ", ").append(t.getName());
            }
        }
        String text = Words.get("plot.accessible", getTitle().isEmpty() ? Words.get("plot.untitled") : getTitle(), names,
                // read aloud in round steps: a tenth of the axis, not a pixel
                xAxis.getFormat().value(itf(xAxis, tx0), xResolution(itf(xAxis, tx0)) * aw / 10),
                xAxis.getFormat().value(itf(xAxis, tx1), xResolution(itf(xAxis, tx1)) * aw / 10),
                yAxis.getFormat().value(itf(yAxis, ty0), yResolution(itf(yAxis, ty0), false) * ah / 10),
                yAxis.getFormat().value(itf(yAxis, ty1), yResolution(itf(yAxis, ty1), false) * ah / 10));
        if (!text.equals(getAccessibleText())) {
            setAccessibleText(text);
        }
    }

    // ---- drawing the data

    private static Color colorOf(Region proxy, Color fallback) {
        Background b = proxy.getBackground();
        if (b != null && !b.getFills().isEmpty()) {
            Paint p = b.getFills().get(0).getFill();
            if (p instanceof Color) {
                return (Color) p;
            }
        }
        return fallback;
    }

    /** The colour {@code t} is drawn in: its own, or the palette's for its place. */
    public Color colorOf(LadTrace t) {
        if (t.getColor() != null) {
            return t.getColor();
        }
        int i = Math.max(0, traces.indexOf(t));
        return colorOf(seriesColors[i % PALETTE], Color.GRAY);
    }

    private Color markerColor(Marker m) {
        return m.getColor() != null ? m.getColor() : colorOf(markerColor, Color.GRAY);
    }

    private void drawData() {
        GraphicsContext g = data.getGraphicsContext2D();
        g.clearRect(0, 0, data.getWidth(), data.getHeight());
        g.save();
        g.translate(-ax, -ay);
        drawGrid(g);
        for (Marker m : markers) {
            drawMarker(g, m);
        }
        for (LadTrace t : traces) {
            if (t.isVisible() && !t.isEmphasised()) {
                drawTrace(g, t);
            }
        }
        for (LadTrace t : traces) {
            if (t.isVisible() && t.isEmphasised()) {
                drawTrace(g, t);
            }
        }
        g.restore();
    }

    private void drawGrid(GraphicsContext g) {
        g.setLineWidth(1);
        g.setStroke(colorOf(minorColor, Color.gray(0.94)));
        for (double v : xTicks.minor) {
            vline(g, px(v));
        }
        for (double v : yTicks.minor) {
            hline(g, py(v, false));
        }
        g.setStroke(colorOf(gridColor, Color.gray(0.88)));
        for (double v : xTicks.major) {
            vline(g, px(v));
        }
        for (double v : yTicks.major) {
            hline(g, py(v, false));
        }
    }

    private void vline(GraphicsContext g, double x) {
        double s = Math.floor(x) + 0.5;
        if (s > ax && s < ax + aw) {
            g.strokeLine(s, ay, s, ay + ah);
        }
    }

    private void hline(GraphicsContext g, double y) {
        double s = Math.floor(y) + 0.5;
        if (s > ay && s < ay + ah) {
            g.strokeLine(ax, s, ax + aw, s);
        }
    }

    private void drawMarker(GraphicsContext g, Marker m) {
        g.setStroke(markerColor(m));
        g.setFill(markerColor(m));
        g.setLineWidth(1);
        switch (m.getKind()) {
            case HORIZONTAL: {
                double y = Math.floor(py(m.getY(), m.isRightAxis())) + 0.5;
                if (y >= ay && y <= ay + ah) {
                    line(g, ax, y, ax + aw, y, m.isDashed());
                }
                break;
            }
            case VERTICAL: {
                double x = Math.floor(px(m.getX())) + 0.5;
                if (x >= ax && x <= ax + aw) {
                    line(g, x, ay, x, ay + ah, m.isDashed());
                }
                break;
            }
            case POINT: {
                double x = px(m.getX());
                double y = py(m.getY(), m.isRightAxis());
                if (inArea(x, y)) {
                    g.fillOval(x - 3, y - 3, 6, 6);
                }
                break;
            }
            default:
                break;
        }
    }

    /** A straight line across or down, dashed by hand so it is dashed on every JavaFX version. */
    private static void line(GraphicsContext g, double x0, double y0, double x1, double y1, boolean dashed) {
        if (!dashed) {
            g.strokeLine(x0, y0, x1, y1);
            return;
        }
        double length = Math.hypot(x1 - x0, y1 - y0);
        double ux = (x1 - x0) / length;
        double uy = (y1 - y0) / length;
        for (double d = 0; d < length; d += 10) {
            double e = Math.min(length, d + 6);
            g.strokeLine(x0 + ux * d, y0 + uy * d, x0 + ux * e, y0 + uy * e);
        }
    }

    private void drawTrace(GraphicsContext g, LadTrace t) {
        boolean right = t.isRightAxis();
        Color c = colorOf(t);
        double width = t.getWidth() * (t.isEmphasised() ? 2 : 1);
        g.save();
        // a limit is a clip: the line stops exactly where it crosses it
        double top = ay;
        double bottom = ay + ah;
        if (!Double.isNaN(t.getUpperLimit())) {
            top = Math.max(top, Math.min(bottom, py(t.getUpperLimit(), right)));
        }
        if (!Double.isNaN(t.getLowerLimit())) {
            bottom = Math.min(bottom, Math.max(top, py(t.getLowerLimit(), right)));
        }
        g.beginPath();
        g.rect(ax, top, aw, Math.max(0, bottom - top));
        g.clip();
        g.setStroke(c);
        g.setFill(c);
        g.setLineWidth(width);
        g.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        dashes(g, t.isDashed() ? new double[]{6 * width / 1.5, 4 * width / 1.5} : null);
        LadTrace.Style style = t.getStyle();
        boolean lines = style != LadTrace.Style.POINTS;
        boolean points = style != LadTrace.Style.LINE;
        Samples s = t.getSamples();
        synchronized (s.lock()) {
            int n = s.count();
            if (n > 0) {
                int i0 = Math.max(0, s.indexAtOrAfter(itf(xAxis, tx0)) - 1);
                int i1 = Math.min(n - 1, s.indexAtOrAfter(itf(xAxis, tx1)));
                if (i1 - i0 + 1 <= 2 * aw) {
                    drawAll(g, s, i0, i1, right, lines, points, width);
                } else {
                    drawColumns(g, s, i0, i1, right, lines, points);
                }
            }
        }
        dashes(g, null);
        g.restore();
    }

    private void drawAll(GraphicsContext g, Samples s, int i0, int i1, boolean right, boolean lines, boolean points,
                         double width) {
        if (lines) {
            g.beginPath();
            boolean pen = false;
            for (int i = i0; i <= i1; i++) {
                double x = px(s.xAt(i));
                double y = py(s.yAt(i), right);
                if (Double.isNaN(x) || Double.isNaN(y)) {
                    pen = false;
                } else if (pen) {
                    g.lineTo(x, y);
                } else {
                    g.moveTo(x, y);
                    pen = true;
                }
            }
            g.stroke();
        }
        if (points) {
            double r = Math.max(1.5, width);
            for (int i = i0; i <= i1; i++) {
                double x = px(s.xAt(i));
                double y = py(s.yAt(i), right);
                if (!Double.isNaN(x) && !Double.isNaN(y)) {
                    g.fillRect(x - r, y - r, 2 * r, 2 * r);
                }
            }
        }
    }

    /** More samples than pixels: each column keeps its first, lowest, highest and last, joined in the order they came. */
    private void drawColumns(GraphicsContext g, Samples s, int i0, int i1, boolean right, boolean lines, boolean points) {
        g.beginPath();
        boolean pen = false;
        int column = Integer.MIN_VALUE;
        double first = 0, last = 0, lo = 0, hi = 0;
        int loAt = 0, hiAt = 0;
        boolean open = false;
        for (int i = i0; i <= i1; i++) {
            double x = px(s.xAt(i));
            double y = py(s.yAt(i), right);
            if (Double.isNaN(x) || Double.isNaN(y)) {
                if (open) {
                    pen = emit(g, column, first, lo, loAt, hi, hiAt, last, pen, lines, points);
                    open = false;
                }
                pen = false;
                continue;
            }
            int c = (int) Math.floor(x);
            if (!open || c != column) {
                if (open) {
                    pen = emit(g, column, first, lo, loAt, hi, hiAt, last, pen, lines, points);
                }
                column = c;
                first = last = lo = hi = y;
                loAt = hiAt = i;
                open = true;
            } else {
                last = y;
                // pixels grow downward: the lowest value is the largest y
                if (y > lo) {
                    lo = y;
                    loAt = i;
                }
                if (y < hi) {
                    hi = y;
                    hiAt = i;
                }
            }
        }
        if (open) {
            emit(g, column, first, lo, loAt, hi, hiAt, last, pen, lines, points);
        }
        if (lines) {
            g.stroke();
        }
    }

    private static boolean emit(GraphicsContext g, int column, double first, double lo, int loAt, double hi, int hiAt,
                                double last, boolean pen, boolean lines, boolean points) {
        double x = column + 0.5;
        if (points) {
            g.fillRect(column, hi - 1, 1.5, lo - hi + 2);
        }
        if (!lines) {
            return pen;
        }
        if (pen) {
            g.lineTo(x, first);
        } else {
            g.moveTo(x, first);
        }
        if (loAt < hiAt) {
            g.lineTo(x, lo);
            g.lineTo(x, hi);
        } else {
            g.lineTo(x, hi);
            g.lineTo(x, lo);
        }
        g.lineTo(x, last);
        return true;
    }

    private static Method lineDashes() {
        try {
            return GraphicsContext.class.getMethod("setLineDashes", double[].class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /** Dashes on JavaFX 9 and later, where the canvas has them; solid on 8. */
    private static void dashes(GraphicsContext g, double[] pattern) {
        if (SET_LINE_DASHES == null) {
            return;
        }
        try {
            SET_LINE_DASHES.invoke(g, (Object) pattern);
        } catch (ReflectiveOperationException e) {
            // solid, as on 8
        }
    }

    // ---- the overlay: measurement lines, the hover read-out, the marker labels

    private void placeMarkerLabels() {
        int n = 0;
        for (Marker m : markers) {
            if (m.getText().isEmpty() && m.getKind() != Marker.Kind.HORIZONTAL && m.getKind() != Marker.Kind.VERTICAL) {
                continue;
            }
            Label l = markerLabel(n++, m.getKind() == Marker.Kind.NOTE ? "note" : "marker-label");
            l.setStyle(m.getColor() == null || m.getKind() == Marker.Kind.NOTE ? "" : "-fx-text-fill: " + web(m.getColor()) + ";");
            l.setText(markerText(m));
            l.applyCss();
            l.autosize();
            double w = l.getWidth();
            double h = l.getHeight();
            double x;
            double y;
            switch (m.getKind()) {
                case HORIZONTAL:
                    x = ax + GAP;
                    y = py(m.getY(), m.isRightAxis()) - h;
                    if (y < ay) {
                        y += h;
                    }
                    break;
                case VERTICAL:
                    x = px(m.getX()) + 3;
                    y = ay + 2;
                    if (x + w > ax + aw) {
                        x = px(m.getX()) - 3 - w;
                    }
                    break;
                case POINT:
                    x = px(m.getX()) + 6;
                    y = py(m.getY(), m.isRightAxis()) - h / 2;
                    break;
                default:
                    Pos p = m.getCorner();
                    x = p.getHpos() == javafx.geometry.HPos.LEFT ? ax + GAP * 1.5
                            : p.getHpos() == javafx.geometry.HPos.RIGHT ? ax + aw - w - GAP * 1.5 : ax + (aw - w) / 2;
                    y = p.getVpos() == VPos.TOP ? ay + GAP * 1.5
                            : p.getVpos() == VPos.BOTTOM ? ay + ah - h - GAP * 1.5 : ay + (ah - h) / 2;
                    break;
            }
            boolean shown = m.getKind() == Marker.Kind.NOTE
                    || (x + w > ax && x < ax + aw && y + h > ay && y < ay + ah && !Double.isNaN(x + y));
            l.setVisible(shown);
            l.relocate(snapPosition(x), snapPosition(y));
        }
        while (markerLabels.size() > n) {
            getChildren().remove(markerLabels.remove(markerLabels.size() - 1));
        }
    }

    private String markerText(Marker m) {
        switch (m.getKind()) {
            case HORIZONTAL: {
                if (!m.isShowValue()) {
                    return m.getText();
                }
                PlotAxis a = m.isRightAxis() ? y2Axis : yAxis;
                Ticks t = m.isRightAxis() ? y2Ticks : yTicks;
                String v = a.getFormat().value(m.getY(), placed(t, yResolution(m.getY(), m.isRightAxis())));
                return m.getText().isEmpty() ? v : m.getText() + " " + v;
            }
            case VERTICAL: {
                if (!m.isShowValue()) {
                    return m.getText();
                }
                String v = xAxis.getFormat().value(m.getX(), placed(xTicks, xResolution(m.getX())));
                return m.getText().isEmpty() ? v : m.getText() + " " + v;
            }
            default:
                return m.getText();
        }
    }

    /** The precision of a value the app placed: a tenth of the axis's step, not a pixel. */
    private static double placed(Ticks t, double pixel) {
        return t != null && !Double.isNaN(t.step) ? t.step / 10 : pixel * 10;
    }

    private Label markerLabel(int i, String styleClass) {
        Label l;
        if (i < markerLabels.size()) {
            l = markerLabels.get(i);
        } else {
            l = new Label();
            l.setManaged(false);
            l.setMouseTransparent(true);
            markerLabels.add(l);
            getChildren().add(getChildren().indexOf(cursorSummary), l);
        }
        l.getStyleClass().setAll("label", styleClass);
        return l;
    }

    private static String web(Color c) {
        return String.format("#%02x%02x%02x%02x", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255),
                Math.round(c.getBlue() * 255), Math.round(c.getOpacity() * 255));
    }

    private void drawOverlay() {
        GraphicsContext g = overlay.getGraphicsContext2D();
        g.clearRect(0, 0, overlay.getWidth(), overlay.getHeight());
        g.save();
        g.translate(-ax, -ay);
        Color cursor = colorOf(cursorColor, Color.DODGERBLUE);
        g.setStroke(cursor);
        g.setLineWidth(1);
        List<String> summary = new ArrayList<>();
        if (cursors.isXShown()) {
            vline(g, px(cursors.getX1()));
            vline(g, px(cursors.getX2()));
            TickFormat f = xAxis.getFormat();
            double res = xResolution(cursors.getDx());
            summary.add(Words.get("plot.cursorsAcross", f.value(cursors.getX1(), xResolution(cursors.getX1())),
                    f.value(cursors.getX2(), xResolution(cursors.getX2())), f.value(cursors.getDx(), res)));
        }
        if (cursors.isYShown()) {
            hline(g, py(cursors.getY1(), false));
            hline(g, py(cursors.getY2(), false));
            TickFormat f = yAxis.getFormat();
            summary.add(Words.get("plot.cursorsUp", f.value(cursors.getY1(), yResolution(cursors.getY1(), false)),
                    f.value(cursors.getY2(), yResolution(cursors.getY2(), false)),
                    f.value(cursors.getDy(), yResolution(cursors.getDy(), false))));
        }
        cursorSummary.setVisible(!summary.isEmpty());
        if (!summary.isEmpty()) {
            cursorSummary.setText(String.join("\n", summary));
            cursorSummary.applyCss();
            cursorSummary.autosize();
            cursorSummary.relocate(ax + GAP * 1.5, ay + GAP * 1.5);
        }
        drawHover(g, cursor);
        g.restore();
    }

    private void drawHover(GraphicsContext g, Color cursor) {
        boolean show = isHoverReadout() && !Double.isNaN(pointerX) && inArea(pointerX, pointerY) && drag == Drag.NONE;
        hoverBox.setVisible(false);
        if (!show) {
            return;
        }
        double x = xAt(pointerX);
        List<javafx.scene.Node> rows = new ArrayList<>();
        Label head = new Label(xAxis.getFormat().value(x, xResolution(x)));
        head.getStyleClass().add("hover-x");
        rows.add(head);
        g.setStroke(cursor.deriveColor(0, 1, 1, 0.4));
        vline(g, pointerX);
        for (LadTrace t : traces) {
            if (!t.isVisible()) {
                continue;
            }
            double[] near = nearest(t, x);
            if (near == null) {
                continue;
            }
            boolean right = t.isRightAxis();
            double sx = px(near[0]);
            double sy = py(near[1], right);
            Color c = colorOf(t);
            if (inArea(sx, sy)) {
                g.setFill(c);
                g.fillOval(sx - 3.5, sy - 3.5, 7, 7);
            }
            Region swatch = part(new Region(), "swatch");
            swatch.setStyle("-fx-background-color: " + web(c) + ";");
            PlotAxis a = right ? y2Axis : yAxis;
            Label value = new Label(t.getName() + "  " + a.getFormat().value(near[1], yResolution(near[1], right)));
            HBox row = new HBox(6, swatch, value);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("hover-row");
            rows.add(row);
        }
        hoverBox.getChildren().setAll(rows);
        hoverBox.setVisible(true);
        hoverBox.applyCss();
        hoverBox.autosize();
        double bw = hoverBox.getWidth();
        double bh = hoverBox.getHeight();
        double bx = pointerX + 14;
        double by = pointerY + 14;
        if (bx + bw > ax + aw) {
            bx = pointerX - 14 - bw;
        }
        if (by + bh > ay + ah) {
            by = pointerY - 14 - bh;
        }
        hoverBox.relocate(snapPosition(Math.max(ax, bx)), snapPosition(Math.max(ay, by)));
    }

    /** The sample of {@code t} nearest {@code x}, as {x, y}; null when it has none. */
    private static double[] nearest(LadTrace t, double x) {
        Samples s = t.getSamples();
        synchronized (s.lock()) {
            int n = s.count();
            if (n == 0) {
                return null;
            }
            int i = Math.min(n - 1, s.indexAtOrAfter(x));
            if (i > 0 && Math.abs(s.xAt(i - 1) - x) <= Math.abs(s.xAt(i) - x)) {
                i--;
            }
            return new double[]{s.xAt(i), s.yAt(i)};
        }
    }

    // ---- the pointer and the keys

    private Drag cursorAt(double x, double y) {
        if (cursors.isXShown()) {
            if (Math.abs(x - px(cursors.getX1())) <= GRAB) {
                return Drag.X1;
            }
            if (Math.abs(x - px(cursors.getX2())) <= GRAB) {
                return Drag.X2;
            }
        }
        if (cursors.isYShown()) {
            if (Math.abs(y - py(cursors.getY1(), false)) <= GRAB) {
                return Drag.Y1;
            }
            if (Math.abs(y - py(cursors.getY2(), false)) <= GRAB) {
                return Drag.Y2;
            }
        }
        return Drag.NONE;
    }

    private void moved(MouseEvent e) {
        pointerX = e.getX();
        pointerY = e.getY();
        Drag over = inArea(pointerX, pointerY) ? cursorAt(pointerX, pointerY) : Drag.NONE;
        setCursor(over == Drag.X1 || over == Drag.X2 ? Cursor.H_RESIZE
                : over == Drag.Y1 || over == Drag.Y2 ? Cursor.V_RESIZE : null);
        if (isHoverReadout()) {
            overlayDirty = true;
            requestLayout();
        }
    }

    private void pressed(MouseEvent e) {
        requestFocus();
        if (!inArea(e.getX(), e.getY())) {
            return;
        }
        pressX = e.getX();
        pressY = e.getY();
        pressRanges = new double[]{tx0, tx1, ty0, ty1};
        Drag on = cursorAt(pressX, pressY);
        if (on != Drag.NONE && e.getButton() == MouseButton.PRIMARY) {
            drag = on;
        } else if (e.getButton() == MouseButton.MIDDLE || (e.getButton() == MouseButton.PRIMARY && e.isShiftDown())) {
            drag = Drag.PAN;
            setCursor(Cursor.MOVE);
        } else if (e.getButton() == MouseButton.PRIMARY) {
            drag = Drag.BOX;
        }
        e.consume();
    }

    private void dragged(MouseEvent e) {
        double x = Math.max(ax, Math.min(ax + aw, e.getX()));
        double y = Math.max(ay, Math.min(ay + ah, e.getY()));
        switch (drag) {
            case X1:
                cursors.setX1(xAt(x));
                break;
            case X2:
                cursors.setX2(xAt(x));
                break;
            case Y1:
                cursors.setY1(yAt(y, false));
                break;
            case Y2:
                cursors.setY2(yAt(y, false));
                break;
            case PAN: {
                double sx = (e.getX() - pressX) / aw * (pressRanges[1] - pressRanges[0]);
                double sy = (e.getY() - pressY) / ah * (pressRanges[3] - pressRanges[2]);
                show(pressRanges[0] - sx, pressRanges[1] - sx, pressRanges[2] + sy, pressRanges[3] + sy);
                break;
            }
            case BOX: {
                ZoomAxes z = getZoomAxes();
                double x0 = z == ZoomAxes.Y ? ax : Math.min(pressX, x);
                double x1 = z == ZoomAxes.Y ? ax + aw : Math.max(pressX, x);
                double y0 = z == ZoomAxes.X ? ay : Math.min(pressY, y);
                double y1 = z == ZoomAxes.X ? ay + ah : Math.max(pressY, y);
                zoomBox.resizeRelocate(x0, y0, x1 - x0, y1 - y0);
                zoomBox.setVisible(Math.abs(x - pressX) > TINY || Math.abs(y - pressY) > TINY);
                break;
            }
            default:
                return;
        }
        e.consume();
    }

    private void released(MouseEvent e) {
        Drag was = drag;
        drag = Drag.NONE;
        zoomBox.setVisible(false);
        setCursor(null);
        if (was == Drag.BOX) {
            double x = Math.max(ax, Math.min(ax + aw, e.getX()));
            double y = Math.max(ay, Math.min(ay + ah, e.getY()));
            boolean tiny = Math.abs(x - pressX) <= TINY && Math.abs(y - pressY) <= TINY;
            if (tiny) {
                if (e.getClickCount() < 2 && getOnTraceClicked() != null) {
                    getOnTraceClicked().accept(traceAt(pressX, pressY));
                }
            } else {
                ZoomAxes z = getZoomAxes();
                double t0 = z == ZoomAxes.Y ? tx0 : tx0 + (Math.min(pressX, x) - ax) / aw * (tx1 - tx0);
                double t1 = z == ZoomAxes.Y ? tx1 : tx0 + (Math.max(pressX, x) - ax) / aw * (tx1 - tx0);
                double u0 = z == ZoomAxes.X ? ty0 : ty0 + (ay + ah - Math.max(pressY, y)) / ah * (ty1 - ty0);
                double u1 = z == ZoomAxes.X ? ty1 : ty0 + (ay + ah - Math.min(pressY, y)) / ah * (ty1 - ty0);
                show(t0, t1, u0, u1);
            }
            e.consume();
        }
        overlayDirty = true;
        requestLayout();
    }

    /** The series drawn nearest {@code (x, y)}, within a few pixels; null when none is. */
    LadTrace traceAt(double x, double y) {
        LadTrace best = null;
        double bestD = GRAB + 2;
        double at = xAt(x);
        for (int k = traces.size() - 1; k >= 0; k--) {
            LadTrace t = traces.get(k);
            if (!t.isVisible()) {
                continue;
            }
            Samples s = t.getSamples();
            boolean right = t.isRightAxis();
            synchronized (s.lock()) {
                int n = s.count();
                if (n == 0) {
                    continue;
                }
                int i = s.indexAtOrAfter(at);
                for (int j = Math.max(0, i - 1); j <= Math.min(n - 1, i); j++) {
                    double d = Math.hypot(px(s.xAt(j)) - x, py(s.yAt(j), right) - y);
                    if (d < bestD) {
                        bestD = d;
                        best = t;
                    }
                }
                if (i > 0 && i < n && t.getStyle() != LadTrace.Style.POINTS) {
                    double d = segment(x, y, px(s.xAt(i - 1)), py(s.yAt(i - 1), right), px(s.xAt(i)), py(s.yAt(i), right));
                    if (d < bestD) {
                        bestD = d;
                        best = t;
                    }
                }
            }
        }
        return best;
    }

    private static double segment(double x, double y, double x0, double y0, double x1, double y1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = dx * dx + dy * dy;
        double f = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / len));
        return Math.hypot(x - (x0 + f * dx), y - (y0 + f * dy));
    }

    private void scrolled(ScrollEvent e) {
        if (e.getDeltaY() == 0 || !inArea(e.getX(), e.getY())) {
            return;
        }
        zoom(Math.pow(1.2, e.getDeltaY() / 40), e.getX(), e.getY());
        e.consume();
    }

    private void keyPressed(KeyEvent e) {
        switch (e.getCode()) {
            case PLUS:
            case EQUALS:
            case ADD:
                zoom(1.25, ax + aw / 2, ay + ah / 2);
                break;
            case MINUS:
            case SUBTRACT:
                zoom(1 / 1.25, ax + aw / 2, ay + ah / 2);
                break;
            case LEFT:
                pan(-0.1, 0);
                break;
            case RIGHT:
                pan(0.1, 0);
                break;
            case UP:
                pan(0, 0.1);
                break;
            case DOWN:
                pan(0, -0.1);
                break;
            case HOME:
                reset();
                break;
            default:
                return;
        }
        e.consume();
    }

    /** Zooms by {@code factor} (above 1 closer) around the pixel at {@code x}, {@code y}. */
    private void zoom(double factor, double x, double y) {
        double tx = tx0 + (x - ax) / aw * (tx1 - tx0);
        double ty = ty0 + (ay + ah - y) / ah * (ty1 - ty0);
        show(tx - (tx - tx0) / factor, tx + (tx1 - tx) / factor, ty - (ty - ty0) / factor, ty + (ty1 - ty) / factor);
    }

    /** Pans by a share of what is in view. */
    private void pan(double across, double up) {
        double sx = across * (tx1 - tx0);
        double sy = up * (ty1 - ty0);
        show(tx0 + sx, tx1 + sx, ty0 + sy, ty1 + sy);
    }

    /** Shows the transformed ranges, as far as the zoom axes and the locks allow: the person moved the plot. */
    private void show(double x0, double x1, double y0, double y1) {
        ZoomAxes z = getZoomAxes();
        boolean moved = false;
        if (z != ZoomAxes.Y && !getXRange().isLocked() && wide(x0, x1)) {
            getXRange().show(itf(xAxis, x0), itf(xAxis, x1));
            moved = true;
        }
        if (z != ZoomAxes.X && !getYRange().isLocked() && wide(y0, y1)) {
            getYRange().show(itf(yAxis, y0), itf(yAxis, y1));
        }
        if (moved) {
            following.set(false);
        }
        markDirty();
    }

    private static boolean wide(double t0, double t1) {
        return t1 - t0 > Math.max(Math.abs(t0), Math.abs(t1)) * 1e-12 && !Double.isInfinite(t1 - t0);
    }

    @Override
    protected double computePrefWidth(double height) {
        return getInsets().getLeft() + getInsets().getRight() + 480;
    }

    @Override
    protected double computePrefHeight(double width) {
        return getInsets().getTop() + getInsets().getBottom() + 300;
    }

    @Override
    protected double computeMinWidth(double height) {
        return getInsets().getLeft() + getInsets().getRight() + 120;
    }

    @Override
    protected double computeMinHeight(double width) {
        return getInsets().getTop() + getInsets().getBottom() + 80;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadPlot.class.getResource("lad-plot.css").toExternalForm();
    }

    // ---- what the app sees

    /** The series, drawn in this order, the emphasised ones last. */
    public ObservableList<LadTrace> getTraces() {
        return traces;
    }

    /** The lines, points and notes the app places. */
    public ObservableList<Marker> getMarkers() {
        return markers;
    }

    /** The horizontal axis. */
    public PlotAxis getXAxis() {
        return xAxis;
    }

    /** The vertical axis at the left. */
    public PlotAxis getYAxis() {
        return yAxis;
    }

    /** The vertical axis at the right, shown when a series is on it; its range follows its own series. */
    public PlotAxis getY2Axis() {
        return y2Axis;
    }

    /** What is in view across; give two plots the same to move them together. */
    public ObjectProperty<AxisRange> xRangeProperty() {
        return xRange;
    }

    public AxisRange getXRange() {
        return xRange.get();
    }

    public void setXRange(AxisRange value) {
        xRange.set(value);
    }

    /** What is in view up the left axis. */
    public ObjectProperty<AxisRange> yRangeProperty() {
        return yRange;
    }

    public AxisRange getYRange() {
        return yRange.get();
    }

    public void setYRange(AxisRange value) {
        yRange.set(value);
    }

    /** The two pairs of measurement lines. */
    public Cursors getCursors() {
        return cursors;
    }

    /** What the plot shows, for a screen reader (a plot draws no title of its own: the app labels it). */
    public StringProperty titleProperty() {
        return title;
    }

    public String getTitle() {
        return title.get();
    }

    public void setTitle(String value) {
        title.set(value);
    }

    /** Whether hovering shows the nearest sample of each series (off by default). */
    public BooleanProperty hoverReadoutProperty() {
        return hoverReadout;
    }

    public boolean isHoverReadout() {
        return hoverReadout.get();
    }

    public void setHoverReadout(boolean value) {
        hoverReadout.set(value);
    }

    /** Which axes the person's zoom and pan move: both by default. */
    public ObjectProperty<ZoomAxes> zoomAxesProperty() {
        return zoomAxes;
    }

    public ZoomAxes getZoomAxes() {
        return zoomAxes.get() == null ? ZoomAxes.BOTH : zoomAxes.get();
    }

    public void setZoomAxes(ZoomAxes value) {
        zoomAxes.set(value);
    }

    /** How much of x is in view while following the newest samples; NaN (the default) never follows. */
    public DoubleProperty followSpanProperty() {
        return followSpan;
    }

    public double getFollowSpan() {
        return followSpan.get();
    }

    public void setFollowSpan(double value) {
        followSpan.set(value);
    }

    /** Whether the plot follows the newest samples, when it has a follow span: a zoom or pan stops it. */
    public BooleanProperty followingProperty() {
        return following;
    }

    public boolean isFollowing() {
        return following.get();
    }

    public void setFollowing(boolean value) {
        following.set(value);
    }

    /** Runs with the series under a click, or null for a click on none. */
    public ObjectProperty<Consumer<LadTrace>> onTraceClickedProperty() {
        return onTraceClicked;
    }

    public Consumer<LadTrace> getOnTraceClicked() {
        return onTraceClicked.get();
    }

    public void setOnTraceClicked(Consumer<LadTrace> value) {
        onTraceClicked.set(value);
    }

    /** How long the last drawing of the data took, in milliseconds. */
    public ReadOnlyDoubleProperty drawMillisProperty() {
        return drawMillis.getReadOnlyProperty();
    }

    public double getDrawMillis() {
        return drawMillis.get();
    }

    // for tests: the canvas of the data, and the plot area in the plot's coordinates
    Canvas dataCanvas() {
        return data;
    }

    VBox hoverBox() {
        return hoverBox;
    }

    Label cursorSummary() {
        return cursorSummary;
    }

    double[] areaBounds() {
        return new double[]{ax, ay, aw, ah};
    }

    Map<String, Double> ranges() {
        Map<String, Double> m = new HashMap<>();
        m.put("tx0", tx0);
        m.put("tx1", tx1);
        m.put("ty0", ty0);
        m.put("ty1", ty1);
        return m;
    }
}
