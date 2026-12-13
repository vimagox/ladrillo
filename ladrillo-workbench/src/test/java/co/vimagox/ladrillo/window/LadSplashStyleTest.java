package co.vimagox.ladrillo.window;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Iterator;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The splash's name, version, status and step marks in each state, read from what JavaFX resolved. */
public class LadSplashStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadSplash splash() {
        LadSplash s = new LadSplash("Kitchen", null);
        s.setVersion("2.1");
        s.setShowSteps(true);
        s.addStep("Reading recipes", p -> { });
        s.addStep("Weighing flour", p -> { });
        new Scene(new StackPane(s));
        s.applyCss();
        s.layout();
        return s;
    }

    private static Color fill(Node mark, String state) {
        return Color.web(ResolvedLook.read(mark.getParent()).states(state).part(".mark").look().fills().get(0)
                .colour());
    }

    @Test
    public void theNameIsLargeAndBoldTheVersionQuieter() throws Exception {
        fx(() -> {
            LadSplash s = splash();
            Label title = (Label) s.lookup(".title");
            Label version = (Label) s.lookup(".version");
            assertEquals(Font.getDefault().getSize() * 1.6, title.getFont().getSize(), 0.1);
            assertTrue("bold", title.getFont().getStyle().toLowerCase().contains("bold")
                    || title.getFont().getName().toLowerCase().contains("bold"));
            Color t = (Color) title.getTextFill();
            Color v = (Color) version.getTextFill();
            assertTrue("the version is paler", v.getBrightness() > t.getBrightness());
            return null;
        });
    }

    @Test
    public void eachStepsMarkAndAFailureInRed() throws Exception {
        fx(() -> {
            LadSplash s = splash();
            Iterator<Node> marks = s.lookupAll(".mark").iterator();
            Node mark = marks.next();
            assertEquals("pending: a ring", 2, ResolvedLook.of(mark).fills().size());
            assertEquals("running: the accent", Color.web("#0096C9"), fill(mark, "running"));
            assertEquals("done: green", Color.web("#2E7D32"), fill(mark, "done"));
            assertEquals("failed: red", Color.web("#C62828"), fill(mark, "failed"));
            Label status = (Label) s.lookup(".status");
            String red = ResolvedLook.read(s).states("failed").part(".status").look().text();
            assertEquals(Color.web("#C62828"), Color.web(red));
            assertNotEquals(Color.web("#C62828"), status.getTextFill());
            return null;
        });
    }

    @Test
    public void theLadrilloThemeAndAnAppsColours() throws Exception {
        fx(() -> {
            LadSplash s = splash();
            Node mark = s.lookupAll(".mark").iterator().next();
            s.getScene().getStylesheets().add(LadSplash.class.getResource("/co/vimagox/ladrillo/ladrillo.css")
                    .toExternalForm());
            assertEquals("running: Plum", Color.web("#9B2C8F"), fill(mark, "running"));
            File f = File.createTempFile("splash", ".css");
            f.deleteOnExit();
            Files.write(f.toPath(), ".lad-splash { -lad-success: #00695C; -lad-error: #AD1457; }"
                    .getBytes(StandardCharsets.UTF_8));
            s.getScene().getStylesheets().add(f.toURI().toString());
            assertEquals(Color.web("#00695C"), fill(mark, "done"));
            assertEquals(Color.web("#AD1457"), fill(mark, "failed"));
            assertNull("pending: round, not a shape", ((Region) mark).getShape());
            return null;
        });
    }
}
