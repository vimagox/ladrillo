package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.Motion;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static co.vimagox.ladrillo.window.Support.fx;
import static org.junit.Assert.*;

public class LadSplashTest {

    private static boolean has(Node n, String pseudoClass) {
        return n.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    @Test
    public void theStepsRunInOrderOffTheUiThreadThenItIsDone() throws Exception {
        List<String> ran = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        CountDownLatch inSecond = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        LadSplash splash = fx(() -> {
            LadSplash s = new LadSplash("Kitchen", null);
            s.setVersion("2.1");
            s.setShowSteps(true);
            s.setMinimumTime(Duration.ZERO);
            s.addStep("Reading recipes", p -> {
                ran.add("recipes " + Platform.isFxApplicationThread());
                p.accept(0.5);
                p.accept(1);
            });
            s.addStep("Weighing flour", p -> {
                ran.add("flour");
                inSecond.countDown();
                release.await(10, TimeUnit.SECONDS);
            });
            s.setOnDone(() -> {
                ran.add("done " + Platform.isFxApplicationThread());
                done.countDown();
            });
            new Scene(new StackPane(s));
            assertEquals(LadSplash.State.READY, s.getState());
            s.start();
            assertEquals(LadSplash.State.RUNNING, s.getState());
            assertTrue(has(s, "running"));
            return s;
        });
        assertTrue(inSecond.await(10, TimeUnit.SECONDS));
        Thread.sleep(100);
        fx(() -> {
            assertEquals("Weighing flour", splash.statusProperty().get());
            assertEquals("half way, at the second of two", 0.5, splash.progressProperty().get(), 0.01);
            Node first = splash.lookupAll(".step").iterator().next();
            assertTrue(has(first, "done"));
            assertEquals("Version 2.1", ((javafx.scene.control.Label) splash.lookup(".version")).getText());
            try {
                splash.addStep("Too late", p -> { });
                fail("no steps once started");
            } catch (IllegalStateException expected) {
                // as documented
            }
            return null;
        });
        release.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals("[recipes false, flour, done true]", ran.toString());
        fx(() -> {
            assertEquals(LadSplash.State.DONE, splash.getState());
            assertEquals(1, splash.progressProperty().get(), 0);
            assertTrue(has(splash, "done"));
            return null;
        });
    }

    @Test
    public void oneStepThatDoesNotSayIsUnknownAndTheMinimumTimeHolds() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        long[] took = new long[1];
        fx(() -> {
            LadSplash s = new LadSplash("Kitchen", null);
            s.setMinimumTime(Duration.millis(600));
            s.addStep("Warming up", p -> { });
            long t0 = System.nanoTime();
            s.setOnDone(() -> {
                took[0] = (System.nanoTime() - t0) / 1_000_000;
                done.countDown();
            });
            s.start();
            assertEquals(-1, s.progressProperty().get(), 0);
            return null;
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertTrue("stayed " + took[0] + " ms", took[0] >= 550);
    }

    @Test
    public void aFailedStepStopsTheStartAndSaysWhy() throws Exception {
        CountDownLatch failed = new CountDownLatch(1);
        List<String> after = new CopyOnWriteArrayList<>();
        LadSplash splash = fx(() -> {
            LadSplash s = new LadSplash("Kitchen", null);
            s.setShowSteps(true);
            s.addStep("Reading recipes", p -> {
                throw new IllegalStateException("The recipe file is empty");
            });
            s.addStep("Weighing flour", p -> after.add("flour"));
            s.failureProperty().addListener(o -> failed.countDown());
            s.setOnDone(() -> after.add("done"));
            new Scene(new StackPane(s));
            s.start();
            return s;
        });
        assertTrue(failed.await(10, TimeUnit.SECONDS));
        Thread.sleep(200);
        List<Throwable> closed = new CopyOnWriteArrayList<>();
        fx(() -> {
            assertEquals(LadSplash.State.FAILED, splash.getState());
            assertEquals("Reading recipes did not finish: The recipe file is empty", splash.statusProperty().get());
            assertTrue(has(splash, "failed"));
            assertTrue(has(splash.lookupAll(".step").iterator().next(), "failed"));
            assertTrue(splash.lookup(".failure").isVisible());
            String details = splash.details();
            assertTrue(details.contains("IllegalStateException: The recipe file is empty"));
            assertTrue("with a report", details.contains("JavaFX"));
            splash.setOnFailed(closed::add);
            splash.close();
            return null;
        });
        assertTrue("no step after a failure, and never done", after.isEmpty());
        assertEquals(1, closed.size());
    }

    @Test
    public void shownInAFramelessWindowThatClosesWhenDone() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        javafx.stage.Stage stage = fx(() -> {
            Motion.setEnabled(false);
            LadSplash s = new LadSplash("Kitchen", null);
            s.setMinimumTime(Duration.millis(200));
            s.addStep("Warming up", p -> Thread.sleep(100));
            s.setOnDone(done::countDown);
            javafx.stage.Stage st = s.show();
            assertTrue(st.isShowing());
            assertTrue(st.getScene().getRoot() instanceof LadWindowFrame);
            return st;
        });
        assertTrue(done.await(10, TimeUnit.SECONDS));
        fx(() -> {
            assertFalse(stage.isShowing());
            Motion.setEnabled(true);
            return null;
        });
    }

    @Test
    public void closingTheImageSplashWithoutOneDoesNothing() {
        LadSplash.closeImageSplash();
    }
}
