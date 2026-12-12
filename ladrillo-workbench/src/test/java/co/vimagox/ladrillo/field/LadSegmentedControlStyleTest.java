package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ToggleButton;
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
 * The look of each state of {@link LadSegmentedControl}, read back from the styles JavaFX resolved on its segments: the
 * border and the fill of a chosen segment and of one that is not, on whatever JavaFX runs the tests.
 */
public class LadSegmentedControlStyleTest {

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

    /** The first segment: never the chosen one in these states. */
    private static ResolvedLook other(LadSegmentedControl<?> c) {
        return look(c.segments().get(0));
    }

    /** The chosen segment (the clicked one while pending). */
    private static ResolvedLook chosen(LadSegmentedControl<?> c) {
        for (ToggleButton s : c.segments()) {
            if (s.isSelected()) {
                return look(s);
            }
        }
        throw new AssertionError("no segment is chosen");
    }

    /** Every state, and a plain ToggleButton, chosen and not, beside them; the styles applied as in a window. */
    private static final class States {
        final ToggleButton plain = new ToggleButton("Plain");
        final ToggleButton plainChosen = new ToggleButton("Plain");
        final LadSegmentedControl<String> on = ranges("Mid");
        final LadSegmentedControl<String> off = ranges(null);
        final LadSegmentedControl<String> invalid = ranges("Max");
        final LadSegmentedControl<String> invalidChosen = ranges("Mid");
        final LadSegmentedControl<String> warning = ranges("High");
        final LadSegmentedControl<String> pending = ranges("Mid");
        final LadSegmentedControl<String> disabled = ranges("Mid");
        final VBox root = new VBox(plain, plainChosen, on, off, invalid, invalidChosen, warning, pending, disabled);

        States(String... stylesheets) {
            plainChosen.setSelected(true);
            invalidChosen.validate("not mid", Validators.rule(v -> !"Mid".equals(v), Message.error("Mid")));
            warning.validate("high", Validators.rule(v -> !"High".equals(v), Message.warning("High")));
            Submission<String> s = new Submission<>("Mid", v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(pending);
            pending.segments().get(2).fire();
            disabled.setDisable(true);
            Scene scene = new Scene(root);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
            root.layout();
            root.applyCss();
        }

        private static LadSegmentedControl<String> ranges(String v) {
            return LadSegmentedControl.of(v, "Low", "Mid", "High");
        }
    }

    @Test
    public void atRestItLooksLikeModenasToggleButtons() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook plain = look(s.plain);
            for (LadSegmentedControl<String> c : Arrays.asList(s.on, s.off)) {
                assertEquals("border", plain.border(), other(c).border());
                assertEquals("fill", plain.fill(), other(c).fill());
            }
            ResolvedLook plainChosen = look(s.plainChosen);
            assertEquals("chosen border", plainChosen.border(), chosen(s.on).border());
            assertEquals("chosen fill", plainChosen.fill(), chosen(s.on).fill());
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("border", "#C62828", other(s.invalid).border());
            assertEquals("fill", "#FCEDED", other(s.invalid).fill());
            assertEquals("the chosen segment's border", "#C62828", chosen(s.invalidChosen).border());
            assertEquals("the chosen segment stays chosen", chosen(s.on).fill(), chosen(s.invalidChosen).fill());
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("border", "#B26A00", other(s.warning).border());
            assertEquals("fill", look(s.plain).fill(), other(s.warning).fill());
            assertEquals("the chosen segment's border", "#B26A00", chosen(s.warning).border());
            return null;
        });
    }

    @Test
    public void aRequestOutFillsTheClickedSegmentAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("fill", "#CDEAF5", chosen(s.pending).fill());
            assertNotEquals("border", look(s.plain).border(), other(s.pending).border());
            assertEquals(Cursor.WAIT, s.pending.getCursor());
            return null;
        });
    }

    @Test
    public void disabledIsFaded() throws Exception {
        fx(() -> {
            States s = new States();
            assertTrue("opacity " + other(s.disabled).opacity(), other(s.disabled).opacity() < 1);
            return null;
        });
    }

    @Test
    public void everyStateLooksApart() throws Exception {
        fx(() -> {
            States s = new States();
            Map<String, ResolvedLook> looks = new LinkedHashMap<>();
            looks.put("value", other(s.on));
            looks.put("invalid", other(s.invalid));
            looks.put("warning", other(s.warning));
            looks.put("pending", other(s.pending));
            ResolvedLook.assertLooksApart(looks);
            Map<String, ResolvedLook> chosenLooks = new LinkedHashMap<>();
            chosenLooks.put("value", chosen(s.on));
            chosenLooks.put("invalid", chosen(s.invalidChosen));
            chosenLooks.put("warning", chosen(s.warning));
            chosenLooks.put("pending", chosen(s.pending));
            ResolvedLook.assertLooksApart(chosenLooks);
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadSegmentedControl.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            assertEquals("pending fill", "#EBD2E7", chosen(s.pending).fill());
            assertEquals("invalid border", "#C62828", other(s.invalid).border());
            return null;
        });
    }

    @Test
    public void anAppRethemesItWithARuleOnTheRow() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-segmented-control { -lad-invalid: #123456; -lad-pending: #FAFAD2; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("invalid border", "#123456", other(s.invalid).border());
            assertEquals("pending fill", "#FAFAD2", chosen(s.pending).fill());
            return null;
        });
    }
}
