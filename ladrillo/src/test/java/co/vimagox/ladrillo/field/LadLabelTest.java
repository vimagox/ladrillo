package co.vimagox.ladrillo.field;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class LadLabelTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static VBox laidOut(Node... nodes) {
        VBox root = new VBox(nodes);
        new Scene(root, 400, 300);
        root.applyCss();
        root.layout();
        return root;
    }

    private static String parts(LadLabel l) {
        return l.flow().getChildren().stream().filter(n -> n instanceof Text)
                .map(n -> n.getStyleClass().get(0) + ":" + ((Text) n).getText().replace("​", "|"))
                .collect(Collectors.joining(" "));
    }

    private static boolean has(Node n, String pseudoClass) {
        return n.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    @Test
    public void aPlainLabelUntilItHasParts() throws Exception {
        fx(() -> {
            LadLabel l = new LadLabel("Copies");
            assertTrue(l.flow().getChildren().isEmpty());
            assertTrue(l.getStyleClass().containsAll(java.util.Arrays.asList("label", "lad-label")));
            l.qualifier("each").reference("PRINT_COPIES");
            assertEquals("name:Copies qualifier: (each) reference: PRINT_|COPIES", parts(l));
            assertEquals("Copies, each, PRINT_COPIES", l.getAccessibleText());
            assertEquals("the label's own text stays the name", "Copies", l.getText());
            l.setQualifierBrackets(false);
            assertEquals("name:Copies qualifier: each reference: PRINT_|COPIES", parts(l));
            return null;
        });
    }

    @Test
    public void theyWrapTogetherInANarrowColumn() throws Exception {
        fx(() -> {
            LadLabel l = new LadLabel("FILE_BACKUP_ROTATION_LIMIT").qualifier("larger keeps more");
            VBox root = laidOut(l);
            double oneLine = l.prefHeight(-1);
            l.setMaxWidth(90);
            root.layout();
            assertTrue("taller when narrow", l.prefHeight(90) > oneLine);
            assertEquals("LADRILLO".length(), "LADRILLO".length());
            assertEquals("FILE_|BACKUP_|ROTATION_|LIMIT", LadLabel.breakable("FILE_BACKUP_ROTATION_LIMIT").replace("​", "|"));
            return null;
        });
    }

    @Test
    public void followsItsField() throws Exception {
        fx(() -> {
            LadTextField<Double> weight = LadTextField.forDecimal("0.0", "kg");
            weight.setLabel("Weight");
            weight.setHelp("Without the box");
            LadLabel l = LadLabel.forField(weight);
            assertEquals("Weight", l.getText());
            assertEquals("Without the box", l.getHelp());
            assertSame(weight, l.getLabelFor());
            weight.setLabel("Net weight");
            assertEquals("one name", "Net weight", l.getText());
            weight.setDisable(true);
            assertTrue(l.isDisabled());
            weight.setDisable(false);
            weight.setVisible(false);
            weight.setManaged(false);
            assertFalse(l.isVisible());
            assertFalse(l.isManaged());
            weight.setEditable(false);
            assertTrue(has(l, "read-only"));
            weight.setEditable(true);
            weight.validate("required", Validators.required());
            assertTrue(has(l, "required"));
            assertTrue(parts(l).contains("required-marker: *"));
            weight.validate("max", Validators.atMost(5));
            weight.setText("9");
            assertTrue(has(l, "invalid"));
            weight.setText("4");
            assertFalse(has(l, "invalid"));
            return null;
        });
    }

    @Test
    public void aFieldWithNoNameTakesTheLabels() throws Exception {
        fx(() -> {
            LadTextField<String> name = LadTextField.forText();
            new LadLabel("Name").follow(name);
            assertEquals("Name", name.getLabel());
            assertEquals("its accessible text", "Name", name.getAccessibleText());
            return null;
        });
    }

    @Test
    public void aClickOnTheWordsFocusesTheFieldAndTogglesABox() throws Exception {
        fx(() -> {
            LadTextField<String> name = LadTextField.forText();
            CheckBox box = new CheckBox();
            name.setLabel("Name");
            LadLabel forName = LadLabel.forField(name);
            LadLabel forBox = new LadLabel("Remember me").follow(box);
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(new HBox(forName, name), new HBox(forBox, box)), 300, 200));
            stage.show();
            click(forName);
            assertTrue(name.isFocused());
            click(forBox);
            assertTrue(box.isFocused());
            assertTrue(box.isSelected());
            forBox.setClickFocusesField(false);
            click(forBox);
            assertTrue("off: nothing", box.isSelected());
            stage.hide();
            return null;
        });
    }

    private static void click(Node n) {
        n.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, false, false, false, true, false, true, null));
    }

    @Test
    public void helpIsAGlyphAndATooltip() throws Exception {
        fx(() -> {
            LadLabel l = new LadLabel("Rotation");
            l.setHelp("How many copies are kept");
            assertTrue(l.flow().getChildren().stream().anyMatch(n -> n.getStyleClass().contains("help-glyph")));
            assertEquals("How many copies are kept", l.getAccessibleHelp());
            int[] asked = {0};
            l.setOnHelp(e -> asked[0]++);
            Node glyph = l.flow().getChildren().stream().filter(n -> n.getStyleClass().contains("help-glyph")).findFirst().get();
            click(glyph);
            assertEquals(1, asked[0]);
            return null;
        });
    }

    @Test
    public void anIdFromWords() {
        assertEquals("max-rate-each", LadLabel.idFrom("Max rate (each)"));
        assertEquals("cafe-menu", LadLabel.idFrom("  Café menu! "));
        assertEquals("file-backup-limit", LadLabel.idFrom("FILE_BACKUP_LIMIT"));
    }

    @Test
    public void aColumnLinesLabelsUpAcrossBoxes() throws Exception {
        fx(() -> {
            LadLabel a = new LadLabel("Name");
            LadLabel b = new LadLabel("A much longer name").qualifier("each");
            LadLabel c = new LadLabel("Size");
            VBox root = laidOut(new VBox(a), new HBox(b), new HBox(c));
            LabelColumn column = LabelColumn.of(a, b, c);
            root.applyCss();
            root.layout();
            assertEquals(b.getWidth(), a.getWidth(), 0.5);
            assertEquals(b.getWidth(), c.getWidth(), 0.5);
            c.setText("A size whose name is longer than any other here");
            root.layout();
            assertEquals("it follows a text that changes", c.prefWidth(-1), a.getWidth(), 0.5);
            column.setMaxWidth(120);
            root.layout();
            assertEquals(120, a.getWidth(), 0.5);
            assertTrue("past the max, it wraps", c.getHeight() > a.getHeight());
            column.remove(a);
            root.layout();
            assertTrue("out of the column, its own width", a.getWidth() < 120);
            return null;
        });
    }
}
