package co.vimagox.ladrillo;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.field.LadFontPicker;
import co.vimagox.ladrillo.field.LadLabel;
import co.vimagox.ladrillo.field.LadSegmentedControl;
import co.vimagox.ladrillo.field.LadSpinner;
import co.vimagox.ladrillo.field.LadTextField;
import co.vimagox.ladrillo.field.Validators;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

/** Text: the font picker, what a family has, and larger or smaller text for a whole window. */
public final class TextVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec picker = catalog.component("Controls", "Fields", "LadFontPicker")
                .description("A choice of a font family, each with a sample in its own face, found by typing its first "
                        + "letters. A combo box field: checks, messages and a submission come with it.");

        picker.variant("Family, size and weight", () -> {
            LadFontPicker family = new LadFontPicker();
            family.setValue(Fonts.firstAvailable("Georgia", "Times New Roman", "Serif"));
            family.setLabel("Font");
            LadSpinner<Integer> size = LadSpinner.forInteger(6, 72);
            size.setValue(18);
            size.setUnit("px");
            size.setLabel("Size");
            LadSegmentedControl<String> weight = LadSegmentedControl.of("Regular", "Regular", "Bold");
            weight.setLabel("Weight");
            Label bold = new Label();
            Label preview = new Label("Knead the dough for 10 min, then rest it for 45 min.");
            preview.setWrapText(true);
            preview.setMaxWidth(420);
            Runnable show = () -> {
                String f = family.getValue();
                boolean hasBold = f != null && Fonts.hasBold(f);
                bold.setText(f == null ? "" : (hasBold ? "Has a bold face" : "No bold face: bold is drawn regular")
                        + (Fonts.hasItalic(f) ? "; has an italic face" : "; no italic face"));
                FontWeight w = "Bold".equals(weight.getValue()) ? FontWeight.BOLD : FontWeight.NORMAL;
                preview.setFont(f == null ? Font.getDefault() : Font.font(f, w, size.getValue()));
            };
            family.valueProperty().addListener(o -> show.run());
            size.valueProperty().addListener(o -> show.run());
            weight.valueProperty().addListener(o -> show.run());
            show.run();
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(8);
            Object[][] rows = {{"Font", family}, {"Size", size}, {"Weight", weight}};
            for (int i = 0; i < rows.length; i++) {
                LadLabel l = new LadLabel((String) rows[i][0]);
                l.setLabelFor((javafx.scene.Node) rows[i][1]);
                g.addRow(i, l, (javafx.scene.Node) rows[i][1]);
            }
            VBox box = new VBox(12, g, bold, preview);
            box.setPadding(new Insets(16));
            return box;
        }).description("Open the list: each family's name in the usual font, a sample in its own. Type letters to jump "
                + "(\"ti\" for Times); a second's pause starts again. The size and the weight are fields of their own; "
                + "the line under them says whether the family really has a bold face.");

        picker.variant("A short list, required", () -> {
            LadFontPicker family = new LadFontPicker(FXCollections.observableArrayList("Monospaced", "SansSerif",
                    "Serif", "System"));
            family.setLabel("Labels in");
            family.setPromptText("Pick a font");
            family.validate("required", Validators.required());
            LadLabel l = new LadLabel("Labels in");
            l.setLabelFor(family);
            HBox row = new HBox(12, l, family);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("The app's own few families. Empty, it is invalid, as any required field.");

        ComponentSpec zoom = catalog.component("App-wide", "Text", "TextZoom")
                .description("Larger or smaller text for a whole window, as a browser has: Ctrl or Cmd with plus, minus "
                        + "and zero. Everything sized in em grows with it, and the size is remembered.");
        zoom.variantWith("A window with text zoom", ctx -> {
            ObservableValue<Boolean> theme = ctx.bool("Ladrillo theme", false);
            TextZoom shared = new TextZoom(StateStore.inMemory(), "zoom");
            Label scale = new Label();
            scale.textProperty().bind(shared.scaleProperty().multiply(100).asString("%.0f %%"));
            Button open = new Button("Open it");
            open.setOnAction(e -> {
                Stage s = new Stage();
                s.setTitle("Text zoom");
                LadTextField<Double> flour = LadTextField.forDecimal("0", "g");
                flour.setValue(500.0);
                flour.setLabel("Flour");
                LadSpinner<Integer> rest = LadSpinner.forInteger(0, 120);
                rest.setValue(45);
                rest.setUnit("min");
                rest.setLabel("Rest");
                CheckBox salt = new CheckBox("Salted");
                Button in = new Button("Larger");
                in.setOnAction(a -> shared.zoomIn());
                Button out = new Button("Smaller");
                out.setOnAction(a -> shared.zoomOut());
                Button usual = new Button("Usual size");
                usual.setOnAction(a -> shared.reset());
                Label size = new Label();
                size.textProperty().bind(scale.textProperty());
                GridPane g = new GridPane();
                g.setHgap(12);
                g.setVgap(8);
                LadLabel lf = new LadLabel("Flour");
                lf.setLabelFor(flour);
                LadLabel lr = new LadLabel("Rest");
                lr.setLabelFor(rest);
                g.addRow(0, lf, flour);
                g.addRow(1, lr, rest);
                g.add(salt, 1, 2);
                HBox keys = new HBox(8, out, in, usual, size);
                keys.setAlignment(Pos.CENTER_LEFT);
                VBox page = new VBox(16, new Label("Ctrl or Cmd with + and - changes the text; with 0 it is the usual "
                        + "size again."), g, keys);
                page.setPadding(new Insets(20));
                if (theme.getValue()) {
                    page.getStyleClass().add("ladrillo");
                    page.getStylesheets().add(TextVariants.class.getResource("ladrillo.css").toExternalForm());
                }
                Scene scene = new Scene(page);
                shared.attach(scene);
                s.setScene(scene);
                s.show();
            });
            Label note = new Label("Every window opened here shares one zoom, as an app's windows would.");
            note.setWrapText(true);
            note.setMaxWidth(320);
            VBox box = new VBox(10, new HBox(10, open, scale), note);
            box.setPadding(new Insets(16));
            return box;
        }).description("Zoom in: the fields, their units, the check box and the buttons grow with the text, and the "
                + "window's layout follows. Open a second window: it opens at the same size.");
    }
}
