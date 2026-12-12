package co.vimagox.ladrillo.search;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.field.Message;
import co.vimagox.ladrillo.field.Validators;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Shape;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * The look of {@link LadSearchField}, read back from the styles JavaFX resolved: Modena's text field at rest, the text
 * field's states, and the glyphs, on whatever JavaFX runs the tests.
 */
public class LadSearchFieldStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static ResolvedLook look(Node node) {
        return ResolvedLook.of(node);
    }

    private static Color fill(Node glyph) {
        Node shape = glyph instanceof Shape ? glyph : ((javafx.scene.Parent) glyph).getChildrenUnmodifiable().get(0);
        return (Color) ((Shape) shape).getFill();
    }

    private static final class States {
        final TextField plain = new TextField("max");
        final LadSearchField value = new LadSearchField("max");
        final LadSearchField empty = new LadSearchField();
        final LadSearchField invalid = new LadSearchField("max");
        final LadSearchField warning = new LadSearchField("max");
        final LadSearchField disabled = new LadSearchField("max");
        final VBox root = new VBox(plain, value, empty, invalid, warning, disabled);

        States(String... stylesheets) {
            invalid.validate("short", Validators.rule(v -> v.length() > 5, Message.error("Too short")));
            warning.validate("short", Validators.rule(v -> v.length() > 5, Message.warning("Short")));
            disabled.setDisable(true);
            Scene scene = new Scene(root, 300, 300);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
            root.layout();
        }
    }

    @Test
    public void atRestItLooksLikeModenasTextField() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("border", look(s.plain).border(), look(s.value).border());
            assertEquals("fill", look(s.plain).fill(), look(s.value).fill());
            assertEquals("height", s.plain.getHeight(), s.value.getHeight(), 0.01);
            assertTrue("room for the glyphs", s.value.getInsets().getLeft() > s.plain.getInsets().getLeft() + 10);
            assertTrue(s.value.getInsets().getRight() > s.plain.getInsets().getRight() + 10);
            return null;
        });
    }

    @Test
    public void theGlyphsArePalerThanTheText() throws Exception {
        fx(() -> {
            States s = new States();
            Color text = (Color) ((javafx.scene.text.Text) s.value.lookup(".text")).getFill();
            Color magnifier = fill(s.value.magnifier());
            Color cross = fill(s.value.clearButton());
            assertTrue("the magnifier " + magnifier + ", the text " + text, magnifier.getBrightness() > text.getBrightness());
            assertEquals("the same grey", magnifier, cross);
            assertTrue("drawn", magnifier.getOpacity() > 0);
            return null;
        });
    }

    @Test
    public void theTextFieldsStates() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("#C62828", look(s.invalid).border());
            assertEquals("#FCEDED", look(s.invalid).fill());
            assertEquals("#B26A00", look(s.warning).border());
            assertTrue(s.disabled.getOpacity() < 1);
            Map<String, ResolvedLook> looks = new LinkedHashMap<>();
            looks.put("value", look(s.value));
            looks.put("invalid", look(s.invalid));
            looks.put("warning", look(s.warning));
            ResolvedLook.assertLooksApart(looks);
            return null;
        });
    }

    @Test
    public void anAppRethemesItAsATextField() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-text-field { -lad-invalid: #123456; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("#123456", look(s.invalid).border());
            return null;
        });
    }
}
