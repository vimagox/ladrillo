package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.Background;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.util.Duration;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

    /** A box's two colours: its border and its fill, as Modena's check box draws them (highlight, border, inner, body). */
    private static final class Look {
        final Color border;
        final Color fill;

        Look(CheckBox b) {
            Region box = (Region) b.lookup(".box");
            assertNotNull("no box: the skin was not made", box);
            Background bg = box.getBackground();
            assertNotNull("no background resolved", bg);
            assertTrue("fewer fills than Modena's check box: " + bg.getFills().size(), bg.getFills().size() >= 3);
            border = last(bg.getFills().get(1).getFill());
            fill = last(bg.getFills().get(bg.getFills().size() - 1).getFill());
        }

        private static Color last(Paint p) {
            if (p instanceof Color) {
                return (Color) p;
            }
            if (p instanceof LinearGradient) {
                List<javafx.scene.paint.Stop> stops = ((LinearGradient) p).getStops();
                return stops.get(stops.size() - 1).getColor();
            }
            throw new AssertionError("unexpected fill " + p);
        }

        String key() {
            return hex(border) + "/" + hex(fill);
        }
    }

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }

    private static void assertColor(String what, String expected, Color actual) {
        assertEquals(what, expected.toUpperCase(), hex(actual));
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
            Look plain = new Look(s.plain);
            for (LadCheckBox<Integer> b : Arrays.asList(s.on, s.off)) {
                Look look = new Look(b);
                assertColor("border", hex(plain.border), look.border);
                assertColor("fill", hex(plain.fill), look.fill);
            }
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            Look invalid = new Look(new States().invalid);
            assertColor("border", "#C62828", invalid.border);
            assertColor("fill", "#FCEDED", invalid.fill);
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            Look warning = new Look(s.warning);
            assertColor("border", "#B26A00", warning.border);
            assertColor("fill", hex(new Look(s.plain).fill), warning.fill);
            return null;
        });
    }

    @Test
    public void aRequestOutIsFilledAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            Look pending = new Look(s.pending);
            assertColor("fill", "#CDEAF5", pending.fill);
            assertNotEquals("border", hex(new Look(s.plain).border), hex(pending.border));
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
            List<LadCheckBox<Integer>> boxes = Arrays.asList(s.off, s.invalid, s.warning, s.pending);
            Set<String> looks = new HashSet<>();
            for (LadCheckBox<Integer> b : boxes) {
                looks.add(new Look(b).key());
            }
            assertEquals("two states look the same: " + looks, boxes.size(), looks.size());
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadCheckBox.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            assertColor("pending fill", "#EBD2E7", new Look(s.pending).fill);
            assertColor("invalid border", "#C62828", new Look(s.invalid).border);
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
            assertColor("invalid border", "#123456", new Look(s.invalid).border);
            assertColor("pending fill", "#FAFAD2", new Look(s.pending).fill);
            return null;
        });
    }
}
