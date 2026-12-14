package co.vimagox.ladrillo.display;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * The steady digits on their own, read from what JavaFX resolved: the colour and font of a label beside them, light or dark,
 * and an app's own; with that font every digit takes one slot. (In a read-out, the read-out colours them: DisplayStyleTest.)
 */
public class LadSteadyDigitsStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static final class Shown {
        final LadSteadyDigits digits = new LadSteadyDigits("21.43");
        final Label label = new Label("Oven");
        final VBox root = new VBox(label, digits);

        Shown(String style) {
            root.setStyle(style);
            new Scene(root, 300, 200);
            root.applyCss();
            root.layout();
        }

        Color text() {
            return (Color) digits.getTextFill();
        }
    }

    @Test
    public void aLabelsColourAndFont() throws Exception {
        fx(() -> {
            Shown s = new Shown("-fx-font-size: 20;");
            assertEquals("the colour of a label beside them", s.label.getTextFill(), s.digits.getTextFill());
            assertEquals("the font's size from the window", 20, s.digits.getFont().getSize(), 0.01);
            assertEquals("the label's family", s.label.getFont().getFamily(), s.digits.getFont().getFamily());
            return null;
        });
    }

    @Test
    public void darkGivesLightDigits() throws Exception {
        fx(() -> {
            Shown s = new Shown("-fx-base: #2b2b2b; -fx-background: #1f1f1f;");
            assertEquals("the colour of a label beside them", s.label.getTextFill(), s.digits.getTextFill());
            assertTrue("light on dark: " + ResolvedLook.hex(s.text()), s.text().getBrightness() > 0.8);
            return null;
        });
    }

    @Test
    public void anAppsOwnColourAndFont() throws Exception {
        fx(() -> {
            Shown s = new Shown("");
            File css = File.createTempFile("digits", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".steady-digits { -fx-text-fill: #2E7D32; -fx-font: 18px \"Monospaced\"; }\n"
                    .getBytes(StandardCharsets.UTF_8));
            s.root.getScene().getStylesheets().add(css.toURI().toString());
            s.root.applyCss();
            assertEquals("#2E7D32", ResolvedLook.hex(s.text()));
            assertEquals(18, s.digits.getFont().getSize(), 0.01);
            return null;
        });
    }

    @Test
    public void withTheResolvedFontEveryDigitTakesOneSlot() throws Exception {
        fx(() -> {
            LadSteadyDigits ones = new LadSteadyDigits("111.11");
            LadSteadyDigits eights = new LadSteadyDigits("888.88");
            VBox root = new VBox(ones, eights);
            root.setStyle("-fx-font-size: 23;");
            new Scene(root, 300, 200);
            root.applyCss();
            root.layout();
            assertEquals(Font.getDefault().getFamily(), ones.getFont().getFamily());
            assertEquals("narrow and wide digits, one width", eights.prefWidth(-1), ones.prefWidth(-1), 0.5);
            return null;
        });
    }
}
