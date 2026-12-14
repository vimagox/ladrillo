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
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Arrays;

/** LadCheckBox's variants: every state it has, any two values, plain and submitted. */
public final class LadCheckBoxVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** What the other side does with a request, in the "Submitted" variant. */
    public enum Answer { CONFIRMS, REFUSES, NEVER_ANSWERS, FAILS }

    /** Two values of an app's own type, for the "Any two values" variant. */
    public enum Mode { AUTOMATIC, MANUAL }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec box = catalog.component("Controls", "Fields", "LadCheckBox")
                .description("A check box for any two values of the app's type: on when checked, off when not. A click is a "
                        + "commit. A value that is neither shows as indeterminate and is never changed silently. Attached to "
                        + "a submission, a click waits for the other side's answer.");

        box.variant("States", LadCheckBoxVariants::states)
                .description("Every look side by side, with Modena's check box for comparison: on, off, no value yet, a value "
                        + "that is neither (an error), a warning, a click waiting for its answer (pending), and disabled.");

        box.variant("Ladrillo palette", () -> {
            VBox wrap = new VBox(states());
            wrap.getStyleClass().add("ladrillo");
            wrap.getStylesheets().add(LadCheckBoxVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            return wrap;
        }).description("The same states with the optional Ladrillo palette: the accent and the pending fill are Plum; errors "
                + "and warnings keep their own colours.");

        box.variantWith("Any two values", ctx -> {
            LadCheckBox<Boolean> remember = LadCheckBox.forBoolean("Remember me");
            LadCheckBox<Integer> output = new LadCheckBox<>(1, 0);
            output.setText("Output on (1 or 0)");
            LadCheckBox<String> power = new LadCheckBox<>("ON", "OFF", "ON");
            power.setText("Power (\"ON\" or \"OFF\")");
            LadCheckBox<Mode> mode = new LadCheckBox<>(Mode.AUTOMATIC, Mode.MANUAL);
            mode.setText("Automatic (or manual)");
            ctx.watch("remember", remember.valueProperty());
            ctx.watch("output", output.valueProperty());
            ctx.watch("power", power.valueProperty());
            ctx.watch("mode", mode.valueProperty());
            return column(remember, output, power, mode);
        }).description("One check box, any type: true/false, 1/0, \"ON\"/\"OFF\", two constants of an enum. Each value is "
                + "an output: click to see it change.");

        box.variantWith("Neither value", ctx -> {
            LadCheckBox<Integer> output = new LadCheckBox<>(1, 0, null);
            output.setText("Output on");
            output.validate("required", Validators.required());
            ctx.watch("value", output.valueProperty());
            ctx.watch("valid", output.validProperty());
            Button none = new Button("Set null");
            none.setOnAction(e -> output.setValue(null));
            Button two = new Button("Set 2");
            two.setOnAction(e -> output.setValue(2));
            Button one = new Button("Set 1");
            one.setOnAction(e -> output.setValue(1));
            LadCheckBox<Integer> maybe = new LadCheckBox<>(1, 0, 1);
            maybe.setText("Neither allowed (allowIndeterminate)");
            maybe.setAllowIndeterminate(true);
            ctx.watch("neither allowed", maybe.valueProperty());
            return column(output, new HBox(8, none, two, one), maybe);
        }).description("A value from code that is neither of the two shows as indeterminate and stays: null is no value "
                + "yet (an error here, as the field is required), 2 is an error with its message (hover for the tooltip). A "
                + "click from neither gives the on value. With allowIndeterminate a person may pick neither: on, off, "
                + "neither (null).");

        box.variantWith("Submitted", ctx -> {
            LadCheckBox<Integer> output = new LadCheckBox<>(1, 0);
            output.setText("Output on");
            Submission<Integer> submission = new Submission<>(0);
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
                Integer reply = answer.getValue() == Answer.REFUSES ? submission.getAnswered() : v;
                PauseTransition later = new PauseTransition(Duration.seconds(delay.getValue().doubleValue()));
                later.setOnFinished(e -> submission.answer(reply));
                later.play();
            });
            submission.addSettlementListener(ctx.output("settled")::accept);
            submission.attach(output);
            ctx.watch("value", output.valueProperty());
            return column(output);
        }).description("The value is the other side's. Click: the box shows the click, waits for the answer (and takes no "
                + "click and no key), then shows what the other side said: the same, a refusal (the old value), or the old "
                + "value when no answer comes in time or the request fails. Every settlement is an output.");
    }

    private static Node states() {
        CheckBox plain = new CheckBox("Modena's check box");
        LadCheckBox<Integer> on = flag(1, "On");
        LadCheckBox<Integer> off = flag(0, "Off");
        LadCheckBox<Integer> none = flag(null, "No value yet");
        LadCheckBox<Integer> neither = flag(2, "Neither value (2)");
        LadCheckBox<Integer> warning = flag(1, "Warning");
        warning.validate("on", Validators.rule(v -> v == null || v == 0, Message.warning("On: is that intended?")));
        LadCheckBox<Integer> pending = flag(0, "Pending");
        Submission<Integer> s = new Submission<>(0, v -> { });
        s.setTimeout(Duration.INDEFINITE);
        s.attach(pending);
        pending.fire();
        LadCheckBox<Integer> disabled = flag(1, "Disabled");
        disabled.setDisable(true);
        return column(plain, on, off, none, neither, warning, pending, disabled);
    }

    private static LadCheckBox<Integer> flag(Integer v, String text) {
        LadCheckBox<Integer> b = new LadCheckBox<>(1, 0, v);
        b.setText(text);
        return b;
    }

    private static Node column(Node... rows) {
        GridPane grid = new GridPane();
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        Arrays.stream(rows).forEach(r -> grid.addRow(grid.getChildren().size(), r));
        return grid;
    }
}
