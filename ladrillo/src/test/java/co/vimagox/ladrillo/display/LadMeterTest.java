package co.vimagox.ladrillo.display;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.css.PseudoClass;
import javafx.scene.layout.VBox;
import org.junit.After;
import org.junit.Test;

import java.util.List;
import java.util.Locale;

import static co.vimagox.ladrillo.display.Fx.*;
import static org.junit.Assert.*;

public class LadMeterTest {

    @After
    public void reset() throws Exception {
        fx(() -> {
            Words.reset();
            Motion.setEnabled(true);
            return null;
        });
    }

    private static boolean has(LadMeter m, String pc) {
        return m.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pc));
    }

    @Test
    public void zonesFromMarks() {
        assertEquals("[CRITICAL[0.0, 10.0], WARNING[10.0, 20.0], GOOD[20.0, 80.0], WARNING[80.0, 90.0], CRITICAL[90.0, 100.0]]",
                Zone.fromMarks(0, 100, 10, 20, 80, 90).toString());
        assertEquals("only a high mark", "[GOOD[0.0, 80.0], CRITICAL[80.0, 100.0]]",
                Zone.fromMarks(0, 100, Double.NaN, Double.NaN, Double.NaN, 80).toString());
        assertEquals("a mark outside the range is left out", "[GOOD[0.0, 100.0]]",
                Zone.fromMarks(0, 100, -5, Double.NaN, Double.NaN, 140).toString());
    }

    @Test
    public void theZoneTheValueIsInAndWhatIsSaid() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            Motion.setEnabled(false);
            List<Zone> zones = Zone.fromMarks(0, 100, Double.NaN, Double.NaN, 75, 90);
            LadMeter disk = new LadMeter(0, 100, zones);
            disk.setLabel("Disk");
            assertTrue("no value: no tick, not a zero", has(disk, "no-value"));
            assertNull(disk.getKind());
            assertEquals("Disk: no value, range 0 to 100", disk.getAccessibleText());
            disk.setValue(40);
            assertEquals(Zone.Kind.GOOD, disk.getKind());
            assertTrue(has(disk, "good"));
            disk.setValue(82.5);
            assertEquals(Zone.Kind.WARNING, disk.getKind());
            assertFalse("one kind at a time", has(disk, "good"));
            assertEquals("Disk: 82.5, near the limit, range 0 to 100", disk.getAccessibleText());
            disk.setValue(130);
            assertEquals(Zone.Kind.CRITICAL, disk.getKind());
            assertTrue(has(disk, "off-scale"));
            assertEquals("Disk: 130, above the range, past the limit, range 0 to 100", disk.getAccessibleText());
            Words.setLocale(new Locale("es"));
            disk.setValue(50);
            assertEquals("Disk: 50, bien, rango de 0 a 100", disk.getAccessibleText());
            return null;
        });
    }

    @Test
    public void theTickAndTheArrowPastTheRange() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            LadMeter m = new LadMeter(0, 100, Zone.fromMarks(0, 100, Double.NaN, Double.NaN, 75, 90));
            m.setPrefWidth(240);
            VBox root = laidOut(400, m);
            assertFalse(m.tick().isVisible());
            m.setValue(50);
            root.layout();
            assertTrue(m.tick().isVisible());
            double middle = m.tick().getLayoutX();
            assertEquals("in the middle", m.getWidth() / 2, middle + 1, 3);
            assertFalse(m.arrow().isVisible());
            m.setValue(250);
            root.layout();
            assertTrue("past the range: an arrow", m.arrow().isVisible());
            assertTrue("the tick at the end", m.tick().getLayoutX() > m.getWidth() * 0.85);
            assertTrue(m.arrow().getLayoutX() > m.tick().getLayoutX());
            assertFalse("takes no focus", m.isFocusTraversable());
            return null;
        });
    }
}
