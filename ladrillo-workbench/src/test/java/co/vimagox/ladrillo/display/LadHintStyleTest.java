package co.vimagox.ladrillo.display;

import javafx.scene.Scene;
import javafx.scene.control.Label;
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

/** The hint, read from what JavaFX resolved: smaller and fainter than a label beside it, light or dark, and an app's own. */
public class LadHintStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static final class Shown {
        final Label label = new Label("Proof the dough");
        final LadHint hint = new LadHint("It rests for 45 min at 24 °C.");
        final VBox root = new VBox(label, hint);

        Shown(String style) {
            root.setStyle(style);
            new Scene(root, 300, 200);
            root.applyCss();
            root.layout();
        }
    }

    /** WCAG's contrast of a colour drawn at an opacity over a background. */
    private static double contrast(Color text, double opacity, Color background) {
        Color seen = new Color(text.getRed() * opacity + background.getRed() * (1 - opacity),
                text.getGreen() * opacity + background.getGreen() * (1 - opacity),
                text.getBlue() * opacity + background.getBlue() * (1 - opacity), 1);
        double a = luminance(seen), b = luminance(background);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double luminance(Color c) {
        return 0.2126 * channel(c.getRed()) + 0.7152 * channel(c.getGreen()) + 0.0722 * channel(c.getBlue());
    }

    private static double channel(double v) {
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    @Test
    public void smallerAndFainterButReadable() throws Exception {
        fx(() -> {
            Shown s = new Shown("-fx-background: #f4f4f4;");
            assertTrue("smaller", s.hint.getFont().getSize() < s.label.getFont().getSize());
            assertTrue("fainter", s.hint.getOpacity() < 1);
            assertEquals("a label's colour", s.label.getTextFill(), s.hint.getTextFill());
            double ratio = contrast((Color) s.hint.getTextFill(), s.hint.getOpacity(), Color.web("#f4f4f4"));
            assertTrue("4.5:1 on Modena's background: " + ratio, ratio >= 4.5);
            return null;
        });
    }

    @Test
    public void darkGivesALightHint() throws Exception {
        fx(() -> {
            Shown s = new Shown("-fx-base: #2b2b2b; -fx-background: #1f1f1f;");
            double ratio = contrast((Color) s.hint.getTextFill(), s.hint.getOpacity(), Color.web("#1f1f1f"));
            assertTrue("4.5:1 on dark: " + ratio, ratio >= 4.5);
            return null;
        });
    }

    @Test
    public void largerTextMakesALargerHint() throws Exception {
        fx(() -> {
            Shown normal = new Shown("");
            Shown large = new Shown("-fx-font-size: 22;");
            assertTrue("larger with the window's text: " + large.hint.getFont().getSize(),
                    large.hint.getFont().getSize() > normal.hint.getFont().getSize());
            assertTrue("and still smaller than a label", large.hint.getFont().getSize() < large.label.getFont().getSize());
            return null;
        });
    }

    @Test
    public void anAppsOwnLook() throws Exception {
        fx(() -> {
            Shown s = new Shown("");
            File css = File.createTempFile("hint", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-hint { -fx-text-fill: #2E7D32; -fx-font-size: 15; }\n".getBytes(StandardCharsets.UTF_8));
            s.root.getScene().getStylesheets().add(css.toURI().toString());
            s.root.applyCss();
            assertEquals(Color.web("#2E7D32"), s.hint.getTextFill());
            assertEquals(15, s.hint.getFont().getSize(), 0.01);
            return null;
        });
    }
}
