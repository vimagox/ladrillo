package co.vimagox.ladrillo.search;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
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

/**
 * The look of {@link SearchHighlight}'s marks, read back from what JavaFX resolved: a pale and a stronger warm tint, never
 * the selection's colour, and an app's stylesheet takes over.
 */
public class SearchHighlightStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static final class Marked {
        final Label first = new Label("Volume");
        final Label second = new Label("Alert volume");
        final Label none = new Label("Balance");
        final ListView<String> list = new ListView<>();
        final VBox root = new VBox(first, second, none, list);

        Marked(String... stylesheets) {
            list.getItems().add("Selected row");
            list.getSelectionModel().select(0);
            Scene scene = new Scene(root, 300, 300);
            scene.getStylesheets().addAll(stylesheets);
            SearchHighlight.over(root).apply("volume");
            root.applyCss();
            root.layout();
        }

        Color fill(Label l) {
            return Color.web(ResolvedLook.of(l).fills().get(0).colour());
        }
    }

    @Test
    public void aPaleAndAStrongerWarmTintThatAreNotTheSelection() throws Exception {
        fx(() -> {
            Marked m = new Marked();
            Color current = m.fill(m.first);
            Color other = m.fill(m.second);
            assertTrue("unmarked has none", ResolvedLook.of(m.none).fills().isEmpty());
            assertTrue("the current one is stronger", current.getSaturation() > other.getSaturation());
            for (Color c : new Color[]{current, other}) {
                assertTrue("warm: " + c, c.getHue() > 20 && c.getHue() < 60);
                assertTrue("light, so the text reads: " + c, c.getBrightness() > 0.9);
            }
            Color selection = Color.web("#0096C9");            // Modena's selection bar, from its accent
            assertTrue("far from the selection's hue: " + selection, Math.abs(selection.getHue() - current.getHue()) > 90);
            return null;
        });
    }

    @Test
    public void anAppsStylesheetTakesOver() throws Exception {
        fx(() -> {
            File css = File.createTempFile("marks", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), (".search-match { -fx-background-color: #E8F0E8; }\n"
                    + ".search-match-current { -fx-background-color: #9CC59C; }").getBytes(StandardCharsets.UTF_8));
            Marked m = new Marked(css.toURI().toString());
            assertEquals(Color.web("#9CC59C"), m.fill(m.first));
            assertEquals(Color.web("#E8F0E8"), m.fill(m.second));
            return null;
        });
    }
}
