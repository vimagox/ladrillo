package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * The look of each state of {@link LadComboBox}, read back from the styles JavaFX resolved on it: the border and the
 * fill, on whatever JavaFX runs the tests.
 */
public class LadComboBoxStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** The look JavaFX resolved for [node] in its scene. */
    private static ResolvedLook look(Node node) {
        return ResolvedLook.of(node);
    }

    /** Every state, and a plain ComboBox beside them; the styles applied as in a window. */
    private static final class States {
        final ComboBox<String> plain = new ComboBox<>(FXCollections.observableArrayList("Slow", "Normal", "Fast"));
        final LadComboBox<String> on = speeds("Normal");
        final LadComboBox<String> off = speeds(null);
        final LadComboBox<String> invalid = speeds("Turbo");
        final LadComboBox<String> warning = speeds("Fast");
        final LadComboBox<String> pending = speeds("Normal");
        final LadComboBox<String> disabled = speeds("Normal");
        final VBox root = new VBox(plain, on, off, invalid, warning, pending, disabled);

        States(String... stylesheets) {
            plain.setValue("Normal");
            warning.validate("fast", Validators.rule(v -> !"Fast".equals(v), Message.warning("Fast")));
            Submission<String> s = new Submission<>("Normal", v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(pending);
            pending.getSelectionModel().select("Slow");
            disabled.setDisable(true);
            Scene scene = new Scene(root);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
            root.layout();
            root.applyCss();
        }

        private static LadComboBox<String> speeds(String v) {
            return LadComboBox.of(v, "Slow", "Normal", "Fast");
        }
    }

    @Test
    public void atRestItLooksLikeModenasComboBox() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook plain = look(s.plain);
            for (LadComboBox<String> b : Arrays.asList(s.on, s.off)) {
                ResolvedLook look = look(b);
                assertEquals("border", plain.border(), look.border());
                assertEquals("fill", plain.fill(), look.fill());
            }
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            ResolvedLook invalid = look(new States().invalid);
            assertEquals("border", "#C62828", invalid.border());
            assertEquals("fill", "#FCEDED", invalid.fill());
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook warning = look(s.warning);
            assertEquals("border", "#B26A00", warning.border());
            assertEquals("fill", look(s.plain).fill(), warning.fill());
            return null;
        });
    }

    @Test
    public void aRequestOutIsFilledAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook pending = look(s.pending);
            assertEquals("fill", "#CDEAF5", pending.fill());
            assertNotEquals("border", look(s.plain).border(), pending.border());
            assertEquals(Cursor.WAIT, s.pending.getCursor());
            return null;
        });
    }

    @Test
    public void disabledIsFaded() throws Exception {
        fx(() -> {
            States s = new States();
            assertTrue("opacity " + s.disabled.getOpacity(), s.disabled.getOpacity() < 1);
            return null;
        });
    }

    @Test
    public void everyStateLooksApart() throws Exception {
        fx(() -> {
            States s = new States();
            Map<String, ResolvedLook> looks = new LinkedHashMap<>();
            looks.put("off", look(s.off));
            looks.put("invalid", look(s.invalid));
            looks.put("warning", look(s.warning));
            looks.put("pending", look(s.pending));
            ResolvedLook.assertLooksApart(looks);
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadComboBox.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            assertEquals("pending fill", "#EBD2E7", look(s.pending).fill());
            assertEquals("invalid border", "#C62828", look(s.invalid).border());
            return null;
        });
    }

    @Test
    public void anAppRethemesItWithARuleOnTheComboBox() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-combo-box { -lad-invalid: #123456; -lad-pending: #FAFAD2; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("invalid border", "#123456", look(s.invalid).border());
            assertEquals("pending fill", "#FAFAD2", look(s.pending).fill());
            return null;
        });
    }
}
