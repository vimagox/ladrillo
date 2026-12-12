package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.layout.Background;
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
 * The look of each state, read back from the styles JavaFX resolved, not from pixels: the border and the inner colour of
 * every state, on whatever JavaFX runs the tests. It fails when a rule stops applying (a selector that loses, a colour not
 * found, a pseudo-class never set), which is what breaks between JavaFX versions.
 */
public class LadTextFieldStyleTest {

    private static final Color MODENA_ACCENT = Color.web("#0096C9");

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** A field's two colours: its border and its inner background, as Modena's text field draws them. */
    private static final class Look {
        final Color border;
        final Color inner;

        Look(TextField f) {
            Background b = f.getBackground();
            assertNotNull("no background resolved", b);
            assertTrue("fewer fills than Modena's text field: " + b.getFills().size(), b.getFills().size() >= 2);
            border = last(b.getFills().get(0).getFill());
            inner = last(b.getFills().get(b.getFills().size() - 1).getFill());
        }

        /** A plain colour, or a gradient's last stop: Modena's fills end on the colour they are derived from. */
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
            return hex(border) + "/" + hex(inner);
        }
    }

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }

    private static void assertColor(String what, String expected, Color actual) {
        assertEquals(what, expected.toUpperCase(), hex(actual));
    }

    private static void assertColor(String what, Color expected, Color actual) {
        assertEquals(what, hex(expected), hex(actual));
    }

    /** Every state, and a plain TextField beside them; the styles applied as in a window. */
    private static final class States {
        final TextField plain = new TextField("2.5 V");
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
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "V");
            f.setValue(v);
            return f;
        }
    }

    @Test
    public void atRestItLooksLikeModenasTextField() throws Exception {
        fx(() -> {
            States s = new States();
            Look plain = new Look(s.plain);
            Look value = new Look(s.value);
            assertColor("border", plain.border, value.border);
            assertColor("inner", plain.inner, value.inner);
            return null;
        });
    }

    @Test
    public void anEditHasTheAccentBorderAndAFaintTint() throws Exception {
        fx(() -> {
            Look edited = new Look(new States().edited);
            assertColor("border", MODENA_ACCENT, edited.border);
            assertColor("inner", "#EEF7FB", edited.inner);
            return null;
        });
    }

    @Test
    public void anErrorHasTheErrorBorderAndTint() throws Exception {
        fx(() -> {
            Look invalid = new Look(new States().invalid);
            assertColor("border", "#C62828", invalid.border);
            assertColor("inner", "#FCEDED", invalid.inner);
            return null;
        });
    }

    @Test
    public void aWarningHasTheWarningBorderOnly() throws Exception {
        fx(() -> {
            States s = new States();
            Look warning = new Look(s.warning);
            assertColor("border", "#B26A00", warning.border);
            assertColor("inner", new Look(s.plain).inner, warning.inner);
            return null;
        });
    }

    @Test
    public void aRequestOutIsFilledAndShowsTheWaitCursor() throws Exception {
        fx(() -> {
            States s = new States();
            Look submitting = new Look(s.submitting);
            assertColor("inner", "#CDEAF5", submitting.inner);
            assertNotEquals("border", hex(new Look(s.plain).border), hex(submitting.border));
            assertEquals(Cursor.WAIT, s.submitting.getCursor());
            return null;
        });
    }

    @Test
    public void readOnlyIsDrawnOnTheBackgroundAndDisabledIsFaded() throws Exception {
        fx(() -> {
            States s = new States();
            assertNotEquals("inner", hex(new Look(s.plain).inner), hex(new Look(s.readOnly).inner));
            assertTrue("opacity " + s.disabled.getOpacity(), s.disabled.getOpacity() < 1);
            return null;
        });
    }

    @Test
    public void everyStateLooksApart() throws Exception {
        fx(() -> {
            States s = new States();
            List<LadTextField<Double>> fields = Arrays.asList(s.value, s.edited, s.invalid, s.warning, s.submitting, s.readOnly);
            Set<String> looks = new HashSet<>();
            for (LadTextField<Double> f : fields) {
                looks.add(new Look(f).key());
            }
            assertEquals("two states look the same: " + looks, fields.size(), looks.size());
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteTintsInPlumAndKeepsTheErrorColour() throws Exception {
        fx(() -> {
            States s = new States(LadTextField.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            Look edited = new Look(s.edited);
            assertColor("edited border", "#9B2C8F", edited.border);
            assertColor("edited inner", "#F8EEF6", edited.inner);
            assertColor("submitting inner", "#EBD2E7", new Look(s.submitting).inner);
            assertColor("invalid border", "#C62828", new Look(s.invalid).border);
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
            assertColor("invalid border", "#123456", new Look(s.invalid).border);
            assertColor("edited inner", "#FAFAD2", new Look(s.edited).inner);
            return null;
        });
    }
}
