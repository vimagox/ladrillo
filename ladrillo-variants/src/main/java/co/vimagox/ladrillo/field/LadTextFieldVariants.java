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
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Arrays;

/** LadTextField's variants: every state it has, plain and submitted, each with its inputs and outputs. */
public final class LadTextFieldVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** What the other side does with a request, in the "Submitted" variant. */
    public enum Answer { CONFIRMS, CORRECTS_TO_HALF, NEVER_ANSWERS, FAILS }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec field = catalog.component("Controls", "Fields", "LadTextField")
                .description("A text field with a typed value, checked as the person types. On its own it acts as a text "
                        + "field does: the value follows the text whenever the text is a value. Attached to a submission, an "
                        + "edit waits for Enter or leaving, then for the other side's answer.");

        field.variant("States", LadTextFieldVariants::states)
                .description("Every look side by side: a value, an edit not yet taken, an error, a warning, a commit waiting "
                        + "for its answer (pending), read-only and disabled.");

        field.variant("Ladrillo palette", () -> {
            Node grid = states();
            VBox box = new VBox(grid);
            box.getStyleClass().add("ladrillo");
            box.getStylesheets().add(LadTextFieldVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            return box;
        }).description("The same states with the optional Ladrillo palette: the accent is Plum; errors and warnings keep "
                + "their own colours, never a brick's.");

        field.variantWith("Checked as you type", ctx -> {
            LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");
            weight.setValue(1.2);
            weight.setLabel("Weight");
            weight.setHelp("Between the two bounds; above the warning line it is allowed but flagged.");
            weight.validate("required", Validators.required())
                    .validate("min", Validators.atLeast(ctx.number("Minimum", 0, -10, 10), b -> "At least " + Validators.tidy(b)))
                    .validate("max", Validators.atMost(ctx.number("Maximum", 5, 0, 20), b -> "At most " + Validators.tidy(b)))
                    .validate("high", Validators.rule(v -> v <= 4, Message.warning("Above 4: is that intended?")));
            ctx.watch("value", weight.valueProperty());
            ctx.watch("valid", weight.validProperty());
            return row(weight, "Weight");
        }).description("A decimal with its unit, used as a plain field. Type 12, 4.5, abc or nothing: the message says why, "
                + "and the value follows only text no check says error about; Enter or leaving writes it with its unit. Minimum "
                + "and Maximum are inputs: the field checks again when they move.");

        field.variant("Bound to another field", () -> {
            LadTextField<Double> limit = LadTextField.forDecimal("0.0##", "kg");
            limit.setValue(8.0);
            limit.setLabel("Limit");
            LadTextField<Double> share = LadTextField.forDecimal("0.0##", "kg");
            share.setValue(1.5);
            share.setLabel("Share");
            ObservableValue<Number> quarter = Bindings.createObjectBinding(
                    () -> limit.getValue() == null ? null : limit.getValue() / 4, limit.valueProperty());
            share.validate("max", Validators.atMost(quarter, b -> "At most a quarter of the limit (" + Validators.tidy(b) + " kg)"));
            return grid(new Object[][]{{"Limit", limit}, {"Share", share}});
        }).description("One field's bound is another's value, by a binding, not an expression: type a Limit of 4 and the "
                + "Share of 1.5 turns invalid.");

        field.variantWith("Submitted", ctx -> {
            LadTextField<Double> target = LadTextField.forDecimal("0.0##", "kg");
            target.setLabel("Target");
            Submission<Double> submission = new Submission<>(3.3);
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
                Double reply = answer.getValue() == Answer.CORRECTS_TO_HALF ? v / 2 : v;
                PauseTransition later = new PauseTransition(Duration.seconds(delay.getValue().doubleValue()));
                later.setOnFinished(e -> submission.answer(reply));
                later.play();
            });
            submission.addSettlementListener(ctx.output("settled")::accept);
            submission.attach(target);
            ctx.watch("value", target.valueProperty());
            return row(target, "Target");
        }).description("The value is the other side's. Type a new one and press Enter: the field waits for the answer (and takes no input), "
                + "then shows what the other side said: the same value, a corrected one, or the old one when no answer comes "
                + "in time or the request fails. Every settlement is an output.");

        field.variant("Submitting", () -> {
            LadTextField<Double> target = LadTextField.forDecimal("0.0##", "kg");
            target.setLabel("Target");
            Submission<Double> submission = new Submission<>(3.3, v -> { });
            submission.setTimeout(Duration.INDEFINITE);
            submission.attach(target);
            target.setText("5");
            target.commit();
            return row(target, "Target");
        }).description("A request that is out and never answered: the field shows the value asked for, waits, and takes no "
                + "input. (Its timeout is turned off, so it stays this way.)");

        field.variantWith("Unit", ctx -> {
            ObservableValue<UnitPlacement> where = ctx.choice("Unit placement", UnitPlacement.INSIDE);
            Object[][] rows = {{"Weight", 2.5, "kg"}, {"Share", 40.0, "%"}, {"Width", 120.0, "px"}, {"Duration", 15.0, "min"}};
            GridPane g = grid(new Object[0][]);
            for (int i = 0; i < rows.length; i++) {
                LadTextField<Double> f = LadTextField.forDecimal("0.0##", (String) rows[i][2]);
                f.setValue((Double) rows[i][1]);
                f.setLabel((String) rows[i][0]);
                f.unitPlacementProperty().bind(where);
                f.setPrefColumnCount(10);
                Label name = new Label((String) rows[i][0]);
                name.setLabelFor(f);
                Label unit = f.unitLabel();
                unit.visibleProperty().bind(Bindings.createBooleanBinding(() -> where.getValue() == UnitPlacement.OUTSIDE, where));
                g.addRow(i, name, f, unit);
                if (i == 0) {
                    ctx.watch("weight", f.valueProperty());
                    ctx.watch("weight's text", f.textProperty());
                }
            }
            return g;
        }).description("Where the unit is shown. Inside the box (the default): after the number, paler, never selected or "
                + "copied. In the text: written after the number, as one string. Outside: the field shows the number and the "
                + "layout puts the unit's label beside it, so the boxes line up. Whatever the placement, 2.5, 2.5 kg and "
                + "2.5kg are all read as 2.5, and 2.5 g is not a weight.");

        field.variant("Converters", () -> {
            LadTextField<String> name = LadTextField.forText();
            name.setValue("Front page");
            LadTextField<Integer> count = LadTextField.forInteger();
            count.setValue(12);
            LadTextField<Double> amount = LadTextField.forDecimal("0.00", "g");
            amount.setUnitPlacement(UnitPlacement.IN_TEXT);
            amount.setValue(250.0);
            LadTextField<Double> plain = LadTextField.forDecimal("#.###", "");
            plain.setValue(0.125);
            return grid(new Object[][]{{"Text", name}, {"Whole number", count}, {"Decimal with a unit", amount},
                    {"Decimal", plain}});
        }).description("One field, any type: the converter says how a value is written and read (text, whole numbers, "
                + "decimals with a pattern and a unit). Each parses strictly: 12a is not a number.");
    }

    private static Node states() {
        LadTextField<Double> value = decimal(2.5);
        LadTextField<Double> edited = decimal(2.5);
        edited.setCommitPolicy(LadTextField.CommitPolicy.ENTER_OR_FOCUS_LOSS);   // an edit that waits for Enter
        edited.setText("3.75");
        LadTextField<Double> error = decimal(2.5);
        error.validate("max", Validators.atMost(5));
        error.setText("12");
        LadTextField<Double> warning = decimal(4.5);
        warning.validate("high", Validators.rule(v -> v <= 4, Message.warning("Above 4")));
        LadTextField<Double> submitting = decimal(2.5);
        Submission<Double> s = new Submission<>(2.5, v -> { });
        s.setTimeout(Duration.INDEFINITE);
        s.attach(submitting);
        submitting.setText("3");
        submitting.commit();
        LadTextField<Double> readOnly = decimal(2.5);
        readOnly.setEditable(false);
        LadTextField<Double> disabled = decimal(2.5);
        disabled.setDisable(true);
        return grid(new Object[][]{{"Value", value}, {"Edited", edited}, {"Invalid", error}, {"Warning", warning},
                {"Submitting", submitting}, {"Read-only", readOnly}, {"Disabled", disabled}});
    }

    private static LadTextField<Double> decimal(double v) {
        LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
        f.setValue(v);
        return f;
    }

    private static Node row(LadTextField<?> field, String label) {
        return grid(new Object[][]{{label, field}});
    }

    private static GridPane grid(Object[][] rows) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));
        Arrays.stream(rows).forEach(r -> {
            Label label = new Label((String) r[0]);
            LadTextField<?> field = (LadTextField<?>) r[1];
            label.setLabelFor(field);
            if (field.getLabel() == null) {
                field.setLabel((String) r[0]);
            }
            field.setPrefColumnCount(10);
            GridPane.setHgrow(field, Priority.NEVER);
            grid.addRow(grid.getChildren().size() / 2, label, field);
        });
        return grid;
    }
}
