package co.vimagox.ladrillo.nav;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.Motion;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.Arrays;
import java.util.List;

/** Moving between views: the view stack, the side trip, the breadcrumb and the history. */
public final class NavVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    /** A step of a guide: a header that two steps share, and a body that moves. */
    private static final class Step extends VBox implements LadViewStack.View {
        private final VBox body;

        Step(String title, String text, boolean partsOnly) {
            super(10);
            Label header = new Label("Setting up your shelf");
            header.setStyle("-fx-font-size: 1.2em; -fx-font-weight: bold;");
            Label t = new Label(title);
            t.setStyle("-fx-font-weight: bold;");
            Label x = new Label(text);
            x.setWrapText(true);
            TextField f = new TextField();
            f.setAccessibleText(title);
            f.setPromptText(title);
            body = new VBox(8, t, x, f);
            getChildren().addAll(header, body);
            setPadding(new Insets(16));
            setStyle("-fx-background-color: -fx-background;");
            this.partsOnly = partsOnly;
        }

        private final boolean partsOnly;

        @Override
        public List<Node> movingParts() {
            return partsOnly ? Arrays.<Node>asList(body) : java.util.Collections.<Node>emptyList();
        }
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec stack = catalog.component("Navigation", "Pages", "LadViewStack")
                .description("One view at a time, with a short move that says where you went: forward rises, back "
                        + "falls a little quicker, a slide is a side trip. Shared chrome stays still; no input during a "
                        + "move.");
        stack.variantWith("A guide of three steps", ctx -> {
            ObservableValue<Boolean> partsOnly = ctx.bool("Only the body moves", true);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            ObservableValue<LadViewStack.Transition> how = ctx.choice("Transition", LadViewStack.Transition.LIFT);
            String[][] texts = {{"Name", "What should the shelf be called?"},
                    {"Size", "How many boxes wide is it? You can change this later."},
                    {"Colour", "Pick a colour for its labels."}};
            LadViewStack views = new LadViewStack();
            views.transitionProperty().bind(how);
            int[] at = {0};
            Runnable[] build = new Runnable[1];
            Step[][] steps = new Step[1][];
            build[0] = () -> {
                steps[0] = new Step[texts.length];
                for (int i = 0; i < texts.length; i++) {
                    steps[0][i] = new Step(texts[i][0], texts[i][1], partsOnly.getValue());
                }
                at[0] = 0;
                views.show(steps[0][0], LadViewStack.Direction.NONE);
            };
            build[0].run();
            partsOnly.addListener(o -> build[0].run());
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            Button back = new Button("Back");
            Button next = new Button("Next");
            back.setOnAction(e -> {
                if (at[0] > 0) {
                    views.show(steps[0][--at[0]], LadViewStack.Direction.BACKWARD);
                }
            });
            next.setOnAction(e -> {
                if (at[0] < texts.length - 1) {
                    views.show(steps[0][++at[0]], LadViewStack.Direction.FORWARD);
                }
            });
            ctx.watch("moving", views.movingProperty());
            HBox buttons = new HBox(8, back, next);
            buttons.setAlignment(Pos.CENTER_RIGHT);
            buttons.setPadding(new Insets(0, 16, 16, 16));
            BorderPane page = new BorderPane(views, null, null, buttons, null);
            page.setPrefSize(420, 240);
            return page;
        }).description("Next and Back: with only the body moving, the header stays still. Click Next many times "
                + "quickly: one move at a time, nothing left half drawn. Motion off: the view is replaced at once.");

        ComponentSpec takeover = catalog.component("Navigation", "Pages", "Takeover")
                .description("A side trip: a picker takes the place of the form's body for a moment, slides in from "
                        + "the side, and gives it back with a value, or with nothing on Back or Escape.");
        takeover.variantWith("Choosing a folder from a form", ctx -> {
            TextField name = new TextField();
            name.setAccessibleText("Name");
            name.setPromptText("Name");
            TextField folder = new TextField();
            folder.setAccessibleText("Folder");
            folder.setEditable(false);
            Button choose = new Button("Choose…");
            HBox folderRow = new HBox(6, folder, choose);
            HBox.setHgrow(folder, Priority.ALWAYS);
            VBox form = new VBox(10, new Label("Name"), name, new Label("Folder"), folderRow);
            form.setPadding(new Insets(16));
            form.setStyle("-fx-background-color: -fx-background;");
            LadViewStack views = new LadViewStack(form);
            Takeover trips = new Takeover(views);
            choose.setOnAction(e -> {
                ListView<String> list = new ListView<>(FXCollections.observableArrayList(
                        "Documents", "Pictures", "Music", "Recipes", "Garden"));
                list.setAccessibleText("Folders");
                Button use = new Button("Use");
                use.setDefaultButton(true);
                use.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
                Button cancel = new Button("Back");
                HBox row = new HBox(8, cancel, use);
                row.setAlignment(Pos.CENTER_RIGHT);
                VBox picker = new VBox(10, new Label("Choose a folder"), list, row);
                picker.setPadding(new Insets(16));
                picker.setStyle("-fx-background-color: -fx-background;");
                Takeover.Trip<String> trip = trips.open(picker, folder::setText);
                use.setOnAction(a -> trip.use(list.getSelectionModel().getSelectedItem()));
                cancel.setOnAction(a -> trip.close());
            });
            ctx.watch("trips open", trips.depthProperty());
            views.setPrefSize(400, 260);
            return views;
        }).description("Type a name, then Choose: the picker slides in; Use puts the folder in the field, Back or "
                + "Escape change nothing. The name typed before is still there, and the focus returns to Choose.");

        ComponentSpec crumb = catalog.component("Navigation", "Pages", "LadBreadcrumb")
                .description("Where a page is: faint parents to go back up, a bold current step, a whole-path tooltip; "
                        + "a long path loses its start to an ellipsis menu, never its end.");
        crumb.variantWith("A path in a box you can narrow", ctx -> {
            ObservableValue<Number> width = ctx.number("Width", 460, 140, 600);
            ObservableValue<LadBreadcrumb.Clickable> clickable = ctx.choice("Clickable",
                    LadBreadcrumb.Clickable.ALL_BUT_LAST);
            ObservableValue<Boolean> mark = ctx.bool("Leading mark", true);
            LadBreadcrumb<String> path = new LadBreadcrumb<>("Home", "Kitchen", "Recipes", "Breads", "Sourdough",
                    "Country loaf");
            path.clickableProperty().bind(clickable);
            path.setOnStep(ctx.output("step"));
            Rectangle bar = new Rectangle(4, 14, Color.web("#2E7D32"));
            path.leadingProperty().bind(Bindings.when(Bindings.createBooleanBinding(mark::getValue, mark))
                    .then((Node) bar).otherwise((Node) null));
            path.prefWidthProperty().bind(Bindings.createDoubleBinding(() -> width.getValue().doubleValue(), width));
            path.maxWidthProperty().bind(path.prefWidthProperty());
            path.setMinWidth(Region.USE_PREF_SIZE);
            Label plain = new Label("A plain \"where am I\":");
            LadBreadcrumb<String> where = new LadBreadcrumb<>("Settings", "Display", "Text size");
            where.setClickable(LadBreadcrumb.Clickable.NONE);
            VBox box = new VBox(14, path, plain, where);
            box.setPadding(new Insets(16));
            return box;
        }).description("Click a parent, or Tab to it and press Enter; Left and Right move between steps. Narrow the "
                + "box: the first steps go behind an ellipsis that lists them. Ctrl/Cmd+C copies the whole path.");

        ComponentSpec history = catalog.component("Navigation", "Pages", "NavHistory")
                .description("Back and forward as a browser has, the places seen lately, and the places kept at hand. "
                        + "No UI: the buttons and lists here are bound to it.");
        history.variantWith("Pages, back and forward, recent and pinned", ctx -> {
            NavHistory<String> h = new NavHistory<>();
            h.recentLimitProperty().set(5);
            ListView<String> pages = new ListView<>(FXCollections.observableArrayList(
                    "Bread", "Soup", "Salad", "Pasta", "Cake", "Tea"));
            pages.setAccessibleText("Pages");
            pages.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
                if (now != null) {
                    h.go(now);
                }
            });
            Label shown = new Label();
            shown.textProperty().bind(Bindings.createStringBinding(
                    () -> h.getPlace() == null ? "No page yet" : "On show: " + h.getPlace(), h.placeProperty()));
            Button back = new Button("Back");
            back.disableProperty().bind(h.canGoBackProperty().not());
            back.setOnAction(e -> h.back());
            Button forward = new Button("Forward");
            forward.disableProperty().bind(h.canGoForwardProperty().not());
            forward.setOnAction(e -> h.forward());
            Button pin = new Button("Pin this page");
            pin.disableProperty().bind(h.placeProperty().isNull());
            pin.setOnAction(e -> h.pin(h.getPlace()));
            Button remove = new Button("Remove this page");
            remove.disableProperty().bind(h.placeProperty().isNull());
            remove.setOnAction(e -> {
                String p = h.getPlace();
                h.remove(p);
                pages.getItems().remove(p);
            });
            ListView<String> recent = new ListView<>(h.getRecent());
            recent.setAccessibleText("Recent");
            ListView<String> pinned = new ListView<>(h.getPinned());
            pinned.setAccessibleText("Pinned");
            for (ListView<String> l : Arrays.asList(pages, recent, pinned)) {
                l.setPrefSize(120, 170);
            }
            HBox lists = new HBox(10, new VBox(4, new Label("Pages"), pages), new VBox(4, new Label("Recent"), recent),
                    new VBox(4, new Label("Pinned"), pinned));
            VBox box = new VBox(10, new HBox(8, back, forward, pin, remove), shown, lists);
            box.setPadding(new Insets(16));
            return box;
        }).description("Choose pages, then go back and forward; choosing a new page after going back drops the steps "
                + "forward. Removing a page takes it out of back, recent and pinned.");
    }
}
