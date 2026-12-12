package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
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
 * The look of each state of {@link LadCheckBox}, read back from the styles JavaFX resolved on its box: the border and the
 * fill, on whatever JavaFX runs the tests.
 */
public class LadCheckBoxStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** The look JavaFX resolved for [b]'s box in its scene. */
    private static ResolvedLook look(CheckBox b) {
        return ResolvedLook.read(b).part(".box").look();
    }

    /** Every state, and a plain CheckBox beside them; the styles applied as in a window. */
    private static final class States {
        final CheckBox plain = new CheckBox("Plain");
        final LadCheckBox<Integer> on = flag(1);
        final LadCheckBox<Integer> off = flag(0);
        final LadCheckBox<Integer> invalid = flag(2);
        final LadCheckBox<Integer> warning = flag(1);
        final LadCheckBox<Integer> pending = flag(0);
        final LadCheckBox<Integer> disabled = flag(0);
        final VBox root = new VBox(plain, on, off, invalid, warning, pending, disabled);

        States(String... stylesheets) {
            warning.validate("on", Validators.rule(v -> v == null || v == 0, Message.warning("On")));
            Submission<Integer> s = new Submission<>(0, v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(pending);
            pending.fire();
            disabled.setDisable(true);
            Scene scene = new Scene(root);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
            root.layout();
            root.applyCss();
        }

        private static LadCheckBox<Integer> flag(Integer v) {
            LadCheckBox<Integer> b = new LadCheckBox<>(1, 0, v);
            b.setText("Enabled");
            return b;
        }
    }

    @Test
    public void atRestItLooksLikeModenasCheckBox() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook plain = look(s.plain);
            for (LadCheckBox<Integer> b : Arrays.asList(s.on, s.off)) {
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
            States s = new States(LadCheckBox.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            assertEquals("pending fill", "#EBD2E7", look(s.pending).fill());
            assertEquals("invalid border", "#C62828", look(s.invalid).border());
            return null;
        });
    }

    @Test
    public void anAppRethemesItWithARuleOnTheCheckBox() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-check-box { -lad-invalid: #123456; -lad-pending: #FAFAD2; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("invalid border", "#123456", look(s.invalid).border());
            assertEquals("pending fill", "#FAFAD2", look(s.pending).fill());
            return null;
        });
    }
}
