package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.submit.Submission;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.time.Month;
import java.time.Year;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** LadSpinner's variants: every state it has, the three fits, steps that change, steps and text of an app's own, submitted. */
public final class LadSpinnerVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** What the other side does with a request, in the "Submitted" variant. */
    public enum Answer { CONFIRMS, CORRECTS_TO_FIVE, NEVER_ANSWERS, FAILS }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec spinner = catalog.component("Controls", "Fields", "LadSpinner")
                .description("A value stepped or typed: a text field with arrows. Up and Down (and the arrows) take a step, Page "
                        + "Up and Page Down ten; typed text is taken on Enter or when the focus leaves, on every JavaFX version. A "
                        + "value outside the range is invalid, never pulled in; a value between steps is kept, rounded or refused, "
                        + "as the app chooses. Attached to a submission, a step waits for the answer.");

        spinner.variant("States", LadSpinnerVariants::states)
                .description("Every look side by side, with Modena's spinner for comparison: a value, an edit not yet taken, a "
                        + "value out of range (an error), a warning, a step waiting for its answer (pending), read-only and "
                        + "disabled. Hover an invalid one for its message.");

        spinner.variant("Ladrillo palette", () -> {
            VBox wrap = new VBox(states());
            wrap.getStyleClass().add("ladrillo");
            wrap.getStylesheets().add(LadSpinnerVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            return wrap;
        }).description("The same states with the optional Ladrillo palette: the accent and the tints are Plum; errors and "
                + "warnings keep their own colours.");

        spinner.variantWith("Between steps", ctx -> {
            Spinner<Double> plain = new Spinner<>(0.0, 1.0, 0.0, 0.1);
            plain.setEditable(true);
            LadSpinner<Double> any = tenths(LadSpinner.Fit.ANY);
            LadSpinner<Double> nearest = tenths(LadSpinner.Fit.NEAREST);
            LadSpinner<Double> exact = tenths(LadSpinner.Fit.EXACT);
            ctx.watch("Spinner", plain.valueProperty());
            ctx.watch("ANY", any.valueProperty());
            ctx.watch("NEAREST", nearest.valueProperty());
            ctx.watch("EXACT", exact.valueProperty());
            return grid(new Object[][]{{"Modena's spinner", plain}, {"Any (kept)", any}, {"Nearest (rounded)", nearest},
                    {"Exact (refused)", exact}});
        }).description("Steps of 0.1 from 0 to 1. Type 0.37 in each and press Enter: the spinner and ANY keep 0.37, NEAREST "
                + "makes it 0.40, EXACT refuses it with its message. Then type 5: JavaFX's spinner pulls it in to 1; every "
                + "LadSpinner keeps its value and says 5 is out of range. Leave a field with Tab instead of Enter, on each "
                + "JavaFX version: the LadSpinners take the text the same way. The values are outputs.");

        spinner.variantWith("Arrows", ctx -> {
            Spinner<Integer> plainStacked = new Spinner<>(0, 10, 3);
            Spinner<Integer> plainSide = new Spinner<>(0, 10, 3);
            plainSide.getStyleClass().add("arrows-on-right-horizontal");
            LadSpinner<Integer> stacked = count(3);
            LadSpinner<Integer> sideBySide = count(3);
            sideBySide.setArrows(LadSpinner.Arrows.SIDE_BY_SIDE);
            LadSpinner<Integer> chosen = count(3);
            chosen.arrowsProperty().bind(ctx.choice("Arrows", LadSpinner.Arrows.STACKED));
            return grid(new Object[][]{{"Modena's, stacked", plainStacked}, {"Stacked (the default)", stacked},
                    {"Modena's, side by side", plainSide}, {"Side by side", sideBySide}, {"Chosen above", chosen}});
        }).description("The two ways the arrows sit, each beside Modena's spinner drawn the same way: stacked, each half the "
                + "field's height (the default), or side by side, each as tall as the field and easier to hit.");

        spinner.variantWith("Unit", ctx -> {
            LadSpinner<Double> share = LadSpinner.forDecimal(0, 100, 5, "0", "%");
            share.setValue(40.0);
            share.setLabel("Share");
            share.unitPlacementProperty().bind(ctx.choice("Unit placement", UnitPlacement.INSIDE));
            LadSpinner<Double> weight = LadSpinner.forDecimal(0, 20, 0.5, "0.0", "kg");
            weight.setValue(2.5);
            weight.setLabel("Weight");
            weight.unitPlacementProperty().bind(share.unitPlacementProperty());
            GridPane g = grid(new Object[][]{{"Share", share}, {"Weight", weight}});
            Label shareUnit = share.unitLabel();
            Label weightUnit = weight.unitLabel();
            shareUnit.visibleProperty().bind(share.unitPlacementProperty().isEqualTo(UnitPlacement.OUTSIDE));
            weightUnit.visibleProperty().bind(shareUnit.visibleProperty());
            g.add(shareUnit, 2, 0);
            g.add(weightUnit, 2, 1);
            ctx.watch("share", share.valueProperty());
            return g;
        }).description("The unit is the spinner's: inside the box, between the number and the arrows (the default), in the "
                + "text, or outside, in a label the layout places. Its messages name it: type 120 to see \"From 0 % to 100 %\".");

        spinner.variantWith("Steps that change", ctx -> {
            LadSegmentedControl<Month> month = LadSegmentedControl.of(Month.JANUARY, Month.JANUARY, Month.FEBRUARY, Month.APRIL);
            LadSpinner<Integer> keeps = days(Month.JANUARY);
            LadSpinner<Integer> moves = days(Month.JANUARY);
            keeps.setValue(31);
            moves.setValue(31);
            month.valueProperty().addListener((o, was, now) -> {
                keeps.setSteps(daysOf(now));
                moves.setSteps(daysOf(now));
                moves.commitValue(moves.getSteps().nearest(moves.getValue()));
            });
            ctx.watch("keeps", keeps.valueProperty());
            ctx.watch("moves", moves.valueProperty());
            return grid(new Object[][]{{"Month", month}, {"Day, kept", keeps}, {"Day, moved", moves}});
        }).description("The days follow the month chosen above. Day 31, then February: the first spinner keeps 31 and says it "
                + "is out of range; the second moves to the nearest day, as an app does when it wants that. The values are outputs.");

        spinner.variantWith("Steps and text of your own", ctx -> {
            LadSpinner<Integer> time = new LadSpinner<>(Steps.integers(0, 24 * 60 - 15, 15), hoursAndMinutes(), 9 * 60);
            time.setWrapAround(true);
            time.setFit(LadSpinner.Fit.NEAREST);
            LadSpinner<Double> zoom = LadSpinner.of(Steps.items(Arrays.asList(25.0, 50.0, 100.0, 200.0, 400.0), z -> z),
                    Converters.decimal("0", ""));
            zoom.setUnit("%");
            zoom.setValue(100.0);
            zoom.setFit(LadSpinner.Fit.NEAREST);
            ctx.watch("time (minutes)", time.valueProperty());
            ctx.watch("zoom", zoom.valueProperty());
            return grid(new Object[][]{{"Time of day", time}, {"Zoom", zoom}});
        }).description("Built from the hooks, with nothing new in the spinner. The time is a whole number of minutes in steps "
                + "of 15, shown as hours and minutes by a converter of its own; it wraps past midnight, and 9:07 typed "
                + "becomes 9:00. The zoom is a list of levels that double, measured by themselves: 130 typed becomes 100 %.");

        spinner.variantWith("Submitted", ctx -> {
            LadSpinner<Integer> copies = LadSpinner.forInteger(1, 99);
            Submission<Integer> submission = new Submission<>(1);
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
                int reply = answer.getValue() == Answer.CORRECTS_TO_FIVE ? 5 : v;
                PauseTransition later = new PauseTransition(Duration.seconds(delay.getValue().doubleValue()));
                later.setOnFinished(e -> submission.answer(reply));
                later.play();
            });
            submission.addSettlementListener(ctx.output("settled")::accept);
            submission.attach(copies);
            ctx.watch("value", copies.valueProperty());
            return grid(new Object[][]{{"Copies", copies}});
        }).description("The value is the other side's. Press Up several times fast: the first step is sent and the spinner "
                + "waits (filled, arrows off, no step gets through), then goes on from what the other side said: the same, a "
                + "correction, or the old value when no answer comes in time or the request fails. Every settlement is an output.");
    }

    private static Node states() {
        Spinner<Integer> plain = new Spinner<>(0, 10, 3);
        plain.setEditable(true);
        LadSpinner<Integer> value = count(3);
        LadSpinner<Integer> edited = count(3);
        edited.getEditor().setText("7");
        LadSpinner<Integer> outOfRange = count(42);
        LadSpinner<Integer> warning = count(9);
        warning.validate("high", Validators.rule(v -> v < 9, Message.warning("9 or more: is that intended?")));
        LadSpinner<Integer> pending = count(3);
        Submission<Integer> s = new Submission<>(3, v -> { });
        s.setTimeout(Duration.INDEFINITE);
        s.attach(pending);
        pending.increment();
        LadSpinner<Integer> readOnly = count(3);
        readOnly.setEditable(false);
        LadSpinner<Integer> disabled = count(3);
        disabled.setDisable(true);
        return grid(new Object[][]{{"Modena's spinner", plain}, {"Value", value}, {"Edited", edited},
                {"Out of range", outOfRange}, {"Warning", warning}, {"Pending", pending}, {"Read-only", readOnly},
                {"Disabled", disabled}});
    }

    private static LadSpinner<Integer> count(int v) {
        LadSpinner<Integer> s = LadSpinner.forInteger(0, 10);
        s.setValue(v);
        return s;
    }

    private static LadSpinner<Double> tenths(LadSpinner.Fit fit) {
        LadSpinner<Double> s = LadSpinner.forDecimal(0, 1, 0.1, "0.00", "");
        s.setFit(fit);
        return s;
    }

    private static LadSpinner<Integer> days(Month month) {
        return new LadSpinner<>(daysOf(month), Converters.integer(), 1);
    }

    private static Steps<Integer> daysOf(Month month) {
        List<Integer> days = new ArrayList<>();
        for (int d = 1; d <= month.length(Year.isLeap(2026)); d++) {
            days.add(d);
        }
        return Steps.items(days, d -> d);
    }

    /** Minutes since midnight, as "9:05"; typed as "9:05" or "905". */
    private static StringConverter<Integer> hoursAndMinutes() {
        return new StringConverter<Integer>() {
            @Override
            public String toString(Integer minutes) {
                return minutes == null ? "" : String.format("%d:%02d", minutes / 60, minutes % 60);
            }

            @Override
            public Integer fromString(String text) {
                String t = text.trim().replace(":", "");
                if (!t.matches("\\d{1,4}")) {
                    throw new IllegalArgumentException("A time, as 9:05");
                }
                int n = Integer.parseInt(t);
                int h = t.length() <= 2 ? n : n / 100;
                int m = t.length() <= 2 ? 0 : n % 100;
                if (m > 59) {
                    throw new IllegalArgumentException("A time, as 9:05");
                }
                return h * 60 + m;
            }
        };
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
            label.setLabelFor(node instanceof LadSpinner ? ((LadSpinner<?>) node).getEditor() : node);
            if (node instanceof LadField && ((LadField<?>) node).labelProperty().get() == null) {
                ((LadField<?>) node).labelProperty().set((String) r[0]);
            }
            grid.addRow(row++, label, node);
        }
        return grid;
    }
}
