package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** LadInlineEdit's variants: a heading, a row with a badge, a checked field. */
public final class LadInlineEditVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec edit = catalog.component("Controls", "Fields", "LadInlineEdit")
                .description("Text edited where it is shown: plain at rest, a pencil on hover, a field while editing. Enter "
                        + "keeps, Escape puts the old text back.");

        edit.variantWith("A heading and rows", ctx -> {
            TextField title = new TextField("Weekly shopping");
            title.setStyle("-fx-font-size: 1.6em; -fx-font-weight: bold;");
            title.setAccessibleText("List name");
            LadInlineEdit heading = new LadInlineEdit(title);
            VBox rows = new VBox(4);
            String[][] items = {{"Bread", "2"}, {"Milk", "1"}, {"A name long enough to show the row's room", "3"}};
            for (String[] it : items) {
                TextField name = new TextField(it[0]);
                name.setAccessibleText("Item name");
                LadInlineEdit e = new LadInlineEdit(name);
                e.setPencilText("Rename the item");
                HBox.setHgrow(e, Priority.ALWAYS);
                e.setMaxWidth(Double.MAX_VALUE);
                Label badge = new Label(it[1]);
                badge.setStyle("-fx-background-color: -fx-box-border; -fx-background-radius: 1em; -fx-padding: 0 0.6em;");
                HBox row = new HBox(8, e, badge);
                row.setAlignment(Pos.CENTER_LEFT);
                rows.getChildren().add(row);
            }
            Label kept = new Label();
            title.textProperty().addListener((o, was, now) -> kept.setText("The name is now: " + now));
            ctx.watch("editing the heading", heading.editingProperty());
            VBox box = new VBox(12, heading, rows, kept);
            box.setPadding(new Insets(16));
            box.setPrefWidth(420);
            return box;
        }).description("Point at a name: the pencil shows after it, not over the empty room of the row. Click the name or "
                + "the pencil: the field grows up to the badge, the text in place and all selected. Escape puts the old "
                + "name back.");

        edit.variant("A checked value", () -> {
            LadTextField<Integer> copies = LadTextField.forInteger();
            copies.setLabel("Copies");
            copies.setValue(2);
            copies.validate("range", Validators.atMost(99));
            LadInlineEdit e = new LadInlineEdit(copies);
            Label label = new Label("Copies:");
            HBox row = new HBox(6, label, e);
            row.setAlignment(Pos.BASELINE_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("A LadTextField in place: Enter commits, and a value over 99 keeps the edit open with the field's "
                + "message; Escape reverts it.");
    }
}
