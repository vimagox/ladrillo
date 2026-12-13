package co.vimagox.ladrillo.plot;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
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

/** The plot's area, text and the colours its canvas draws in, read from what JavaFX resolved. */
public class LadPlotStyleTest {

    private static final String[] CHART = {"#F3622D", "#FBA71B", "#57B757", "#41A9C9", "#4258C9", "#9A42C8", "#C84164",
            "#888888"};

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadPlot plot(int series) {
        LadPlot p = new LadPlot();
        p.getXAxis().setTitle("Time (min)");
        for (int k = 0; k < series; k++) {
            p.getTraces().add(new LadTrace("S" + k, Samples.of(new double[]{0, 1}, new double[]{k, k + 1})));
        }
        p.getMarkers().add(Marker.horizontal(1, "Target"));
        return p;
    }

    private static StackPane shown(LadPlot p) {
        StackPane root = new StackPane(p);
        new Scene(root, 400, 300);
        root.applyCss();
        root.layout();
        root.applyCss();
        root.layout();
        return root;
    }

    @Test
    public void theAreaIsAFieldsInsideAndTheTextIsTheTextOnTheBackground() throws Exception {
        fx(() -> {
            LadPlot p = plot(1);
            shown(p);
            ResolvedLook area = ResolvedLook.read(p).part(".plot-area").look();
            assertEquals("Modena's inner background", "#FFFFFF", area.fill());
            assertNotNull(area.border());
            ResolvedLook focused = ResolvedLook.read(p).states("focused").part(".plot-area").look();
            assertEquals("the focus colour", "#039ED3", focused.border());
            ResolvedLook tick = ResolvedLook.read(p).part(".tick-label").look();
            assertEquals("#333333", tick.text());
            ResolvedLook title = ResolvedLook.read(p).part(".axis-title").look();
            assertEquals("#333333", title.text());
            assertTrue("numbers smaller than the titles", Double.parseDouble(tick.font().replaceAll(".* ", ""))
                    < Double.parseDouble(title.font().replaceAll(".* ", "")));
            return null;
        });
    }

    @Test
    public void seriesTakeTheChartPaletteAndTheGridIsPaler() throws Exception {
        fx(() -> {
            LadPlot p = plot(9);
            shown(p);
            for (int k = 0; k < 9; k++) {
                assertEquals("series " + (k + 1), CHART[k % 8], ResolvedLook.hex(p.colorOf(p.getTraces().get(k))));
            }
            for (int k = 1; k <= 8; k++) {
                assertEquals(CHART[k - 1], ResolvedLook.read(p).part(".series-" + k).look().fill());
            }
            Color grid = Color.web(ResolvedLook.read(p).part(".grid").look().fill());
            Color minor = Color.web(ResolvedLook.read(p).part(".minor-grid").look().fill());
            assertTrue("the grid is darker than the area", grid.getBrightness() < 1);
            assertTrue("the minor grid is fainter", minor.getBrightness() > grid.getBrightness());
            assertEquals("the measurement lines in the accent", "#0096C9", ResolvedLook.read(p).part(".cursor").look().fill());
            p.getTraces().get(0).setColor(Color.web("#123456"));
            assertEquals("a colour of its own", "#123456", ResolvedLook.hex(p.colorOf(p.getTraces().get(0))));
            return null;
        });
    }

    @Test
    public void theLadrilloPaletteAndAnAppsOwnColours() throws Exception {
        fx(() -> {
            LadPlot p = plot(2);
            StackPane root = shown(p);
            root.getStylesheets().add(LadPlot.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            root.getStyleClass().add("ladrillo");
            root.applyCss();
            assertEquals("Plum", "#9B2C8F", ResolvedLook.read(p).part(".cursor").look().fill());
            assertEquals("Plum", "#9B2C8F", ResolvedLook.read(p).states("focused").part(".plot-area").look().border());

            File css = File.createTempFile("plot", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), (".lad-plot > .series-1 { -fx-background-color: #2E7D32; }\n"
                    + ".lad-plot > .plot-area { -fx-background-color: #FAFAF0; }\n").getBytes(StandardCharsets.UTF_8));
            root.getStylesheets().add(css.toURI().toString());
            root.applyCss();
            assertEquals("#2E7D32", ResolvedLook.hex(p.colorOf(p.getTraces().get(0))));
            assertEquals("#FAFAF0", ResolvedLook.read(p).part(".plot-area").look().fill());
            assertEquals("the second keeps the palette", "#FBA71B", ResolvedLook.hex(p.colorOf(p.getTraces().get(1))));
            return null;
        });
    }

    @Test
    public void darkIsThreeLookedUpColours() throws Exception {
        fx(() -> {
            LadPlot p = plot(1);
            StackPane root = shown(p);
            root.setStyle("-fx-base: #2b2b2b; -fx-background: #1f1f1f; -fx-control-inner-background: #262626;");
            root.applyCss();
            assertEquals("#262626", ResolvedLook.read(p).part(".plot-area").look().fill());
            Color text = Color.web(ResolvedLook.read(p).part(".tick-label").look().text());
            assertTrue("light text on a dark background", text.getBrightness() > 0.8);
            Color grid = Color.web(ResolvedLook.read(p).part(".grid").look().fill());
            assertTrue("a grid that shows on it", Math.abs(grid.getBrightness() - Color.web("#262626").getBrightness()) > 0.02);
            return null;
        });
    }
}
