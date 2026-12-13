package co.vimagox.ladrillo.diagnostics;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.Arrays;

import static co.vimagox.ladrillo.diagnostics.Support.fx;
import static org.junit.Assert.*;

public class DiagnosticsTest {

    private static final long MS = 1_000_000;

    @Test
    public void theReportSaysWhereTheAppRanAndNothingAboutThePerson() throws Exception {
        fx(() -> {
            PulseWatch w = new PulseWatch();
            w.frame(0);
            w.frame(300 * MS);
            DiagnosticReport r = DiagnosticReport.collect().add(w).add("Kitchen", "Recipes: 12\nOven: on");
            assertTrue(r.getSections().containsAll(Arrays.asList("Java", "JavaFX", "System", "Memory", "Screens",
                    "Pulse", "Kitchen")));
            assertEquals(Arrays.asList("Recipes: 12", "Oven: on"), r.getLines("Kitchen"));
            assertTrue(r.getLines("Pulse").get(0).contains("largest 300 ms, 1 stalls"));
            assertFalse(r.getLines("Screens").isEmpty());
            String text = r.toString();
            assertTrue(text.contains(System.getProperty("java.version")));
            assertFalse(text.contains(System.getProperty("user.name")));
            assertFalse(text.contains(System.getProperty("user.home")));
            return null;
        });
    }

    @Test
    public void theCensusCountsEachWindowsNodes() throws Exception {
        fx(() -> {
            assertEquals("a label with no skin yet", 1, SceneCensus.countNodes(new Label("x")));
            VBox root = new VBox(new VBox(new VBox()), new VBox());
            assertEquals(4, SceneCensus.countNodes(root));
            Stage s = new Stage();
            s.setTitle("Pantry");
            s.setScene(new Scene(new VBox(new VBox(), new VBox())));
            SceneCensus c = SceneCensus.of(Arrays.asList(s));
            assertEquals(1, c.getEntries().size());
            assertEquals("Pantry", c.getEntries().get(0).getName());
            assertEquals(3, c.getNodeCount());
            assertFalse(c.getEntries().get(0).isShowing());
            SceneCensus all = SceneCensus.take();
            boolean nine = hasGetWindows();
            assertEquals(nine, all.isComplete());
            if (nine) {
                s.show();
                assertTrue(SceneCensus.take().getEntries().stream().anyMatch(e -> e.getName().equals("Pantry")));
                s.hide();
            }
            return null;
        });
    }

    private static boolean hasGetWindows() {
        try {
            javafx.stage.Window.class.getMethod("getWindows");
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    @Test
    public void thePulseKeepsTheLargestGapOfEachSecond() throws Exception {
        fx(() -> {
            PulseWatch w = new PulseWatch();
            long t = 0;
            w.frame(t);
            for (int i = 0; i < 70; i++) {
                t += 16 * MS;
                w.frame(t);
            }
            t += 400 * MS;
            w.frame(t);
            for (int i = 0; i < 70; i++) {
                t += 16 * MS;
                w.frame(t);
            }
            assertEquals(2, w.getHistory().size());
            assertEquals(16, w.getHistory().get(0).doubleValue(), 0.01);
            assertEquals(400, w.getHistory().get(1).doubleValue(), 0.01);
            for (int i = 0; i < 90 * 63; i++) {
                t += 16 * MS;
                w.frame(t);
            }
            assertEquals(PulseWatch.HISTORY, w.getHistory().size());
            w.reset();
            assertTrue(w.getHistory().isEmpty());
            try {
                w.getHistory().add(1);
                fail("read only");
            } catch (UnsupportedOperationException expected) {
                // the watch's own
            }
            return null;
        });
    }

    @Test
    public void theHeapMonitorCountsCollectionsAndKeepsItsReadings() throws Exception {
        fx(() -> {
            LadHeapMonitor m = new LadHeapMonitor();
            int before = m.getHistory().size();
            System.gc();
            m.refresh();
            assertEquals(before + 1, m.getHistory().size());
            assertTrue("a collection was asked for", m.collectionsProperty().get() >= 1);
            assertTrue(m.getDetails().contains("collections"));
            for (int i = 0; i < 70; i++) {
                m.refresh();
            }
            assertEquals(LadHeapMonitor.HISTORY, m.getHistory().size());
            new Scene(new VBox(m, new Button()));
            return null;
        });
    }
}
