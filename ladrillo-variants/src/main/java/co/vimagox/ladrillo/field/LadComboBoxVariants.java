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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.Arrays;

/** LadComboBox's variants: every state it has, items that change under it, any type, plain and submitted. */
public final class LadComboBoxVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** What the other side does with a request, in the "Submitted" variant. */
    public enum Answer { CONFIRMS, CORRECTS_TO_NORMAL, NEVER_ANSWERS, FAILS }

    /** An app's own type, for the "Any type" variant. */
    public enum Channel { LEFT, RIGHT, BOTH }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec box = catalog.component("Controls", "Fields", "LadComboBox")
                .description("A choice of one item, of the app's type. On its own it acts as a combo box does: a pick is the "
                        + "value. Its value never changes behind the app's back: when the items change, it stays, marked "
                        + "invalid until it is among them again. Attached to a submission, a pick waits for the answer.");

        box.variant("States", LadComboBoxVariants::states)
                .description("Every look side by side, with Modena's combo box for comparison: a value, no value yet (the prompt), "
                        + "a value that is not among the items (an error), a warning, a pick waiting for its answer (pending), "
                        + "and disabled.");

        box.variant("Ladrillo palette", () -> {
            VBox wrap = new VBox(states());
            wrap.getStyleClass().add("ladrillo");
            wrap.getStylesheets().add(LadComboBoxVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
            return wrap;
        }).description("The same states with the optional Ladrillo palette: the accent and the pending fill are Plum; errors "
                + "and warnings keep their own colours.");

        box.variantWith("Items that change", ctx -> {
            ObservableList<String> items = FXCollections.observableArrayList("Slow", "Normal", "Fast");
            LadComboBox<String> lad = new LadComboBox<>(items);
            lad.setValue("Fast");
            ComboBox<String> plain = new ComboBox<>(items);
            plain.setValue("Fast");
            ctx.watch("LadComboBox value", lad.valueProperty());
            ctx.watch("ComboBox value", plain.valueProperty());
            ctx.watch("valid", lad.validProperty());
            Button remove = new Button("Remove Fast");
            remove.setOnAction(e -> items.remove("Fast"));
            Button add = new Button("Add Fast back");
            add.setOnAction(e -> {
                if (!items.contains("Fast")) {
                    items.add("Fast");
                }
            });
            Button pickFast = new Button("Set both to Fast");
            pickFast.setOnAction(e -> {
                lad.setValue("Fast");
                plain.setValue("Fast");
            });
            return grid(new Object[][]{{"LadComboBox", lad}, {"ComboBox", plain}, {"", new HBox(8, remove, add, pickFast)}});
        }).description("Both share one list. Remove Fast: the ComboBox silently picks another item; the LadComboBox keeps "
                + "Fast, marked invalid (hover for the message). Add it back and it is valid again. Both values are outputs.");

        box.variantWith("Any type", ctx -> {
            LadComboBox<Channel> channel = LadComboBox.of(Channel.BOTH, new StringConverter<Channel>() {
                @Override
                public String toString(Channel c) {
                    return c == null ? "" : c == Channel.BOTH ? "Both channels" : c.name().charAt(0) + c.name().substring(1).toLowerCase() + " only";
                }

                @Override
                public Channel fromString(String s) {
                    throw new UnsupportedOperationException("not editable");
                }
            }, Arrays.asList(Channel.values()));
            LadComboBox<Integer> rate = LadComboBox.of(null, 44100, 48000, 96000);
            rate.setPromptText("Choose a rate");
            rate.validate("required", Validators.required());
            ctx.watch("channel", channel.valueProperty());
            ctx.watch("rate", rate.valueProperty());
            return grid(new Object[][]{{"Channel", channel}, {"Sample rate", rate}});
        }).description("Items of any type, named by a converter (an enum here), or shown as they are (numbers). The rate has "
                + "no value yet and is required: its prompt shows, and it is invalid until a rate is picked.");

        box.variantWith("Submitted", ctx -> {
            LadComboBox<String> speed = LadComboBox.of(null, "Slow", "Normal", "Fast");
            Submission<String> submission = new Submission<>("Normal");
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
                String reply = answer.getValue() == Answer.CORRECTS_TO_NORMAL ? "Normal" : v;
                PauseTransition later = new PauseTransition(Duration.seconds(delay.getValue().doubleValue()));
                later.setOnFinished(e -> submission.answer(reply));
                later.play();
            });
            submission.addSettlementListener(ctx.output("settled")::accept);
            submission.attach(speed);
            ctx.watch("value", speed.valueProperty());
            return grid(new Object[][]{{"Speed", speed}});
        }).description("The value is the other side's. Pick another speed: the combo box shows the pick, waits for the answer "
                + "(the list does not open, no key picks), then shows what the other side said: the same, a correction, or "
                + "the old value when no answer comes in time or the request fails. Every settlement is an output.");
    }

    private static Node states() {
        ComboBox<String> plain = new ComboBox<>(FXCollections.observableArrayList("Slow", "Normal", "Fast"));
        plain.setValue("Normal");
        LadComboBox<String> value = speeds("Normal");
        LadComboBox<String> none = speeds(null);
        none.setPromptText("Choose a speed");
        LadComboBox<String> notAChoice = speeds("Turbo");
        LadComboBox<String> warning = speeds("Fast");
        warning.validate("fast", Validators.rule(v -> !"Fast".equals(v), Message.warning("Fast: is that intended?")));
        LadComboBox<String> pending = speeds("Normal");
        Submission<String> s = new Submission<>("Normal", v -> { });
        s.setTimeout(Duration.INDEFINITE);
        s.attach(pending);
        pending.getSelectionModel().select("Fast");
        LadComboBox<String> disabled = speeds("Normal");
        disabled.setDisable(true);
        return grid(new Object[][]{{"Modena's combo box", plain}, {"Value", value}, {"No value yet", none},
                {"Not among the items", notAChoice}, {"Warning", warning}, {"Pending", pending}, {"Disabled", disabled}});
    }

    private static LadComboBox<String> speeds(String v) {
        return LadComboBox.of(v, "Slow", "Normal", "Fast");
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
            if (node instanceof LadComboBox && ((LadComboBox<?>) node).getLabel() == null) {
                ((LadComboBox<?>) node).setLabel((String) r[0]);
            } else if (node instanceof ComboBox && !(node instanceof LadComboBox)) {
                node.setAccessibleText((String) r[0]);
            }
            if (node instanceof ComboBox) {
                ((ComboBox<?>) node).setPrefWidth(160);
            }
            grid.addRow(row++, label, node);
        }
        return grid;
    }
}
