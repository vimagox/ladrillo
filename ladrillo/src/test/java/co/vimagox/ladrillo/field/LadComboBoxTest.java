package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadComboBoxTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static boolean has(ComboBox<?> b, String pseudoClass) {
        return b.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    /** A combo box choosing a speed, in a scene with its skin made: the skin is what moves the selection when items change. */
    private static LadComboBox<String> speeds(String value) {
        return skinned(LadComboBox.of(value, "Slow", "Normal", "Fast"));
    }

    private static <C extends ComboBox<?>> C skinned(C box) {
        VBox root = new VBox(box);
        new Scene(root);
        root.applyCss();
        root.layout();
        return box;
    }

    /** What the combo box shows: its button cell's text. */
    private static String showing(ComboBox<?> box) {
        ListCell<?> cell = box.getButtonCell();
        return cell == null ? null : cell.getText();
    }

    private static boolean send(ComboBox<?> box, Event e) {
        boolean[] consumed = {false};
        javafx.event.EventHandler<Event> probe = x -> consumed[0] = x.isConsumed();
        box.addEventFilter(e.getEventType(), probe);
        box.fireEvent(e);
        box.removeEventFilter(e.getEventType(), probe);
        return consumed[0];
    }

    /** The list the combo box opens, as its skin offers it (a public method of the skin on every JavaFX version). */
    @SuppressWarnings("unchecked")
    private static <T> ListView<T> popupList(ComboBox<T> box) throws Exception {
        return (ListView<T>) box.getSkin().getClass().getMethod("getPopupContent").invoke(box.getSkin());
    }

    private static KeyEvent key(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    @Test
    public void showsItsValueAndAPickIsTheValue() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Normal");
            assertEquals("Normal", showing(b));
            assertEquals(1, b.getSelectionModel().getSelectedIndex());
            List<String> seen = new ArrayList<>();
            b.valueProperty().addListener((o, was, now) -> seen.add(now));
            b.getSelectionModel().selectNext();         // the arrow key's pick
            assertEquals("Fast", b.getValue());
            assertEquals("Fast", showing(b));
            assertEquals(Collections.singletonList("Fast"), seen);
            assertTrue(b.isValid());
            assertFalse(b.isEdited());
            assertTrue(b.getStyleClass().contains("lad-combo-box"));
            assertTrue(b.getStyleClass().contains("combo-box"));
            return null;
        });
    }

    @Test
    public void aPickInTheListIsTheValue() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Normal");
            popupList(b).getSelectionModel().select(0);
            assertEquals("Slow", b.getValue());
            assertEquals("Slow", showing(b));
            return null;
        });
    }

    @Test
    public void aSubmittedPickInTheListWaits() throws Exception {
        fx(() -> {
            List<String> sent = new ArrayList<>();
            Submission<String> s = new Submission<>("Normal", sent::add);
            s.setTimeout(Duration.INDEFINITE);
            LadComboBox<String> b = speeds(null);
            s.attach(b);
            popupList(b).getSelectionModel().select(2);
            assertEquals(Collections.singletonList("Fast"), sent);
            assertEquals("Normal", b.getValue());
            assertEquals("Fast", showing(b));
            s.answer("Slow");                           // the other side corrects it
            assertEquals("Slow", b.getValue());
            assertEquals("Slow", showing(b));
            assertEquals(0, b.getSelectionModel().getSelectedIndex());
            assertEquals(0, popupList(b).getSelectionModel().getSelectedIndex());
            return null;
        });
    }

    @Test
    public void removingTheChosenItemKeepsTheValueAndMarksIt() throws Exception {
        fx(() -> {
            ComboBox<String> plain = skinned(new ComboBox<>(FXCollections.observableArrayList("Slow", "Normal", "Fast")));
            plain.setValue("Fast");
            plain.getItems().remove("Fast");
            assertNotEquals("a ComboBox changes its value when the item goes (why this field exists)", "Fast", plain.getValue());

            LadComboBox<String> b = speeds("Fast");
            List<String> seen = new ArrayList<>();
            b.valueProperty().addListener((o, was, now) -> seen.add(now));
            b.getItems().remove("Fast");
            assertEquals("Fast", b.getValue());
            assertEquals("Fast", showing(b));
            assertTrue(seen.isEmpty());
            assertFalse(b.isValid());
            assertTrue(has(b, "invalid"));
            assertEquals("Not one of the choices: Fast", b.getMessages().get(0).getText());
            assertEquals(-1, b.getSelectionModel().getSelectedIndex());

            b.getItems().add("Fast");
            assertTrue(b.isValid());
            assertEquals(2, b.getSelectionModel().getSelectedIndex());
            return null;
        });
    }

    @Test
    public void removingAnotherItemMovesNothing() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Fast");
            b.getItems().remove("Slow");
            assertEquals("Fast", b.getValue());
            assertEquals(1, b.getSelectionModel().getSelectedIndex());
            b.getItems().add(0, "Crawl");
            assertEquals("Fast", b.getValue());
            assertEquals(2, b.getSelectionModel().getSelectedIndex());
            assertTrue(b.isValid());
            return null;
        });
    }

    @Test
    public void replacingTheListKeepsTheValue() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Normal");
            b.setItems(FXCollections.observableArrayList("Low", "High"));
            assertEquals("Normal", b.getValue());
            assertFalse(b.isValid());
            b.getItems().remove("Low");                 // the new list is watched too
            assertEquals("Normal", b.getValue());
            b.setItems(FXCollections.observableArrayList("Normal", "High"));
            assertTrue(b.isValid());
            assertEquals(0, b.getSelectionModel().getSelectedIndex());
            b.getItems().setAll("High", "Normal");
            assertEquals("Normal", b.getValue());
            assertEquals(1, b.getSelectionModel().getSelectedIndex());
            b.getItems().remove("Normal");              // the value's item goes from a list given later
            assertEquals("Normal", b.getValue());
            assertFalse(b.isValid());
            return null;
        });
    }

    @Test
    public void aPickFromNotAChoiceMakesItValid() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Turbo");
            assertFalse(b.isValid());
            assertEquals("Turbo", showing(b));
            b.getSelectionModel().select(0);
            assertEquals("Slow", b.getValue());
            assertTrue(b.isValid());
            return null;
        });
    }

    @Test
    public void nullShowsThePromptAndOnlyARequiredCheckMindsIt() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds(null);
            b.setPromptText("Choose a speed");
            assertEquals("Choose a speed", showing(b));
            assertTrue(b.isValid());
            b.validate("required", Validators.required());
            assertFalse(b.isValid());
            b.setValue("Slow");
            assertTrue(b.isValid());
            return null;
        });
    }

    @Test
    public void itsConverterNamesTheItems() throws Exception {
        fx(() -> {
            StringConverter<Integer> hz = new StringConverter<Integer>() {
                @Override
                public String toString(Integer v) {
                    return v == null ? "" : v + " Hz";
                }

                @Override
                public Integer fromString(String s) {
                    throw new UnsupportedOperationException();
                }
            };
            LadComboBox<Integer> b = skinned(LadComboBox.of(60, hz, Arrays.asList(50, 60)));
            assertEquals("60 Hz", showing(b));
            b.setValue(400);
            assertEquals("Not one of the choices: 400 Hz", b.getMessages().get(0).getText());
            return null;
        });
    }

    @Test
    public void aSubmittedPickWaitsWithoutInputThenShowsTheAnswer() throws Exception {
        fx(() -> {
            List<String> sent = new ArrayList<>();
            Submission<String> s = new Submission<>("Normal", sent::add);
            s.setTimeout(Duration.INDEFINITE);
            LadComboBox<String> b = speeds(null);
            s.attach(b);
            assertEquals("Normal", b.getValue());
            List<String> seen = new ArrayList<>();
            b.valueProperty().addListener((o, was, now) -> seen.add(now));

            b.getSelectionModel().select("Fast");
            assertEquals(Collections.singletonList("Fast"), sent);
            assertEquals("the value is still the answered one", "Normal", b.getValue());
            assertTrue(seen.isEmpty());
            assertEquals("it shows what was picked", "Fast", showing(b));
            assertTrue(has(b, "pending"));

            b.getSelectionModel().select("Slow");      // no second pick while it waits
            assertTrue(send(b, key(KeyCode.DOWN)));
            assertFalse("Tab still moves on", send(b, key(KeyCode.TAB)));
            assertTrue(send(b, new MouseEvent(MouseEvent.MOUSE_PRESSED, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, false, false, false, null)));
            assertEquals(1, sent.size());

            s.answer("Fast");
            assertFalse(has(b, "pending"));
            assertEquals("Fast", b.getValue());
            assertEquals("Fast", showing(b));
            assertEquals(2, b.getSelectionModel().getSelectedIndex());
            return null;
        });
    }

    @Test
    public void noAnswerInTimeShowsTheOldValueAgain() throws Exception {
        LadComboBox<String> b = fx(() -> {
            Submission<String> s = new Submission<>("Normal", v -> { });
            s.setTimeout(Duration.millis(100));
            LadComboBox<String> x = speeds(null);
            s.attach(x);
            x.getSelectionModel().select("Fast");
            assertEquals("Fast", showing(x));
            return x;
        });
        Thread.sleep(600);
        fx(() -> {
            assertEquals("Normal", showing(b));
            assertEquals(1, b.getSelectionModel().getSelectedIndex());
            assertFalse(has(b, "pending"));
            return null;
        });
    }

    @Test
    public void aHandlerThatDoesNotTakeThePickLeavesTheValue() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Normal");
            b.setCommitHandler(v -> false);
            b.getSelectionModel().select("Fast");
            assertEquals("Normal", b.getValue());
            assertEquals("Normal", showing(b));
            assertEquals(1, b.getSelectionModel().getSelectedIndex());
            return null;
        });
    }

    @Test
    public void aSenderThatAnswersAtOnceLeavesTheBoxIdle() throws Exception {
        fx(() -> {
            Submission<String> s = new Submission<>("Normal");
            s.setSender(s::answer);
            LadComboBox<String> b = speeds(null);
            s.attach(b);
            b.getSelectionModel().select("Slow");
            assertEquals("Slow", b.getValue());
            assertEquals("Slow", showing(b));
            assertFalse(has(b, "pending"));
            return null;
        });
    }

    @Test
    public void itemsChangingWhileSubmittedSendNothing() throws Exception {
        fx(() -> {
            List<String> sent = new ArrayList<>();
            Submission<String> s = new Submission<>("Fast", sent::add);
            LadComboBox<String> b = speeds(null);
            s.attach(b);
            b.getItems().remove("Fast");
            b.setItems(FXCollections.observableArrayList("A", "B"));
            assertTrue(sent.isEmpty());
            assertEquals("Fast", b.getValue());
            return null;
        });
    }

    @Test
    public void theAppsTooltipComesBackWhenTheMessagesGo() throws Exception {
        fx(() -> {
            LadComboBox<String> b = speeds("Normal");
            Tooltip own = new Tooltip("How fast it runs");
            b.setTooltip(own);
            b.setValue("Turbo");
            assertNotSame(own, b.getTooltip());
            b.setValue("Slow");
            assertSame(own, b.getTooltip());
            return null;
        });
    }
}
