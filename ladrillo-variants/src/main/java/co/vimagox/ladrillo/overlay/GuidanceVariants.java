package co.vimagox.ladrillo.overlay;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.display.LadHint;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

/** What to do next: the in-page hint and the coach mark. */
public final class GuidanceVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec hint = catalog.component("Feedback", "Guidance", "LadHint")
                .description("A smaller, fainter line that says what an action will do; no text, no room.");
        hint.variantWith("Under a button", ctx -> {
            ObservableValue<String> text = ctx.text("Hint", "Sends a copy to everyone on the list.");
            Button send = new Button("Send");
            LadHint h = new LadHint();
            h.textProperty().bind(text);
            h.setMaxWidth(260);
            Label after = new Label("The next line");
            VBox box = new VBox(4, send, h, after);
            box.setPadding(new Insets(16));
            return box;
        }).description("Clear the hint: the line under it moves up, as an empty hint takes no room.");

        ComponentSpec coach = catalog.component("Feedback", "Guidance", "LadCoachMark")
                .description("A small card that points at one control to say where to start, drawn in the window, "
                        + "following its control; dismissed by its close button, Escape, or using the control.");
        coach.variantWith("Pointing at a button", ctx -> {
            ObservableValue<Side> side = ctx.choice("Side", Side.BOTTOM);
            Button target = new Button("New list");
            CheckBox nearEdge = new CheckBox("Near the bottom edge");
            Pane host = new Pane(target, nearEdge);
            nearEdge.relocate(12, 12);
            Runnable placeTarget = () -> target.relocate(160, nearEdge.isSelected() ? 250 : 110);
            nearEdge.selectedProperty().addListener(o -> placeTarget.run());
            placeTarget.run();
            Button again = new Button("Show it again");
            again.relocate(12, 44);
            host.getChildren().add(again);
            LadCoachMark mark = new LadCoachMark();
            mark.sideProperty().bind(side);
            mark.setOnDismiss(() -> ctx.emit("dismissed", "yes"));
            again.setOnAction(e -> mark.show(host, target, "Start here: make your first list."));
            host.setPrefSize(420, 300);
            host.sceneProperty().addListener((o, was, now) -> {
                if (now != null && !mark.isShowing()) {
                    javafx.application.Platform.runLater(() -> mark.show(host, target, "Start here: make your first "
                            + "list."));
                }
            });
            return host;
        }).description("Each side, and near the bottom edge, where a mark asked to go below flips above. Press the "
                + "button it points at, Escape, or its close button: it goes, once.");
    }
}
