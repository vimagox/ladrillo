package co.vimagox.ladrillo;

import javafx.scene.Node;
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

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static co.vimagox.ladrillo.KeyFocus.isKeyFocused;
import static org.junit.Assert.*;

public class KeyFocusTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    static void key(Node n, KeyCode code) {
        n.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    static void press(Node n) {
        n.fireEvent(new MouseEvent(MouseEvent.MOUSE_PRESSED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, true, null));
    }

    @Test
    public void theRingFollowsTheLastInput() throws Exception {
        fx(() -> {
            Button a = new Button("A");
            Button b = new Button("B");
            TextField text = new TextField();
            Stage stage = new Stage();
            Scene scene = new Scene(new VBox(a, b, text));
            stage.setScene(scene);
            stage.show();
            KeyFocus.install(scene);
            KeyFocus.install(scene);
            press(a);
            a.requestFocus();
            assertFalse("after a click, no ring", isKeyFocused(a));
            key(a, KeyCode.RIGHT);
            assertTrue("a key while the focus stays: the ring", isKeyFocused(a));
            b.requestFocus();
            assertTrue("focus moved by code after a key", isKeyFocused(b));
            assertFalse("only the focus owner", isKeyFocused(a));
            press(a);
            a.requestFocus();
            assertFalse(isKeyFocused(a));
            assertFalse(isKeyFocused(b));
            press(text);
            text.requestFocus();
            assertTrue("a text input always", isKeyFocused(text));
            text.setEditable(false);
            press(a);
            a.requestFocus();
            press(text);
            text.requestFocus();
            assertFalse("not when it cannot be typed in", isKeyFocused(text));
            key(text, KeyCode.RIGHT);
            assertTrue(isKeyFocused(text));
            KeyFocus.uninstall(scene);
            assertFalse("uninstalled: taken off", isKeyFocused(text));
            assertFalse(KeyFocus.isInstalled(scene));
            stage.hide();
            return null;
        });
    }

    @Test
    public void theStylesheetHidesTheRingWithoutIt() throws Exception {
        fx(() -> {
            Button a = new Button("A");
            Button b = new Button("B");
            Stage stage = new Stage();
            Scene scene = new Scene(new VBox(a, b));
            scene.getStylesheets().add(KeyFocus.STYLESHEET);
            stage.setScene(scene);
            stage.show();
            KeyFocus.install(scene);
            press(a);
            a.requestFocus();
            a.applyCss();
            javafx.scene.paint.Paint clicked = a.getBackground().getFills().get(0).getFill();
            key(a, KeyCode.TAB);
            a.applyCss();
            javafx.scene.paint.Paint keyed = a.getBackground().getFills().get(0).getFill();
            assertNotEquals("the ring comes with the keyboard", clicked, keyed);
            stage.hide();
            return null;
        });
    }
}
