package co.vimagox.ladrillo.overlay;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadCoachMarkTest {

    private Stage stage;
    private Pane root;
    private Button target;
    private int dismissed;

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Words.setLocale(Locale.ENGLISH);
            target = new Button("Start");
            target.relocate(100, 40);
            root = new Pane(target);
            stage = new Stage();
            stage.setScene(new Scene(root, 400, 300));
            stage.show();
            root.layout();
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
    public void belowItsControlAndAboveWhenThereIsNoRoom() throws Exception {
        fx(() -> {
            LadCoachMark mark = new LadCoachMark().show(target, "Start here");
            assertEquals(Side.BOTTOM, mark.getPlacedSide());
            assertTrue(mark.getLayoutY() >= target.getBoundsInParent().getMaxY());
            assertEquals("Start here", target.getAccessibleHelp());
            target.relocate(100, 280);
            root.layout();
            assertEquals("it follows the control and flips", Side.TOP, mark.getPlacedSide());
            assertTrue(mark.getLayoutY() + mark.getHeight() <= target.getBoundsInParent().getMinY());
            return null;
        });
    }

    @Test
    public void escapeTheCloseButtonOrUsingTheControlDismissIt() throws Exception {
        fx(() -> {
            LadCoachMark mark = new LadCoachMark();
            mark.setOnDismiss(() -> dismissed++);
            mark.show(target, "Start here");
            target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertFalse(mark.isShowing());
            assertEquals(1, dismissed);
            assertNull("the help is put back", target.getAccessibleHelp());
            assertFalse(root.getChildren().contains(mark));
            mark.show(target, "Again");
            target.fire();
            assertFalse(mark.isShowing());
            mark.show(target, "Once more");
            ((Button) mark.lookup(".close")).fire();
            assertEquals(3, dismissed);
            mark.dismiss();
            assertEquals("once per showing", 3, dismissed);
            return null;
        });
    }

    @Test
    public void hiddenWithItsControlGoneWithIt() throws Exception {
        LadCoachMark mark = fx(() -> {
            LadCoachMark m = new LadCoachMark().show(target, "Start here");
            target.setVisible(false);
            assertFalse("hidden with it", m.isVisible());
            target.setVisible(true);
            assertTrue("back with it", m.isVisible());
            root.getChildren().remove(target);
            return m;
        });
        WaitForAsyncUtils.waitForFxEvents();
        fx(() -> {
            assertFalse("gone with it", mark.isShowing());
            assertFalse(root.getChildren().contains(mark));
            return null;
        });
    }
}
