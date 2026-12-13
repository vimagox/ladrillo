package co.vimagox.ladrillo;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.display.LadSparkline;
import co.vimagox.ladrillo.field.LadComboBox;
import co.vimagox.ladrillo.field.LadFontPicker;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.text.Font;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The font picker beside a combo box, the sparkline's line, and text zoom, read from what JavaFX resolved. */
public class TextStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Test
    public void thePickerIsAComboBoxWhoseSampleIsInItsFace() throws Exception {
        fx(() -> {
            String family = Font.getDefault().getFamily();
            LadFontPicker picker = new LadFontPicker(FXCollections.observableArrayList(family, "Monospaced"));
            picker.setValue("Monospaced");
            LadComboBox<String> combo = LadComboBox.of("Monospaced", family, "Monospaced");
            VBox root = new VBox(picker, combo);
            new Scene(root);
            ResolvedLook p = ResolvedLook.of(picker);
            ResolvedLook c = ResolvedLook.of(combo);
            assertEquals(c.border(), p.border());
            assertEquals(c.fills().toString(), p.fills().toString());
            Label sample = (Label) picker.lookup(".sample");
            Label name = (Label) picker.lookup(".family");
            assertEquals(Font.font("Monospaced", 12).getFamily(), sample.getFont().getFamily());
            assertEquals("the name in the usual font", family, name.getFont().getFamily());
            assertEquals(sample.getFont().getSize(), name.getFont().getSize(), 0.01);
            return null;
        });
    }

    @Test
    public void theSparklineIsTheAccentAndTakesTheTheme() throws Exception {
        fx(() -> {
            LadSparkline s = new LadSparkline(FXCollections.observableArrayList(1, 3, 2));
            VBox root = new VBox(s);
            Scene scene = new Scene(root);
            root.applyCss();
            Polyline line = (Polyline) s.lookup(".line");
            assertEquals(Color.web("#0096C9"), line.getStroke());
            assertNull("a line, not an area", line.getFill());
            assertEquals(Color.web("#0096C9"), ((Circle) s.lookup(".end")).getFill());
            scene.getStylesheets().add(TextStyleTest.class.getResource("/co/vimagox/ladrillo/ladrillo.css")
                    .toExternalForm());
            root.applyCss();
            assertEquals(Color.web("#9B2C8F"), line.getStroke());
            return null;
        });
    }

    @Test
    public void zoomedTextGrowsTheControlsWithIt() throws Exception {
        fx(() -> {
            co.vimagox.ladrillo.field.LadTextField<Double> field = co.vimagox.ladrillo.field.LadTextField.forDecimal(
                    "0", "g");
            VBox root = new VBox(field);
            Scene scene = new Scene(root);
            root.applyCss();
            root.layout();
            double usual = field.prefHeight(-1);
            TextZoom zoom = new TextZoom();
            zoom.attach(scene);
            zoom.setScale(1.5);
            root.applyCss();
            root.layout();
            assertEquals("the field's height follows the text", usual * 1.5, field.prefHeight(-1), usual * 0.15);
            return null;
        });
    }
}
