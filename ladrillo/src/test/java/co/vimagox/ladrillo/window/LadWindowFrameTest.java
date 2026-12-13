package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.Motion;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.junit.Test;

import static co.vimagox.ladrillo.window.Support.fx;
import static org.junit.Assert.*;

public class LadWindowFrameTest {

    @Test
    public void theFrameIsTheRootAndHoldsTheContent() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Stage stage = new Stage();
            Label header = new Label("Header");
            VBox content = new VBox(header, new Label("Body"));
            LadWindowFrame frame = LadWindowFrame.install(stage, content);
            boolean transparent = Platform.isSupported(ConditionalFeature.TRANSPARENT_WINDOW);
            assertEquals(transparent ? StageStyle.TRANSPARENT : StageStyle.UNDECORATED, stage.getStyle());
            assertEquals(transparent, frame.isSupported());
            assertSame(frame, stage.getScene().getRoot());
            stage.show();
            frame.applyCss();
            frame.layout();
            assertTrue(frame.getChildrenUnmodifiable().stream().anyMatch(n -> n instanceof StackPane
                    && ((StackPane) n).getChildren().contains(content)));
            if (transparent) {
                assertTrue("a margin for the shadow", frame.contentBounds().getMinY() > 0);
                assertEquals(10, frame.radiusProperty().get(), 0);
            } else {
                assertTrue(frame.getPseudoClassStates().contains(PseudoClass.getPseudoClass("unsupported")));
                assertEquals(0, frame.contentBounds().getMinY(), 0);
            }
            stage.setMaximized(true);
            frame.applyCss();
            assertTrue(frame.getPseudoClassStates().contains(PseudoClass.getPseudoClass("maximized")));
            assertEquals("no corners while maximized", 0, frame.radiusProperty().get(), 0);
            stage.setMaximized(false);
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    @Test
    public void aMoveHandleMovesTheWindow() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Stage stage = new Stage();
            Label header = new Label("Header");
            LadWindowFrame frame = LadWindowFrame.install(stage, new VBox(header));
            frame.getMoveHandles().add(header);
            stage.setX(100);
            stage.setY(100);
            stage.show();
            header.fireEvent(mouse(MouseEvent.MOUSE_PRESSED, 200, 200));
            header.fireEvent(mouse(MouseEvent.MOUSE_DRAGGED, 230, 250));
            assertEquals(130, stage.getX(), 0.5);
            assertEquals(150, stage.getY(), 0.5);
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, double screenX, double screenY) {
        return new MouseEvent(type, 5, 5, screenX, screenY, MouseButton.PRIMARY, 1, false, false, false, false, true,
                false, false, true, false, true, null);
    }
}
