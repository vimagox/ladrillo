package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** LadLabel's variants: the parts, a column across boxes, a label following its field, a click on the words. */
public final class LadLabelVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec label = catalog.component("Controls", "Labels", "LadLabel")
                .description("The words that name a field: a name, a qualifier drawn lighter, a reference drawn small and "
                        + "monospaced, and help in a tooltip. It follows its field (disabled, hidden, read-only, invalid, "
                        + "required), a click on it reaches the field, and a LabelColumn lines labels up across boxes.");

        label.variantWith("Parts in a column", ctx -> {
            LabelColumn column = new LabelColumn();
            column.maxWidthProperty().bind(ctx.number("Column's widest", 260, 80, 400));
            VBox boxes = new VBox(8, box("Printing", column,
                            row("Copies", "each", "", "How many of each page"),
                            row("Paper size", "", "MEDIA_SIZE", ""),
                            row("Pages per sheet", "test mode only", "PAGES_PER_SHEET_LAYOUT", "")),
                    box("Saving", column,
                            row("Keep copies for", "days", "", ""),
                            row("Folder", "", "", "Where the copies are kept")));
            boxes.setPadding(new Insets(16));
            return boxes;
        }).description("Labels with a qualifier, a reference, both, or help, in two boxes lined up by one LabelColumn. Make "
                + "the column narrower: the parts wrap together, and the long reference breaks after its underscores.");

        label.variantWith("Following its field", ctx -> {
            LadTextField<Double> weight = LadTextField.forDecimal("0.0", "kg");
            weight.setLabel("Weight");
            weight.setValue(2.5);
            weight.validate("max", Validators.atMost(5));
            weight.disableProperty().bind(ctx.bool("Disabled", false));
            weight.editableProperty().bind(ctx.bool("Editable", true));
            ObservableValue<Boolean> shown = ctx.bool("Shown", true);
            weight.visibleProperty().bind(shown);
            weight.managedProperty().bind(shown);
            ObservableValue<Boolean> required = ctx.bool("Required", false);
            required.addListener((o, was, now) -> {
                if (now) {
                    weight.validate("required", Validators.required());
                } else {
                    weight.getValidators().remove("required");
                }
            });
            LadTextField<String> name = LadTextField.forText();
            name.setLabel("Name below");
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(8);
            g.setPadding(new Insets(16));
            g.addRow(0, LadLabel.forField(weight), weight);
            g.addRow(1, LadLabel.forField(name), name);
            return g;
        }).description("The label follows the field: disabled with it, gone with it (the row below moves up), read-only, "
                + "and marked when the field is required (an asterisk) or invalid (type 9).");

        label.variant("A click on the words", () -> {
            LadTextField<String> name = LadTextField.forText();
            name.setLabel("Name");
            CheckBox remember = new CheckBox();
            LadCheckBox<Boolean> notify = LadCheckBox.forBoolean();
            notify.setLabel("Notify me");
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(8);
            g.setPadding(new Insets(16));
            g.addRow(0, LadLabel.forField(name), name);
            g.addRow(1, new LadLabel("Remember me").follow(remember), remember);
            g.addRow(2, LadLabel.forField(notify), notify);
            return g;
        }).description("Click the words: the text field takes the focus, the check boxes toggle, as on the web.");
    }

    private static Object[] row(String name, String qualifier, String reference, String help) {
        return new Object[]{name, qualifier, reference, help};
    }

    private static TitledPane box(String title, LabelColumn column, Object[]... rows) {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(8);
        for (int i = 0; i < rows.length; i++) {
            LadTextField<String> f = LadTextField.forText();
            f.setLabel((String) rows[i][0]);
            f.setHelp((String) rows[i][3]);
            LadLabel l = LadLabel.forField(f).qualifier((String) rows[i][1]).reference((String) rows[i][2]);
            column.add(l);
            g.addRow(i, l, f);
        }
        TitledPane p = new TitledPane(title, g);
        p.setCollapsible(false);
        return p;
    }
}
