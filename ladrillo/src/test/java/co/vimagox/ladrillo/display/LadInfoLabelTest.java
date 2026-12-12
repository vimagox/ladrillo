package co.vimagox.ladrillo.display;

import javafx.scene.layout.VBox;
import org.junit.Test;

import static co.vimagox.ladrillo.display.Fx.*;
import static org.junit.Assert.*;

public class LadInfoLabelTest {

    private static final String LONG = "Where the copies of every file are kept, one folder per day, for thirty days";

    @Test
    public void cutWithATooltipAndAGlyphOnlyWhenItDoesNotFit() throws Exception {
        fx(() -> {
            LadInfoLabel l = new LadInfoLabel(LONG);
            l.setMaxWidth(120);
            VBox root = laidOut(400, l);
            again(root);
            assertTrue(l.isCut());
            assertTrue(l.hasTip());
            assertEquals(LONG, l.tip().getText());
            assertTrue(l.glyph().isVisible());
            assertTrue("the glyph at the right edge", l.glyph().getBoundsInParent().getMaxX() <= l.getWidth() + 0.5);
            l.setMaxWidth(Double.MAX_VALUE);
            l.setText("Short");
            again(root);
            assertFalse(l.isCut());
            assertFalse(l.hasTip());
            assertFalse(l.glyph().isVisible());
            return null;
        });
    }

    @Test
    public void detailsAreTheTooltipsAndAlwaysShow() throws Exception {
        fx(() -> {
            LadInfoLabel l = new LadInfoLabel("Backups");
            l.setDetails(LONG);
            VBox root = laidOut(400, l);
            again(root);
            assertFalse(l.isCut());
            assertTrue(l.hasTip());
            assertEquals(LONG, l.tip().getText());
            assertEquals(LONG, l.getAccessibleHelp());
            assertEquals("Backups", l.getAccessibleText());
            l.setDetails(null);
            l.setTooltipWhen(LadInfoLabel.TooltipWhen.ALWAYS);
            assertTrue(l.hasTip());
            return null;
        });
    }

    @Test
    public void oneLineTallEvenEmptyAndNeverWidensItsColumn() throws Exception {
        fx(() -> {
            LadInfoLabel empty = new LadInfoLabel("");
            LadInfoLabel full = new LadInfoLabel(LONG);
            VBox root = laidOut(400, empty, full);
            again(root);
            assertEquals(full.getHeight(), empty.getHeight(), 0.5);
            assertEquals(0, full.minWidth(-1), 0);
            assertFalse(full.isWrapText());
            assertFalse(empty.hasTip());
            assertFalse(empty.glyph().isVisible());
            return null;
        });
    }
}
