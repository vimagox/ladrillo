package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.StateStore;
import co.vimagox.ladrillo.Words;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class LadSidebarTest {

    private Stage stage;
    private LadSidebar sidebar;
    private TextField inside;
    private Label main;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            inside = new TextField();
            sidebar = new LadSidebar(new VBox(inside));
            sidebar.setOpenWidth(200);
            main = new Label("Main");
            main.setMaxWidth(Double.MAX_VALUE);
            stage = new Stage();
            stage.setScene(new Scene(new BorderPane(main, null, null, null, sidebar), 600, 300));
            stage.show();
            stage.getScene().getRoot().layout();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            Motion.setEnabled(true);
            Words.reset();
            return null;
        });
    }

    @Test
    public void shutItTakesNoRoomAndItsContentCannotBeReached() throws Exception {
        fx(() -> {
            assertEquals(200, sidebar.getWidth(), 0.5);
            assertEquals(400, main.getWidth(), 0.5);
            Motion.setEnabled(false);
            sidebar.setOpen(false);
            stage.getScene().getRoot().layout();
            assertEquals(0, sidebar.getWidth(), 0.5);
            assertEquals("the content takes the room back", 600, main.getWidth(), 0.5);
            assertFalse(sidebar.getContent().isVisible());
            return null;
        });
    }

    @Test
    public void itMovesWhenShownAndKeepsItsContentWidth() throws Exception {
        fx(() -> {
            sidebar.setOpen(false);
            assertTrue(sidebar.isMoving());
            return null;
        });
        Thread.sleep(80);
        fx(() -> {
            stage.getScene().getRoot().layout();
            double w = sidebar.getWidth();
            assertTrue("part way: " + w, w > 0 && w < 200);
            assertEquals("the content keeps its open width", 200,
                    ((javafx.scene.layout.Region) sidebar.getContent()).getWidth(), 0.5);
            sidebar.setOpenImmediately(true);
            assertFalse(sidebar.isMoving());
            stage.getScene().getRoot().layout();
            assertEquals(200, sidebar.getWidth(), 0.5);
            return null;
        });
    }

    @Test
    public void theToggleFollowsAndEscapeShutsIt() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            LadSidebarToggle toggle = new LadSidebarToggle(sidebar);
            assertTrue(toggle.isSelected());
            assertEquals("Hide the panel", toggle.getAccessibleText());
            toggle.fire();
            assertFalse(sidebar.isOpen());
            assertEquals("Show the panel", toggle.getAccessibleText());
            sidebar.setOpen(true);
            assertTrue(toggle.isSelected());
            inside.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertTrue("Escape does nothing unless asked", sidebar.isOpen());
            sidebar.setCloseOnEscape(true);
            inside.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertFalse(sidebar.isOpen());
            return null;
        });
    }

    @Test
    public void rememberedBetweenRuns() throws Exception {
        fx(() -> {
            StateStore store = StateStore.inMemory();
            sidebar.remember(store, "list");
            sidebar.setOpenWidth(260);
            sidebar.setOpen(false);
            LadSidebar again = new LadSidebar(new Label("x"));
            again.remember(store, "list");
            assertFalse(again.isOpen());
            assertFalse("put back without moving", again.isMoving());
            assertEquals(260, again.getOpenWidth(), 0);
            store.put("other.width", "not a number");
            LadSidebar third = new LadSidebar();
            third.remember(store, "other");
            assertEquals(240, third.getOpenWidth(), 0);
            return null;
        });
    }
}
