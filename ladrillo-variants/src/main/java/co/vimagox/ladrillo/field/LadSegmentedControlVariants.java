package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.submit.Submission;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.Arrays;

/** LadSegmentedControl's variants: every state it has, items that change under it, any type, plain and submitted. */
public final class LadSegmentedControlVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** What the other side does with a request, in the "Submitted" variant. */
    public enum Answer { CONFIRMS, CORRECTS_TO_MID, NEVER_ANSWERS, FAILS }

    /** An app's own type, for the "Any type" variant. */
    public enum Channel { LEFT, RIGHT, BOTH }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec row = catalog.component("Controls", "Fields", "LadSegmentedControl")
                .description("One of a few words, side by side, of the app's type: a click on a segment is the value, and one "
                        + "segment is always chosen. The arrow keys move between the segments; Tab stops once, on the chosen one. "
                        + "When the items change, the value stays, marked invalid until it is among them again. Attached to a "
                        + "submission, a click waits for the answer.");

        row.variant("States", LadSegmentedControlVariants::states)
                .description("Every look side by side, with Modena's toggle buttons for comparison: a value, no value yet, a "
                        + "value that is not among the items (an error), an error from a check, a warning, a click waiting for "
                        + "its answer (pending), and disabled.");

        row.variant("Ladrillo palette", () -> {
            VBox wrap = new VBox(states());
            wrap.getStyleClass().add("ladrillo");
            wrap.getStylesheets().add(LadSegmentedControlVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            return wrap;
        }).description("The same states with the optional Ladrillo palette: the accent and the pending fill are Plum; errors "
                + "and warnings keep their own colours.");

        row.variantWith("A menu segment", ctx -> {
            LadSegmentedControl<String> repeat = LadSegmentedControl.of("Once", "Once");
            repeat.addMenu("Repeat", java.util.Arrays.asList("Twice", "Three times", "Five times", "Every day"));
            LadSegmentedControl<String> start = LadSegmentedControl.of("Now", "Now");
            start.addMenu("Later", java.util.Arrays.asList("In 5 min", "In 15 min", "In an hour"));
            LadSegmentedControl<String> cramped = LadSegmentedControl.of("Once", "Once");
            cramped.addMenu("Repeat", java.util.Arrays.asList("Twice", "Three times", "Five times", "Every day"));
            cramped.setMaxWidth(130);
            cramped.setMinWidth(0);
            ctx.watch("repeat", repeat.valueProperty());
            ctx.watch("start", start.valueProperty());
            return grid(new Object[][]{{"Repeat", repeat}, {"Start", start}, {"Cramped", cramped}});
        }).description("The common choice on the left, the rest behind a menu: once a menu item is chosen the segment shows "
                + "it, and choosing the left brings its word back. Down or Space opens the menu; it marks the chosen item. "
                + "The menu side is as wide as its widest word, so a choice never resizes it.");

        row.variantWith("Tiles", ctx -> {
            ObservableValue<Number> columns = ctx.integer("Columns", 2, 0, 4);
            LadSegmentedControl<int[]> layout = LadSegmentedControl.of(null, new StringConverter<int[]>() {
                @Override
                public String toString(int[] g) {
                    return g == null ? "" : g[0] == 1 && g[1] == 1 ? "One" : g[0] + " by " + g[1];
                }

                @Override
                public int[] fromString(String s) {
                    return null;
                }
            }, java.util.Arrays.asList(new int[]{1, 1}, new int[]{1, 2}, new int[]{2, 2}, new int[]{2, 3}));
            layout.setValue(layout.getItems().get(2));
            layout.setSegmentGraphic(LadSegmentedControlVariants::cells);
            layout.columnsProperty().bind(columns);
            layout.setPrefWidth(260);
            Button reset = new Button("Reset from code");
            reset.setOnAction(e -> layout.setValue(layout.getItems().get(0)));
            layout.setOnAction(ctx.handler("clicked"));
            VBox box = new VBox(12, layout, reset);
            box.setPadding(new Insets(16));
            return box;
        }).description("Each choice shown as a small picture over its word, in two columns that share the width; the "
                + "chosen tile has an accent edge and its picture in the accent. Reset from code moves the choice without a "
                + "click being reported. Up and Down move between rows. Columns 0 makes it a row again.");

        row.variantWith("Items that change", ctx -> {
            ObservableList<String> items = FXCollections.observableArrayList("Low", "Mid", "High");
            LadSegmentedControl<String> range = new LadSegmentedControl<>(items);
            range.setValue("High");
            ctx.watch("value", range.valueProperty());
            ctx.watch("valid", range.validProperty());
            Button remove = new Button("Remove High");
            remove.setOnAction(e -> items.remove("High"));
            Button add = new Button("Add High back");
            add.setOnAction(e -> {
                if (!items.contains("High")) {
                    items.add("High");
                }
            });
            Button max = new Button("Add Max");
            max.setOnAction(e -> {
                if (!items.contains("Max")) {
                    items.add("Max");
                }
            });
            return grid(new Object[][]{{"Range", range}, {"", new HBox(8, remove, add, max)}});
        }).description("Remove High: the row keeps High as its value, with no segment chosen, marked invalid (hover for the "
                + "message). Add it back and it is chosen and valid again. The value is an output.");

        row.variantWith("Any type", ctx -> {
            LadSegmentedControl<Channel> channel = LadSegmentedControl.of(Channel.BOTH, new StringConverter<Channel>() {
                @Override
                public String toString(Channel c) {
                    return c == null ? "" : c == Channel.BOTH ? "Both" : c.name().charAt(0) + c.name().substring(1).toLowerCase();
                }

                @Override
                public Channel fromString(String s) {
                    throw new UnsupportedOperationException("only shown");
                }
            }, Arrays.asList(Channel.values()));
            LadSegmentedControl<Integer> zoom = LadSegmentedControl.of(null, 50, 100, 200);
            zoom.validate("required", Validators.required());
            ctx.watch("channel", channel.valueProperty());
            ctx.watch("zoom", zoom.valueProperty());
            return grid(new Object[][]{{"Channel", channel}, {"Zoom (%)", zoom}});
        }).description("Items of any type, named by a converter (an enum here), or shown as they are (numbers). The zoom has "
                + "no value yet and is required: no segment is chosen, and it is invalid until one is clicked.");

        row.variantWith("Submitted", ctx -> {
            LadSegmentedControl<String> range = LadSegmentedControl.of(null, "Low", "Mid", "High");
            Submission<String> submission = new Submission<>("Mid");
            ObservableValue<Number> timeout = ctx.number("Timeout (s)", 3, 0.5, 10);
            submission.timeoutProperty().bind(Bindings.createObjectBinding(
                    () -> Duration.seconds(timeout.getValue().doubleValue()), timeout));
            ObservableValue<Answer> answer = ctx.choice("Answer", Answer.CONFIRMS);
            ObservableValue<Number> delay = ctx.number("Delay (s)", 1, 0, 8);
            submission.setSender(v -> {
                if (answer.getValue() == Answer.FAILS) {
                    throw new IllegalStateException("The other side is not there");
                }
                if (answer.getValue() == Answer.NEVER_ANSWERS) {
                    return;
                }
                String reply = answer.getValue() == Answer.CORRECTS_TO_MID ? "Mid" : v;
                PauseTransition later = new PauseTransition(Duration.seconds(delay.getValue().doubleValue()));
                later.setOnFinished(e -> submission.answer(reply));
                later.play();
            });
            submission.addSettlementListener(ctx.output("settled")::accept);
            submission.attach(range);
            ctx.watch("value", range.valueProperty());
            return grid(new Object[][]{{"Range", range}});
        }).description("The value is the other side's. Click another segment: it is chosen and filled while the request waits "
                + "(no click and no key but Tab gets through), then the row shows what the other side said: the same, a "
                + "correction, or the old value when no answer comes in time or the request fails. Every settlement is an output.");
    }

    private static Node states() {
        ToggleButton low = new ToggleButton("Low");
        ToggleButton mid = new ToggleButton("Mid");
        ToggleButton high = new ToggleButton("High");
        low.getStyleClass().add("left-pill");
        mid.getStyleClass().add("center-pill");
        high.getStyleClass().add("right-pill");
        mid.setSelected(true);
        HBox plain = new HBox(low, mid, high);
        LadSegmentedControl<String> value = ranges("Mid");
        LadSegmentedControl<String> none = ranges(null);
        LadSegmentedControl<String> notAChoice = ranges("Max");
        LadSegmentedControl<String> error = ranges("Low");
        error.validate("not low", Validators.rule(v -> !"Low".equals(v), Message.error("Too low to read")));
        LadSegmentedControl<String> warning = ranges("High");
        warning.validate("high", Validators.rule(v -> !"High".equals(v), Message.warning("High: is that intended?")));
        LadSegmentedControl<String> pending = ranges("Mid");
        Submission<String> s = new Submission<>("Mid", v -> { });
        s.setTimeout(Duration.INDEFINITE);
        s.attach(pending);
        pending.segments().get(2).fire();
        LadSegmentedControl<String> disabled = ranges("Mid");
        disabled.setDisable(true);
        return grid(new Object[][]{{"Modena's toggle buttons", plain}, {"Value", value}, {"No value yet", none},
                {"Not among the items", notAChoice}, {"Error", error}, {"Warning", warning}, {"Pending", pending},
                {"Disabled", disabled}});
    }

    private static LadSegmentedControl<String> ranges(String v) {
        return LadSegmentedControl.of(v, "Low", "Mid", "High");
    }

    private static GridPane grid(Object[][] rows) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));
        int row = 0;
        for (Object[] r : rows) {
            Label label = new Label((String) r[0]);
            Node node = (Node) r[1];
            label.setLabelFor(node);
            if (node instanceof LadSegmentedControl && ((LadSegmentedControl<?>) node).getLabel() == null) {
                ((LadSegmentedControl<?>) node).setLabel((String) r[0]);
            }
            grid.addRow(row++, label, node);
        }
        return grid;
    }

    /** A rows-by-columns grid of small rounded cells, marked so the chosen tile draws them in the accent. */
    private static Node cells(int[] g) {
        GridPane cells = new GridPane();
        cells.setHgap(3);
        cells.setVgap(3);
        for (int r = 0; r < g[0]; r++) {
            for (int c = 0; c < g[1]; c++) {
                javafx.scene.layout.Region cell = new javafx.scene.layout.Region();
                cell.getStyleClass().add("tile-mark");
                cell.setPrefSize(36.0 / g[1], 22.0 / g[0]);
                cells.add(cell, c, r);
            }
        }
        cells.setMouseTransparent(true);
        return cells;
    }
}
