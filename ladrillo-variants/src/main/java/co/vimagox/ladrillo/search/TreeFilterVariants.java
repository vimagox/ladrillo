package co.vimagox.ladrillo.search;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** TreeFilter's variants: a tree of settings filtered by words it does not show, given back as it was, and results by word. */
public final class TreeFilterVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** Sections, their pages, and each page's words that the tree does not show. */
    private static final String[][][] SETTINGS = {
            {{"Appearance"}, {"Theme", "Light", "Dark", "Accent colour"}, {"Text", "Font size", "Line spacing"},
                    {"Icons", "Icon size", "Show labels"}},
            {{"Display"}, {"Brightness", "Auto brightness", "Contrast"}, {"Night light", "Warm colours", "Schedule"},
                    {"Resolution", "Scale", "Orientation"}},
            {{"Sound"}, {"Volume", "Alert volume", "Mute"}, {"Output", "Speakers", "Headphones", "Balance"},
                    {"Input", "Microphone", "Input level"}},
            {{"Keyboard"}, {"Shortcuts", "Copy", "Paste", "Undo", "Find"}, {"Typing", "Repeat delay", "Auto correct"},
                    {"Layouts", "Languages", "Switch layout"}},
            {{"Network"}, {"Wi-Fi", "Known networks", "Password"}, {"Proxy", "Address", "Port"},
                    {"Data usage", "Limit", "Warning"}},
            {{"Privacy"}, {"Location", "Location access", "History"}, {"Camera", "Camera access"},
                    {"Files", "Recent files", "Clear history"}},
            {{"Help"}, {"About", "Version", "Licences"}, {"Guides", "Getting started", "Tips"}}};

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec filter = catalog.component("Navigation", "Trees", "TreeFilter")
                .description("Filters a TreeView by text: the items that match and the branches that lead to them, opened. "
                        + "An item is found by words the app gives, which need not be shown in the tree. Clearing gives "
                        + "the tree back as it was: the same items, the same branches open and closed, the selection.");

        filter.variantWith("Words the tree does not show", ctx -> {
            Map<TreeItem<String>, List<String>> words = new HashMap<>();
            TreeView<String> tree = tree(words, false);
            TreeFilter<String> f = TreeFilter.attach(tree);
            f.setWords(i -> words.getOrDefault(i, Collections.singletonList(i.getValue())));
            f.keepsChildrenOfMatchProperty().bind(ctx.bool("Keep the pages of a matching section", true));
            LadSearchField field = new LadSearchField();
            field.setLabel("Find a setting");
            f.bindTo(field.queryProperty());
            field.focusOn(KeyCombination.keyCombination("Shortcut+F"), tree);
            ctx.watch("filtering", f.filteringProperty());
            ctx.watch("selected", tree.getSelectionModel().selectedItemProperty());
            return column(field, tree);
        }).description("Each page is found by its title and by the settings on it, which the tree does not show: type "
                + "\"headphones\" or \"dark\". A section that matches shows all its pages (switch it off above). The first "
                + "match is selected. Open or close a few sections and select a page before typing: clearing gives them "
                + "back. A page chosen while the tree was filtered stays chosen.");

        filter.variantWith("A result per word", ctx -> {
            Map<TreeItem<String>, List<String>> words = new HashMap<>();
            TreeView<String> tree = tree(words, true);
            TreeFilter<String> f = TreeFilter.attach(tree);
            f.setWords(i -> words.getOrDefault(i, Collections.singletonList(i.getValue())));
            f.setSelectsFirstMatch(false);
            LadSearchField field = new LadSearchField();
            field.setLabel("Find a setting");
            f.bindTo(field.queryProperty());
            SearchResults<TreeFilter.Match<String>> results = SearchResults.attach(field);
            results.setFind(q -> f.matches(q, 50));
            results.textProperty().set(m -> m.getWord() + "  (" + m.getItem().getValue() + ")");
            results.highlightedProperty().addListener((o, was, now) -> {
                if (now != null) {
                    f.select(now.getItem());
                }
            });
            results.setOnTake(m -> {
                f.select(m.getItem());
                ctx.output("taken").accept(m.getWord() + " on " + m.getItem().getValue());
            });
            return column(field, tree);
        }).description("The same search gives one result per matching word: \"volume\" is two results, Volume and Alert "
                + "volume, both on the Volume page. Down previews a result by selecting its page; Enter takes it. Each item "
                + "has a graphic, kept as the tree is filtered and given back.");

        filter.variantWith("Words that change", ctx -> {
            Map<TreeItem<String>, List<String>> words = new HashMap<>();
            TreeView<String> tree = tree(words, false);
            TreeFilter<String> f = TreeFilter.attach(tree);
            ObservableValue<Boolean> bluetooth = ctx.bool("Output lists Bluetooth", false);
            f.setWords(i -> {
                List<String> w = new ArrayList<>(words.getOrDefault(i, Collections.singletonList(i.getValue())));
                if (bluetooth.getValue() && "Output".equals(i.getValue())) {
                    w.add("Bluetooth");
                }
                return w;
            });
            LadSearchField field = new LadSearchField();
            field.setLabel("Find a setting");
            field.setText("bluetooth");
            f.bindTo(field.queryProperty());
            bluetooth.addListener((o, was, now) -> f.filter(field.getQuery()));
            return column(field, tree);
        }).description("A page's words are read at each query, so they may change while the screen is open: switch "
                + "\"Output lists Bluetooth\" and the Output page is found by \"bluetooth\".");
    }

    private static TreeView<String> tree(Map<TreeItem<String>, List<String>> words, boolean graphics) {
        TreeItem<String> root = new TreeItem<>("Settings");
        root.setExpanded(true);
        for (String[][] section : SETTINGS) {
            TreeItem<String> s = new TreeItem<>(section[0][0]);
            for (int p = 1; p < section.length; p++) {
                TreeItem<String> page = new TreeItem<>(section[p][0]);
                if (graphics) {
                    page.setGraphic(new Circle(3));
                }
                words.put(page, Arrays.asList(section[p]));
                s.getChildren().add(page);
            }
            root.getChildren().add(s);
        }
        root.getChildren().get(0).setExpanded(true);
        TreeView<String> tree = new TreeView<>(root);
        tree.setShowRoot(false);
        tree.setPrefSize(260, 320);
        return tree;
    }

    private static Node column(LadSearchField field, TreeView<String> tree) {
        Label label = new Label("Find a setting");
        label.setLabelFor(field);
        VBox box = new VBox(8, label, field, tree);
        box.setPadding(new Insets(16));
        return new HBox(box);
    }
}
