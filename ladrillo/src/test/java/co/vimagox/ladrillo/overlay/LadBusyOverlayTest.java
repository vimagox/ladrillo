package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static co.vimagox.ladrillo.overlay.OverlayTestSupport.fx;
import static org.junit.Assert.*;

public class LadBusyOverlayTest {

    private Stage stage;
    private LadBusyOverlay overlay;
    private Button inside;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            inside = new Button("Inside");
            overlay = new LadBusyOverlay(new VBox(inside));
            overlay.setShowDelay(Duration.millis(150));
            stage = new Stage();
            stage.setScene(new Scene(new VBox(overlay), 300, 200));
            stage.show();
            inside.requestFocus();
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

    private boolean showing() throws Exception {
        return fx(overlay::isShowing);
    }

    @Test
    public void fastWorkPaintsNothing() throws Exception {
        fx(() -> {
            overlay.setBusy(true);
            return null;
        });
        Thread.sleep(50);
        fx(() -> {
            overlay.setBusy(false);
            return null;
        });
        Thread.sleep(250);
        assertFalse(showing());
        assertFalse(fx(() -> overlay.layer().isVisible()));
    }

    @Test
    public void slowWorkShowsTheVeilAndTakesTheFocus() throws Exception {
        fx(() -> {
            overlay.setBusy(true);
            overlay.setMessage("Opening the file");
            return null;
        });
        Thread.sleep(300);
        assertTrue(showing());
        fx(() -> {
            assertTrue(overlay.layer().isVisible());
            assertFalse("the focus left the content", inside.isFocused());
            assertEquals("Opening the file", overlay.layer().lookup(".message") == null ? null
                    : ((javafx.scene.control.Label) overlay.layer().lookup(".message")).getText());
            assertTrue(overlay.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("showing")));
            overlay.setBusy(false);
            assertFalse(overlay.isShowing());
            assertTrue("the focus comes back", inside.isFocused());
            assertNull("the next run starts without this one's words", overlay.getMessage());
            return null;
        });
    }

    @Test
    public void lingersOnceShown() throws Exception {
        fx(() -> {
            overlay.setShowDelay(Duration.ZERO);
            overlay.setMinimumShowTime(Duration.millis(300));
            overlay.setBusy(true);
            overlay.setBusy(false);
            assertTrue("stays a little", overlay.isShowing());
            return null;
        });
        Thread.sleep(500);
        assertFalse(showing());
    }

    @Test
    public void aTimeoutFreesTheScreen() throws Exception {
        int[] told = {0};
        fx(() -> {
            overlay.setShowDelay(Duration.ZERO);
            overlay.setTimeout(Duration.millis(200));
            overlay.setOnTimeout(e -> told[0]++);
            overlay.setBusy(true);
            return null;
        });
        Thread.sleep(450);
        assertFalse(showing());
        assertEquals(1, told[0]);
        assertTrue("busy is the app's", fx(overlay::isBusy));
    }

    @Test
    public void listensOnlyInAScene() throws Exception {
        fx(() -> {
            SimpleBooleanProperty running = new SimpleBooleanProperty();
            LadBusyOverlay loose = new LadBusyOverlay(new VBox());
            loose.setShowDelay(Duration.ZERO);
            loose.busyProperty().bind(running);
            running.set(true);
            assertFalse("not in a scene: nothing", loose.isShowing());
            ((VBox) stage.getScene().getRoot()).getChildren().add(loose);
            assertTrue("in a scene: it shows", loose.isShowing());
            ((VBox) stage.getScene().getRoot()).getChildren().remove(loose);
            assertFalse(loose.isShowing());
            return null;
        });
    }
}
