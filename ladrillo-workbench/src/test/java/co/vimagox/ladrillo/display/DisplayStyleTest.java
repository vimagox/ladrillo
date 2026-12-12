package co.vimagox.ladrillo.display;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.field.LadTextField;
import co.vimagox.ladrillo.field.Validators;
import co.vimagox.ladrillo.submit.Submission;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.util.Duration;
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
 * The looks of the read-out, the steady digits and the info label, read back from what JavaFX resolved: a read-out is
 * drawn as a read-only text field, its states with the fields' colours; the parts take their colours from the text.
 */
public class DisplayStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static Color colour(Object paint) {
        return (Color) paint;
    }

    private static final class Readouts {
        final LadTextField<Double> readOnly = field();
        final LadTextField<Double> pending = field();
        final LadTextField<Double> invalid = field();
        final LadReadout<Double> fresh = readout(LadReadout.Freshness.FRESH);
        final LadReadout<Double> unknown = LadReadout.forDecimal("0.00", "kg");
        final LadReadout<Double> reading = readout(LadReadout.Freshness.READING);
        final LadReadout<Double> stale = readout(LadReadout.Freshness.STALE);
        final LadReadout<Double> failed = readout(LadReadout.Freshness.FAILED);
        final Label plain = new Label("2.50");
        final VBox root = new VBox(readOnly, pending, invalid, fresh, unknown, reading, stale, failed, plain);

        Readouts(String... sheets) {
            readOnly.setEditable(false);
            Submission<Double> s = new Submission<>(2.5, v -> { });
            s.setTimeout(Duration.INDEFINITE);
            s.attach(pending);
            pending.setText("3");
            pending.commit();
            invalid.validate("max", Validators.atMost(1));
            Scene scene = new Scene(root, 300, 400);
            scene.getStylesheets().addAll(sheets);
            root.applyCss();
            root.layout();
        }

        private static LadTextField<Double> field() {
            LadTextField<Double> f = LadTextField.forDecimal("0.00", "kg");
            f.setValue(2.5);
            return f;
        }

        private static LadReadout<Double> readout(LadReadout.Freshness freshness) {
            LadReadout<Double> r = LadReadout.forDecimal("0.00", "kg");
            r.setValue(2.5);
            r.setFreshness(freshness);
            return r;
        }

        Color digits(LadReadout<?> r) {
            return colour(r.digits().getTextFill());
        }
    }

    @Test
    public void aReadoutIsDrawnAsAReadOnlyField() throws Exception {
        fx(() -> {
            Readouts r = new Readouts();
            assertEquals("border", ResolvedLook.of(r.readOnly).border(), ResolvedLook.of(r.fresh).border());
            assertEquals("fill", String.valueOf(ResolvedLook.of(r.readOnly).fills()), String.valueOf(ResolvedLook.of(r.fresh).fills()));
            Text fieldText = (Text) r.readOnly.lookup(".text");
            assertEquals("the text's colour", fieldText.getFill(), r.fresh.digits().getTextFill());
            assertEquals("the unit as a field's", r.readOnly.lookup(".unit") == null ? null
                    : ((Text) r.readOnly.lookup(".unit")).getFill(), r.fresh.unitNode().getFill());
            assertEquals("the same font", fieldText.getFont(), r.fresh.digits().getFont());
            return null;
        });
    }

    @Test
    public void eachFreshnessLooksApartWithTheFieldsColours() throws Exception {
        fx(() -> {
            Readouts r = new Readouts();
            assertEquals("reading: tinted inside as a field waiting for an answer",
                    String.valueOf(ResolvedLook.of(r.pending).fills().get(1)), String.valueOf(ResolvedLook.of(r.reading).fills().get(1)));
            assertTrue("failed: the error border", ResolvedLook.of(r.failed).border().contains("C62828"));
            assertTrue("stale: paler", r.digits(r.stale).getBrightness() > r.digits(r.fresh).getBrightness());
            assertTrue("unknown: paler", r.digits(r.unknown).getBrightness() > r.digits(r.fresh).getBrightness());
            assertEquals("not stale: the fresh colour", r.digits(r.fresh), r.digits(r.reading));
            return null;
        });
    }

    @Test
    public void aPaneColoursAnInfoLabelAndAnAppItsGlyph() throws Exception {
        fx(() -> {
            File css = File.createTempFile("info", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), (".box > .lad-info-label { -fx-text-fill: #7A3E9D; }"
                    + ".lad-info-label > .info-glyph { -fx-fill: #00796B; }").getBytes(StandardCharsets.UTF_8));
            LadInfoLabel l = new LadInfoLabel("Short");
            l.setDetails("Longer words");
            VBox box = new VBox(l);
            box.getStyleClass().add("box");
            Scene scene = new Scene(new VBox(box), 300, 100);
            scene.getStylesheets().add(css.toURI().toString());
            scene.getRoot().applyCss();
            assertEquals(Color.web("#7A3E9D"), l.getTextFill());
            assertEquals(Color.web("#00796B"), l.glyph().getFill());
            return null;
        });
    }

    @Test
    public void anAppOverridesTheReadout() throws Exception {
        fx(() -> {
            File css = File.createTempFile("readout", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), (".lad-readout:stale > .steady-digits { -fx-text-fill: #8a3b12; }")
                    .getBytes(StandardCharsets.UTF_8));
            Readouts r = new Readouts(css.toURI().toString());
            assertEquals(Color.web("#8a3b12"), r.digits(r.stale));
            return null;
        });
    }

    @Test
    public void theInfoGlyphIsTheTextsColourPaler() throws Exception {
        fx(() -> {
            LadInfoLabel l = new LadInfoLabel("Short");
            l.setDetails("Longer words");
            Label plain = new Label("Short");
            VBox root = new VBox(l, plain);
            new Scene(root, 300, 100);
            root.applyCss();
            root.layout();
            assertEquals("the text as a label's", plain.getTextFill(), l.getTextFill());
            Color text = colour(l.getTextFill());
            Color glyph = colour(l.glyph().getFill());
            assertEquals("the text's colour", text.deriveColor(0, 1, 1, 0.55), glyph);
            assertEquals("as tall as a label", plain.getHeight(), l.getHeight(), 0.5);
            return null;
        });
    }
}
