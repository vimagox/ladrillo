package co.vimagox.ladrillo.diagnostics;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.pane.LadStatusPill;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import static co.vimagox.ladrillo.diagnostics.Support.fx;
import static org.junit.Assert.*;

public class PulseWatchTest {

    private static final long MS = 1_000_000;

    @Test
    public void gapsLevelsTheLargestAndTheStalls() throws Exception {
        fx(() -> {
            PulseWatch w = new PulseWatch();
            w.frame(0);
            w.frame(16 * MS);
            assertEquals(16, w.getGap(), 0.01);
            assertEquals(PulseWatch.Level.OK, w.getLevel());
            w.frame(96 * MS);
            assertEquals(PulseWatch.Level.SLOW, w.getLevel());
            w.frame(596 * MS);
            assertEquals(PulseWatch.Level.STALLED, w.getLevel());
            assertEquals(1, w.getStallCount());
            w.frame(612 * MS);
            assertEquals(PulseWatch.Level.OK, w.getLevel());
            assertEquals("the largest stays", 500, w.getMaxGap(), 0.01);
            w.reset();
            assertEquals(0, w.getMaxGap(), 0);
            assertEquals(0, w.getStallCount());
            return null;
        });
    }

    @Test
    public void theWatchdogReportsAStallOnceWithTheUiThreadsStack() throws Exception {
        List<PulseWatch.Stall> stalls = new CopyOnWriteArrayList<>();
        PulseWatch w = fx(() -> {
            PulseWatch watch = new PulseWatch();
            watch.stallAfterProperty().set(100);
            watch.onStall(stalls::add);
            watch.start();
            return watch;
        });
        Thread.sleep(200);
        fx(() -> {
            Thread.sleep(500);
            return null;
        });
        Thread.sleep(200);
        fx(() -> {
            w.stop();
            return null;
        });
        assertEquals(1, stalls.size());
        assertTrue(stalls.get(0).getMillis() >= 100);
        assertTrue("the stack shows where the UI thread was", stalls.get(0).toString().contains("Thread.sleep"));
        assertFalse(w.isRunning());
    }

    @Test
    public void theMonitorShowsTheWatch() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            PulseWatch w = new PulseWatch();
            LadPulseMonitor m = new LadPulseMonitor(w);
            assertTrue("it takes no clicks", m.isMouseTransparent());
            assertEquals(LadStatusPill.Status.NEUTRAL, m.getStatus());
            w.frame(0);
            w.frame(80 * MS);
            assertEquals(LadStatusPill.Status.WARNING, m.getStatus());
            assertEquals("80 ms", m.getLabel());
            w.frame(400 * MS);
            assertEquals(LadStatusPill.Status.ERROR, m.getStatus());
            assertEquals("Largest gap 320 ms; 1 stalls", m.getDetails());
            LadPulseMonitor own = new LadPulseMonitor();
            Stage stage = new Stage();
            stage.setScene(new Scene(new HBox(own)));
            assertTrue("counting while in a scene", own.getWatch().isRunning());
            ((HBox) stage.getScene().getRoot()).getChildren().clear();
            assertFalse(own.getWatch().isRunning());
            Words.reset();
            return null;
        });
    }

    @Test
    public void theHeapMonitorReadsTheMemory() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            LadHeapMonitor m = new LadHeapMonitor();
            assertTrue(m.maxProperty().get() > 0);
            assertTrue(m.getLabel().matches("\\d+ of \\d+ MB"));
            m.setHighAt(0);
            assertEquals(LadStatusPill.Status.WARNING, m.getStatus());
            assertTrue(m.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("high")));
            m.setCollectOnClick(true);
            assertNotNull(m.getOnAction());
            Words.reset();
            return null;
        });
    }
}
