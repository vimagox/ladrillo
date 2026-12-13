package co.vimagox.ladrillo.window;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.pane.LadStatusPill;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The status pill's dots and the window frame's card, read from what JavaFX resolved. */
public class WindowStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Test
    public void eachStatusItsDotAndTheBadgeReadable() throws Exception {
        fx(() -> {
            String[][] expected = {{"GOOD", "#2E7D32"}, {"WARNING", "#B26A00"}, {"ERROR", "#C62828"},
                    {"BUSY", "#0096C9"}};
            for (String[] e : expected) {
                LadStatusPill p = new LadStatusPill("Sync", LadStatusPill.Status.valueOf(e[0]));
                p.pulseProperty().unbind();
                p.pulseProperty().set(false);
                HBox root = new HBox(p);
                new Scene(root);
                root.applyCss();
                assertEquals(e[0], Color.web(e[1]), p.dot().getFill());
            }
            LadStatusPill p = new LadStatusPill("Mail", LadStatusPill.Status.NEUTRAL);
            p.setCount(3);
            HBox root = new HBox(p);
            new Scene(root);
            root.applyCss();
            Label badge = (Label) p.lookup(".badge");
            assertEquals(Color.WHITE, badge.getTextFill());
            assertEquals(Color.web("#C62828"), Color.web(ResolvedLook.of(badge).fills().get(0).colour()));
            assertEquals("flat", 0, Color.web(ResolvedLook.of(p).fills().get(0).colour()).getOpacity(), 0);
            return null;
        });
    }

    @Test
    public void theFramesCardAndAnAppsBorder() throws Exception {
        fx(() -> {
            LadWindowFrame frame = new LadWindowFrame(new HBox(new Label("Body")));
            Scene scene = new Scene(frame);
            frame.applyCss();
            frame.layout();
            assertEquals(Color.web("#F4F4F4"), Color.web(ResolvedLook.of(frame.lookup(".surface")).fills().get(0)
                    .colour()));
            assertNotNull(frame.lookup(".surface").getEffect());
            File f = File.createTempFile("frame", ".css");
            f.deleteOnExit();
            Files.write(f.toPath(), ".lad-window-frame { -lad-window-border: #6A1B9A; -lad-window-radius: 4; }"
                    .getBytes(StandardCharsets.UTF_8));
            scene.getStylesheets().add(f.toURI().toString());
            frame.applyCss();
            javafx.scene.layout.Region edge = (javafx.scene.layout.Region) frame.lookup(".edge");
            assertEquals(Color.web("#6A1B9A"), edge.getBorder().getStrokes().get(0).getTopStroke());
            assertEquals(4, frame.radiusProperty().get(), 0);
            return null;
        });
    }
}
