package co.vimagox.ladrillo.display;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.field.LadTextField;
import javafx.css.PseudoClass;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Test;

import java.util.Locale;

import static co.vimagox.ladrillo.display.Fx.*;
import static org.junit.Assert.*;

public class LadReadoutTest {

    @After
    public void words() {
        Words.reset();
    }

    private static boolean has(LadReadout<?> r, String pseudoClass) {
        return r.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    @Test
    public void unknownUntilAValueThenFresh() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            LadReadout<Double> r = LadReadout.forDecimal("0.00", "kg");
            r.setLabel("Weight");
            assertEquals(LadReadout.Freshness.UNKNOWN, r.getFreshness());
            assertTrue(has(r, "unknown"));
            assertEquals("Weight: not read yet", r.getAccessibleText());
            r.setValue(2.5);
            assertEquals(LadReadout.Freshness.FRESH, r.getFreshness());
            assertFalse(has(r, "unknown"));
            assertEquals("2.50 kg", r.getShownText());
            assertEquals("Weight: 2.50 kg", r.getAccessibleText());
            r.setFreshness(LadReadout.Freshness.READING);
            assertTrue(has(r, "reading"));
            assertEquals("the last value still shows", "2.50 kg", r.getShownText());
            assertEquals("Weight: 2.50 kg, reading", r.getAccessibleText());
            r.setFreshness(LadReadout.Freshness.FAILED);
            assertTrue(has(r, "failed"));
            assertEquals("Weight: 2.50 kg, could not be read", r.getAccessibleText());
            r.setValue(2.5);
            assertEquals("read again, the same value: fresh", LadReadout.Freshness.FRESH, r.getFreshness());
            return null;
        });
    }

    @Test
    public void staleAfterAWhile() throws Exception {
        LadReadout<Integer> r = fx(() -> {
            LadReadout<Integer> x = LadReadout.forInteger("");
            x.setStaleAfter(Duration.millis(150));
            x.setValue(3);
            return x;
        });
        assertEquals(LadReadout.Freshness.FRESH, fx(r::getFreshness));
        Thread.sleep(500);
        assertEquals(LadReadout.Freshness.STALE, fx(r::getFreshness));
        assertTrue(fx(() -> has(r, "stale")));
        fx(() -> {
            r.setValue(4);
            return null;
        });
        assertEquals(LadReadout.Freshness.FRESH, fx(r::getFreshness));
    }

    @Test
    public void linesUpWithAFieldBesideIt() throws Exception {
        fx(() -> {
            LadReadout<Double> r = LadReadout.forDecimal("0.00", "kg");
            r.setValue(2.5);
            LadTextField<Double> f = LadTextField.forDecimal("0.00", "kg");
            f.setValue(2.5);
            javafx.scene.layout.HBox row = new javafx.scene.layout.HBox(8, f, r);
            row.setAlignment(javafx.geometry.Pos.BASELINE_LEFT);
            laidOut(400, row);
            again(row);
            assertEquals("as tall as a field", f.getHeight(), r.getHeight(), 0.5);
            assertEquals("on its baseline", f.getLayoutY() + f.getBaselineOffset(), r.getLayoutY() + r.getBaselineOffset(), 0.5);
            assertEquals("the unit after the digits", "kg", r.unitNode().getText());
            assertTrue(r.unitNode().getLayoutX() > r.digits().getLayoutX());
            return null;
        });
    }

    @Test
    public void copiesTheTextAsShown() throws Exception {
        fx(() -> {
            LadReadout<Double> r = LadReadout.forDecimal("0.0", "kg");
            r.setValue(12.25);
            r.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C,
                    false, !isMac(), false, isMac()));
            assertEquals("12.2 kg", Clipboard.getSystemClipboard().getString());
            assertTrue("it can be focused, to copy from the keyboard", r.isFocusTraversable());
            return null;
        });
    }

    private static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }

    @Test
    public void inSpanish() throws Exception {
        fx(() -> {
            Words.setLocale(new Locale("es"));
            LadReadout<Integer> r = LadReadout.forInteger("");
            r.setLabel("Copias");
            assertEquals("Copias: sin leer", r.getAccessibleText());
            return null;
        });
    }
}
