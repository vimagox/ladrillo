package co.vimagox.ladrillo.pane;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The sidebar toggle's glyph, read from what JavaFX resolved: the button's text colour, in light and dark, open or shut. */
public class LadSidebarToggleStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static String sheet(String css) throws Exception {
        File f = File.createTempFile("sidebar-toggle", ".css");
        f.deleteOnExit();
        Files.write(f.toPath(), css.getBytes(StandardCharsets.UTF_8));
        return f.toURI().toString();
    }

    /** The glyph's fill and the toggle's text fill, with the panel open or shut. */
    private static Color[] colours(boolean open, String... sheets) {
        LadSidebar sidebar = new LadSidebar(new Label("Recipes"));
        sidebar.setOpen(open);
        LadSidebarToggle toggle = new LadSidebarToggle(sidebar);
        VBox root = new VBox(toggle);
        Scene scene = new Scene(root, 200, 100);
        scene.getStylesheets().addAll(sheets);
        root.applyCss();
        return new Color[]{(Color) ((SVGPath) toggle.lookup(".glyph")).getFill(), (Color) toggle.getTextFill()};
    }

    @Test
    public void theGlyphIsTheTextColour() throws Exception {
        fx(() -> {
            for (boolean open : new boolean[]{false, true}) {
                Color[] c = colours(open);
                assertEquals("open: " + open, c[1], c[0]);
                assertTrue("dark on a light button", c[0].getBrightness() < 0.4);
            }
            return null;
        });
    }

    @Test
    public void aDarkThemeGetsALightGlyph() throws Exception {
        fx(() -> {
            String dark = sheet(".root { -fx-base: #2B2B2B; -fx-background: #1E1E1E; }");
            for (boolean open : new boolean[]{false, true}) {
                Color[] c = colours(open, dark);
                assertEquals("open: " + open, c[1], c[0]);
                assertTrue("light on a dark button", c[0].getBrightness() > 0.6);
            }
            return null;
        });
    }
}
