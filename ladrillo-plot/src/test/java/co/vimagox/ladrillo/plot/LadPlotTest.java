package co.vimagox.ladrillo.plot;

import co.vimagox.ladrillo.Words;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

public class LadPlotTest {

    private static final Color FIRST = Color.web("#f3622d");

    @Before
    public void english() {
        Words.setLocale(Locale.ENGLISH);
    }

    @After
    public void back() {
        Words.reset();
    }

    private static LadPlot shown(LadPlot plot) {
        new Scene(plot, 400, 300);
        Fx.again(plot);
        return plot;
    }

    private static Samples ramp(int n, double from, double to) {
        double[] x = new double[n];
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = i;
            y[i] = from + (to - from) * i / (n - 1);
        }
        return Samples.of(x, y);
    }

    private static Samples flat(int n, double value) {
        return ramp(n, value, value);
    }

    private static WritableImage pixels(LadPlot plot) {
        return plot.dataCanvas().snapshot(null, null);
    }

    /** The colour nearest {@code c} among the pixels within a few of (x, y): the line is anti-aliased. */
    private static double distance(WritableImage image, int x, int y, Color c) {
        PixelReader r = image.getPixelReader();
        double best = Double.MAX_VALUE;
        for (int i = x - 1; i <= x + 1; i++) {
            for (int j = y - 2; j <= y + 2; j++) {
                if (i < 0 || j < 0 || i >= image.getWidth() || j >= image.getHeight()) {
                    continue;
                }
                Color p = r.getColor(i, j);
                double d = Math.abs(p.getRed() - c.getRed()) + Math.abs(p.getGreen() - c.getGreen())
                        + Math.abs(p.getBlue() - c.getBlue()) + Math.abs(p.getOpacity() - c.getOpacity());
                best = Math.min(best, d);
            }
        }
        return best;
    }

    private static void key(LadPlot plot, KeyCode code) {
        plot.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Fx.again(plot);
    }

    private static void mouse(LadPlot plot, javafx.event.EventType<MouseEvent> type, double x, double y, int clicks) {
        boolean primary = type != MouseEvent.MOUSE_MOVED && type != MouseEvent.MOUSE_RELEASED;
        plot.fireEvent(new MouseEvent(type, x, y, x, y, type == MouseEvent.MOUSE_MOVED ? MouseButton.NONE : MouseButton.PRIMARY,
                clicks, false, false, false, false, primary, false, false, false, false, false, null));
        Fx.again(plot);
    }

    @Test
    public void aSeriesIsDrawnInTheFirstColourOfTheChartPalette() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            LadTrace t = new LadTrace("Dough", flat(101, 5));
            plot.getTraces().add(t);
            shown(plot);
            assertEquals(FIRST, plot.colorOf(t));
            double[] a = plot.areaBounds();
            assertTrue("room for the numbers at the left", a[0] > 10);
            WritableImage image = pixels(plot);
            assertEquals("a flat series across the middle", 0, distance(image, (int) (a[2] / 2), (int) (a[3] / 2), FIRST), 0.6);
            assertTrue("nothing above it", distance(image, (int) (a[2] / 2), (int) (a[3] / 4), FIRST) > 1);
            assertTrue(plot.getAccessibleText(), plot.getAccessibleText().startsWith("Plot: Dough. Across from 0 to 100"));
            return null;
        });
    }

    @Test
    public void aSpikeInAMillionSamplesIsKept() throws Exception {
        Fx.fx(() -> {
            int n = 1_000_000;
            double[] x = new double[n];
            double[] y = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = i;
            }
            y[n / 2] = 1;
            LadPlot plot = new LadPlot();
            plot.getTraces().add(new LadTrace("Weight", Samples.of(x, y)));
            shown(plot);
            double[] a = plot.areaBounds();
            WritableImage image = pixels(plot);
            int column = (int) (a[2] * (n / 2) / (n - 1.0));
            int top = (int) Math.ceil(a[3] * (0.05 / 1.1)) + 2;
            assertEquals("the one high sample reaches the top", 0, distance(image, column, top, FIRST), 0.6);
            assertTrue("drawn in " + plot.getDrawMillis() + " ms", plot.getDrawMillis() < 2000);
            return null;
        });
    }

    @Test
    public void keysZoomPanAndHomeGoesBack() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = shown(new LadPlot());
            plot.getTraces().add(new LadTrace("Flour", ramp(101, 0, 50)));
            Fx.again(plot);
            AxisRange x = plot.getXRange();
            assertEquals(0, x.getMin(), 0);
            assertEquals(100, x.getMax(), 0);
            key(plot, KeyCode.ADD);
            assertFalse(x.isAuto());
            assertEquals("closer, around the middle", 80, x.getMax() - x.getMin(), 1e-9);
            assertEquals(50, (x.getMin() + x.getMax()) / 2, 1e-9);
            key(plot, KeyCode.RIGHT);
            assertEquals(18, x.getMin(), 1e-9);
            plot.setZoomAxes(LadPlot.ZoomAxes.Y);
            key(plot, KeyCode.SUBTRACT);
            assertEquals("only the vertical axis moves", 18, x.getMin(), 1e-9);
            key(plot, KeyCode.HOME);
            assertTrue(x.isAuto());
            assertEquals(0, x.getMin(), 0);
            x.setLocked(true);
            plot.setZoomAxes(LadPlot.ZoomAxes.BOTH);
            key(plot, KeyCode.ADD);
            assertEquals("a locked range stays", 100, x.getMax(), 0);
            return null;
        });
    }

    @Test
    public void followsTheNewestUntilThePersonMovesIt() throws Exception {
        Fx.fx(() -> {
            Samples ring = Samples.ring(10_000);
            for (int i = 0; i <= 1000; i++) {
                ring.append(i, Math.sin(i / 20.0));
            }
            LadPlot plot = new LadPlot();
            plot.getTraces().add(new LadTrace("Oven", ring));
            plot.setFollowSpan(100);
            shown(plot);
            assertEquals(900, plot.getXRange().getMin(), 0);
            ring.append(1050, 0);
            Fx.again(plot);
            assertEquals(950, plot.getXRange().getMin(), 0);
            key(plot, KeyCode.LEFT);
            assertFalse(plot.isFollowing());
            ring.append(1100, 0);
            Fx.again(plot);
            assertEquals("stays where the person put it", 940, plot.getXRange().getMin(), 1e-9);
            plot.reset();
            Fx.again(plot);
            assertTrue(plot.isFollowing());
            assertEquals(1000, plot.getXRange().getMin(), 0);
            return null;
        });
    }

    @Test
    public void twoPlotsMoveTogether() throws Exception {
        Fx.fx(() -> {
            LadPlot a = new LadPlot();
            LadPlot b = new LadPlot();
            a.getTraces().add(new LadTrace("A", ramp(11, 0, 1)));
            double[] x = {5, 20};
            b.getTraces().add(new LadTrace("B", Samples.of(x, new double[]{1, 2})));
            b.setXRange(a.getXRange());
            HBox both = new HBox(a, b);
            new Scene(both, 800, 300);
            Fx.again(both);
            Fx.again(both);
            assertEquals("covers both", 0, a.getXRange().getMin(), 0);
            assertEquals(20, a.getXRange().getMax(), 0);
            key(a, KeyCode.ADD);
            Fx.again(both);
            assertEquals(b.ranges().get("tx0"), a.ranges().get("tx0"), 1e-9);
            assertEquals(b.ranges().get("tx1"), a.ranges().get("tx1"), 1e-9);
            assertNotEquals("but not the vertical", b.ranges().get("ty0"), a.ranges().get("ty0"), 1e-9);
            return null;
        });
    }

    @Test
    public void aLimitStopsTheLineWhereItCrosses() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            LadTrace t = new LadTrace("Rising", ramp(101, 0, 10));
            t.setUpperLimit(5);
            plot.getTraces().add(t);
            shown(plot);
            double[] a = plot.areaBounds();
            WritableImage image = pixels(plot);
            double ty0 = plot.ranges().get("ty0");
            double ty1 = plot.ranges().get("ty1");
            int low = (int) (a[3] - (2.5 - ty0) / (ty1 - ty0) * a[3]);
            int high = (int) (a[3] - (8 - ty0) / (ty1 - ty0) * a[3]);
            assertEquals("drawn below the limit", 0, distance(image, (int) (a[2] * 0.25), low, FIRST), 0.6);
            assertTrue("not above it", distance(image, (int) (a[2] * 0.8), high, FIRST) > 1);
            return null;
        });
    }

    @Test
    public void hoveringReadsTheNearestSampleOfEach() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            plot.getTraces().add(new LadTrace("Sugar", ramp(101, 0, 100)));
            plot.getTraces().add(new LadTrace("Salt", flat(101, 40)));
            shown(plot);
            double[] a = plot.areaBounds();
            mouse(plot, MouseEvent.MOUSE_MOVED, a[0] + a[2] / 2, a[1] + a[3] / 2, 0);
            assertFalse("off by default", plot.hoverBox().isVisible());
            plot.setHoverReadout(true);
            mouse(plot, MouseEvent.MOUSE_MOVED, a[0] + a[2] / 2, a[1] + a[3] / 2, 0);
            assertTrue(plot.hoverBox().isVisible());
            List<String> words = new ArrayList<>();
            plot.hoverBox().lookupAll(".label").forEach(n -> words.add(((Label) n).getText()));
            assertEquals(words.toString(), 3, words.size());
            assertTrue(words.toString(), words.get(0).startsWith("50"));
            assertTrue(words.toString(), words.get(1).startsWith("Sugar  50"));
            assertTrue(words.toString(), words.get(2).startsWith("Salt  40"));
            return null;
        });
    }

    @Test
    public void aClickNamesTheSeriesUnderIt() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            LadTrace t = new LadTrace("Dough", flat(101, 5));
            plot.getTraces().add(t);
            shown(plot);
            List<LadTrace> clicked = new ArrayList<>();
            plot.setOnTraceClicked(clicked::add);
            double[] a = plot.areaBounds();
            mouse(plot, MouseEvent.MOUSE_PRESSED, a[0] + a[2] / 2, a[1] + a[3] / 2, 1);
            mouse(plot, MouseEvent.MOUSE_RELEASED, a[0] + a[2] / 2, a[1] + a[3] / 2, 1);
            mouse(plot, MouseEvent.MOUSE_PRESSED, a[0] + a[2] / 2, a[1] + 10, 1);
            mouse(plot, MouseEvent.MOUSE_RELEASED, a[0] + a[2] / 2, a[1] + 10, 1);
            assertEquals(2, clicked.size());
            assertSame(t, clicked.get(0));
            assertNull(clicked.get(1));
            assertTrue("a click is not a zoom", plot.getXRange().isAuto());
            mouse(plot, MouseEvent.MOUSE_PRESSED, a[0] + 10, a[1] + 10, 1);
            mouse(plot, MouseEvent.MOUSE_DRAGGED, a[0] + a[2] / 2, a[1] + a[3] / 2, 1);
            mouse(plot, MouseEvent.MOUSE_RELEASED, a[0] + a[2] / 2, a[1] + a[3] / 2, 1);
            assertFalse("a box is", plot.getXRange().isAuto());
            assertEquals(2, clicked.size());
            return null;
        });
    }

    @Test
    public void measurementLinesFindAPlaceAndSayTheDifference() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            plot.getTraces().add(new LadTrace("Dough", ramp(91, 0, 9)));
            shown(plot);
            plot.getCursors().setXShown(true);
            Fx.again(plot);
            assertEquals(30, plot.getCursors().getX1(), 1e-9);
            assertEquals(60, plot.getCursors().getX2(), 1e-9);
            assertEquals(30, plot.getCursors().getDx(), 1e-9);
            assertTrue(plot.cursorSummary().isVisible());
            assertTrue(plot.cursorSummary().getText(), plot.cursorSummary().getText().startsWith("Across: 30"));
            assertTrue(plot.cursorSummary().getText().matches("Across: 30[.0]* to 60[.0]*, 30[.0]* apart"));
            double[] a = plot.areaBounds();
            double x1 = a[0] + a[2] * 30 / 90;
            mouse(plot, MouseEvent.MOUSE_PRESSED, x1, a[1] + 20, 1);
            mouse(plot, MouseEvent.MOUSE_DRAGGED, a[0] + a[2] * 45 / 90, a[1] + 20, 1);
            mouse(plot, MouseEvent.MOUSE_RELEASED, a[0] + a[2] * 45 / 90, a[1] + 20, 1);
            assertEquals("dragged", 45, plot.getCursors().getX1(), 0.5);
            assertTrue("dragging a line is not a zoom", plot.getXRange().isAuto());
            return null;
        });
    }

    @Test
    public void aRightAxisReadsItsOwnRange() throws Exception {
        Fx.fx(() -> {
            LadPlot plot = new LadPlot();
            plot.getTraces().add(new LadTrace("Small", ramp(11, 0, 1)));
            LadTrace big = new LadTrace("Large", ramp(11, 0, 1000));
            big.setRightAxis(true);
            plot.getTraces().add(big);
            plot.getY2Axis().setTitle("Large");
            shown(plot);
            double[] a = plot.areaBounds();
            assertTrue("room at the right for its numbers", 400 - a[0] - a[2] > 30);
            assertTrue(plot.lookupAll(".tick-label").stream()
                    .anyMatch(n -> "1000".equals(((javafx.scene.text.Text) n).getText())));
            return null;
        });
    }
}
