package co.vimagox.ladrillo.display;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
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

/** The meter's zones and tick, read from what JavaFX resolved. */
public class LadMeterStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static Color zone(LadMeter m, String kind) {
        Region r = (Region) m.lookup(".zone." + kind);
        return Color.web(ResolvedLook.of(r).fills().get(0).colour());
    }

    private static LadMeter meter(String sheet) {
        LadMeter m = new LadMeter(0, 100, Zone.fromMarks(0, 100, Double.NaN, Double.NaN, 75, 90));
        m.setValue(50);
        Label plain = new Label("x");
        VBox root = new VBox(m, plain);
        Scene scene = new Scene(root, 300, 100);
        if (sheet != null) {
            scene.getStylesheets().add(sheet);
        }
        root.applyCss();
        root.layout();
        return m;
    }

    @Test
    public void eachZoneItsColourTheTickTheTexts() throws Exception {
        fx(() -> {
            LadMeter m = meter(null);
            assertEquals(Color.web("#A5D6A7"), zone(m, "good"));
            assertEquals(Color.web("#FFCC80"), zone(m, "warning"));
            assertEquals(Color.web("#EF9A9A"), zone(m, "critical"));
            Color tick = Color.web(ResolvedLook.of(m.tick()).fills().get(0).colour());
            Label plain = (Label) m.getParent().getChildrenUnmodifiable().get(1);
            assertEquals("the tick in the text's colour", plain.getTextFill(), tick);
            return null;
        });
    }

    @Test
    public void anAppSetsTheZoneColours() throws Exception {
        fx(() -> {
            File css = File.createTempFile("meter", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-meter { -lad-meter-critical: #B71C1C; }".getBytes(StandardCharsets.UTF_8));
            LadMeter m = meter(css.toURI().toString());
            assertEquals(Color.web("#B71C1C"), zone(m, "critical"));
            return null;
        });
    }
}
