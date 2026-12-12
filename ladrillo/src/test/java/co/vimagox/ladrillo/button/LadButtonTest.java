package co.vimagox.ladrillo.button;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.overlay.LadConfirmOverlay;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class LadButtonTest {

    private Stage stage;

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Before
    public void words() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            Motion.setEnabled(false);
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            if (stage != null) {
                stage.hide();
            }
            Words.reset();
            Motion.setEnabled(true);
            return null;
        });
    }

    private void show(javafx.scene.Parent root) {
        stage = new Stage();
        stage.setScene(new Scene(root, 400, 300));
        stage.show();
    }

    private static void waitFor(Callable<Boolean> condition) throws Exception {
        for (int i = 0; i < 100 && !fx(condition); i++) {
            Thread.sleep(30);
        }
    }

    @Test
    public void busyWhileItsWorkRunsNeverTwiceAndAlwaysBack() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger started = new AtomicInteger();
        List<Object> results = new ArrayList<>();
        LadButton fetch = fx(() -> LadButton.of("Fetch").busyText("Fetching").action(() -> {
            started.incrementAndGet();
            release.await(5, TimeUnit.SECONDS);
            return "42 rows";
        }).onDone(results::add));
        fx(() -> {
            fetch.fire();
            assertEquals(LadButton.State.BUSY, fetch.getState());
            assertEquals("Fetching", fetch.getText());
            assertFalse("busy is not disabled", fetch.isDisabled());
            assertTrue(fetch.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("busy")));
            fetch.fire();
            return null;
        });
        release.countDown();
        waitFor(() -> fetch.getState() != LadButton.State.BUSY);
        assertEquals(1, started.get());
        assertEquals("[42 rows]", fx(results::toString));
        assertEquals("its own text again", "Fetch", fx(fetch::getText));
    }

    @Test
    public void aFailureStaysWithItsReasonUntilTheNextPress() throws Exception {
        List<Throwable> failures = new ArrayList<>();
        LadButton send = fx(() -> LadButton.of("Send").action(() -> {
            throw new IllegalStateException("No connection");
        }).onFailed(failures::add));
        fx(() -> {
            send.fire();
            return null;
        });
        waitFor(() -> send.getState() == LadButton.State.FAILED);
        assertEquals("No connection", fx(() -> failures.get(0).getMessage()));
        assertEquals("No connection", fx(() -> co.vimagox.ladrillo.Tooltips.get(send).getText()));
        assertEquals("Send", fx(send::getText));
    }

    @Test
    public void doneTextForAMoment() throws Exception {
        LadButton copy = fx(() -> {
            LadButton b = LadButton.of("Copy").doneText("Copied").action(() -> "x");
            b.setDoneTime(Duration.millis(300));
            return b;
        });
        fx(() -> {
            copy.fire();
            return null;
        });
        waitFor(() -> copy.getState() == LadButton.State.DONE);
        assertEquals("Copied", fx(copy::getText));
        waitFor(() -> copy.getState() == LadButton.State.IDLE);
        assertEquals("Copy", fx(copy::getText));
    }

    @Test
    public void aCancellableButtonCancels() throws Exception {
        CountDownLatch never = new CountDownLatch(1);
        LadButton capture = fx(() -> {
            LadButton b = LadButton.of("Capture").task(() -> new Task<Void>() {
                @Override
                protected Void call() throws Exception {
                    never.await(10, TimeUnit.SECONDS);
                    return null;
                }
            });
            b.setCancellable(true);
            return b;
        });
        fx(() -> {
            capture.fire();
            assertEquals("Cancel", capture.getText());
            capture.fire();
            return null;
        });
        waitFor(() -> capture.getState() == LadButton.State.IDLE);
        assertEquals("Capture", fx(capture::getText));
        never.countDown();
    }

    @Test
    public void asksFirst() throws Exception {
        AtomicInteger ran = new AtomicInteger();
        LadButton delete = fx(() -> {
            LadButton b = LadButton.of("Delete").kind(ButtonKind.DESTRUCTIVE).confirm("Delete the list?")
                    .action(() -> ran.incrementAndGet());
            show(new StackPane(new HBox(b)));
            return b;
        });
        fx(() -> {
            delete.fire();
            assertEquals("not yet", LadButton.State.IDLE, delete.getState());
            LadConfirmOverlay card = (LadConfirmOverlay) stage.getScene().getRoot().lookup(".lad-confirm-overlay");
            assertNotNull(card);
            ((Button) card.lookup(".destructive")).fire();
            return null;
        });
        waitFor(() -> ran.get() == 1);
        assertEquals(1, ran.get());
    }

    @Test
    public void kindsIconsAndAttention() throws Exception {
        fx(() -> {
            LadButton b = LadButton.of("Save").kind(ButtonKind.PRIMARY);
            assertTrue(b.getStyleClass().contains("primary"));
            b.setKind(ButtonKind.QUIET);
            assertFalse(b.getStyleClass().contains("primary"));
            assertTrue(b.getStyleClass().contains("quiet"));
            SVGPath glyph = new SVGPath();
            glyph.setContent("M0 0h10v10H0z");
            LadButton zoom = LadButton.icon(glyph, "Zoom in");
            assertEquals("Zoom in", zoom.getAccessibleText());
            assertEquals("Zoom in", co.vimagox.ladrillo.Tooltips.get(zoom).getText());
            try {
                LadButton.icon(new SVGPath(), " ");
                fail("an icon-only button needs a name");
            } catch (IllegalArgumentException expected) {
                // as wanted
            }
            show(new HBox(b));
            stage.getScene().getRoot().layout();
            assertFalse(b.dot().isVisible());
            b.setAttention(true);
            stage.getScene().getRoot().layout();
            assertTrue(b.dot().isVisible());
            assertTrue("the dot inside the button", b.dot().getBoundsInParent().getMaxX() <= b.getWidth());
            return null;
        });
    }

    @Test
    public void widthsThatHoldStill() throws Exception {
        fx(() -> {
            LadButton scan = LadButton.of("Scan").widthFor("Scanning", "Scan again");
            LadButton plain = LadButton.of("Scan");
            LadButton ok = LadButton.of("OK");
            LadButton cancel = LadButton.of("Cancel the changes");
            HBox row = new HBox(scan, plain, ok, cancel);
            show(row);
            LadButton.sameWidth(ok, cancel);
            row.applyCss();
            row.layout();
            double w = scan.getWidth();
            assertTrue(w > plain.getWidth());
            scan.setText("Scan again");
            row.layout();
            assertEquals("does not move", w, scan.getWidth(), 0.5);
            assertEquals(cancel.getWidth(), ok.getWidth(), 0.5);
            return null;
        });
    }

    @Test
    public void aToggleWithTwoTextsAndTwoNames() throws Exception {
        fx(() -> {
            LadToggleButton lock = new LadToggleButton("Lock", "Unlock");
            assertEquals("Lock", lock.getText());
            lock.setSelected(true);
            assertEquals("Unlock", lock.getText());
            SVGPath g = new SVGPath();
            g.setContent("M0 0h10v10H0z");
            LadToggleButton panel = LadToggleButton.icon(g, "Show the panel", "Hide the panel");
            assertEquals("Show the panel", panel.getAccessibleText());
            panel.setSelected(true);
            assertEquals("Hide the panel", panel.getAccessibleText());
            assertEquals("Hide the panel", co.vimagox.ladrillo.Tooltips.get(panel).getText());
            HBox row = new HBox(lock);
            show(row);
            row.applyCss();
            row.layout();
            double w = lock.getWidth();
            lock.setSelected(false);
            row.layout();
            assertEquals(w, lock.getWidth(), 0.5);
            return null;
        });
    }
}
