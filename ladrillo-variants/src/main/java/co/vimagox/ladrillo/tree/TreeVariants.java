package co.vimagox.ladrillo.tree;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.field.LadTreePicker;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Trees: how one is clicked and walked, a column browser, and a field that picks a leaf. */
public final class TreeVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    private static final String[][] PANTRY = {
            {"Fruit", "Apples", "Pears", "Plums", "Cherries", "Grapes"},
            {"Vegetables", "Carrots", "Leeks", "Onions", "Potatoes", "Tomatoes"},
            {"Bread", "Country loaf", "Rye", "Flatbread", "Rolls"},
            {"Dairy", "Milk", "Butter", "Cheese", "Yoghurt"},
            {"Drinks", "Tea", "Coffee", "Juice"}};

    /** A pantry: a shelf for each kind, a few items on each. */
    static Map<String, List<String>> pantry() {
        Map<String, List<String>> kids = new LinkedHashMap<>();
        List<String> top = new ArrayList<>();
        for (String[] shelf : PANTRY) {
            top.add(shelf[0]);
            kids.put(shelf[0], Arrays.asList(shelf).subList(1, shelf.length));
        }
        kids.put("", top);
        return kids;
    }

    /** A deep tree: five levels, about a thousand leaves. */
    static Map<String, List<String>> deep() {
        Map<String, List<String>> kids = new LinkedHashMap<>();
        String[] rooms = {"Kitchen", "Garden", "Attic", "Cellar", "Garage"};
        String[] places = {"Shelf", "Box", "Drawer", "Tray"};
        List<String> top = new ArrayList<>(Arrays.asList(rooms));
        kids.put("", top);
        for (String r : rooms) {
            List<String> a = new ArrayList<>();
            for (String p : places) {
                String ap = r + " " + p.toLowerCase();
                a.add(ap);
                List<String> b = new ArrayList<>();
                for (int i = 1; i <= 5; i++) {
                    String bp = ap + " " + i;
                    b.add(bp);
                    List<String> c = new ArrayList<>();
                    for (int j = 1; j <= 10; j++) {
                        c.add("Item " + (char) ('A' + i - 1) + j + " in " + bp.toLowerCase());
                    }
                    kids.put(bp, c);
                }
                kids.put(ap, b);
            }
            kids.put(r, a);
        }
        return kids;
    }

    private static TreeSource<String> source(Map<String, List<String>> kids) {
        return TreeSource.of("", (String s) -> kids.getOrDefault(s, Collections.<String>emptyList()))
                .withLeaf(s -> !kids.containsKey(s));
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec feel = catalog.component("Navigation", "Trees", "TreeFeel")
                .description("How a tree is clicked, walked and opened: a click on a section's row opens it, a chevron "
                        + "that turns, and a navigation mode where the arrows move only the focus.");
        feel.variantWith("A pantry", ctx -> {
            ObservableValue<Boolean> navigation = ctx.bool("Navigation", true);
            ObservableValue<Boolean> rowClick = ctx.bool("Row click opens", true);
            ObservableValue<Boolean> dense = ctx.bool("Dense", false);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            TreeItem<String> root = new TreeItem<>("Pantry");
            for (String[] shelf : PANTRY) {
                TreeItem<String> s = new TreeItem<>(shelf[0]);
                for (int i = 1; i < shelf.length; i++) {
                    s.getChildren().add(new TreeItem<>(shelf[i]));
                }
                root.getChildren().add(s);
            }
            root.setExpanded(true);
            TreeView<String> tree = new TreeView<>(root);
            tree.setShowRoot(false);
            tree.setAccessibleText("Pantry");
            TreeFeel<String> f = TreeFeel.install(tree);
            f.navigationProperty().bind(navigation);
            f.rowClickTogglesProperty().bind(rowClick);
            dense.addListener((o, was, now) -> {
                if (now) {
                    tree.getStyleClass().add("dense");
                } else {
                    tree.getStyleClass().remove("dense");
                }
            });
            Label page = new Label();
            page.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() -> f.getPage() == null
                    ? "No page yet" : "Page: " + f.getPage().getValue(), f.pageProperty()));
            Button reveal = new Button("Show the page");
            reveal.disableProperty().bind(f.pageHiddenProperty().not());
            reveal.setOnAction(e -> f.revealPage());
            Button all = new Button("Open all");
            all.setOnAction(e -> TreeFeel.expandAll(root));
            Button none = new Button("Shut all");
            none.setOnAction(e -> {
                TreeFeel.collapseAll(root);
                root.setExpanded(true);
            });
            tree.setPrefSize(240, 300);
            VBox side = new VBox(8, page, reveal, all, none);
            HBox box = new HBox(16, tree, side);
            box.setPadding(new Insets(16));
            return box;
        }).description("Click a shelf's row to open it. In navigation, walk with the arrows: the page changes only on "
                + "Enter or a click. Shut the shelf holding the page: it stays the page, the shelf shows it in bold, and "
                + "Show the page opens the way back.");

        ComponentSpec browser = catalog.component("Navigation", "Trees", "LadColumnBrowser")
                .description("Picks an item one column at a time: a branch opens its column to the right, a leaf can be "
                        + "previewed; Enter or a double click chooses, Escape cancels.");
        browser.variantWith("A pantry, then a deep tree", ctx -> {
            ObservableValue<Boolean> deepTree = ctx.bool("A deep tree", false);
            ObservableValue<LadColumnBrowser.OpenOn> openOn = ctx.choice("Open on", LadColumnBrowser.OpenOn.SELECT);
            ObservableValue<Boolean> branches = ctx.bool("Branches can be chosen", false);
            LadColumnBrowser<String> b = new LadColumnBrowser<>();
            Runnable load = () -> {
                Map<String, List<String>> kids = deepTree.getValue() ? deep() : pantry();
                b.setSource(source(kids));
                b.setRowGraphic(s -> kids.containsKey(s) ? new Label(String.valueOf(kids.get(s).size())) : null);
            };
            deepTree.addListener(o -> load.run());
            load.run();
            b.openOnProperty().bind(openOn);
            b.pickBranchesProperty().bind(branches);
            b.setColumnWidth(170);
            b.setPreview(s -> {
                Label l = new Label(s + "\n\nOn the shelf since Monday.");
                l.setWrapText(true);
                return l;
            });
            b.setOnChosen(ctx.output("chosen"));
            b.setOnCancelled(() -> ctx.emit("cancelled", "Escape"));
            b.setPrefSize(620, 280);
            VBox box = new VBox(b);
            box.setPadding(new Insets(16));
            return box;
        }).description("Choose a shelf: its items open to the right, with a count beside each shelf. Choose an item: a "
                + "preview follows. Keys only: Up and Down, Right into the next column, Left back, Enter to choose.");

        ComponentSpec picker = catalog.component("Navigation", "Trees", "LadTreePicker")
                .description("A field whose value is one leaf of a tree: a pop-up with a search, the recent picks and "
                        + "the tree; a cascading menu for a small tree. As wide as its widest choice.");
        picker.variantWith("Small and large trees", ctx -> {
            ObservableValue<Boolean> parentToo = ctx.bool("Show the parent", false);
            LadTreePicker<String> small = new LadTreePicker<>(source(pantry())
                    .withDisabled(s -> s.equals("Cherries") || s.equals("Drinks"))
                    .withDescription(s -> s.equals("Rye") ? "A dense, dark bread made with rye flour; it keeps for "
                            + "a week wrapped in a cloth." : null));
            small.setPromptText("Choose a food");
            small.setLabel("Food");
            small.setCascadeBelow(40);
            LadTreePicker<String> large = new LadTreePicker<>(source(pantry()));
            large.setPromptText("Choose a food");
            large.setLabel("Food, searchable");
            LadTreePicker<String> deepPicker = new LadTreePicker<>(source(deep()));
            deepPicker.setPromptText("Find an item");
            deepPicker.setLabel("Item");
            for (LadTreePicker<String> p : Arrays.asList(small, large)) {
                p.displayProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(
                        () -> parentToo.getValue() ? p.parentAndLeaf(" › ") : p.leaf(), parentToo));
            }
            deepPicker.setFitWidthToChoices(false);
            deepPicker.setPrefWidth(260);
            ctx.watch("food", small.valueProperty());
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(10);
            g.setPadding(new Insets(16));
            g.addRow(0, new Label("Cascading menu"), small);
            g.addRow(1, new Label("Search and recent"), large);
            g.addRow(2, new Label("A thousand items"), deepPicker);
            return g;
        }).description("The first opens a menu per level; cherries and drinks are greyed. The others open a search: "
                + "type to filter, Up and Down, Enter to pick; recent picks come first next time. Both food fields are "
                + "as wide as their widest choice, so picking does not resize them.");
    }
}
