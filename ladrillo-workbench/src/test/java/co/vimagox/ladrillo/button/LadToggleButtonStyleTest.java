package co.vimagox.ladrillo.button;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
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

/** The toggle's looks, on and off, read from what JavaFX resolved, against Modena's own toggle button. */
public class LadToggleButtonStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static String fills(javafx.scene.Node n) {
        return String.valueOf(ResolvedLook.of(n).fills());
    }

    private static VBox laidOut(javafx.scene.Node... nodes) {
        VBox root = new VBox(nodes);
        new Scene(root, 300, 400);
        root.applyCss();
        root.layout();
        return root;
    }

    private static LadToggleButton toggle(boolean on) {
        LadToggleButton t = new LadToggleButton("Show the panel", "Hide the panel");
        t.setSelected(on);
        return t;
    }

    private static ToggleButton modena(boolean on) {
        ToggleButton t = new ToggleButton("Show the panel");
        t.setSelected(on);
        return t;
    }

    @Test
    public void onAndOffAsModenasToggle() throws Exception {
        fx(() -> {
            ToggleButton modenaOff = modena(false);
            ToggleButton modenaOn = modena(true);
            LadToggleButton off = toggle(false);
            LadToggleButton on = toggle(true);
            laidOut(modenaOff, modenaOn, off, on);
            assertEquals("off: Modena's toggle", fills(modenaOff), fills(off));
            assertEquals("on: Modena's pressed-in toggle", fills(modenaOn), fills(on));
            assertNotEquals("on and off look apart", fills(off), fills(on));
            assertEquals("the same border", ResolvedLook.of(modenaOn).border(), ResolvedLook.of(on).border());
            assertEquals("the text's colour", modenaOn.getTextFill(), on.getTextFill());
            assertEquals("on: its own text", "Hide the panel", on.getText());
            return null;
        });
    }

    @Test
    public void kindsOnAToggle() throws Exception {
        fx(() -> {
            LadToggleButton plain = toggle(false);
            LadToggleButton primary = toggle(false);
            primary.setKind(ButtonKind.PRIMARY);
            LadToggleButton quiet = toggle(false);
            quiet.setKind(ButtonKind.QUIET);
            LadToggleButton quietOn = toggle(true);
            quietOn.setKind(ButtonKind.QUIET);
            LadButton primaryButton = LadButton.of("Show the panel").kind(ButtonKind.PRIMARY);
            laidOut(plain, primary, quiet, quietOn, primaryButton);
            assertEquals("primary: the primary button's look", fills(primaryButton), fills(primary));
            assertTrue("quiet: flat when off", ResolvedLook.of(quiet).fills().stream()
                    .allMatch(f -> Color.web(f.colour()).getOpacity() == 0));
            assertFalse("quiet: a fill when on, so on shows", ResolvedLook.of(quietOn).fills().stream()
                    .allMatch(f -> Color.web(f.colour()).getOpacity() == 0));
            return null;
        });
    }

    @Test
    public void darkAndAnAppsOwnColour() throws Exception {
        fx(() -> {
            LadToggleButton on = toggle(true);
            LadToggleButton off = toggle(false);
            VBox root = laidOut(on, off);
            root.setStyle("-fx-base: #2b2b2b; -fx-background: #1f1f1f;");
            root.applyCss();
            assertTrue("dark: light text when off", ((Color) off.getTextFill()).getBrightness() > 0.8);
            assertTrue("dark: light text when on", ((Color) on.getTextFill()).getBrightness() > 0.8);

            root.setStyle("");
            root.applyCss();
            String modenaOn = fills(on);
            String modenaOff = fills(off);
            File css = File.createTempFile("toggle", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-toggle-button:selected { -fx-base: #2E7D32; }\n".getBytes(StandardCharsets.UTF_8));
            root.getScene().getStylesheets().add(css.toURI().toString());
            root.applyCss();
            assertNotEquals("an app's colour for on", modenaOn, fills(on));
            assertEquals("and off keeps Modena's", modenaOff, fills(off));
            return null;
        });
    }
}
