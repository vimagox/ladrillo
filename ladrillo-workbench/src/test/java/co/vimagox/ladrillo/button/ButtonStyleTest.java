package co.vimagox.ladrillo.button;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The buttons' kinds and states, read from what JavaFX resolved, against Modena's own buttons. */
public class ButtonStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static String fills(Button b) {
        return String.valueOf(ResolvedLook.of(b).fills());
    }

    private static VBox laidOut(String sheet, javafx.scene.Node... nodes) {
        VBox root = new VBox(nodes);
        Scene scene = new Scene(root, 300, 400);
        if (sheet != null) {
            scene.getStylesheets().add(sheet);
        }
        root.applyCss();
        root.layout();
        return root;
    }

    @Test
    public void eachKindFromModenasLooks() throws Exception {
        fx(() -> {
            Button plain = new Button("Save");
            Button modenaDefault = new Button("Save");
            modenaDefault.setDefaultButton(true);
            Hyperlink link = new Hyperlink("Save");
            LadButton normal = LadButton.of("Save");
            LadButton primary = LadButton.of("Save").kind(ButtonKind.PRIMARY);
            LadButton destructive = LadButton.of("Delete").kind(ButtonKind.DESTRUCTIVE);
            LadButton quiet = LadButton.of("Save").kind(ButtonKind.QUIET);
            LadButton asLink = LadButton.of("Save").kind(ButtonKind.LINK);
            laidOut(null, plain, modenaDefault, link, normal, primary, destructive, quiet, asLink);
            assertEquals("default: Modena's button", fills(plain), fills(normal));
            assertEquals("primary: Modena's default button", fills(modenaDefault), fills(primary));
            Color body = Color.web(ResolvedLook.of(destructive).fills().get(3).colour());
            assertTrue("destructive: a red body", body.getRed() > body.getGreen() + 0.2);
            assertTrue("and light text on it", ((Color) destructive.getTextFill()).getBrightness() > 0.8);
            assertTrue("quiet: flat at rest", ResolvedLook.of(quiet).fills().stream()
                    .allMatch(f -> Color.web(f.colour()).getOpacity() == 0));
            Color modena = (Color) link.getTextFill();
            Color ours = (Color) asLink.getTextFill();
            assertEquals("link: a hyperlink's hue", modena.getHue(), ours.getHue(), 2);
            assertTrue("darker, to read at 4.5:1", ours.getBrightness() < modena.getBrightness());
            return null;
        });
    }

    @Test
    public void busyIsNotFaded() throws Exception {
        CountDownLatch hold = new CountDownLatch(1);
        fx(() -> {
            LadButton idle = LadButton.of("Fetch");
            LadButton busy = LadButton.of("Fetch").action(() -> hold.await(5, TimeUnit.SECONDS));
            Button disabled = new Button("Fetch");
            disabled.setDisable(true);
            VBox root = laidOut(null, idle, busy, disabled);
            busy.fire();
            root.applyCss();
            assertEquals("full strength", 1, busy.getOpacity(), 0);
            assertTrue("a disabled button is faded", disabled.getOpacity() < 1);
            assertEquals("the same look", fills(idle), fills(busy));
            assertEquals("the wait cursor", javafx.scene.Cursor.WAIT, ResolvedLook.of(busy).cursor());
            return null;
        });
        hold.countDown();
    }

    @Test
    public void theAttentionDotAndAnAppsDanger() throws Exception {
        fx(() -> {
            File css = File.createTempFile("buttons", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-button { -lad-danger: #6A1B9A; -lad-attention: #E65100; }"
                    .getBytes(StandardCharsets.UTF_8));
            LadButton update = LadButton.of("Update now");
            update.setAttention(true);
            LadButton delete = LadButton.of("Delete").kind(ButtonKind.DESTRUCTIVE);
            LadButton purpleRef = LadButton.of("Delete");
            purpleRef.setStyle("-fx-base: #6A1B9A;");
            laidOut(css.toURI().toString(), update, delete, purpleRef);
            assertEquals(Color.web("#E65100"), update.dot().getFill());
            assertEquals(fills(purpleRef), fills(delete));
            return null;
        });
    }
}
