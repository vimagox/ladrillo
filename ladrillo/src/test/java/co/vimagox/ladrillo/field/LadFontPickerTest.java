package co.vimagox.ladrillo.field;

import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadFontPickerTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static void type(LadFontPicker p, String s) {
        for (char c : s.toCharArray()) {
            javafx.event.Event.fireEvent(p, new KeyEvent(KeyEvent.KEY_TYPED, String.valueOf(c), "", KeyCode.UNDEFINED,
                    false, false, false, false));
        }
    }

    @Test
    public void typedLettersPickTheFirstFamilyThatStartsWithThem() throws Exception {
        fx(() -> {
            assertEquals("Serif", LadFontPicker.find(Arrays.asList("Monospaced", "SansSerif", "Serif"), "se"));
            assertNull(LadFontPicker.find(Arrays.asList("Monospaced"), "x"));
            LadFontPicker p = new LadFontPicker(FXCollections.observableArrayList("Monospaced", "SansSerif", "Serif",
                    "System"));
            new Scene(new VBox(p));
            type(p, "s");
            assertEquals("SansSerif", p.getValue());
            type(p, "e");
            assertEquals("Serif", p.getValue());
            type(p, "q");
            assertEquals("no match keeps the value", "Serif", p.getValue());
            Thread.sleep(1100);
            type(p, "m");
            assertEquals("a pause starts again", "Monospaced", p.getValue());
            return null;
        });
    }

    @Test
    public void allFamiliesByDefaultEachWithASampleInItsFace() throws Exception {
        fx(() -> {
            LadFontPicker p = new LadFontPicker();
            assertEquals(co.vimagox.ladrillo.Fonts.families(), p.getItems());
            String family = Font.getDefault().getFamily();
            p.setValue(family);
            VBox root = new VBox(p);
            new Scene(root);
            root.applyCss();
            root.layout();
            Label sample = (Label) p.lookup(".sample");
            assertNotNull(sample);
            assertEquals("Aa Bb Cc 123", sample.getText());
            assertEquals(family, sample.getFont().getFamily());
            assertEquals(family, ((Label) p.lookup(".family")).getText());
            assertTrue(p.getStyleClass().contains("lad-combo-box"));
            assertTrue(p.isValid());
            return null;
        });
    }
}
