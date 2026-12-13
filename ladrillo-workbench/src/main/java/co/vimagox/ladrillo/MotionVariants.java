package co.vimagox.ladrillo;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

/** Motion's moves on sample nodes, with the switch. */
public final class MotionVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec motion = catalog.component("App-wide", "Motion", "Motion")
                .description("One switch for motion and the few moves the components share: reveal, hide, turn, size "
                        + "and pulse. A move asked twice starts from where the first stood; with motion off, each ends "
                        + "at once in its end state.");
        motion.variantWith("Each move", ctx -> {
            ObservableValue<Boolean> on = ctx.bool("Motion", true);
            on.addListener((o, was, now) -> Motion.setEnabled(now));
            Label shown = new Label("Here I am");
            shown.setStyle("-fx-padding: 8; -fx-background-color: -fx-control-inner-background; "
                    + "-fx-border-color: -fx-box-border;");
            Button reveal = new Button("Reveal");
            reveal.setOnAction(e -> Motion.reveal(shown));
            Button hide = new Button("Hide");
            hide.setOnAction(e -> Motion.hide(shown, () -> shown.setVisible(false)));
            SVGPath chevron = new SVGPath();
            chevron.setContent("M5.6 3.4 7 2l6 6-6 6-1.4-1.4L10.2 8z");
            Button turn = new Button("Turn");
            boolean[] open = {false};
            turn.setOnAction(e -> {
                open[0] = !open[0];
                Motion.turn(chevron, open[0] ? 90 : 0);
            });
            Label panel = new Label("A panel with its own width: its text is uncovered, not squeezed.");
            panel.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            VBox panelBox = new VBox(panel);
            panelBox.setStyle("-fx-background-color: -fx-control-inner-background; -fx-padding: 8;");
            Button size = new Button("Open or shut");
            boolean[] wide = {true};
            size.setOnAction(e -> {
                wide[0] = !wide[0];
                Motion.size(panelBox, Orientation.HORIZONTAL, wide[0] ? -1 : 0);
            });
            Circle dot = new Circle(6, Color.web("#2E7D32"));
            Button pulse = new Button("Pulse");
            Runnable[] stop = {null};
            pulse.setOnAction(e -> {
                if (stop[0] == null) {
                    stop[0] = Motion.pulse(dot);
                } else {
                    stop[0].run();
                    stop[0] = null;
                }
            });
            VBox box = new VBox(12,
                    new HBox(8, reveal, hide, shown),
                    new HBox(8, turn, chevron),
                    new HBox(8, size, panelBox, new Label("beside it")),
                    new HBox(8, pulse, dot));
            for (javafx.scene.Node n : box.getChildren()) {
                ((HBox) n).setAlignment(Pos.CENTER_LEFT);
            }
            box.setPadding(new Insets(16));
            return box;
        }).description("Press each button twice quickly: the second starts from where the first stood. Turn the "
                + "switch off: every move ends at once, and the pulse stops at full.");
    }
}
