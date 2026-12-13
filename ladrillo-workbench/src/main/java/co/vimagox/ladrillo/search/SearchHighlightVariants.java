package co.vimagox.ladrillo.search;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** SearchHighlight's variants: a page of settings in sections, marked as the query is typed, labels or rows. */
public final class SearchHighlightVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    private static final String[][] SECTIONS = {
            {"Appearance", "Theme", "Accent colour", "Font size", "Line spacing", "Icon size", "Show labels"},
            {"Display", "Brightness", "Auto brightness", "Contrast", "Night light", "Warm colours", "Scale"},
            {"Sound", "Volume", "Alert volume", "Mute", "Balance", "Microphone", "Input level"},
            {"Keyboard", "Repeat delay", "Repeat rate", "Auto correct", "Switch layout", "Shortcut to search"},
            {"Network", "Wi-Fi", "Known networks", "Proxy address", "Proxy port", "Data limit"},
            {"Privacy", "Location access", "Camera access", "Recent files", "Clear history"}};

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec highlight = catalog.component("Navigation", "Search", "SearchHighlight")
                .description("Marks where a query is on a part of a screen: every matching text with a pale warm tint, the "
                        + "current one stronger, its section opened and scrolled into view. The focus stays where it is, so "
                        + "typing goes on. Next and previous move the current one.");

        highlight.variantWith("A page in sections", ctx -> {
            ScrollPane page = page();
            SearchHighlight marks = SearchHighlight.over(page);
            return withSearch(marks, page, ctx.bool("Mark whole rows", false), ctx);
        }).description("Type \"volume\" or \"access\": the labels that match are marked, the first one strongly; a closed "
                + "section around it opens and the page scrolls to it. Next and Previous move through them and stop at the "
                + "ends. Switch \"Mark whole rows\" to mark the row rather than its label. The selected row of the list "
                + "below keeps the selection's colour: a mark is never taken for it.");
    }

    private static Node withSearch(SearchHighlight marks, ScrollPane page,
                                   javafx.beans.value.ObservableValue<Boolean> rows,
                                   co.vimagox.abanico.VariantContext ctx) {
        rows.addListener((o, was, now) -> {
            marks.setTarget(now ? n -> n.getParent() instanceof HBox ? n.getParent() : null : null);
            marks.reapply();
        });
        LadSearchField field = new LadSearchField();
        field.setLabel("Find on this page");
        marks.bindTo(field.queryProperty());
        Button previous = new Button("Previous");
        Button next = new Button("Next");
        previous.setOnAction(e -> marks.previous());
        next.setOnAction(e -> marks.next());
        previous.disableProperty().bind(marks.currentProperty().lessThanOrEqualTo(0));
        next.disableProperty().bind(marks.currentProperty().greaterThanOrEqualTo(marks.countProperty().subtract(1)));
        Label where = new Label();
        where.textProperty().bind(Bindings.createStringBinding(() -> marks.getCount() == 0 ? "No matches"
                : (marks.getCurrent() + 1) + " of " + marks.getCount(), marks.countProperty(), marks.currentProperty()));
        where.setMinWidth(80);
        Label label = new Label("Find");
        label.setLabelFor(field);
        HBox bar = new HBox(8, label, field, previous, next, where);
        bar.setAlignment(Pos.CENTER_LEFT);
        ListView<String> chosen = new ListView<>();
        chosen.getItems().addAll("Volume (selected)", "Brightness");
        chosen.getSelectionModel().select(0);
        chosen.setPrefHeight(60);
        ctx.watch("count", marks.countProperty());
        VBox box = new VBox(8, bar, page, chosen);
        box.setPadding(new Insets(16));
        return box;
    }

    private static ScrollPane page() {
        VBox sections = new VBox(4);
        for (int s = 0; s < SECTIONS.length; s++) {
            VBox rows = new VBox(6);
            for (int r = 1; r < SECTIONS[s].length; r++) {
                Label name = new Label(SECTIONS[s][r]);
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                Node control = r % 2 == 0 ? new CheckBox() : new Slider();
                control.setAccessibleText(SECTIONS[s][r]);
                HBox row = new HBox(8, name, gap, control);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(2, 4, 2, 4));
                rows.getChildren().add(row);
            }
            TitledPane section = new TitledPane(SECTIONS[s][0], rows);
            section.setExpanded(s < 2);
            sections.getChildren().add(section);
        }
        ScrollPane scroll = new ScrollPane(sections);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(420, 300);
        return scroll;
    }
}
