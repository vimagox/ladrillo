package co.vimagox.ladrillo.search;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.field.Message;
import co.vimagox.ladrillo.field.Validators;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.util.Arrays;
import java.util.List;

/** LadSearchField's and TextMatch's variants: the look, a list it filters, a key for each part of a window, the rule for a match. */
public final class LadSearchFieldVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    private static final List<String> CITIES = Arrays.asList(
            "Amsterdam", "Athens", "Barcelona", "Berlin", "Bern", "Bogotá", "Brasília", "Brussels", "Buenos Aires",
            "Cairo", "Cape Town", "Copenhagen", "Dublin", "Edinburgh", "Florence", "Geneva", "Hamburg", "Helsinki",
            "Istanbul", "Kraków", "Kyoto", "Lima", "Lisbon", "London", "Los Angeles", "Lyon", "Madrid", "Marseille",
            "Mexico City", "Montréal", "Munich", "Nairobi", "New York", "Oslo", "Paris", "Porto", "Prague", "Québec",
            "Reykjavík", "Rio de Janeiro", "Rome", "San José", "Santiago", "São Paulo", "Seoul", "Seville", "Stockholm",
            "Sydney", "Tokyo", "Toronto", "Valencia", "Vienna", "Warsaw", "Zürich");

    /** How a query is matched, in the variants. */
    public enum Rule { WORDS, IGNORING_SEPARATORS, IGNORING_ACCENTS }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec field = catalog.component("Navigation", "Search", "LadSearchField")
                .description("A text field that reads as search: a magnifier, the prompt \"Search\", and a clear button when "
                        + "there is text. Escape empties it, and with no text goes on. Its query is the text trimmed, at once "
                        + "or after a pause. A key can put the focus in it, for its part of the window. The app searches; "
                        + "TextMatch is one rule for what a match is.");

        field.variant("States", LadSearchFieldVariants::states)
                .description("Beside Modena's text field: with text, empty (the prompt), an error and a warning from checks, "
                        + "read-only and disabled (no clear button). The states are the text field's.");

        field.variantWith("Over a list", ctx -> {
            LadSearchField search = new LadSearchField();
            ObservableValue<Rule> rule = ctx.choice("Rule", Rule.WORDS);
            ObservableValue<Number> pause = ctx.number("Pause (ms)", 0, 0, 1000);
            search.debounceProperty().bind(Bindings.createObjectBinding(
                    () -> Duration.millis(pause.getValue().doubleValue()), pause));
            FilteredList<String> shown = new FilteredList<>(FXCollections.observableArrayList(CITIES));
            shown.predicateProperty().bind(Bindings.createObjectBinding(() -> {
                TextMatch m = match(search.getQuery(), rule.getValue());
                return m::matches;
            }, search.queryProperty(), rule));
            ListView<String> list = new ListView<>(shown);
            list.setPrefHeight(240);
            Label count = new Label();
            count.textProperty().bind(Bindings.size(shown).asString("%d cities"));
            ctx.watch("query", search.queryProperty());
            VBox part = new VBox(8, search, list, count);
            part.setPadding(new Insets(16));
            part.setPrefWidth(300);
            search.focusOn(KeyCombination.keyCombination("Shortcut+F"), part);
            return part;
        }).description("The list shows the cities that match the query. Try \"new york\", \"york new\", \"sao\" with the "
                + "accents rule, or \"losangeles\" with the separators rule. Click in the list and press Ctrl+F (Cmd+F on a "
                + "Mac): the focus goes to the field, its text selected. A pause makes the list wait until the typing stops. "
                + "The query is an output.");

        field.variant("A key for each part", () -> {
            HBox window = new HBox(16, part("Left"), part("Right"));
            window.setPadding(new Insets(16));
            return window;
        }).description("Two parts of one window, each with its own field and list. Click in a list and press Ctrl+F (Cmd+F): "
                + "the focus goes to the field of the part you are in.");

        ComponentSpec match = catalog.component("Navigation", "Search", "TextMatch")
                .description("What a match is, for every search on a screen: every word of the query, in any order, case "
                        + "aside; optionally spaces, underscores and hyphens aside, and accents aside. It also says where the "
                        + "words are, for marking.");

        match.variantWith("Marked", ctx -> {
            TextField query = new TextField("rate max");
            ObservableValue<Rule> rule = ctx.choice("Rule", Rule.WORDS);
            VBox texts = new VBox(6);
            Runnable mark = () -> {
                texts.getChildren().clear();
                TextMatch m = match(query.getText(), rule.getValue());
                for (String t : Arrays.asList("Max rate", "max_rate", "The rate at its max", "Maximum rated", "Rate",
                        "Café crème", "cafe-creme")) {
                    texts.getChildren().add(marked(m, t));
                }
            };
            query.textProperty().addListener(o -> mark.run());
            rule.addListener(o -> mark.run());
            mark.run();
            Label queryLabel = new Label("Query");
            queryLabel.setLabelFor(query);
            query.setAccessibleText("Query");
            VBox box = new VBox(12, new HBox(8, queryLabel, query), texts);
            box.setPadding(new Insets(16));
            return box;
        }).description("Type a query: the texts that match are black, with the words in bold where they matched; the others "
                + "are grey. Try \"maxrate\" with the separators rule, and \"cafe\" with the accents rule.");
    }

    private static TextMatch match(String query, Rule rule) {
        TextMatch m = TextMatch.of(query);
        if (rule == Rule.IGNORING_SEPARATORS) {
            m = m.ignoringSeparators();
        } else if (rule == Rule.IGNORING_ACCENTS) {
            m = m.ignoringAccents();
        }
        return m;
    }

    private static Node marked(TextMatch m, String text) {
        TextFlow flow = new TextFlow();
        boolean matches = m.matches(text);
        int at = 0;
        for (TextMatch.Span span : m.spans(text)) {
            flow.getChildren().add(piece(text.substring(at, span.getStart()), false, matches));
            flow.getChildren().add(piece(text.substring(span.getStart(), span.getEnd()), true, matches));
            at = span.getEnd();
        }
        flow.getChildren().add(piece(text.substring(at), false, matches));
        return flow;
    }

    private static Text piece(String s, boolean bold, boolean matches) {
        Text t = new Text(s);
        t.setFont(Font.font(Font.getDefault().getFamily(), bold ? FontWeight.BOLD : FontWeight.NORMAL, Font.getDefault().getSize()));
        t.setStyle("-fx-fill: -fx-text-background-color;");   // the theme's text, light on a dark background
        t.setOpacity(matches ? 1 : 0.45);
        return t;
    }

    private static Node part(String name) {
        LadSearchField search = new LadSearchField();
        search.setLabel(name + " search");
        ObservableList<String> all = FXCollections.observableArrayList(name.equals("Left")
                ? CITIES.subList(0, CITIES.size() / 2) : CITIES.subList(CITIES.size() / 2, CITIES.size()));
        FilteredList<String> shown = new FilteredList<>(all);
        shown.predicateProperty().bind(Bindings.createObjectBinding(() -> {
            TextMatch m = TextMatch.of(search.getQuery());
            return m::matches;
        }, search.queryProperty()));
        ListView<String> list = new ListView<>(shown);
        list.setPrefSize(220, 220);
        VBox part = new VBox(8, new Label(name), search, list);
        search.focusOn(KeyCombination.keyCombination("Shortcut+F"), part);
        return part;
    }

    private static Node states() {
        TextField plain = new TextField("max rate");
        LadSearchField value = new LadSearchField("max rate");
        LadSearchField empty = new LadSearchField();
        LadSearchField error = new LadSearchField("x");
        error.validate("short", Validators.rule(v -> v.trim().length() != 1, Message.error("Type at least two letters")));
        LadSearchField warning = new LadSearchField("the");
        warning.validate("common", Validators.rule(v -> !v.trim().equalsIgnoreCase("the"),
                Message.warning("A common word: it finds almost everything")));
        LadSearchField readOnly = new LadSearchField("max rate");
        readOnly.setEditable(false);
        LadSearchField disabled = new LadSearchField("max rate");
        disabled.setDisable(true);
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(16));
        Object[][] rows = {{"Modena's text field", plain}, {"With text", value}, {"Empty", empty}, {"Error", error},
                {"Warning", warning}, {"Read-only", readOnly}, {"Disabled", disabled}};
        int row = 0;
        for (Object[] r : rows) {
            Label label = new Label((String) r[0]);
            Node node = (Node) r[1];
            label.setLabelFor(node);
            if (node instanceof LadSearchField) {
                ((LadSearchField) node).setLabel((String) r[0]);
            }
            grid.addRow(row++, label, node);
        }
        return grid;
    }
}
