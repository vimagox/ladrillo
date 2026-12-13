package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.StateStore;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static co.vimagox.ladrillo.window.Support.fx;
import static org.junit.Assert.*;

public class WindowGeometryTest {

    private static final Rectangle2D MAIN = new Rectangle2D(0, 25, 1440, 875);
    private static final Rectangle2D LEFT = new Rectangle2D(-1920, 0, 1920, 1040);

    private static List<Rectangle2D> one() {
        return Collections.singletonList(MAIN);
    }

    @Test
    public void aWindowOnAScreenIsKept() {
        Rectangle2D w = new Rectangle2D(100, 100, 800, 600);
        assertEquals(w, WindowGeometry.fit(w, one()));
    }

    @Test
    public void aWindowOnAScreenThatIsGoneIsLost() {
        assertNull(WindowGeometry.fit(new Rectangle2D(-1500, 100, 800, 600), one()));
        assertEquals("on the screen to the left, when it is there", new Rectangle2D(-1500, 100, 800, 600),
                WindowGeometry.fit(new Rectangle2D(-1500, 100, 800, 600), Arrays.asList(MAIN, LEFT)));
    }

    @Test
    public void aTitleBarAboveTheTopIsLostTooThoughTheWindowTouchesTheScreen() {
        assertNull(WindowGeometry.fit(new Rectangle2D(100, -60, 800, 600), one()));
    }

    @Test
    public void tooBigIsMadeToFitAndHangingOutIsMovedIn() {
        assertEquals(new Rectangle2D(0, 25, 1440, 875), WindowGeometry.fit(new Rectangle2D(0, 30, 3000, 2000), one()));
        assertEquals(new Rectangle2D(1440 - 800, 100, 800, 600),
                WindowGeometry.fit(new Rectangle2D(1200, 100, 800, 600), one()));
        assertEquals("never smaller than the minimum", new Rectangle2D(100, 100, 200, 200),
                WindowGeometry.fit(new Rectangle2D(100, 100, 50, 50), one()));
    }

    @Test
    public void readsAndWritesAsText() {
        WindowGeometry.Geometry g = new WindowGeometry.Geometry(new Rectangle2D(-10, 20, 300, 400), true);
        WindowGeometry.Geometry back = WindowGeometry.Geometry.fromText(g.toText());
        assertEquals(g.getBounds(), back.getBounds());
        assertTrue(back.isMaximized());
        assertNull(WindowGeometry.Geometry.fromText("not,a,place"));
    }

    @Test
    public void rememberedAcrossRuns() throws Exception {
        StateStore store = StateStore.inMemory();
        Stage first = fx(() -> {
            Stage s = new Stage();
            s.setScene(new Scene(new Pane(), 300, 200));
            WindowGeometry.remember(s, store, "main");
            s.show();
            s.setX(40);
            s.setY(60);
            s.setWidth(420);
            s.setHeight(320);
            return s;
        });
        Thread.sleep(500);
        fx(() -> {
            first.hide();
            return null;
        });
        assertNotNull(store.get("main"));
        fx(() -> {
            Stage again = new Stage();
            again.setScene(new Scene(new Pane(), 300, 200));
            WindowGeometry.remember(again, store, "main");
            Rectangle2D expected = WindowGeometry.fit(new Rectangle2D(40, 60, 420, 320), WindowGeometry.screens());
            if (expected != null) {
                assertEquals(expected.getMinX(), again.getX(), 0.5);
                assertEquals(expected.getWidth(), again.getWidth(), 0.5);
            }
            return null;
        });
    }
}
