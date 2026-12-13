package co.vimagox.ladrillo.display;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import org.junit.Test;

import static org.junit.Assert.*;

public class LadSparklineTest {

    @Test
    public void theValuesAcrossTheWidthTheLastADot() throws Exception {
        Fx.fx(() -> {
            ObservableList<Number> v = FXCollections.observableArrayList(10, 20, 15);
            LadSparkline s = new LadSparkline(v);
            s.setStyle("-fx-padding: 0;");
            new Scene(new StackPane(s));
            s.resize(104, 24);
            s.applyCss();
            s.layout();
            Polyline line = (Polyline) s.lookup(".line");
            Circle end = (Circle) s.lookup(".end");
            assertEquals("the accent, in a scene with no control", javafx.scene.paint.Color.web("#0096C9"),
                    line.getStroke());
            assertEquals(6, line.getPoints().size());
            assertEquals("the oldest at the left", 2, line.getPoints().get(0), 0.01);
            assertEquals("the lowest at the bottom", 22, line.getPoints().get(1), 0.01);
            assertEquals("the highest at the top", 2, line.getPoints().get(3), 0.01);
            assertEquals(102, end.getCenterX(), 0.01);
            assertEquals(12, end.getCenterY(), 0.01);
            assertEquals("15, 10 to 20", s.getAccessibleText());
            v.add(30);
            s.layout();
            assertEquals(8, line.getPoints().size());
            assertEquals("30, 10 to 30", s.getAccessibleText());
            s.setMin(0);
            s.setMax(100);
            s.layout();
            assertEquals("a fixed range", 22 - 20 * 0.3, end.getCenterY(), 0.01);
            v.clear();
            s.layout();
            assertFalse(end.isVisible());
            assertTrue(line.getPoints().isEmpty());
            ObservableList<Number> other = FXCollections.observableArrayList(5);
            s.setValues(other);
            s.layout();
            assertEquals("one value: at the right, in the middle", 102, end.getCenterX(), 0.01);
            v.add(1);
            assertEquals("the old list is let go", "5, 0 to 100", s.getAccessibleText());
            return null;
        });
    }
}
