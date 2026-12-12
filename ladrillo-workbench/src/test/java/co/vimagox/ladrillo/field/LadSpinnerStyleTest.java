package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Spinner;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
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
 * The look of each state of {@link LadSpinner}, read back from the styles JavaFX resolved on the spinner, its editor and its
 * arrows, beside a plain {@code Spinner}, on whatever JavaFX runs the tests.
 */
public class LadSpinnerStyleTest {

    private static final String MODENA_ACCENT = "#0096C9";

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

    private static ResolvedLook editor(LadSpinner<?> s) {
        return look(s.getEditor());
    }

    /** Every state, and a plain Spinner beside them; the styles applied as in a window. */
    private static final class States {
        final Spinner<Integer> plain = new Spinner<>(0, 10, 3);
        final LadSpinner<Integer> value = count();
        final LadSpinner<Integer> edited = count();
        final LadSpinner<Integer> invalid = count();
        final LadSpinner<Integer> warning = count();
        final LadSpinner<Integer> pending = count();
        final LadSpinner<Integer> readOnly = count();
        final LadSpinner<Integer> disabled = count();
        final VBox root = new VBox(plain, value, edited, invalid, warning, pending, readOnly, disabled);

        States(String... stylesheets) {
            plain.setEditable(true);
            edited.getEditor().setText("7");
            invalid.setValue(42);
            warning.validate("high", Validators.rule(v -> v < 3, Message.warning("3 or more")));
            Submission<Integer> s = new Submission<>(3, v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(pending);
            readOnly.setEditable(false);
            disabled.setDisable(true);
            Scene scene = new Scene(root);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
            root.layout();
            pending.getEditor().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.UP, false, false, false, false));
            root.applyCss();
        }

        private static LadSpinner<Integer> count() {
            LadSpinner<Integer> s = LadSpinner.forInteger(0, 10);
            s.setValue(3);
            return s;
        }
    }

    @Test
    public void atRestItLooksLikeModenasSpinner() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("border", look(s.plain).border(), look(s.value).border());
            assertEquals("fill", look(s.plain).fill(), look(s.value).fill());
            assertEquals("editor border", look(s.plain.getEditor()).border(), editor(s.value).border());
            assertEquals("editor fill", look(s.plain.getEditor()).fill(), editor(s.value).fill());
            assertEquals("editor fills", String.valueOf(look(s.plain.getEditor()).fills()), String.valueOf(editor(s.value).fills()));
            for (String arrow : new String[]{".increment-arrow-button", ".decrement-arrow-button", ".increment-arrow", ".decrement-arrow"}) {
                assertEquals(arrow, String.valueOf(look(s.plain.lookup(arrow)).fills()), String.valueOf(look(s.value.lookup(arrow)).fills()));
            }
            assertEquals("height", s.plain.getHeight(), s.value.getHeight(), 0.01);
            for (String arrow : new String[]{".increment-arrow", ".decrement-arrow"}) {
                assertEquals(arrow + " turned", s.plain.lookup(arrow).getRotate(), s.value.lookup(arrow).getRotate(), 0.01);
            }
            return null;
        });
    }

    @Test
    public void bothArrowLayoutsAreModenas() throws Exception {
        fx(() -> {
            for (boolean sideBySide : new boolean[]{false, true}) {
                Spinner<Integer> plain = new Spinner<>(0, 10, 3);
                plain.setEditable(true);
                LadSpinner<Integer> lad = LadSpinner.forInteger(0, 10);
                lad.setValue(3);
                if (sideBySide) {
                    plain.getStyleClass().add("arrows-on-right-horizontal");
                    lad.setArrows(LadSpinner.Arrows.SIDE_BY_SIDE);
                }
                VBox root = new VBox(plain, lad);
                new Scene(root, 300, 200);
                root.applyCss();
                root.layout();
                String layout = sideBySide ? "side by side: " : "stacked: ";
                assertEquals(layout + "width", plain.getWidth(), lad.getWidth(), 0.01);
                assertEquals(layout + "height", plain.getHeight(), lad.getHeight(), 0.01);
                for (String arrow : new String[]{".increment-arrow-button", ".decrement-arrow-button"}) {
                    Node p = plain.lookup(arrow);
                    Node l = lad.lookup(arrow);
                    assertEquals(layout + arrow + " x", p.getLayoutX(), l.getLayoutX(), 0.01);
                    assertEquals(layout + arrow + " y", p.getLayoutY(), l.getLayoutY(), 0.01);
                    assertEquals(layout + arrow + " width", p.getLayoutBounds().getWidth(), l.getLayoutBounds().getWidth(), 0.01);
                    assertEquals(layout + arrow + " height", p.getLayoutBounds().getHeight(), l.getLayoutBounds().getHeight(), 0.01);
                    assertEquals(layout + arrow, String.valueOf(look(p).fills()), String.valueOf(look(l).fills()));
                }
                assertEquals(layout + "the style class", sideBySide, lad.getStyleClass().contains("arrows-on-right-horizontal"));
            }
            return null;
        });
    }

    @Test
    public void anEditHasTheAccentBorderAndAFaintTint() throws Exception {
        fx(() -> {
            States s = new States();
            for (ResolvedLook l : new ResolvedLook[]{look(s.edited), editor(s.edited)}) {
                assertEquals("border", MODENA_ACCENT, l.border());
                assertEquals("fill", "#EEF7FB", l.fill());
            }
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            States s = new States();
            for (ResolvedLook l : new ResolvedLook[]{look(s.invalid), editor(s.invalid)}) {
                assertEquals("border", "#C62828", l.border());
                assertEquals("fill", "#FCEDED", l.fill());
            }
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("border", "#B26A00", look(s.warning).border());
            assertEquals("editor border", "#B26A00", editor(s.warning).border());
            assertEquals("fill", look(s.plain.getEditor()).fill(), editor(s.warning).fill());
            return null;
        });
    }

    @Test
    public void aRequestOutIsFilledAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            assertEquals("fill", "#CDEAF5", editor(s.pending).fill());
            assertNotEquals("border", look(s.plain).border(), look(s.pending).border());
            assertEquals(Cursor.WAIT, s.pending.getCursor());
            assertEquals("over the text too", Cursor.WAIT, s.pending.getEditor().getCursor());
            return null;
        });
    }

    @Test
    public void readOnlyIsDrawnOnTheBackgroundAndDisabledIsFaded() throws Exception {
        fx(() -> {
            States s = new States();
            assertNotEquals("fill", editor(s.value).fill(), editor(s.readOnly).fill());
            assertTrue("opacity " + s.disabled.getOpacity(), s.disabled.getOpacity() < 1);
            assertTrue("the arrows of a read-only spinner are faded",
                    look(s.readOnly.lookup(".increment-arrow-button")).opacity() < 1);
            return null;
        });
    }

    @Test
    public void everyStateLooksApart() throws Exception {
        fx(() -> {
            States s = new States();
            Map<String, ResolvedLook> looks = new LinkedHashMap<>();
            looks.put("value", editor(s.value));
            looks.put("edited", editor(s.edited));
            looks.put("invalid", editor(s.invalid));
            looks.put("warning", editor(s.warning));
            looks.put("pending", editor(s.pending));
            looks.put("readOnly", editor(s.readOnly));
            ResolvedLook.assertLooksApart(looks);
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadSpinner.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            assertEquals("edited border", "#9B2C8F", editor(s.edited).border());
            assertEquals("edited fill", "#F8EEF6", editor(s.edited).fill());
            assertEquals("pending fill", "#EBD2E7", editor(s.pending).fill());
            assertEquals("invalid border", "#C62828", look(s.invalid).border());
            return null;
        });
    }

    @Test
    public void anAppRethemesItWithARuleOnTheSpinner() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-spinner { -lad-invalid: #123456; -lad-edited: #FAFAD2; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("invalid border", "#123456", look(s.invalid).border());
            assertEquals("invalid editor border", "#123456", editor(s.invalid).border());
            assertEquals("edited fill", "#FAFAD2", editor(s.edited).fill());
            return null;
        });
    }

    @Test
    public void theUnitSitsBetweenTheNumberAndTheArrows() throws Exception {
        fx(() -> {
            LadSpinner<Double> s = LadSpinner.forDecimal(0, 100, 5, "0", "%");
            LadTextField<Double> plain = LadTextField.forDecimal("0", "%");
            VBox root = new VBox(s, plain);
            new Scene(root);
            root.applyCss();
            root.layout();
            LadTextField<?> editor = (LadTextField<?>) s.getEditor();
            javafx.scene.text.Text unit = editor.unitNode();
            assertTrue(unit.isVisible());
            assertEquals("the field's grey", plain.unitNode().getFill(), unit.getFill());
            double unitRight = unit.localToScene(unit.getLayoutBounds()).getMaxX();
            double arrowsLeft = s.arrows().stream().mapToDouble(a -> a.localToScene(a.getLayoutBounds()).getMinX()).min().getAsDouble();
            assertTrue("before the arrows: " + unitRight + " < " + arrowsLeft, unitRight < arrowsLeft);
            return null;
        });
    }
}
