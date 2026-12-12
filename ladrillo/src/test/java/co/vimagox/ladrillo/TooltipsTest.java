package co.vimagox.ladrillo;

import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class TooltipsTest {

    private Stage stage;

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            if (stage != null) {
                stage.hide();
            }
            Tooltips.reset();
            return null;
        });
    }

    private static void mouse(Node n, javafx.event.EventType<MouseEvent> type) {
        n.fireEvent(new MouseEvent(type, 5, 5, 100, 100, MouseButton.NONE, 0,
                false, false, false, false, false, false, false, false, false, false, null));
    }

    private Button[] shown(String... texts) {
        Button[] b = new Button[texts.length];
        for (int i = 0; i < texts.length; i++) {
            b[i] = new Button("B" + i);
            Tooltips.install(b[i], texts[i]);
        }
        stage = new Stage();
        stage.setScene(new Scene(new HBox(b)));
        stage.show();
        return b;
    }

    @Test
    public void showsSoonAndGoesWhenThePointerLeaves() throws Exception {
        Button[] b = fx(() -> shown("Print"));
        Tooltip t = Tooltips.get(b[0]);
        fx(() -> {
            mouse(b[0], MouseEvent.MOUSE_ENTERED);
            assertFalse("not at once", t.isShowing());
            return null;
        });
        Thread.sleep(400);
        assertTrue("after the delay", fx(t::isShowing));
        fx(() -> {
            mouse(b[0], MouseEvent.MOUSE_EXITED);
            return null;
        });
        assertTrue("not at once", fx(t::isShowing));
        Thread.sleep(500);
        assertFalse(fx(t::isShowing));
    }

    @Test
    public void aPressHidesItAndTheNextShowsAtOnce() throws Exception {
        Button[] b = fx(() -> shown("Print", "Save"));
        Tooltip first = Tooltips.get(b[0]);
        Tooltip next = Tooltips.get(b[1]);
        fx(() -> {
            mouse(b[0], MouseEvent.MOUSE_ENTERED);
            return null;
        });
        Thread.sleep(400);
        fx(() -> {
            assertTrue(first.isShowing());
            mouse(b[0], MouseEvent.MOUSE_EXITED);
            mouse(b[1], MouseEvent.MOUSE_ENTERED);
            assertTrue("the next at once", next.isShowing());
            assertFalse("one at a time", first.isShowing());
            mouse(b[1], MouseEvent.MOUSE_PRESSED);
            assertFalse("a press hides it", next.isShowing());
            mouse(b[1], MouseEvent.MOUSE_MOVED);
            return null;
        });
        Thread.sleep(400);
        assertFalse("not again until the pointer leaves", fx(next::isShowing));
    }

    @Test
    public void itsTextNamesTheNodeAndFollowsAValue() throws Exception {
        fx(() -> {
            Button icon = new Button();
            SimpleStringProperty words = new SimpleStringProperty("Show the list");
            Tooltip t = Tooltips.install(icon, words);
            assertEquals("Show the list", icon.getAccessibleText());
            words.set("Hide the list");
            assertEquals("Hide the list", t.getText());
            assertEquals("Hide the list", icon.getAccessibleText());
            assertTrue(t.isWrapText());
            assertTrue(t.getStyleClass().contains("lad-tooltip"));
            Button named = new Button();
            named.setAccessibleText("Print");
            Tooltips.install(named, "Prints the page");
            assertEquals("its own name stays", "Print", named.getAccessibleText());
            Tooltips.uninstall(icon);
            assertNull(icon.getAccessibleText());
            assertNull(Tooltips.get(icon));
            return null;
        });
    }

    @Test
    public void oneTooltipWithItsOwnDelay() throws Exception {
        Button[] b = fx(() -> shown("Print"));
        Tooltip t = Tooltips.get(b[0]);
        Tooltips.setShowDelay(t, Duration.seconds(5));
        fx(() -> {
            mouse(b[0], MouseEvent.MOUSE_ENTERED);
            return null;
        });
        Thread.sleep(500);
        assertFalse(fx(t::isShowing));
    }
}
