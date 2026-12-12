package co.vimagox.ladrillo.display;

import javafx.scene.Node;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.junit.Test;

import static co.vimagox.ladrillo.display.Fx.*;
import static org.junit.Assert.*;

public class LadSteadyDigitsTest {

    /** Where the decimal point of the text is drawn, in the node. */
    private static double point(LadSteadyDigits d) {
        for (Node n : d.getChildrenUnmodifiable()) {
            if (".".equals(((Text) n).getText())) {
                return n.getLayoutX();
            }
        }
        throw new AssertionError("no point");
    }

    @Test
    public void theDigitsHoldStillAsTheValueChanges() throws Exception {
        fx(() -> {
            LadSteadyDigits d = new LadSteadyDigits("11.11");
            d.setWidestText("-000.00");
            VBox root = laidOut(300, d);
            double width = d.getWidth();
            double at = point(d);
            for (String v : new String[]{"88.88", "-47.10", "10.01", "0.00", "-99.99"}) {
                d.setText(v);
                again(root);
                assertEquals(v + ": the width stays", width, d.getWidth(), 0.01);
                assertEquals(v + ": the point stays", at, point(d), 0.51);
            }
            return null;
        });
    }

    @Test
    public void aWiderTextGrowsAndNoTextShowsADash() throws Exception {
        fx(() -> {
            LadSteadyDigits d = new LadSteadyDigits("1.5");
            d.setWidestText("0.0");
            laidOut(300, d);
            double narrow = d.prefWidth(-1);
            d.setText("12345.5");
            assertTrue(d.prefWidth(-1) > narrow);
            d.setText(null);
            assertEquals("—", d.shown());
            assertNull("a screen reader reads the text as it is", d.getAccessibleText());
            d.setText("-1.5");
            assertEquals("-1.5", d.getAccessibleText());
            return null;
        });
    }

    @Test
    public void allDigitsTakeTheSameSlot() throws Exception {
        fx(() -> {
            LadSteadyDigits ones = new LadSteadyDigits("111");
            LadSteadyDigits eights = new LadSteadyDigits("888");
            laidOut(300, ones, eights);
            assertEquals(eights.prefWidth(-1), ones.prefWidth(-1), 0.01);
            return null;
        });
    }
}
