package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.css.PseudoClass;
import javafx.scene.AccessibleRole;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class LadStatusPillTest {

    private Stage stage;
    private LadStatusPill pill;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            pill = new LadStatusPill("Sync", LadStatusPill.Status.GOOD);
            stage = new Stage();
            stage.setScene(new Scene(new HBox(pill), 300, 60));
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
    public void theStatusIsAPseudoClassAndAWord() throws Exception {
        fx(() -> {
            assertTrue(pill.getPseudoClassStates().contains(PseudoClass.getPseudoClass("good")));
            assertEquals("Sync, fine", pill.getAccessibleText());
            pill.setStatus(LadStatusPill.Status.ERROR);
            assertFalse(pill.getPseudoClassStates().contains(PseudoClass.getPseudoClass("good")));
            assertTrue(pill.getPseudoClassStates().contains(PseudoClass.getPseudoClass("error")));
            assertFalse("no count, no badge", pill.lookup(".badge").isVisible());
            pill.setCount(2);
            assertTrue(pill.lookup(".badge").isVisible());
            assertEquals("Sync, not working, 2", pill.getAccessibleText());
            pill.setDetails("The server did not answer.");
            assertEquals("The server did not answer.", pill.getAccessibleHelp());
            return null;
        });
    }

    @Test
    public void onlyAClickablePillIsATabStop() throws Exception {
        fx(() -> {
            assertFalse(pill.isFocusTraversable());
            assertEquals(AccessibleRole.TEXT, pill.getAccessibleRole());
            pill.setOnAction(e -> { });
            assertTrue(pill.isFocusTraversable());
            assertEquals(AccessibleRole.BUTTON, pill.getAccessibleRole());
            assertTrue(pill.getPseudoClassStates().contains(PseudoClass.getPseudoClass("clickable")));
            return null;
        });
    }

    @Test
    public void busyPulsesAndStopsAtFull() throws Exception {
        fx(() -> {
            pill.setStatus(LadStatusPill.Status.BUSY);
            return null;
        });
        Thread.sleep(300);
        double mid = fx(() -> pill.dot().getOpacity());
        assertTrue("pulsing: " + mid, mid < 1);
        fx(() -> {
            pill.setStatus(LadStatusPill.Status.GOOD);
            assertEquals(1, pill.dot().getOpacity(), 0);
            Motion.setEnabled(false);
            pill.setStatus(LadStatusPill.Status.BUSY);
            assertEquals("still with motion off", 1, pill.dot().getOpacity(), 0);
            return null;
        });
    }
}
