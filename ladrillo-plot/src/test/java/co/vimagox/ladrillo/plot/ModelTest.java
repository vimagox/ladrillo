package co.vimagox.ladrillo.plot;

import co.vimagox.ladrillo.Words;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** Ticks, their words, samples and a shared range: the parts with no UI. */
public class ModelTest {

    @Before
    public void english() {
        Words.setLocale(Locale.ENGLISH);
    }

    @After
    public void back() {
        Words.reset();
    }

    @Test
    public void roundTicksFromOneTwoFive() {
        assertArrayEquals(new double[]{0, 2, 4, 6, 8, 10}, Ticks.linear(0, 10, 5).major, 1e-12);
        assertArrayEquals(new double[]{0, 0.5, 1}, Ticks.linear(0, 1, 4).major, 1e-12);
        assertArrayEquals(new double[]{-20, 0, 20}, Ticks.linear(-25, 25, 3).major, 1e-12);
        assertEquals("zero is zero, not a rounding error", 0.0, Ticks.linear(-0.3, 0.3, 6).major[3], 0);
        assertEquals(0, Ticks.linear(5, 5, 4).major.length);
    }

    @Test
    public void decadesOnALogAxisAndRoundTicksOnAShortOne() {
        Ticks t = Ticks.log(1, 1000, 5);
        assertArrayEquals(new double[]{1, 10, 100, 1000}, t.major, 1e-9);
        assertEquals("2 to 9 in each of three decades", 24, t.minor.length);
        assertTrue(Double.isNaN(t.step));
        assertArrayEquals("less than two decades", new double[]{10, 20, 30, 40, 50}, Ticks.log(1, 50, 5).major, 1e-9);
        assertEquals("eleven decades, a label on every third", 4, Ticks.log(1e-3, 1e7, 5).major.length);
    }

    @Test
    public void engineeringSharesOnePrefixAcrossAnAxis() {
        TickFormat f = TickFormat.engineering("s");
        assertArrayEquals(new String[]{"50 ms", "100 ms", "150 ms"}, f.labels(new double[]{0.05, 0.1, 0.15}, 0.05));
        assertArrayEquals(new String[]{"0.0 kg", "0.5 kg", "1.0 kg"},
                TickFormat.engineering("g").labels(new double[]{0, 500, 1000}, 500));
        assertEquals("a single value carries its own", "12.30 mg", TickFormat.engineering("g").value(0.0123, 1e-5));
        assertArrayEquals("decades each their own", new String[]{"1 mm", "10 mm", "100 mm", "1 m"},
                TickFormat.engineering("m").labels(new double[]{1e-3, 1e-2, 1e-1, 1}, Double.NaN));
        assertEquals("no unit: the prefix alone", "2.0 k", TickFormat.engineering("").value(2000, 100));
    }

    @Test
    public void decimalsAsManyAsTheStepNeedsInTheLanguageSet() {
        TickFormat f = TickFormat.decimal("%");
        assertArrayEquals(new String[]{"0.0 %", "0.5 %", "1.0 %"}, f.labels(new double[]{0, 0.5, 1}, 0.5));
        assertEquals("21.43", TickFormat.decimal().value(21.4331, 0.08));
        assertEquals("never minus zero", "0", TickFormat.decimal().value(-0.0001, 1));
        Words.setLocale(new Locale("es"));
        assertArrayEquals(new String[]{"0,5", "1,0"}, TickFormat.decimal().labels(new double[]{0.5, 1}, 0.5));
    }

    @Test
    public void aRingKeepsTheNewestAndFindsByX() throws Exception {
        Samples s = Samples.ring(3);
        for (int i = 1; i <= 5; i++) {
            s.append(i, i * 10);
        }
        assertEquals(3, s.size());
        assertEquals(3, s.x(0), 0);
        assertEquals(50, s.y(2), 0);
        synchronized (s.lock()) {
            assertEquals(1, s.indexAtOrAfter(3.5));
            assertEquals(0, s.indexAtOrAfter(-1));
            assertEquals(3, s.indexAtOrAfter(9));
        }
        long before = s.getChangeCount();
        s.append(new double[]{6, 7}, new double[]{60, 70});
        assertEquals(before + 1, s.getChangeCount());
        assertEquals(5, s.x(0), 0);

        Samples many = Samples.ring(100_000);
        int[] heard = {0};
        many.addListener(() -> heard[0]++);
        CountDownLatch done = new CountDownLatch(4);
        for (int t = 0; t < 4; t++) {
            new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    many.append(i, i);
                }
                done.countDown();
            }).start();
        }
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals("appends from four threads, none lost", 4000, many.size());
    }

    @Test(expected = IllegalStateException.class)
    public void aFixedSeriesTakesNoAppends() {
        Samples.of(new double[]{1}, new double[]{2}).append(2, 3);
    }

    @Test
    public void aSharedRangeCoversEveryPlotWhileAuto() {
        AxisRange r = new AxisRange();
        Object a = new Object();
        Object b = new Object();
        r.report(a, 0, 10);
        r.report(b, 5, 20);
        assertEquals(0, r.getMin(), 0);
        assertEquals(20, r.getMax(), 0);
        r.show(12, 3);
        assertFalse(r.isAuto());
        assertEquals(3, r.getMin(), 0);
        r.report(a, -5, 10);
        assertEquals("not while zoomed", 3, r.getMin(), 0);
        r.reset();
        assertEquals(-5, r.getMin(), 0);
        r.forget(a);
        assertEquals(5, r.getMin(), 0);
        r.setLocked(true);
        r.show(0, 1);
        assertTrue("locked: no zoom", r.isAuto());
        r.setLocked(false);
        r.minProperty().set(7);
        assertFalse("a value typed in turns auto off", r.isAuto());
    }
}
