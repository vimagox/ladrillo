package co.vimagox.ladrillo.display;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.field.LadTextField;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Random;

/** The display components' variants: read-outs in each freshness, live values that hold still, lines of description. */
public final class DisplayVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec sparkline = catalog.component("Display", "Values", "LadSparkline")
                .description("A small line of recent values beside a number: whether it climbs, falls or holds. No axes; "
                        + "the last value is a dot; a screen reader hears the last, lowest and highest.");
        sparkline.variant("Shapes", () -> {
            javafx.collections.ObservableList<Number> rising = javafx.collections.FXCollections.observableArrayList(
                    12, 14, 13, 17, 19, 18, 23, 26);
            javafx.collections.ObservableList<Number> falling = javafx.collections.FXCollections.observableArrayList(
                    80, 76, 77, 70, 64, 66, 58, 51);
            javafx.collections.ObservableList<Number> flat = javafx.collections.FXCollections.observableArrayList(
                    40, 40, 40, 40);
            javafx.collections.ObservableList<Number> fixed = javafx.collections.FXCollections.observableArrayList(
                    52, 55, 51, 54, 53);
            LadSparkline pinned = new LadSparkline(fixed);
            pinned.setMin(0);
            pinned.setMax(100);
            return grid(new Object[][]{{"Dough rising (%)", new LadSparkline(rising)},
                    {"Flour left (kg)", new LadSparkline(falling)}, {"Oven, steady (min)", new LadSparkline(flat)},
                    {"Humidity, 0 to 100 %", pinned}});
        }).description("Each scaled to its own values, but the last, whose range is fixed at 0 to 100 so a small "
                + "change reads as small. A steady value is a line through the middle.");

        sparkline.variantWith("Live", ctx -> {
            ObservableValue<Number> keep = ctx.integer("Values kept", 40, 5, 120);
            javafx.collections.ObservableList<Number> values = javafx.collections.FXCollections.observableArrayList();
            LadSparkline line = new LadSparkline(values);
            line.setPrefSize(160, 32);
            Label last = new Label();
            Random random = new Random(3);
            double[] v = {500};
            Timeline t = new Timeline(new KeyFrame(Duration.millis(200), e -> {
                v[0] = Math.max(0, v[0] + random.nextGaussian() * 20);
                values.add(Math.round(v[0]));
                while (values.size() > keep.getValue().intValue()) {
                    values.remove(0);
                }
                last.setText(Math.round(v[0]) + " g");
            }));
            t.setCycleCount(Timeline.INDEFINITE);
            line.sceneProperty().addListener((o, was, now) -> {
                if (now == null) {
                    t.stop();
                } else {
                    t.play();
                }
            });
            javafx.scene.layout.HBox row = new javafx.scene.layout.HBox(10, new Label("Dough on the scale"), line, last);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("A reading five times a second, the oldest dropped past the number kept.");

        ComponentSpec readout = catalog.component("Display", "Values", "LadReadout")
                .description("A value shown, not typed: drawn as a read-only field, so it lines up with the fields beside it; "
                        + "its digits hold still as it changes; it says whether the value is known. It can be copied, and a "
                        + "screen reader reads it.");

        readout.variant("Freshness", () -> {
            LadTextField<Double> field = LadTextField.forDecimal("0.00", "kg");
            field.setValue(2.5);
            field.setEditable(false);
            LadReadout<Double> unknown = LadReadout.forDecimal("0.00", "kg");
            return grid(new Object[][]{{"Read-only field", field}, {"Not read yet", unknown},
                    {"Reading", at(LadReadout.Freshness.READING)}, {"Fresh", at(LadReadout.Freshness.FRESH)},
                    {"Out of date", at(LadReadout.Freshness.STALE)}, {"Could not be read", at(LadReadout.Freshness.FAILED)}});
        }).description("Each freshness beside a read-only field: not read yet (empty, paler), reading (tinted as a field "
                + "waiting for an answer), fresh, out of date (paler) and could not be read (the error border, the last "
                + "value still shown). Click one and press Ctrl/Cmd+C, or right-click: the text as shown is copied.");

        readout.variantWith("A live value", ctx -> {
            LadReadout<Double> steady = LadReadout.forDecimal("0.000", "kg");
            steady.setLabel("Load");
            steady.setWidestText("-000.000");
            Label plain = new Label();
            plain.setMinWidth(120);
            ObservableValue<Number> rate = ctx.number("Readings a second", 10, 1, 30);
            ObservableValue<Number> stale = ctx.number("Out of date after (s)", 2, 0.5, 10);
            steady.staleAfterProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(
                    () -> Duration.seconds(stale.getValue().doubleValue()), stale));
            ObservableValue<Boolean> paused = ctx.bool("Pause the readings", false);
            Random random = new Random(7);
            double[] v = {12.5};
            Timeline t = new Timeline(new KeyFrame(Duration.millis(100), e -> {
                if (paused.getValue()) {
                    return;
                }
                v[0] += (random.nextDouble() - 0.5) * 9;
                steady.setValue(v[0]);
                plain.setText(String.format("%.3f kg", v[0]));
            }));
            t.setCycleCount(Timeline.INDEFINITE);
            rate.addListener((o, was, now) -> t.setRate(now.doubleValue() / 10));
            steady.sceneProperty().addListener((o, was, now) -> {
                if (now == null) {
                    t.stop();
                } else {
                    t.play();
                }
            });
            ctx.watch("freshness", steady.freshnessProperty());
            return grid(new Object[][]{{"Read-out", steady}, {"Label", plain}});
        }).description("A value read ten times a second, crossing zero: the read-out's digits and point hold still, the "
                + "plain label's jump. Pause the readings: after the time set, the read-out says it may be out of date.");

        ComponentSpec digits = catalog.component("Display", "Values", "LadSteadyDigits")
                .description("One line whose digits take the same width, and whose sign keeps its room, so a changing number "
                        + "does not move. Its width is set by a sample of the widest text.");
        digits.variant("Beside a label", () -> {
            LadSteadyDigits d = new LadSteadyDigits("1.11");
            d.setWidestText("-00.00");
            Label plain = new Label("1.11");
            Random random = new Random(3);
            Timeline t = new Timeline(new KeyFrame(Duration.millis(250), e -> {
                String s = String.format("%.2f", (random.nextDouble() - 0.5) * 80);
                d.setText(s);
                plain.setText(s);
            }));
            t.setCycleCount(Timeline.INDEFINITE);
            d.sceneProperty().addListener((o, was, now) -> {
                if (now == null) {
                    t.stop();
                } else {
                    t.play();
                }
            });
            plain.setMinWidth(60);
            return grid(new Object[][]{{"Steady", d}, {"Label", plain}});
        }).description("The same numbers four times a second: the steady digits stay in place, the label's move.");

        ComponentSpec info = catalog.component("Controls", "Labels", "LadInfoLabel")
                .description("One line of description that never wraps: cut with an ellipsis, the whole text in a tooltip, an "
                        + "info glyph at the right edge when there is more. One line tall even when empty.");
        info.variantWith("A column that narrows", ctx -> {
            LadInfoLabel a = new LadInfoLabel("Where the copies of every file are kept, one folder per day, for thirty days");
            LadInfoLabel b = new LadInfoLabel("Kept for thirty days");
            LadInfoLabel c = new LadInfoLabel("Copies");
            c.setDetails("Copies are made every night at two, when nothing else runs, and kept for thirty days.");
            LadInfoLabel d = new LadInfoLabel("Shown with a tooltip whenever there is text");
            d.setTooltipWhen(LadInfoLabel.TooltipWhen.ALWAYS);
            LadInfoLabel empty = new LadInfoLabel("");
            ObservableValue<Boolean> filled = ctx.bool("Fill the empty line", false);
            filled.addListener((o, was, now) -> empty.setText(now ? "Set later, the rows below stay" : ""));
            Label below = new Label("The row below the empty line");
            VBox column = new VBox(6, a, b, c, d, empty, below);
            column.setPadding(new Insets(16));
            ObservableValue<Number> width = ctx.number("Column width", 220, 60, 520);
            column.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                    () -> width.getValue().doubleValue(), width));
            column.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            ctx.watch("first is cut", a.cutProperty());
            return column;
        }).description("Narrow the column: a line that no longer fits is cut, and its glyph and tooltip appear; widen it "
                + "and they go. The third line has a short text and longer details, so its glyph is always there. Fill the "
                + "empty line: the row below does not move.");
    }

    private static LadReadout<Double> at(LadReadout.Freshness f) {
        LadReadout<Double> r = LadReadout.forDecimal("0.00", "kg");
        r.setValue(2.5);
        r.setFreshness(f);
        return r;
    }

    private static Node grid(Object[][] rows) {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(8);
        g.setPadding(new Insets(16));
        g.setAlignment(Pos.TOP_LEFT);
        for (int i = 0; i < rows.length; i++) {
            Label l = new Label((String) rows[i][0]);
            Node n = (Node) rows[i][1];
            l.setLabelFor(n);
            if (n instanceof LadReadout) {
                ((LadReadout<?>) n).setLabel((String) rows[i][0]);
            } else if (n instanceof LadTextField) {
                ((LadTextField<?>) n).setLabel((String) rows[i][0]);
            }
            g.addRow(i, l, n);
        }
        return g;
    }
}
