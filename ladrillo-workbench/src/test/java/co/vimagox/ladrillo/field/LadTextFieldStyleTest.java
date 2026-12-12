package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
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
 * The look of each state, read back from the styles JavaFX resolved, not from pixels: the border and the inner colour of
 * every state, on whatever JavaFX runs the tests. It fails when a rule stops applying (a selector that loses, a colour not
 * found, a pseudo-class never set), which is what breaks between JavaFX versions.
 */
public class LadTextFieldStyleTest {

    private static final String MODENA_ACCENT = "#0096C9";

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

    /** Every state, and a plain TextField beside them; the styles applied as in a window. */
    private static final class States {
        final TextField plain = new TextField("2.5");
        final LadTextField<Double> value = decimal(2.5);
        final LadTextField<Double> edited = decimal(2.5);
        final LadTextField<Double> invalid = decimal(2.5);
        final LadTextField<Double> warning = decimal(4.5);
        final LadTextField<Double> submitting = decimal(2.5);
        final LadTextField<Double> readOnly = decimal(2.5);
        final LadTextField<Double> disabled = decimal(2.5);
        final VBox root = new VBox(plain, value, edited, invalid, warning, submitting, readOnly, disabled);

        States(String... stylesheets) {
            edited.setCommitPolicy(LadTextField.CommitPolicy.ENTER_OR_FOCUS_LOSS);
            edited.setText("3.75");
            invalid.validate("max", Validators.atMost(5));
            invalid.setText("12");
            warning.validate("high", Validators.rule(v -> v <= 4, Message.warning("Above 4")));
            Submission<Double> s = new Submission<>(2.5, v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(submitting);
            submitting.setText("3");
            submitting.commit();
            readOnly.setEditable(false);
            disabled.setDisable(true);
            Scene scene = new Scene(root);
            scene.getStylesheets().addAll(stylesheets);
            root.applyCss();
        }

        private static LadTextField<Double> decimal(double v) {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setValue(v);
            return f;
        }
    }

    @Test
    public void atRestItLooksLikeModenasTextField() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook plain = look(s.plain);
            ResolvedLook value = look(s.value);
            assertEquals("border", plain.border(), value.border());
            assertEquals("inner", plain.fill(), value.fill());
            return null;
        });
    }

    @Test
    public void anEditHasTheAccentBorderAndAFaintTint() throws Exception {
        fx(() -> {
            ResolvedLook edited = look(new States().edited);
            assertEquals("border", MODENA_ACCENT, edited.border());
            assertEquals("inner", "#EEF7FB", edited.fill());
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            ResolvedLook invalid = look(new States().invalid);
            assertEquals("border", "#C62828", invalid.border());
            assertEquals("inner", "#FCEDED", invalid.fill());
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook warning = look(s.warning);
            assertEquals("border", "#B26A00", warning.border());
            assertEquals("inner", look(s.plain).fill(), warning.fill());
            return null;
        });
    }

    @Test
    public void aRequestOutIsFilledAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            ResolvedLook submitting = look(s.submitting);
            assertEquals("inner", "#CDEAF5", submitting.fill());
            assertNotEquals("border", look(s.plain).border(), submitting.border());
            assertEquals(Cursor.WAIT, s.submitting.getCursor());
            return null;
        });
    }

    @Test
    public void readOnlyIsDrawnOnTheBackgroundAndDisabledIsFaded() throws Exception {
        fx(() -> {
            States s = new States();
            assertNotEquals("inner", look(s.plain).fill(), look(s.readOnly).fill());
            assertTrue("opacity " + s.disabled.getOpacity(), s.disabled.getOpacity() < 1);
            return null;
        });
    }

    @Test
    public void everyStateLooksApart() throws Exception {
        fx(() -> {
            States s = new States();
            Map<String, ResolvedLook> looks = new LinkedHashMap<>();
            looks.put("value", look(s.value));
            looks.put("edited", look(s.edited));
            looks.put("invalid", look(s.invalid));
            looks.put("warning", look(s.warning));
            looks.put("submitting", look(s.submitting));
            looks.put("readOnly", look(s.readOnly));
            ResolvedLook.assertLooksApart(looks);
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadTextField.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            ResolvedLook edited = look(s.edited);
            assertEquals("edited border", "#9B2C8F", edited.border());
            assertEquals("edited inner", "#F8EEF6", edited.fill());
            assertEquals("submitting inner", "#EBD2E7", look(s.submitting).fill());
            assertEquals("invalid border", "#C62828", look(s.invalid).border());
            return null;
        });
    }

    @Test
    public void anAppRethemesItWithARuleOnTheField() throws Exception {
        File css = File.createTempFile("app", ".css");
        css.deleteOnExit();
        Files.write(css.toPath(), ".lad-text-field { -lad-invalid: #123456; -lad-edited: #FAFAD2; }".getBytes(StandardCharsets.UTF_8));
        fx(() -> {
            States s = new States(css.toURI().toURL().toExternalForm());
            assertEquals("invalid border", "#123456", look(s.invalid).border());
            assertEquals("edited inner", "#FAFAD2", look(s.edited).fill());
            return null;
        });
    }

    /** Where a text's baseline is, in the scene. */
    private static double baseline(javafx.scene.text.Text t) {
        return t.localToScene(0, t.getLayoutBounds().getMinY() + t.getBaselineOffset()).getY();
    }

    @Test
    public void theUnitIsPalerThanTheTextAndAsTallAsIt() throws Exception {
        fx(() -> {
            States s = new States();
            s.root.resize(300, 400);
            s.root.layout();
            javafx.scene.text.Text text = (javafx.scene.text.Text) s.value.lookup(".text");
            javafx.scene.text.Text unit = s.value.unitNode();
            javafx.scene.paint.Color ink = (javafx.scene.paint.Color) text.getFill();
            javafx.scene.paint.Color pale = (javafx.scene.paint.Color) unit.getFill();
            assertTrue("the unit " + pale + ", the text " + ink, pale.getBrightness() > ink.getBrightness());
            assertTrue("drawn", pale.getOpacity() > 0);
            assertEquals("the text's font", text.getFont(), unit.getFont());
            assertEquals("on the text's baseline", baseline(text), baseline(unit), 1.0);
            assertTrue("after the text, in the box: text " + text.localToScene(text.getLayoutBounds()) + " unit " + unit.localToScene(unit.getLayoutBounds()) + " field " + s.value.localToScene(s.value.getLayoutBounds()),
                    unit.localToScene(unit.getLayoutBounds()).getMinX() > text.localToScene(text.getLayoutBounds()).getMaxX()
                            && unit.localToScene(unit.getLayoutBounds()).getMaxX() < s.value.localToScene(s.value.getLayoutBounds()).getMaxX());
            assertEquals("the box as a TextField's, for the same text", String.valueOf(look(s.plain).fills()),
                    String.valueOf(look(s.value).fills()));
            return null;
        });
    }

    @Test
    public void anAppColoursTheUnit() throws Exception {
        fx(() -> {
            File css = File.createTempFile("unit", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-text-field > .unit { -fx-fill: #8a3b12; }".getBytes(StandardCharsets.UTF_8));
            States s = new States(css.toURI().toString());
            assertEquals(javafx.scene.paint.Color.web("#8a3b12"), s.value.unitNode().getFill());
            return null;
        });
    }
}
