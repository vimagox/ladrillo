package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Fit's variants: a field as wide as its text, a combo box as wide as its widest item. */
public final class FitVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec fit = catalog.component("Controls", "Labels", "Fit")
                .description("Widths from texts, measured in the control's font after its stylesheet: as wide as the "
                        + "text, or as the widest text it could hold.");
        fit.variant("Text, samples and items", () -> {
            TextField name = new TextField("Weekly shopping");
            name.setAccessibleText("Name");
            Fit.toText(name, 4);
            TextField time = new TextField("1:05");
            time.setAccessibleText("Time");
            Fit.toSamples(time, "00:00:00");
            ComboBox<String> size = new ComboBox<>(FXCollections.observableArrayList("S", "M", "L", "Extra large"));
            size.setAccessibleText("Size");
            size.setValue("S");
            Fit.toItems(size);
            ComboBox<String> plain = new ComboBox<>(FXCollections.observableArrayList("S", "M", "L", "Extra large"));
            plain.setAccessibleText("Size, as JavaFX sizes it");
            plain.setValue("S");
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(8);
            g.setPadding(new Insets(16));
            g.setAlignment(Pos.CENTER_LEFT);
            g.addRow(0, new Label("As wide as its text"), name);
            g.addRow(1, new Label("As wide as 00:00:00"), time);
            g.addRow(2, new Label("As its widest item"), size);
            g.addRow(3, new Label("JavaFX's own"), plain);
            return g;
        }).description("Type in the first field: it follows the text. The time field keeps the width of its widest "
                + "sample. Choose Extra large in each combo box: the fitted one does not move, JavaFX's own does.");
    }
}
