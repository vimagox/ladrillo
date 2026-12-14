package co.vimagox.ladrillo.search;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** SearchResults' variants: matches under a field, rows of the app's own, beside a list, and an editable ComboBox to compare. */
public final class SearchResultsVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** A city and its country, the rows of the variants. */
    public static final class City {
        final String name;
        final String country;

        City(String name, String country) {
            this.name = name;
            this.country = country;
        }

        @Override
        public String toString() {
            return name + ", " + country;
        }
    }

    private static final List<City> CITIES = new ArrayList<>();

    static {
        String[][] rows = {
                {"Amsterdam", "Netherlands"}, {"Athens", "Greece"}, {"Barcelona", "Spain"}, {"Berlin", "Germany"},
                {"Bern", "Switzerland"}, {"Bogotá", "Colombia"}, {"Brasília", "Brazil"}, {"Brussels", "Belgium"},
                {"Buenos Aires", "Argentina"}, {"Cairo", "Egypt"}, {"Cape Town", "South Africa"}, {"Copenhagen", "Denmark"},
                {"Dublin", "Ireland"}, {"Edinburgh", "United Kingdom"}, {"Florence", "Italy"}, {"Geneva", "Switzerland"},
                {"Hamburg", "Germany"}, {"Helsinki", "Finland"}, {"Istanbul", "Türkiye"}, {"Kraków", "Poland"},
                {"Kyoto", "Japan"}, {"Lima", "Peru"}, {"Lisbon", "Portugal"}, {"London", "United Kingdom"},
                {"Los Angeles", "United States"}, {"Lyon", "France"}, {"Madrid", "Spain"}, {"Marseille", "France"},
                {"Mexico City", "Mexico"}, {"Montréal", "Canada"}, {"Munich", "Germany"}, {"Nairobi", "Kenya"},
                {"New York", "United States"}, {"Oslo", "Norway"}, {"Paris", "France"}, {"Porto", "Portugal"},
                {"Prague", "Czechia"}, {"Québec", "Canada"}, {"Reykjavík", "Iceland"}, {"Rio de Janeiro", "Brazil"},
                {"Rome", "Italy"}, {"San José", "Costa Rica"}, {"Santiago", "Chile"}, {"São Paulo", "Brazil"},
                {"Seoul", "South Korea"}, {"Seville", "Spain"}, {"Stockholm", "Sweden"}, {"Sydney", "Australia"},
                {"Tokyo", "Japan"}, {"Toronto", "Canada"}, {"Valencia", "Spain"}, {"Vienna", "Austria"},
                {"Warsaw", "Poland"}, {"Zürich", "Switzerland"}};
        for (String[] r : rows) {
            CITIES.add(new City(r[0], r[1]));
        }
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec results = catalog.component("Navigation", "Search", "SearchResults")
                .description("The matches of a search field's query, in a list under it. The keys move through the rows while "
                        + "the focus stays in the text, so typing goes on: Down and Up preview a row, Enter or a click takes "
                        + "it, Escape closes the list and keeps the text. A preview and a take are two events.");

        results.variantWith("Under the field", ctx -> {
            LadSearchField field = new LadSearchField();
            field.setLabel("City");
            SearchResults<City> found = SearchResults.attach(field);
            found.setSource(CITIES, c -> c.name + " " + c.country);
            found.textProperty().set(c -> c.name);
            Label preview = new Label("Nothing highlighted");
            preview.setMinWidth(220);
            found.highlightedProperty().addListener((o, was, now) ->
                    preview.setText(now == null ? "Nothing highlighted" : "Previewing " + now));
            found.setOnTake(c -> {
                field.setText(c.name);
                ctx.output("taken").accept(c);
            });
            ctx.watch("results", found.resultCountProperty());
            ctx.watch("highlighted", found.highlightedProperty());
            ObservableValue<Number> rows = ctx.number("Visible rows", 10, 3, 20);
            rows.addListener((o, was, now) -> found.setVisibleRows(now.intValue()));
            return form(new Label("City"), field, preview);
        }).description("Type \"sa\" or \"spain\": a city matches by its name or its country, every word in any order. Down "
                + "and Up highlight a row and the label beside shows the preview; Enter or a click takes it. Escape closes the "
                + "list and keeps the text; it opens again when the text changes, or with Down. Enter with nothing "
                + "highlighted takes nothing.");

        results.variantWith("Rows of your own", ctx -> {
            LadSearchField field = new LadSearchField();
            field.setLabel("City");
            SearchResults<City> found = SearchResults.attach(field);
            found.setSource(CITIES, c -> c.name + " " + c.country);
            found.setCellFactory(lv -> new ListCell<City>() {
                private final Label name = new Label();
                private final Label country = new Label();
                private final VBox box = new VBox(name, country);

                {
                    country.setStyle("-fx-font-size: 0.85em; -fx-opacity: 0.7;");
                    name.textFillProperty().bind(textFillProperty());
                    country.textFillProperty().bind(textFillProperty());
                }

                @Override
                protected void updateItem(City item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setGraphic(null);
                    } else {
                        name.setText(item.name);
                        country.setText(item.country);
                        setGraphic(box);
                        setAccessibleText(item.toString());
                    }
                }
            });
            found.setOnTake(c -> {
                field.setText(c.name);
                ctx.output("taken").accept(c);
            });
            return form(new Label("City"), field, null);
        }).description("A row is the app's: here a name and a smaller country, through a ListView cell factory. Rows are "
                + "two lines tall, and the list is as tall as its rows up to the visible rows.");

        results.variantWith("Beside a list", ctx -> {
            ListView<City> shown = new ListView<>(FXCollections.observableArrayList(CITIES));
            shown.setPrefSize(160, 260);
            LadSearchField field = new LadSearchField();
            field.setLabel("Find a city");
            field.setPrefColumnCount(12);
            SearchResults<City> found = SearchResults.attach(field);
            found.setSource(CITIES, c -> c.name);
            found.setAnchor(shown, Side.RIGHT);
            found.setMaxWidth(220);
            found.highlightedProperty().addListener((o, was, now) -> {
                if (now != null) {
                    shown.getSelectionModel().select(now);
                    shown.scrollTo(now);
                }
            });
            found.setOnTake(c -> {
                shown.getSelectionModel().select(c);
                ctx.output("taken").accept(c);
            });
            VBox left = new VBox(8, field, shown);
            left.setPadding(new Insets(16));
            return left;
        }).description("The list opens to the right of a narrow list rather than under the field, so the list stays in view "
                + "while its rows are previewed: each highlight selects the city in it.");

        results.variant("Beside an editable ComboBox", () -> {
            ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList(
                    CITIES.stream().map(c -> c.name).collect(Collectors.toList())));
            combo.setEditable(true);
            combo.setPrefWidth(220);
            LadSearchField field = new LadSearchField();
            field.setLabel("City");
            field.setPrefColumnCount(14);
            SearchResults<String> found = SearchResults.attach(field);
            found.setSource(CITIES.stream().map(c -> c.name).collect(Collectors.toList()), s -> s);
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(8);
            g.setPadding(new Insets(16));
            Label c = new Label("ComboBox");
            c.setLabelFor(combo);
            Label s = new Label("SearchResults");
            s.setLabelFor(field);
            g.addRow(0, c, combo);
            g.addRow(1, s, field);
            return g;
        }).description("Type \"s\", open the ComboBox's list and press Down: its text becomes each row passed, and so does its "
                + "value. In the search field the query stays as typed, and a row is only taken with Enter.");
    }

    private static Node form(Label label, LadSearchField field, Node beside) {
        label.setLabelFor(field);
        field.setPrefColumnCount(16);
        HBox row = new HBox(12, label, field);
        if (beside != null) {
            row.getChildren().add(beside);
        }
        row.setPadding(new Insets(16));
        row.setStyle("-fx-alignment: top-left;");
        return row;
    }
}
