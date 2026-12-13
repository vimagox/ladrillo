package co.vimagox.ladrillo;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/** KeyFocus and Tooltips: a ring only for the keyboard, and tooltips in time. */
public final class FocusAndTooltipVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec keyFocus = catalog.component("App-wide", "Keys and focus", "KeyFocus")
                .description("The :key-focus pseudo-class: the focus ring after Tab, not after a click. With its optional "
                        + "stylesheet, Modena's ring on plain controls follows it.");
        keyFocus.variantWith("A row of controls", ctx -> {
            TextField name = new TextField();
            name.setPromptText("Name");
            name.setAccessibleText("Name");
            HBox row = new HBox(8, new Button("Open"), new ToggleButton("Bold"), new CheckBox("Wrap"), name);
            row.setPadding(new Insets(16));
            ObservableValue<Boolean> on = ctx.bool("Ring only for the keyboard", true);
            row.sceneProperty().addListener((o, was, now) -> {
                if (now != null) {
                    apply(now, on.getValue());
                }
            });
            on.addListener((o, was, now) -> {
                if (row.getScene() != null) {
                    apply(row.getScene(), now);
                }
            });
            return row;
        }).description("Click a button: no ring. Press an arrow key or Tab: the ring shows. Click the text field: it has "
                + "the ring, as it is typed in. Turn the switch off for Modena's ring on every focus.");

        ComponentSpec tips = catalog.component("Feedback", "Guidance", "Tooltips")
                .description("Tooltips that show in a tenth of a second, stay thirty seconds, wrap long text, and name an "
                        + "icon-only button: the same on every JavaFX version.");
        tips.variant("Icon buttons", () -> {
            Button plain = icon("M3 3h10v2H3zm0 4h10v2H3zm0 4h10v2H3z");
            plain.setTooltip(new Tooltip("JavaFX's own tooltip"));
            plain.setAccessibleText("JavaFX's own tooltip");
            HBox row = new HBox(4, plain, new Label("  "));
            String[] words = {"Cut", "Copy", "Paste", "Delete"};
            for (String w : words) {
                Button b = icon("M4 4h8v8H4z");
                Tooltips.install(b, w);
                row.getChildren().add(b);
            }
            row.setPadding(new Insets(16));
            return row;
        }).description("The first button has JavaFX's own tooltip, the others Ladrillo's. Move along the row: after the "
                + "first, each tooltip shows at once. Press a button: its tooltip goes.");
        tips.variantWith("Long text, and text that follows a value", ctx -> {
            Button about = new Button("About the copies");
            Tooltips.install(about, "Copies are made every night at two, when nothing else runs, kept for thirty days, "
                    + "and removed one by one after that, oldest first, so there are always thirty to go back to.");
            ToggleButton list = new ToggleButton("List");
            Tooltips.install(list, Bindings.when(list.selectedProperty()).then("Hide the list").otherwise("Show the list"));
            Button slow = new Button("Its own delay");
            Tooltip t = Tooltips.install(slow, "This one waits a second");
            Tooltips.setShowDelay(t, Duration.seconds(1));
            ctx.watch("the toggle's accessible text", list.accessibleTextProperty());
            VBox box = new VBox(8, about, list, slow);
            box.setPadding(new Insets(16));
            return box;
        }).description("A long description wraps and stays long enough to read. The toggle's tooltip, and its accessible "
                + "text, follow its state. One tooltip waits longer than the rest.");
    }

    private static void apply(javafx.scene.Scene scene, boolean on) {
        if (on) {
            KeyFocus.install(scene);
            if (!scene.getStylesheets().contains(KeyFocus.STYLESHEET)) {
                scene.getStylesheets().add(KeyFocus.STYLESHEET);
            }
        } else {
            KeyFocus.uninstall(scene);
            scene.getStylesheets().remove(KeyFocus.STYLESHEET);
        }
    }

    private static Button icon(String path) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        Button b = new Button();
        b.setGraphic(p);
        b.setMinSize(32, 32);
        return b;
    }

}
