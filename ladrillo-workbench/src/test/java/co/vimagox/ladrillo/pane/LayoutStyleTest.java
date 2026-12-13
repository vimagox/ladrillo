package co.vimagox.ladrillo.pane;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.Motion;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The scroll fades, the quiet scroll bars, the card and the sidebar, read from what JavaFX resolved. */
public class LayoutStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static String sheet(String css) throws Exception {
        File f = File.createTempFile("layout", ".css");
        f.deleteOnExit();
        Files.write(f.toPath(), css.getBytes(StandardCharsets.UTF_8));
        return f.toURI().toString();
    }

    private static Scene scene(Node root, String... sheets) {
        Scene s = new Scene((javafx.scene.Parent) root, 300, 200);
        s.getStylesheets().addAll(sheets);
        ((javafx.scene.Parent) root).applyCss();
        ((javafx.scene.Parent) root).layout();
        return s;
    }

    @Test
    public void theFadesGoFromThePaneBackgroundToNothing() throws Exception {
        fx(() -> {
            ScrollFades fades = new ScrollFades(new ScrollPane(new Region()));
            scene(fades);
            ResolvedLook.Fill top = ResolvedLook.of(fades.lookup(".lad-scroll-fade.top")).fills().get(0);
            assertTrue(top.isGradient());
            List<String> stops = top.stops();
            assertEquals(Color.web("#F4F4F4"), Color.web(stops.get(0).split(" ")[0]));
            assertEquals(0, Color.web(stops.get(stops.size() - 1).split(" ")[0]).getOpacity(), 0);
            return null;
        });
    }

    @Test
    public void quietBarsAreSlimWithAFaintThumb() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            ListView<String> plain = new ListView<>();
            ListView<String> quiet = ScrollFades.quiet(new ListView<>());
            for (int i = 0; i < 100; i++) {
                plain.getItems().add("Row " + i);
                quiet.getItems().add("Row " + i);
            }
            Stage stage = new Stage();
            stage.setScene(new Scene(new javafx.scene.layout.HBox(plain, quiet), 400, 200));
            stage.show();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            ScrollBar a = bar(plain);
            ScrollBar b = bar(quiet);
            assertTrue("slimmer than Modena's: " + b.getWidth() + " vs " + a.getWidth(), b.getWidth() < a.getWidth());
            assertEquals("transparent", ResolvedLook.of(b).fills().isEmpty() ? "transparent"
                    : Color.web(ResolvedLook.of(b).fills().get(0).colour()).getOpacity() == 0 ? "transparent" : "drawn");
            Color thumb = Color.web(ResolvedLook.of(b.lookup(".thumb")).fills().get(0).colour());
            assertTrue("a faint dark thumb", thumb.getOpacity() < 0.5 && thumb.getBrightness() < 0.1);
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    private static ScrollBar bar(ListView<?> list) {
        for (Node n : list.lookupAll(".scroll-bar")) {
            if (n instanceof ScrollBar && ((ScrollBar) n).getOrientation() == javafx.geometry.Orientation.VERTICAL
                    && n.isVisible()) {
                return (ScrollBar) n;
            }
        }
        throw new AssertionError("no vertical bar");
    }

    @Test
    public void aCardItsEdgeAndAChosenCardTheAccent() throws Exception {
        fx(() -> {
            LadCard card = new LadCard("Bread", "Baked today", new Label("A country loaf."));
            LadCardGrid grid = new LadCardGrid(card);
            scene(new StackPane(grid));
            List<ResolvedLook.Fill> fills = ResolvedLook.of(card).fills();
            assertEquals(Color.web("#FFFFFF"), Color.web(fills.get(1).colour()));
            Color edge = Color.web(fills.get(0).colour());
            assertNotEquals(Color.web("#0096C9"), edge);
            grid.setSelectionMode(LadCardGrid.SelectionMode.SINGLE);
            grid.choose(card, false);
            card.applyCss();
            assertEquals(Color.web("#0096C9"), Color.web(ResolvedLook.of(card).fills().get(0).colour()));
            assertEquals(javafx.scene.Cursor.HAND, ResolvedLook.of(card).cursor());
            Color sub = (Color) card.subtitleLabel().getTextFill();
            assertNotEquals(card.titleLabel().getTextFill(), sub);
            return null;
        });
    }

    @Test
    public void anAppSetsTheCardAndTheFadeColours() throws Exception {
        fx(() -> {
            String css = sheet(".lad-card { -lad-card-background: #FFF8E1; } "
                    + ".lad-scroll-fades { -lad-fade-color: #FFF8E1; }");
            LadCard card = new LadCard("Bread", "", null);
            ScrollFades fades = new ScrollFades(new ScrollPane(new Region()));
            scene(new StackPane(card, fades), css);
            assertEquals(Color.web("#FFF8E1"), Color.web(ResolvedLook.of(card).fills().get(1).colour()));
            String first = ResolvedLook.of(fades.lookup(".lad-scroll-fade.top")).fills().get(0).stops().get(0);
            assertEquals(Color.web("#FFF8E1"), Color.web(first.split(" ")[0]));
            return null;
        });
    }

    @Test
    public void theSidebarsInnerEdge() throws Exception {
        fx(() -> {
            LadSidebar left = new LadSidebar(new Label("x"));
            LadSidebar right = new LadSidebar(new Label("y"));
            right.setSide(javafx.geometry.Side.RIGHT);
            scene(new javafx.scene.layout.HBox(left, right));
            javafx.scene.layout.BorderStroke ls = left.getBorder().getStrokes().get(0);
            javafx.scene.layout.BorderStroke rs = right.getBorder().getStrokes().get(0);
            assertEquals("a panel on the left: its right edge", Color.TRANSPARENT, ls.getLeftStroke());
            assertNotEquals(Color.TRANSPARENT, ls.getRightStroke());
            assertEquals("a panel on the right: its left edge", Color.TRANSPARENT, rs.getRightStroke());
            assertNotEquals(Color.TRANSPARENT, rs.getLeftStroke());
            return null;
        });
    }
}
