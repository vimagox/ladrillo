package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class LadNoticeBarTest {

    private Stage stage;
    private LadNoticeBar bar;
    private Button below;
    private int closed;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Words.setLocale(Locale.ENGLISH);
            bar = new LadNoticeBar();
            bar.setOnClose(e -> closed++);
            below = new Button("Below");
            stage = new Stage();
            stage.setScene(new Scene(new VBox(bar, below), 400, 200));
            stage.show();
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
    public void hiddenItTakesNoRoom() throws Exception {
        fx(() -> {
            VBox root = (VBox) stage.getScene().getRoot();
            root.layout();
            assertFalse(bar.isManaged());
            assertEquals(0, below.getLayoutY(), 0.5);
            bar.show(Kind.WARNING, "The settings could not be read; the defaults are used.");
            root.layout();
            assertTrue(below.getLayoutY() > 10);
            assertTrue(bar.getPseudoClassStates().contains(PseudoClass.getPseudoClass("warning")));
            assertEquals("Warning: The settings could not be read; the defaults are used.", bar.getAccessibleText());
            bar.show(Kind.SUCCESS, "Saved");
            assertFalse("one kind at a time", bar.getPseudoClassStates().contains(PseudoClass.getPseudoClass("warning")));
            assertEquals("Done: Saved", bar.getAccessibleText());
            bar.closeButton().fire();
            assertFalse(bar.isVisible());
            assertEquals(1, closed);
            return null;
        });
    }

    @Test
    public void anActionClosesItAndEscapeToo() throws Exception {
        fx(() -> {
            int[] undone = {0};
            Hyperlink undo = new Hyperlink("Undo");
            undo.setOnAction(e -> undone[0]++);
            bar.show(Kind.INFO, "The list was cleared.", undo);
            undo.fire();
            assertEquals(1, undone[0]);
            assertFalse("closed after the action", bar.isVisible());
            bar.setCloseOnAction(false);
            bar.show(Kind.INFO, "The list was cleared.", undo);
            undo.fire();
            assertTrue(bar.isVisible());
            undo.requestFocus();
            undo.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertFalse(bar.isVisible());
            assertEquals(2, closed);
            return null;
        });
    }

    @Test
    public void itGoesByItselfButNotWhileFocused() throws Exception {
        Hyperlink undo = fx(() -> {
            Hyperlink u = new Hyperlink("Undo");
            bar.setAutoHide(Duration.millis(250));
            bar.setCloseOnAction(false);
            bar.show(Kind.INFO, "Cleared", u);
            u.requestFocus();
            return u;
        });
        Thread.sleep(500);
        assertTrue("held while the focus is in it", fx(bar::isVisible));
        fx(() -> {
            below.requestFocus();
            return null;
        });
        Thread.sleep(500);
        assertFalse(fx(bar::isVisible));
        assertEquals(1, closed);
        assertNotNull(undo);
    }

    @Test
    public void inSpanish() throws Exception {
        fx(() -> {
            Words.setLocale(new Locale("es"));
            LadNoticeBar b = new LadNoticeBar();
            b.show(Kind.ERROR, "No se pudo guardar");
            assertEquals("Error: No se pudo guardar", b.getAccessibleText());
            assertEquals("Cerrar", b.closeButton().getAccessibleText());
            return null;
        });
    }
}
