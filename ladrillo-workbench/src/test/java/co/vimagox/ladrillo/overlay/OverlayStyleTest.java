package co.vimagox.ladrillo.overlay;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.Motion;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;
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

/** The overlays' looks, read from what JavaFX resolved: the veil and the card in the theme's background, the danger red. */
public class OverlayStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static String sheet(String css) throws Exception {
        File f = File.createTempFile("overlay", ".css");
        f.deleteOnExit();
        Files.write(f.toPath(), css.getBytes(StandardCharsets.UTF_8));
        return f.toURI().toString();
    }

    private static Color first(Region r) {
        return Color.web(ResolvedLook.of(r).fills().get(0).colour());
    }

    private static Region[] shown(String... sheets) {
        Motion.setEnabled(false);
        LadBusyOverlay busy = new LadBusyOverlay(new Label("Content"));
        busy.setShowDelay(Duration.ZERO);
        Region plain = new Region();
        StackPane host = new StackPane(new VBox(busy, plain));
        Stage stage = new Stage();
        Scene scene = new Scene(host, 500, 400);
        scene.getStylesheets().addAll(sheets);
        stage.setScene(scene);
        stage.show();
        busy.setBusy(true);
        LadConfirmOverlay card = new LadConfirmOverlay().title("Delete the list?").message("It cannot be undone.")
                .secondary("Cancel", null).destructive("Delete", c -> c.close()).show(host);
        host.applyCss();
        host.layout();
        plain.setStyle("-fx-background-color: -fx-background;");
        plain.applyCss();
        Region[] r = {busy.veil(), card.card(), (Region) card.lookup(".scrim"), plain, card.buttonFor("destructive"),
                card.buttonFor("secondary")};
        stage.hide();
        Motion.setEnabled(true);
        return r;
    }

    @Test
    public void theVeilAndTheCardInTheBackgroundColour() throws Exception {
        fx(() -> {
            Region[] r = shown();
            assertEquals("the veil: the background", first(r[3]), first(r[0]));
            assertEquals("seen through", 0.7, r[0].getOpacity(), 0.01);
            assertEquals("the card: the background inside its border",
                    first(r[3]), Color.web(ResolvedLook.of(r[1]).fills().get(1).colour()));
            assertTrue("the scrim dims", first(r[2]).getOpacity() > 0.2 && first(r[2]).getBrightness() < 0.1);
            assertEquals("the destructive word in the danger red", Color.web("#C62828"), ((Button) r[4]).getTextFill());
            assertNotEquals(((Button) r[5]).getTextFill(), ((Button) r[4]).getTextFill());
            return null;
        });
    }

    @Test
    public void aDarkThemeGetsADarkVeil() throws Exception {
        fx(() -> {
            Region[] r = shown(sheet(".root { -fx-base: #2B2B2B; -fx-background: #1E1E1E; }"));
            assertEquals(Color.web("#1E1E1E"), first(r[0]));
            return null;
        });
    }

    @Test
    public void anAppSetsTheDangerAndTheScrim() throws Exception {
        fx(() -> {
            Region[] r = shown(sheet(".lad-confirm-overlay { -lad-danger: #8E1B5A; -lad-scrim: rgba(20, 0, 40, 0.5); }"));
            assertEquals(Color.web("#8E1B5A"), ((Button) r[4]).getTextFill());
            assertEquals(String.valueOf(Color.web("rgba(20, 0, 40, 0.5)")), String.valueOf(first(r[2])));
            return null;
        });
    }

    private static Color alertGlyph(String... sheets) {
        Stage stage = new Stage();
        StackPane host = new StackPane(new Label("Content"));
        Scene scene = new Scene(host, 500, 400);
        scene.getStylesheets().addAll(sheets);
        stage.setScene(scene);
        stage.show();
        LadConfirmOverlay card = new LadConfirmOverlay().title("Leave without saving?").secondary("Stay", null);
        card.setGraphic(LadConfirmOverlay.alertGlyph());
        card.show(host);
        host.applyCss();
        Color fill = (Color) ((SVGPath) card.lookup(".alert-glyph")).getFill();
        stage.hide();
        return fill;
    }

    @Test
    public void theAlertGlyphTakesTheWarningColourAnAppCanSet() throws Exception {
        fx(() -> {
            assertEquals(Color.web("#B26A00"), alertGlyph());
            assertEquals(Color.web("#7A4D9E"), alertGlyph(sheet(".lad-confirm-overlay { -lad-warning: #7A4D9E; }")));
            return null;
        });
    }
}
