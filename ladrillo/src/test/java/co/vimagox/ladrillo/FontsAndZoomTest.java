package co.vimagox.ladrillo;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import org.junit.Assume;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.net.URL;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class FontsAndZoomTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Test
    public void aMissingFaceOrOneThatIsNotAFontIsNamed() throws Exception {
        fx(() -> {
            try {
                Fonts.load(Fonts.class, "fonts/Nothing-Regular.ttf");
                fail();
            } catch (IllegalArgumentException e) {
                assertTrue(e.getMessage(), e.getMessage().contains("fonts/Nothing-Regular.ttf"));
            }
            try {
                Fonts.load(Fonts.class, "ladrillo.css");
                fail();
            } catch (IllegalArgumentException e) {
                assertEquals("Not a font JavaFX can read: ladrillo.css", e.getMessage());
            }
            return null;
        });
    }

    @Test
    public void aFaceLoadsOnceAndGivesItsFamily() throws Exception {
        File face = systemFont();
        Assume.assumeNotNull(face);
        fx(() -> {
            URL url = face.toURI().toURL();
            String family = Fonts.load(new String[]{face.getName()}, new URL[]{url});
            assertTrue(Fonts.has(family));
            assertTrue(Fonts.families().contains(family));
            assertEquals(family, Fonts.firstAvailable("No Such Family", family));
            assertFalse(Fonts.faces(family).isEmpty());
            assertEquals(family, Fonts.load(new String[]{face.getName()}, new URL[]{url}));
            return null;
        });
    }

    private static File systemFont() {
        String[] dirs = {System.getProperty("java.home") + "/lib/fonts", "/System/Library/Fonts/Supplemental",
                "/usr/share/fonts/truetype/dejavu", "C:/Windows/Fonts"};
        for (String d : dirs) {
            File[] all = new File(d).listFiles((x, n) -> n.toLowerCase().endsWith(".ttf"));
            if (all != null && all.length > 0) {
                return all[0];
            }
        }
        return null;
    }

    @Test
    public void theFirstFamilyThereOrTheDefault() throws Exception {
        fx(() -> {
            String system = Font.getDefault().getFamily();
            assertEquals(system, Fonts.firstAvailable("No Such Family", system));
            assertEquals(system, Fonts.firstAvailable("No Such Family"));
            assertFalse(Fonts.hasBold("No Such Family"));
            assertFalse(Fonts.hasItalic("No Such Family"));
            assertTrue(Fonts.faces("No Such Family").isEmpty());
            return null;
        });
    }

    @Test
    public void theZoomScalesTheRootsTextAndKeepsTheAppsStyle() throws Exception {
        fx(() -> {
            StateStore store = StateStore.inMemory();
            TextZoom zoom = new TextZoom(store, "zoom");
            Label label = new Label("Flour, 500 g");
            VBox root = new VBox(label);
            root.setStyle("-fx-padding: 4;");
            Scene scene = new Scene(root);
            zoom.attach(scene);
            root.applyCss();
            double usual = label.getFont().getSize();
            assertEquals(Font.getDefault().getSize(), usual, 0.01);
            press(scene, KeyCode.EQUALS);
            root.applyCss();
            assertEquals(1.1, zoom.getScale(), 1e-9);
            assertEquals(usual * 1.1, label.getFont().getSize(), 0.05);
            assertTrue("the app's style stays", root.getStyle().startsWith("-fx-padding: 4;"));
            assertEquals("1.10", store.get("zoom"));
            press(scene, KeyCode.MINUS);
            press(scene, KeyCode.MINUS);
            assertEquals(0.9, zoom.getScale(), 1e-9);
            press(scene, KeyCode.DIGIT0);
            assertEquals(1, zoom.getScale(), 0);
            assertEquals("-fx-padding: 4;", root.getStyle());
            for (int i = 0; i < 20; i++) {
                zoom.zoomIn();
            }
            assertEquals(2.0, zoom.getScale(), 0);
            zoom.setScale(9);
            assertEquals("kept in range", 2.0, zoom.getScale(), 0);
            root.setStyle("-fx-padding: 8;");
            root.applyCss();
            assertEquals("the size comes back when the app sets the style", usual * 2, label.getFont().getSize(), 0.05);
            VBox other = new VBox(new Label("Sugar"));
            scene.setRoot(other);
            assertEquals("-fx-padding: 8;", root.getStyle());
            assertTrue(other.getStyle().contains("-fx-font-size"));
            TextZoom again = new TextZoom(store, "zoom");
            assertEquals("remembered", 2.0, again.getScale(), 0);
            return null;
        });
    }

    private static void press(Scene scene, KeyCode code) {
        KeyEvent e = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, true);
        javafx.event.Event.fireEvent(scene, e);
    }
}
