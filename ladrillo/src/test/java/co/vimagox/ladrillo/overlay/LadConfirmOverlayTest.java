package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static co.vimagox.ladrillo.overlay.OverlayTestSupport.fx;
import static org.junit.Assert.*;

public class LadConfirmOverlayTest {

    private Stage stage;
    private StackPane host;
    private Button save;
    private final List<String> said = new ArrayList<>();

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            save = new Button("Save");
            host = new StackPane(new VBox(save));
            stage = new Stage();
            stage.setScene(new Scene(host, 600, 400));
            stage.show();
            save.requestFocus();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    private LadConfirmOverlay card(boolean saveFails) {
        boolean[] failed = {false};
        return new LadConfirmOverlay().title("Close the file?").message("Your changes will be lost.")
                .primary("Save", c -> {
                    if (saveFails && !failed[0]) {
                        failed[0] = true;
                        c.showError("The disk is full.");
                    } else {
                        said.add("saved");
                        c.close();
                    }
                })
                .secondary("Cancel", c -> said.add("cancelled"))
                .destructive("Discard", c -> {
                    said.add("discarded");
                    c.close();
                });
    }

    private void key(KeyCode code, boolean shift) {
        javafx.scene.Node owner = stage.getScene().getFocusOwner();
        owner.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
    }

    @Test
    public void theHandlerDecidesWhenItCloses() throws Exception {
        fx(() -> {
            LadConfirmOverlay c = card(true).show(host);
            assertTrue(c.isShowing());
            assertTrue("the focus on the primary", c.buttonFor("primary").isFocused());
            c.buttonFor("primary").fire();
            assertTrue("failed: it stays", c.isShowing());
            assertEquals("The disk is full.", c.error().getText());
            c.buttonFor("primary").fire();
            assertFalse(c.isShowing());
            assertEquals("[saved]", said.toString());
            assertTrue("the focus comes back", save.isFocused());
            assertFalse("taken out of the host", host.getChildren().contains(c));
            return null;
        });
    }

    @Test
    public void theKeys() throws Exception {
        fx(() -> {
            LadConfirmOverlay c = card(false).show(host);
            key(KeyCode.TAB, false);
            assertTrue("Tab goes round to the first", c.buttonFor("destructive").isFocused());
            key(KeyCode.TAB, true);
            assertTrue("Shift+Tab back", c.buttonFor("primary").isFocused());
            key(KeyCode.TAB, true);
            assertTrue(c.buttonFor("secondary").isFocused());
            KeyEvent typed = new KeyEvent(KeyEvent.KEY_PRESSED, "s", "s", KeyCode.S, false, true, false, false);
            boolean[] reached = {false};
            host.addEventHandler(KeyEvent.KEY_PRESSED, e -> reached[0] = true);
            c.buttonFor("secondary").fireEvent(typed);
            assertFalse("no key reaches the app", reached[0]);
            key(KeyCode.ESCAPE, false);
            assertFalse(c.isShowing());
            assertTrue(c.isCancelled());
            assertEquals("[cancelled]", said.toString());
            LadConfirmOverlay again = card(false).show(host);
            key(KeyCode.ENTER, false);
            assertFalse("Enter presses the primary", again.isShowing());
            assertEquals("[cancelled, saved]", said.toString());
            return null;
        });
    }

    @Test
    public void theScrimCancelsOneAtATimeAndStaysOnTop() throws Exception {
        fx(() -> {
            LadConfirmOverlay c = card(false).show(host);
            LadConfirmOverlay second = card(false);
            assertSame("one at a time", c, second.show(host));
            assertFalse(second.isShowing());
            host.getChildren().add(new Button("Late"));
            return c;
        });
        fx(() -> {
            LadConfirmOverlay c = (LadConfirmOverlay) host.getChildren().get(host.getChildren().size() - 1);
            assertTrue("stays on top", c.isShowing());
            assertEquals(600, c.getWidth(), 0.5);
            assertTrue("the card fits", c.card().getMaxWidth() <= 600);
            host.resize(260, 400);
            host.layout();
            assertTrue("narrow: the window less a margin", c.card().getMaxWidth() < 260);
            c.lookup(".scrim").fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, true, false, true, null));
            assertFalse(c.isShowing());
            assertEquals("[cancelled]", said.toString());
            return null;
        });
    }

    @Test
    public void askOnlyWhenNeeded() throws Exception {
        fx(() -> {
            List<String> ran = new ArrayList<>();
            LadConfirmOverlay.ask(host, () -> false, card(false), () -> ran.add("closed"));
            assertEquals("nothing to ask: at once", "[closed]", ran.toString());
            LadConfirmOverlay c = card(false);
            LadConfirmOverlay.ask(host, () -> true, c, () -> ran.add("closed again"));
            assertTrue(c.isShowing());
            assertEquals(1, ran.size());
            c.buttonFor("destructive").fire();
            assertEquals("after the card is gone", "[closed, closed again]", ran.toString());
            LadConfirmOverlay d = card(false);
            LadConfirmOverlay.ask(host, () -> true, d, () -> ran.add("not this"));
            d.cancel();
            assertEquals("cancelled: not run", 2, ran.size());
            return null;
        });
    }
}
