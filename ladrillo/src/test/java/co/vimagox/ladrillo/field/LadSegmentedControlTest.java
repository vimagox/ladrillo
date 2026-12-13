package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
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

public class LadSegmentedControlTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static boolean has(LadSegmentedControl<?> c, String pseudoClass) {
        return c.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    /** A row choosing a range, in a scene with its skin made. */
    private static LadSegmentedControl<String> ranges(String value) {
        LadSegmentedControl<String> c = LadSegmentedControl.of(value, "Low", "Mid", "High");
        VBox root = new VBox(c);
        new Scene(root);
        root.applyCss();
        root.layout();
        return c;
    }

    /** The texts of the chosen segments: one at most. */
    private static List<String> chosen(LadSegmentedControl<?> c) {
        List<String> texts = new ArrayList<>();
        for (ToggleButton s : c.segments()) {
            if (s.isSelected()) {
                texts.add(s.getText());
            }
        }
        return texts;
    }

    private static ToggleButton segment(LadSegmentedControl<?> c, String text) {
        for (ToggleButton s : c.segments()) {
            if (s.getText().equals(text)) {
                return s;
            }
        }
        throw new AssertionError("no segment " + text);
    }

    private static KeyEvent key(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    private static MouseEvent press() {
        return new MouseEvent(MouseEvent.MOUSE_PRESSED, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, false, null);
    }

    @Test
    public void showsItsValueAndAClickIsTheValue() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            assertEquals(Arrays.asList("Mid"), chosen(c));
            assertEquals(Arrays.asList("left-pill", "center-pill", "right-pill"), Arrays.asList(
                    pill(c.segments().get(0)), pill(c.segments().get(1)), pill(c.segments().get(2))));
            List<String> seen = new ArrayList<>();
            int[] actions = {0};
            c.valueProperty().addListener((o, was, now) -> seen.add(now));
            c.setOnAction(e -> actions[0]++);
            segment(c, "High").fire();
            assertEquals("High", c.getValue());
            assertEquals(Arrays.asList("High"), chosen(c));
            assertEquals(Collections.singletonList("High"), seen);
            assertEquals(1, actions[0]);
            assertTrue(c.isValid());
            assertFalse(c.isEdited());
            assertTrue(c.getStyleClass().contains("lad-segmented-control"));
            return null;
        });
    }

    private static String pill(ToggleButton b) {
        for (String s : b.getStyleClass()) {
            if (s.endsWith("-pill")) {
                return s;
            }
        }
        return null;
    }

    @Test
    public void oneIsAlwaysChosen() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            int[] actions = {0};
            c.setOnAction(e -> actions[0]++);
            segment(c, "Mid").fire();                   // a ToggleButton would come off; a segment stays chosen
            assertEquals("Mid", c.getValue());
            assertEquals(Arrays.asList("Mid"), chosen(c));
            assertEquals(0, actions[0]);
            return null;
        });
    }

    @Test
    public void theValueFromCodeIsShown() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            c.setValue("Low");
            assertEquals(Arrays.asList("Low"), chosen(c));
            c.setValue(null);
            assertEquals(Collections.emptyList(), chosen(c));
            assertTrue(c.isValid());
            return null;
        });
    }

    @Test
    public void removingTheChosenItemKeepsTheValueAndMarksIt() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("High");
            List<String> seen = new ArrayList<>();
            c.valueProperty().addListener((o, was, now) -> seen.add(now));
            c.getItems().remove("High");
            assertEquals("High", c.getValue());
            assertTrue(seen.isEmpty());
            assertEquals(Collections.emptyList(), chosen(c));
            assertFalse(c.isValid());
            assertTrue(has(c, "invalid"));
            assertEquals("Not one of the choices: High", c.getMessages().get(0).getText());
            assertEquals(Arrays.asList("left-pill", "right-pill"), Arrays.asList(pill(c.segments().get(0)), pill(c.segments().get(1))));

            c.getItems().add("High");
            assertTrue(c.isValid());
            assertEquals(Arrays.asList("High"), chosen(c));
            return null;
        });
    }

    @Test
    public void replacingTheListKeepsTheValue() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            c.setItems(FXCollections.observableArrayList("Off", "On"));
            assertEquals("Mid", c.getValue());
            assertFalse(c.isValid());
            assertEquals(2, c.segments().size());
            c.getItems().add("Mid");                    // the new list is watched too
            assertTrue(c.isValid());
            assertEquals(Arrays.asList("Mid"), chosen(c));
            c.setItems(null);
            assertEquals(0, c.segments().size());
            assertEquals("Mid", c.getValue());
            assertFalse(c.isValid());
            return null;
        });
    }

    @Test
    public void aClickFromNotAChoiceMakesItValid() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Max");
            assertFalse(c.isValid());
            assertEquals(Collections.emptyList(), chosen(c));
            segment(c, "Low").fire();
            assertEquals("Low", c.getValue());
            assertTrue(c.isValid());
            return null;
        });
    }

    @Test
    public void nullChoosesNoneAndOnlyARequiredCheckMindsIt() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges(null);
            assertEquals(Collections.emptyList(), chosen(c));
            assertTrue(c.isValid());
            c.validate("required", Validators.required());
            assertFalse(c.isValid());
            segment(c, "Low").fire();
            assertTrue(c.isValid());
            return null;
        });
    }

    @Test
    public void itsConverterNamesTheSegments() throws Exception {
        fx(() -> {
            StringConverter<Integer> hz = new StringConverter<Integer>() {
                @Override
                public String toString(Integer v) {
                    return v == null ? "" : v + " px";
                }

                @Override
                public Integer fromString(String s) {
                    throw new UnsupportedOperationException();
                }
            };
            LadSegmentedControl<Integer> c = LadSegmentedControl.of(60, hz, Arrays.asList(50, 60));
            assertEquals("60 px", c.segments().get(1).getText());
            assertTrue(c.segments().get(1).isSelected());
            c.setValue(400);
            assertEquals("Not one of the choices: 400 px", c.getMessages().get(0).getText());
            return null;
        });
    }

    @Test
    public void theArrowKeysMoveTheFocusAndTabStopsOnTheChosenOne() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = LadSegmentedControl.of("Mid", "Low", "Mid", "High");
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(c)));
            stage.show();
            try {
                assertFalse(c.isFocusTraversable());
                assertEquals(Arrays.asList(false, true, false), traversable(c));
                c.requestFocus();
                assertTrue(segment(c, "Mid").isFocused());
                segment(c, "Mid").fireEvent(key(KeyCode.RIGHT));
                assertTrue(segment(c, "High").isFocused());
                assertEquals("moving does not choose", "Mid", c.getValue());
                segment(c, "High").fireEvent(key(KeyCode.HOME));
                assertTrue(segment(c, "Low").isFocused());
                segment(c, "Low").fireEvent(key(KeyCode.LEFT));
                assertTrue("no wrap", segment(c, "Low").isFocused());
                segment(c, "Low").fireEvent(key(KeyCode.END));
                assertTrue(segment(c, "High").isFocused());
                segment(c, "High").fire();               // the space bar's click
                assertEquals("High", c.getValue());
                assertEquals(Arrays.asList(false, false, true), traversable(c));
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void aMouseClickAndTheSpaceBarChoose() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = LadSegmentedControl.of("Mid", "Low", "Mid", "High");
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(c)));
            stage.show();
            try {
                ToggleButton high = segment(c, "High");
                high.fireEvent(mouse(MouseEvent.MOUSE_PRESSED, true));
                high.fireEvent(mouse(MouseEvent.MOUSE_RELEASED, false));
                assertEquals("High", c.getValue());
                assertEquals(Arrays.asList("High"), chosen(c));

                high.fireEvent(mouse(MouseEvent.MOUSE_PRESSED, true));      // again: it stays chosen
                high.fireEvent(mouse(MouseEvent.MOUSE_RELEASED, false));
                assertEquals(Arrays.asList("High"), chosen(c));

                ToggleButton low = segment(c, "Low");
                low.requestFocus();
                low.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, " ", " ", KeyCode.SPACE, false, false, false, false));
                low.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, " ", " ", KeyCode.SPACE, false, false, false, false));
                assertEquals("Low", c.getValue());
                assertEquals(Arrays.asList("Low"), chosen(c));
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type, boolean down) {
        return new MouseEvent(type, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, down, false, false, true, false, true, null);
    }

    private static List<Boolean> traversable(LadSegmentedControl<?> c) {
        List<Boolean> list = new ArrayList<>();
        for (ToggleButton s : c.segments()) {
            list.add(s.isFocusTraversable());
        }
        return list;
    }

    @Test
    public void aSubmittedClickWaitsWithoutInputThenShowsTheAnswer() throws Exception {
        fx(() -> {
            List<String> sent = new ArrayList<>();
            Submission<String> s = new Submission<>("Mid", sent::add);
            s.setTimeout(Duration.INDEFINITE);
            LadSegmentedControl<String> c = ranges(null);
            s.attach(c);
            assertEquals("Mid", c.getValue());
            List<String> seen = new ArrayList<>();
            c.valueProperty().addListener((o, was, now) -> seen.add(now));

            segment(c, "High").fire();
            assertEquals(Collections.singletonList("High"), sent);
            assertEquals("the value is still the answered one", "Mid", c.getValue());
            assertTrue(seen.isEmpty());
            assertEquals("it shows what was clicked", Arrays.asList("High"), chosen(c));
            assertTrue(has(c, "pending"));

            segment(c, "Low").fire();                    // no second click while it waits
            assertTrue(consumed(c, key(KeyCode.SPACE)));
            assertTrue(consumed(c, key(KeyCode.RIGHT)));
            assertFalse("Tab still moves on", consumed(c, key(KeyCode.TAB)));
            assertTrue(consumed(c, press()));
            assertEquals(1, sent.size());
            assertEquals(Arrays.asList("High"), chosen(c));

            s.answer("Low");                             // the other side corrects it
            assertFalse(has(c, "pending"));
            assertEquals("Low", c.getValue());
            assertEquals(Arrays.asList("Low"), chosen(c));
            return null;
        });
    }

    /** Whether the row's filters consumed [e] before it reached the segment. */
    private static boolean consumed(LadSegmentedControl<?> c, Event e) {
        boolean[] reached = {false};
        ToggleButton target = c.segments().get(0);
        javafx.event.EventHandler<Event> probe = x -> reached[0] = true;
        target.addEventFilter(e.getEventType(), probe);
        target.fireEvent(e);
        target.removeEventFilter(e.getEventType(), probe);
        return !reached[0];
    }

    @Test
    public void noAnswerInTimeShowsTheOldValueAgain() throws Exception {
        LadSegmentedControl<String> c = fx(() -> {
            Submission<String> s = new Submission<>("Mid", v -> { });
            s.setTimeout(Duration.millis(100));
            LadSegmentedControl<String> x = ranges(null);
            s.attach(x);
            segment(x, "High").fire();
            assertEquals(Arrays.asList("High"), chosen(x));
            return x;
        });
        Thread.sleep(600);
        fx(() -> {
            assertEquals(Arrays.asList("Mid"), chosen(c));
            assertFalse(has(c, "pending"));
            return null;
        });
    }

    @Test
    public void aHandlerThatDoesNotTakeTheClickLeavesTheValue() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            c.setCommitHandler(v -> false);
            segment(c, "High").fire();
            assertEquals("Mid", c.getValue());
            assertEquals(Arrays.asList("Mid"), chosen(c));
            assertFalse(has(c, "pending"));
            return null;
        });
    }

    @Test
    public void aSenderThatAnswersAtOnceLeavesTheRowIdle() throws Exception {
        fx(() -> {
            Submission<String> s = new Submission<>("Mid");
            s.setSender(s::answer);
            LadSegmentedControl<String> c = ranges(null);
            s.attach(c);
            segment(c, "Low").fire();
            assertEquals("Low", c.getValue());
            assertEquals(Arrays.asList("Low"), chosen(c));
            assertFalse(has(c, "pending"));
            return null;
        });
    }

    @Test
    public void disabledTakesNoClick() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            c.setDisable(true);
            segment(c, "High").fire();
            assertEquals("Mid", c.getValue());
            assertEquals(Arrays.asList("Mid"), chosen(c));
            return null;
        });
    }

    @Test
    public void theAppsTooltipComesBackWhenTheMessagesGo() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = ranges("Mid");
            Tooltip own = new Tooltip("How much it shows");
            c.setTooltip(own);
            c.setValue("Max");
            assertNotSame(own, c.getTooltip());
            c.setValue("Low");
            assertSame(own, c.getTooltip());
            return null;
        });
    }

    /** Once, or one of several repeats behind a menu, in a shown window. */
    private static LadSegmentedControl<String> repeats(Stage[] stage) {
        LadSegmentedControl<String> c = LadSegmentedControl.of("Once", "Once");
        c.addMenu("Repeat", Arrays.asList("Twice", "Three times", "Five times"));
        stage[0] = new Stage();
        stage[0].setScene(new Scene(new VBox(c), 400, 200));
        stage[0].show();
        c.applyCss();
        c.layout();
        return c;
    }

    @Test
    public void aMenuSegmentShowsItsWordUntilOneOfItsItemsIsChosen() throws Exception {
        fx(() -> {
            Stage[] stage = new Stage[1];
            LadSegmentedControl<String> c = repeats(stage);
            ToggleButton menu = c.segments().get(1);
            assertTrue(menu.getStyleClass().contains("menu-segment"));
            assertEquals("Repeat", menu.getText());
            assertEquals("Repeat, more choices", menu.getAccessibleText());
            double width = menu.prefWidth(-1);
            menu.fire();
            javafx.scene.control.ContextMenu open = c.shownMenu();
            assertNotNull("a click opens the menu", open);
            assertEquals(3, open.getItems().size());
            open.getItems().get(1).fire();
            open.hide();
            assertEquals("Three times", c.getValue());
            assertEquals(Collections.singletonList("Three times"), chosen(c));
            assertTrue(c.isValid());
            assertEquals("a choice does not resize it", width, menu.prefWidth(-1), 0.5);
            c.segments().get(0).fire();
            assertEquals("Once", c.getValue());
            assertEquals("the family word comes back", "Repeat", menu.getText());
            c.setValue("Twice");
            assertEquals("Twice", menu.getText());
            assertTrue(menu.isSelected());
            stage[0].hide();
            return null;
        });
    }

    @Test
    public void downOpensTheMenuAndItsRowsAreAsWideAsTheSegment() throws Exception {
        fx(() -> {
            Stage[] stage = new Stage[1];
            LadSegmentedControl<String> c = repeats(stage);
            ToggleButton menu = c.segments().get(1);
            menu.requestFocus();
            Event.fireEvent(menu, key(KeyCode.DOWN));
            javafx.scene.control.ContextMenu open = c.shownMenu();
            assertNotNull(open);
            assertTrue(((javafx.scene.control.RadioMenuItem) open.getItems().get(0)).isSelected() == false);
            javafx.scene.Node content = open.getSkin().getNode();
            assertTrue("rows as wide as the segment", content.getLayoutBounds().getWidth() >= menu.getWidth() - 0.5);
            open.hide();
            c.setValue("Seven times");
            assertFalse("not one of the choices", c.isValid());
            c.getMenus().get(0).getItems().add("Seven times");
            assertTrue(c.isValid());
            assertEquals("Seven times", c.segments().get(1).getText());
            stage[0].hide();
            return null;
        });
    }

    @Test
    public void tilesWithPicturesInColumnsAndArrowsThatFollowTheGrid() throws Exception {
        fx(() -> {
            LadSegmentedControl<String> c = LadSegmentedControl.of("One", "One", "Two", "Three", "Four");
            c.setSegmentGraphic(s -> new javafx.scene.layout.Region());
            c.setColumns(2);
            VBox root = new VBox(c);
            Stage stage = new Stage();
            stage.setScene(new Scene(root, 400, 300));
            stage.show();
            root.applyCss();
            root.layout();
            assertTrue(has(c, "tiles"));
            for (ToggleButton s : c.segments()) {
                assertNotNull(s.getGraphic());
                assertFalse("tiles are apart", s.getStyleClass().contains("left-pill")
                        || s.getStyleClass().contains("right-pill") || s.getStyleClass().contains("center-pill"));
            }
            assertEquals("the width is shared", c.segments().get(0).getWidth(), c.segments().get(1).getWidth(), 0.5);
            assertEquals(c.segments().get(0).getLayoutX(), c.segments().get(2).getLayoutX(), 0.5);
            assertTrue(c.segments().get(2).getLayoutY() > c.segments().get(0).getLayoutY());
            c.segments().get(0).requestFocus();
            Event.fireEvent(c.segments().get(0), key(KeyCode.DOWN));
            assertTrue("down goes a row down", c.segments().get(2).isFocused());
            c.segments().get(2).fire();
            assertEquals("Three", c.getValue());
            c.segments().get(2).fire();
            assertEquals("one is always chosen", "Three", c.getValue());
            c.setColumns(0);
            root.applyCss();
            root.layout();
            assertTrue(c.segments().get(0).getStyleClass().contains("left-pill"));
            assertEquals("a row again", c.segments().get(0).getLayoutY(), c.segments().get(3).getLayoutY(), 0.5);
            stage.hide();
            return null;
        });
    }
}
