package co.vimagox.ladrillo.display;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

/** LadMeter's variants: a value against its zones, past its range, and with no value. */
public final class MeterVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec meter = catalog.component("Display", "LadMeter")
                .description("A value against its range: zones for good, near the limit and past it, a tick where the "
                        + "value is, an arrow past the range, nothing for no value.");
        meter.variantWith("A disk filling up", ctx -> {
            ObservableValue<Number> used = ctx.number("Used (GB)", 60, -20, 160);
            ObservableValue<Boolean> none = ctx.bool("No value", false);
            LadMeter disk = new LadMeter(0, 128, Zone.fromMarks(0, 128, Double.NaN, Double.NaN, 96, 115));
            disk.setLabel("Disk");
            LadReadout<Double> readout = LadReadout.forDecimal("0", "GB");
            readout.setLabel("Disk");
            Runnable show = () -> {
                double v = none.getValue() ? Double.NaN : used.getValue().doubleValue();
                disk.setValue(v);
                if (Double.isNaN(v)) {
                    readout.setValue(null);
                    readout.setFreshness(LadReadout.Freshness.UNKNOWN);
                } else {
                    readout.setValue(v);
                }
            };
            used.addListener(o -> show.run());
            none.addListener(o -> show.run());
            show.run();
            LadMeter queue = new LadMeter(0, 50, Zone.fromMarks(0, 50, 2, 5, Double.NaN, Double.NaN));
            queue.setLabel("Free workers");
            queue.setValue(4);
            ctx.watch("zone", disk.kindProperty());
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(10);
            g.setPadding(new Insets(16));
            g.setAlignment(Pos.CENTER_LEFT);
            g.addRow(0, new Label("Disk"), disk, readout);
            g.addRow(1, new Label("Free workers"), queue);
            return g;
        }).description("Move the value: the tick slides through the zones; past 128 it stays at the end with an arrow "
                + "beyond; no value shows no tick. The second meter has low marks only.");
    }
}
