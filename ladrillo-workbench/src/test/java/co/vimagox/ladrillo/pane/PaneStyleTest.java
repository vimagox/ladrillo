package co.vimagox.ladrillo.pane;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.Motion;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The notice bar's kinds and the operation status's marks, read from what JavaFX resolved. */
public class PaneStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadNoticeBar bar(Kind kind, String... sheets) {
        Motion.setEnabled(false);
        LadNoticeBar b = new LadNoticeBar();
        b.show(kind, "Words");
        VBox root = new VBox(b);
        Scene scene = new Scene(root, 300, 100);
        scene.getStylesheets().addAll(sheets);
        root.applyCss();
        root.layout();
        Motion.setEnabled(true);
        return b;
    }

    private static Color text(LadNoticeBar b) {
        return (Color) ((Label) b.lookup(".text")).getTextFill();
    }

    @Test
    public void eachKindItsFillAndEdgeTheTextReadable() throws Exception {
        fx(() -> {
            String[][] expected = {{"INFO", "#E5F3FB", "#0B76A8"}, {"SUCCESS", "#E6F4EA", "#2E7D32"},
                    {"WARNING", "#FFF4E0", "#B26A00"}, {"ERROR", "#FCEDED", "#C62828"}};
            for (String[] e : expected) {
                LadNoticeBar b = bar(Kind.valueOf(e[0]));
                List<ResolvedLook.Fill> fills = ResolvedLook.of(b).fills();
                assertEquals(e[0] + " edge", Color.web(e[2]), Color.web(fills.get(0).colour()));
                assertEquals(e[0] + " fill", Color.web(e[1]), Color.web(fills.get(1).colour()));
                assertEquals(e[0] + " glyph", Color.web(e[2]), b.glyph().getFill());
                assertTrue(e[0] + " dark text on a pale fill", text(b).getBrightness() < 0.3);
            }
            return null;
        });
    }

    @Test
    public void aDarkFillGetsLightText() throws Exception {
        fx(() -> {
            File css = File.createTempFile("notice", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-notice-bar { -lad-info: #183A4A; }".getBytes(StandardCharsets.UTF_8));
            LadNoticeBar b = bar(Kind.INFO, css.toURI().toString());
            assertEquals(Color.web("#183A4A"), Color.web(ResolvedLook.of(b).fills().get(1).colour()));
            assertTrue(text(b).getBrightness() > 0.8);
            return null;
        });
    }

    @Test
    public void theMarksInTheOutcomesColours() throws Exception {
        fx(() -> {
            LadOperationStatus s = new LadOperationStatus();
            Label plain = new Label("Words");
            VBox root = new VBox(s, plain);
            new Scene(root, 300, 100);
            s.done("Saved");
            root.applyCss();
            assertEquals(Color.web("#2E7D32"), ((javafx.scene.shape.SVGPath) s.lookup(".check")).getFill());
            assertEquals("the text as a label's", plain.getTextFill(), s.line().getTextFill());
            s.failed("Could not save", null);
            root.applyCss();
            assertEquals(Color.web("#C62828"), ((javafx.scene.shape.SVGPath) s.lookup(".alert")).getFill());
            assertEquals(Color.web("#C62828"), s.line().getTextFill());
            return null;
        });
    }
}
