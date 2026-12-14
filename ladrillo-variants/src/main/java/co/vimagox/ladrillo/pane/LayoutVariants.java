package co.vimagox.ladrillo.pane;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.Motion;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Layout: the scroll fades and quiet bars, the card grid, and the side panel. */
public final class LayoutVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    private static final String TEXT = "Bread needs flour, water, salt and time. Mix them, let the dough rest, fold it "
            + "a few times over an hour, shape it, and let it rise again before it goes into a hot oven. ";

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec fades = catalog.component("Layout", "Panes", "ScrollFades")
                .description("Content that fades out at an edge where there is more, under a fixed header, and slim "
                        + "quiet scroll bars for any scroll pane, list, tree or table.");
        fades.variantWith("A page under a fixed header", ctx -> {
            ObservableValue<Number> paragraphs = ctx.integer("Paragraphs", 8, 1, 20);
            ObservableValue<Boolean> quiet = ctx.bool("Quiet scroll bars", true);
            VBox page = new VBox(10);
            page.setPadding(new Insets(12));
            Runnable fill = () -> {
                page.getChildren().clear();
                for (int i = 0; i < paragraphs.getValue().intValue(); i++) {
                    Label p = new Label((i + 1) + ". " + TEXT);
                    p.setWrapText(true);
                    page.getChildren().add(p);
                }
            };
            paragraphs.addListener(o -> fill.run());
            fill.run();
            ScrollPane scroll = ScrollFades.fit(new ScrollPane(page));
            quiet.addListener((o, was, now) -> {
                if (now) {
                    ScrollFades.quiet(scroll);
                } else {
                    scroll.getStyleClass().remove("lad-quiet-scroll");
                    scroll.getStylesheets().clear();
                }
            });
            if (quiet.getValue()) {
                ScrollFades.quiet(scroll);
            }
            ScrollFades box = new ScrollFades(scroll);
            Label header = new Label("Baking bread");
            header.setStyle("-fx-font-size: 1.3em; -fx-font-weight: bold; -fx-padding: 12 12 4 12;");
            BorderPane frame = new BorderPane(box, header, null, null, null);
            frame.setPrefSize(380, 300);
            return frame;
        }).description("Scroll: no fade at the top until there is something above; the bottom fade goes at the end. "
                + "With one paragraph, nothing scrolls and nothing fades.");
        fades.variant("Quiet bars beside Modena's", () -> {
            HBox row = new HBox(16);
            row.setPadding(new Insets(16));
            for (boolean q : new boolean[]{false, true}) {
                ListView<String> list = new ListView<>();
                for (int i = 1; i <= 40; i++) {
                    list.getItems().add("Row " + i);
                }
                list.setAccessibleText(q ? "Quiet list" : "Modena's list");
                TreeItem<String> rootItem = new TreeItem<>("Pantry");
                for (int i = 1; i <= 30; i++) {
                    rootItem.getChildren().add(new TreeItem<>("Shelf " + i));
                }
                rootItem.setExpanded(true);
                TreeView<String> tree = new TreeView<>(rootItem);
                tree.setAccessibleText(q ? "Quiet tree" : "Modena's tree");
                TableView<String> table = new TableView<>(FXCollections.observableArrayList(list.getItems()));
                TableColumn<String, String> col = new TableColumn<>("Name");
                col.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue()));
                col.setPrefWidth(260);
                table.getColumns().add(col);
                table.setAccessibleText(q ? "Quiet table" : "Modena's table");
                if (q) {
                    ScrollFades.quiet(list);
                    ScrollFades.quiet(tree);
                    ScrollFades.quiet(table);
                }
                for (Region r : new Region[]{list, tree, table}) {
                    r.setPrefSize(150, 140);
                }
                row.getChildren().add(new VBox(8, new Label(q ? "Quiet" : "Modena's"), list, tree, table));
            }
            return row;
        }).description("The same list, tree and table with Modena's bars and with quiet ones: a transparent track, no "
                + "arrows, a thin thumb that darkens on hover and while dragged.");

        ComponentSpec grid = catalog.component("Layout", "Panes", "LadCardGrid")
                .description("Cards in as many equal columns as the width allows, stretched to the row; each row as tall "
                        + "as its tallest card, so footers line up. Cards can be chosen by mouse and keys.");
        grid.variantWith("Twelve recipes", ctx -> {
            ObservableValue<Number> width = ctx.number("Width", 640, 220, 1000);
            ObservableValue<LadCardGrid.SelectionMode> mode = ctx.choice("Selection",
                    LadCardGrid.SelectionMode.SINGLE);
            ObservableValue<Boolean> uniform = ctx.bool("Uniform rows", false);
            String[][] recipes = {{"Country loaf", "Ready tomorrow", "Flour, water, salt and a starter."},
                    {"Tomato soup", "", "Tomatoes, onion, garlic and basil, simmered for half an hour, then blended."},
                    {"Green salad", "Quick", "Leaves, cucumber and a lemon dressing."},
                    {"Pasta bake", "Serves six", "Pasta, tomato sauce and cheese, baked until golden."},
                    {"Apple cake", "", "Apples, butter, sugar, eggs and flour."},
                    {"Mint tea", "Five minutes", "Fresh mint and hot water."},
                    {"Pancakes", "", "Flour, milk and eggs; serve with fruit."},
                    {"Rice pudding", "Slow", "Rice, milk and sugar, stirred over a low heat for an hour."},
                    {"Lentil stew", "Serves four", "Lentils, carrots, celery and spices."},
                    {"Flatbread", "", "Flour, water, salt and oil, cooked in a dry pan."},
                    {"Fruit salad", "No cooking", "Whatever fruit is ripe."},
                    {"Granola", "Keeps a month", "Oats, nuts, honey and dried fruit, baked slowly and broken up."}};
            LadCardGrid cards = new LadCardGrid();
            for (String[] r : recipes) {
                Label body = new Label(r[2]);
                body.setWrapText(true);
                LadCard card = new LadCard(r[0], r[1], body);
                Label time = new Label("Open the recipe");
                card.setFooter(time);
                cards.getChildren().add(card);
            }
            cards.setMinColumnWidth(170);
            cards.selectionModeProperty().bind(mode);
            cards.uniformRowsProperty().bind(uniform);
            cards.setPadding(new Insets(16));
            ctx.watch("columns", Bindings.createIntegerBinding(cards::getColumns, cards.widthProperty()));
            ctx.watch("chosen", Bindings.createStringBinding(() -> cards.getSelectedCard() == null ? ""
                    : ((LadCard) cards.getSelectedCard()).getTitle(), cards.selectedCardProperty()));
            ScrollPane scroll = ScrollFades.fit(new ScrollPane(cards));
            scroll.prefWidthProperty().bind(Bindings.createDoubleBinding(() -> width.getValue().doubleValue(), width));
            scroll.setPrefHeight(420);
            return scroll;
        }).description("Narrow and widen it: one to five columns, no ragged gap. Cards without a subtitle keep its room, "
                + "so bodies and footers line up. Choose with a click, or Tab in and use the arrows, Space and Home/End.");

        ComponentSpec side = catalog.component("Layout", "Panes", "LadSidebar")
                .description("A side panel that slides open and shut, pushing the content beside it; its content keeps "
                        + "its width while it moves. A toggle outside it, a drag handle, Escape, and memory between runs.");
        side.variantWith("A list beside a page", ctx -> {
            ObservableValue<Side> where = ctx.choice("Side", Side.LEFT, java.util.Arrays.asList(Side.LEFT, Side.RIGHT));
            ObservableValue<Boolean> resizable = ctx.bool("Resizable", true);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            ListView<String> list = new ListView<>(FXCollections.observableArrayList(
                    "Bread", "Soup", "Salad", "Pasta", "Cake", "Tea", "Pancakes"));
            list.setAccessibleText("Recipes");
            LadSidebar sidebar = new LadSidebar(list);
            sidebar.sideProperty().bind(where);
            sidebar.resizableProperty().bind(resizable);
            sidebar.setOpenWidth(180);
            sidebar.setCloseOnEscape(true);
            TextArea page = new TextArea(TEXT + TEXT + TEXT);
            page.setWrapText(true);
            page.setAccessibleText("Recipe");
            LadSidebarToggle toggle = new LadSidebarToggle(sidebar);
            HBox bar = new HBox(8, toggle, new Label("Recipes"));
            bar.setAlignment(Pos.CENTER_LEFT);
            bar.setPadding(new Insets(6));
            BorderPane frame = new BorderPane(page, bar, null, null, null);
            Runnable place = () -> {
                frame.setLeft(null);
                frame.setRight(null);
                if (where.getValue() == Side.RIGHT) {
                    frame.setRight(sidebar);
                    bar.setAlignment(Pos.CENTER_RIGHT);
                } else {
                    frame.setLeft(sidebar);
                    bar.setAlignment(Pos.CENTER_LEFT);
                }
            };
            where.addListener(o -> place.run());
            place.run();
            ctx.watch("open", sidebar.openProperty());
            frame.setPrefSize(520, 300);
            return frame;
        }).description("Press the toggle (or Tab to it and press Space): the list slides away without rewrapping and "
                + "the page takes the room. Drag the panel's inner edge; Escape in the list shuts it. On the right, the "
                + "toggle's glyph is mirrored.");
    }
}
