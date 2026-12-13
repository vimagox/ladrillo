package co.vimagox.ladrillo.overlay;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.Motion;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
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

/** The coach mark's accent edge and arrow, read from what JavaFX resolved. */
public class LadCoachMarkStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadCoachMark mark(String... sheets) {
        Motion.setEnabled(false);
        Button target = new Button("Start");
        target.relocate(40, 40);
        Pane root = new Pane(target);
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 300, 200));
        stage.getScene().getStylesheets().addAll(sheets);
        stage.show();
        root.applyCss();
        root.layout();
        LadCoachMark m = new LadCoachMark().show(target, "Start here");
        root.applyCss();
        root.layout();
        Motion.setEnabled(true);
        return m;
    }

    @Test
    public void theEdgeAndTheArrowAreTheAccent() throws Exception {
        fx(() -> {
            LadCoachMark m = mark();
            assertEquals(Color.web("#0096C9"), Color.web(ResolvedLook.of(m.lookup(".card")).fills().get(0).colour()));
            assertEquals(Color.web("#FFFFFF"), Color.web(ResolvedLook.of(m.lookup(".card")).fills().get(1).colour()));
            assertEquals(Color.web("#0096C9"), ((SVGPath) m.lookup(".arrow")).getFill());
            m.getScene().getWindow().hide();
            return null;
        });
    }

    @Test
    public void anAppSetsTheEdge() throws Exception {
        fx(() -> {
            File f = File.createTempFile("coach", ".css");
            f.deleteOnExit();
            Files.write(f.toPath(), ".lad-coach-mark { -lad-coach-mark-edge: #6A1B9A; }".getBytes(StandardCharsets.UTF_8));
            LadCoachMark m = mark(f.toURI().toString());
            assertEquals(Color.web("#6A1B9A"), ((SVGPath) m.lookup(".arrow")).getFill());
            m.getScene().getWindow().hide();
            return null;
        });
    }
}
