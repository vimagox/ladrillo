package co.vimagox.ladrillo;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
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

/** key-focus.css: Modena's ring after a key, none after a click, and in an app's colour; read from what JavaFX resolved. */
public class KeyFocusStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** The outermost fill: the border of a button, or its ring when focused. */
    private static String look(Button b) {
        b.applyCss();
        return String.valueOf(ResolvedLook.of(b).fills().get(0).colour()).toUpperCase();
    }

    private static String[] ring(String... sheets) {
        Button a = new Button("A");
        Button plain = new Button("B");
        Stage stage = new Stage();
        Scene scene = new Scene(new VBox(a, plain, new TextField()));
        scene.getStylesheets().add(KeyFocus.STYLESHEET);
        scene.getStylesheets().addAll(sheets);
        stage.setScene(scene);
        stage.show();
        KeyFocus.install(scene);
        a.fireEvent(new MouseEvent(MouseEvent.MOUSE_PRESSED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, true, null));
        a.requestFocus();
        String clicked = look(a);
        a.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.RIGHT, false, false, false, false));
        String keyed = look(a);
        stage.hide();
        return new String[]{null, clicked, keyed};
    }

    @Test
    public void theRingOnlyAfterAKey() throws Exception {
        fx(() -> {
            String[] r = ring();
            javafx.scene.paint.Color clicked = javafx.scene.paint.Color.web(r[1]);
            assertEquals("clicked: a border, not a hole", 1, clicked.getOpacity(), 0.01);
            assertEquals("in grey", clicked.getRed(), clicked.getBlue(), 0.01);
            assertNotEquals("keyed: the ring", r[1], r[2]);
            assertTrue("in Modena's focus colour", r[2].toUpperCase().contains("039ED3"));
            return null;
        });
    }

    @Test
    public void anAppGivesTheRingItsColour() throws Exception {
        fx(() -> {
            File css = File.createTempFile("key-focus", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".root { -lad-focus-color: #7A3E9D; }".getBytes(StandardCharsets.UTF_8));
            String[] r = ring(css.toURI().toString());
            assertTrue(r[2].toUpperCase().contains("7A3E9D"));
            return null;
        });
    }
}
