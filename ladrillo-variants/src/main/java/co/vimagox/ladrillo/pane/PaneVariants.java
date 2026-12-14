package co.vimagox.ladrillo.pane;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.animation.PauseTransition;
import javafx.beans.value.ObservableValue;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** The notice bar and the operation status: messages that do not stop the person. */
public final class PaneVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec notice = catalog.component("Feedback", "Notices", "LadNoticeBar")
                .description("A slim message at the top of a pane: a kind, a line, actions, a close button, and an "
                        + "optional time after which it goes. Hidden, it takes no room.");

        notice.variant("Each kind", () -> {
            VBox box = new VBox(8);
            String[][] rows = {{"INFO", "The list is sorted by name; drag a row to change the order."},
                    {"SUCCESS", "The copy was saved in the Documents folder."},
                    {"WARNING", "The settings could not be read; the defaults are used until they are saved again."},
                    {"ERROR", "The file could not be opened: it is in use by another program."}};
            for (String[] r : rows) {
                LadNoticeBar b = new LadNoticeBar();
                b.setClosable(false);
                b.show(Kind.valueOf(r[0]), r[1]);
                box.getChildren().add(b);
            }
            box.setPadding(new Insets(16));
            box.setPrefWidth(420);
            return box;
        }).description("Information, success, warning and error, each with its glyph and colours. The bar is narrower "
                + "than the warning's text: it is cut, with the whole on hover.");

        notice.variantWith("Undo after clearing a list", ctx -> {
            ListView<String> list = new ListView<>();
            String[] items = {"Bread", "Milk", "Apples", "Rice", "Coffee"};
            list.getItems().setAll(items);
            list.setPrefHeight(160);
            LadNoticeBar bar = new LadNoticeBar();
            ObservableValue<Number> seconds = ctx.number("Goes after (s)", 5, 1, 15);
            Button clear = new Button("Clear the list");
            clear.setOnAction(e -> {
                list.getItems().clear();
                Hyperlink undo = new Hyperlink("Undo");
                undo.setOnAction(u -> list.getItems().setAll(items));
                bar.setAutoHide(Duration.seconds(seconds.getValue().doubleValue()));
                bar.show(Kind.INFO, "The list was cleared.", undo);
            });
            ObservableValue<Boolean> wrap = ctx.bool("Wrap the text", false);
            bar.wrapProperty().bind(wrap);
            ctx.watch("shown", bar.visibleProperty());
            VBox box = new VBox(8, bar, clear, list);
            box.setPadding(new Insets(16));
            box.setPrefWidth(360);
            return box;
        }).description("Clear the list: the bar opens above it with Undo, and goes after the time set; the time stops "
                + "while the pointer is over the bar or the focus is in it. Undo brings the list back and closes the bar.");

        ComponentSpec status = catalog.component("Feedback", "Notices", "LadOperationStatus")
                .description("One line beside a button: a spinner while the job runs (not for a fast one), a check that "
                        + "goes, an alert that stays with its details.");

        status.variantWith("A job of a given length", ctx -> {
            LadOperationStatus s = new LadOperationStatus();
            ObservableValue<Number> length = ctx.number("The job takes (ms)", 1500, 50, 6000);
            ObservableValue<Boolean> fails = ctx.bool("The job fails", false);
            ObservableValue<Boolean> collapse = ctx.bool("Collapse when idle", false);
            s.collapseWhenIdleProperty().bind(collapse);
            s.setTimeout(Duration.seconds(5));
            PauseTransition job = new PauseTransition();
            Button save = new Button("Save");
            job.setOnFinished(e -> {
                if (fails.getValue()) {
                    s.failed("Could not save", "The disk is full: 0 bytes free of 128 GB.");
                } else {
                    s.done("Saved");
                }
            });
            save.setOnAction(e -> {
                s.working("Saving");
                job.setDuration(Duration.millis(length.getValue().doubleValue()));
                job.playFromStart();
            });
            ctx.watch("state", s.stateProperty());
            HBox row = new HBox(10, save, s, new Label("after"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("Under 200 ms only the result shows. Done goes after two seconds; failed stays, with its details "
                + "on hover and Ctrl/Cmd+C. Over five seconds, it says the job took too long. The word after it does not "
                + "move unless the status collapses when idle.");

        status.variant("Following a task", () -> {
            LadOperationStatus s = new LadOperationStatus();
            Button export = new Button("Export");
            export.setOnAction(e -> {
                Task<Void> task = new Task<Void>() {
                    @Override
                    protected Void call() throws Exception {
                        for (int i = 1; i <= 20; i++) {
                            updateMessage("Exporting page " + i + " of 20");
                            updateProgress(i, 20);
                            Thread.sleep(120);
                        }
                        updateMessage("Exported 20 pages");
                        return null;
                    }
                };
                s.watch(task);
                Thread t = new Thread(task, "export");
                t.setDaemon(true);
                t.start();
            });
            HBox row = new HBox(10, export, s);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("One line, watch(task): the spinner fills with the task's progress, then the task's last message "
                + "shows with a check.");
    }
}
