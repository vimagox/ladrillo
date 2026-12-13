package co.vimagox.ladrillo.nav;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The breadcrumb's faint parents and bold current step, read from what JavaFX resolved. */
public class LadBreadcrumbStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadBreadcrumb<String> crumb(String rootStyle) {
        LadBreadcrumb<String> c = new LadBreadcrumb<>("Home", "Kitchen", "Bread");
        VBox root = new VBox(c);
        root.setStyle(rootStyle);
        new Scene(root, 400, 60);
        root.applyCss();
        root.layout();
        return c;
    }

    private static Labeled step(LadBreadcrumb<String> c, int i) {
        return (Labeled) c.lookupAll(".lad-breadcrumb-step").stream()
                .filter(n -> !n.getStyleClass().contains("lad-breadcrumb-overflow")).toArray()[i];
    }

    private static double contrast(Color a, Color b) {
        double la = lum(a);
        double lb = lum(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double lum(Color c) {
        return 0.2126 * lin(c.getRed()) + 0.7152 * lin(c.getGreen()) + 0.0722 * lin(c.getBlue());
    }

    private static double lin(double v) {
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    @Test
    public void parentsFaintButReadableTheCurrentStepBoldInTheTextColour() throws Exception {
        fx(() -> {
            LadBreadcrumb<String> c = crumb("");
            Color parent = (Color) step(c, 0).getTextFill();
            Color current = (Color) step(c, 2).getTextFill();
            Color background = Color.web("#F4F4F4");
            assertNotEquals(parent, current);
            assertTrue("a parent reads at 4.5:1", contrast(parent, background) >= 4.5);
            assertTrue(current.getBrightness() < 0.3);
            assertTrue("bold", step(c, 2).getFont().getStyle().toLowerCase().contains("bold"));
            assertEquals(javafx.scene.Cursor.HAND, ResolvedLook.of(step(c, 0)).cursor());
            SVGPath chevron = (SVGPath) c.lookup(".lad-breadcrumb-separator");
            assertEquals(parent, chevron.getFill());
            return null;
        });
    }

    @Test
    public void onADarkThemeTheParentsStayFaintAndLight() throws Exception {
        fx(() -> {
            LadBreadcrumb<String> c = crumb("-fx-base: #303030; -fx-background: #2B2B2B;");
            Color parent = (Color) step(c, 0).getTextFill();
            Color current = (Color) step(c, 2).getTextFill();
            assertTrue(current.getBrightness() > 0.8);
            assertTrue(parent.getBrightness() < current.getBrightness());
            assertTrue(contrast(parent, Color.web("#2B2B2B")) >= 4.5);
            return null;
        });
    }
}
