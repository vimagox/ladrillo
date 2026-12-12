package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class LadOperationStatusTest {

    private Stage stage;
    private LadOperationStatus status;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Words.setLocale(Locale.ENGLISH);
            status = new LadOperationStatus();
            stage = new Stage();
            stage.setScene(new Scene(new VBox(status), 300, 100));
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
    public void aFastJobShowsOnlyItsResult() throws Exception {
        fx(() -> {
            status.working("Saving");
            assertFalse("not yet", status.isVisible());
            assertTrue("its room is kept", status.isManaged());
            status.done("Saved");
            assertTrue(status.isVisible());
            assertEquals("Done: Saved", status.getAccessibleText());
            return null;
        });
    }

    @Test
    public void aSlowJobShowsTheSpinnerThenDoneGoes() throws Exception {
        fx(() -> {
            status.setDoneTime(Duration.millis(200));
            status.working("Saving");
            return null;
        });
        Thread.sleep(350);
        fx(() -> {
            assertTrue(status.isVisible());
            assertEquals("Working: Saving", status.getAccessibleText());
            status.done("Saved");
            return null;
        });
        Thread.sleep(450);
        assertEquals(LadOperationStatus.State.IDLE, fx(status::getState));
        assertEquals("", fx(status::getText));
    }

    @Test
    public void aFailureStaysAndCopiesItsDetails() throws Exception {
        fx(() -> {
            status.failed("Could not save", "The disk is full.");
            assertEquals(LadOperationStatus.State.FAILED, status.getState());
            assertTrue(status.isFocusTraversable());
            status.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C, false,
                    !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac"), false,
                    System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac")));
            assertEquals("Could not save\nThe disk is full.", Clipboard.getSystemClipboard().getString());
            status.clear();
            assertNull(status.getAccessibleText());
            status.setCollapseWhenIdle(true);
            assertFalse("collapsed when idle", status.isManaged());
            return null;
        });
    }

    @Test
    public void aTimeoutTurnsToFailed() throws Exception {
        fx(() -> {
            status.setTimeout(Duration.millis(200));
            status.working("Sending");
            return null;
        });
        Thread.sleep(450);
        assertEquals(LadOperationStatus.State.FAILED, fx(status::getState));
        assertEquals("This took too long", fx(status::getText));
    }

    @Test
    public void followsATask() throws Exception {
        CountDownLatch go = new CountDownLatch(1);
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                updateMessage("Exporting");
                go.await(5, TimeUnit.SECONDS);
                throw new IllegalStateException("No room left");
            }
        };
        fx(() -> {
            status.setShowDelay(Duration.ZERO);
            status.watch(task);
            return null;
        });
        new Thread(task).start();
        Thread.sleep(300);
        assertEquals(LadOperationStatus.State.WORKING, fx(status::getState));
        go.countDown();
        Thread.sleep(300);
        assertEquals(LadOperationStatus.State.FAILED, fx(status::getState));
        assertEquals("No room left", fx(status::getDetails));
    }
}
