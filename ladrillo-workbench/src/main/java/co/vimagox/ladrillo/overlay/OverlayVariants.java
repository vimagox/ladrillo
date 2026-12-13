package co.vimagox.ladrillo.overlay;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.field.LadTextField;
import javafx.animation.PauseTransition;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** The overlays' variants: a veil while work runs, and a question asked inside the window. */
public final class OverlayVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec busy = catalog.component("Feedback", "Overlays", "LadBusyOverlay")
                .description("A veil and a spinner over a node while something runs: not for fast work, not flashing, "
                        + "taking the clicks and the focus, and letting go after a timeout.");

        busy.variantWith("Work of a given length", ctx -> {
            GridPane form = form();
            LadBusyOverlay overlay = new LadBusyOverlay(form);
            ObservableValue<Number> length = ctx.number("The work takes (ms)", 1200, 50, 5000);
            ObservableValue<Number> grace = ctx.number("Show after (ms)", 200, 0, 1000);
            ObservableValue<Number> linger = ctx.number("Stay at least (ms)", 0, 0, 1500);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            overlay.showDelayProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(
                    () -> Duration.millis(grace.getValue().doubleValue()), grace));
            overlay.minimumShowTimeProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(
                    () -> Duration.millis(linger.getValue().doubleValue()), linger));
            Button run = new Button("Run the work");
            PauseTransition work = new PauseTransition();
            work.setOnFinished(e -> overlay.setBusy(false));
            int[] runs = {0};
            run.setOnAction(e -> {
                runs[0]++;
                overlay.setBusy(true);
                overlay.setMessage("Opening the file (run " + runs[0] + ")");
                work.setDuration(Duration.millis(length.getValue().doubleValue()));
                work.playFromStart();
            });
            ctx.watch("busy", overlay.busyProperty());
            ctx.watch("showing", overlay.showingProperty());
            VBox box = new VBox(8, run, overlay);
            box.setPadding(new Insets(16));
            return box;
        }).description("Run the work: under the grace (set the length below it) nothing shows; over it, the veil and the "
                + "message. busy and showing are watched apart. Each run has its own message, never the last one's.");

        busy.variantWith("Over a scroll pane, with a timeout", ctx -> {
            VBox rows = new VBox(6);
            for (int i = 1; i <= 40; i++) {
                rows.getChildren().add(new Label("Row " + i));
            }
            rows.setPadding(new Insets(8));
            ScrollPane scroll = new ScrollPane(rows);
            scroll.setPrefSize(320, 240);
            LadBusyOverlay overlay = new LadBusyOverlay(scroll);
            overlay.setTimeout(Duration.seconds(3));
            Label after = new Label();
            overlay.setOnTimeout(e -> after.setText("The work did not finish in 3 s; the screen is free again."));
            overlay.busyProperty().bind(ctx.bool("Work that never ends", false));
            VBox box = new VBox(8, overlay, after);
            box.setPadding(new Insets(16));
            return box;
        }).description("The overlay goes around the scroll pane, so the spinner stays in the middle of what is seen. Turn "
                + "on the work: after three seconds the veil goes, and the app is told.");

        ComponentSpec confirm = catalog.component("Feedback", "Overlays", "LadConfirmOverlay")
                .description("A question inside the window: a scrim and a card, the handler deciding when it closes, the "
                        + "keys kept in the card, the focus given back.");

        confirm.variant("Save, discard or cancel", () -> {
            StackPane host = new StackPane();
            Label outcome = new Label("Nothing yet");
            Button close = new Button("Close the file");
            boolean[] failedOnce = {false};
            CheckBox fails = new CheckBox("Saving fails once");
            close.setOnAction(e -> new LadConfirmOverlay().title("Save the changes?")
                    .message("The file has changes that are not saved. Closing without saving loses them.")
                    .primary("Save", c -> {
                        if (fails.isSelected() && !failedOnce[0]) {
                            failedOnce[0] = true;
                            c.showError("The file could not be saved: the disk is full.");
                        } else {
                            outcome.setText("Saved and closed");
                            c.close();
                        }
                    })
                    .secondary("Cancel", c -> outcome.setText("Cancelled"))
                    .destructive("Don't save", c -> {
                        outcome.setText("Closed without saving");
                        c.close();
                    })
                    .show(host).setGraphic(LadConfirmOverlay.questionGlyph()));
            fails.setOnAction(e -> failedOnce[0] = false);
            VBox page = new VBox(10, close, fails, outcome);
            page.setPadding(new Insets(16));
            host.getChildren().add(page);
            host.setPrefSize(560, 320);
            return host;
        }).description("Enter saves; Escape or a click on the dim area cancels; Tab goes round the three buttons. With "
                + "saving set to fail, the first Save keeps the card up with its error.");

        confirm.variantWith("Ask only when needed, in a narrow pane", ctx -> {
            StackPane host = new StackPane();
            ObservableValue<Number> width = ctx.number("Pane width", 300, 200, 600);
            host.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                    () -> width.getValue().doubleValue(), width));
            host.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            host.setPrefHeight(300);
            CheckBox inUse = new CheckBox("The list is in use");
            Label outcome = new Label();
            Button delete = new Button("Delete the list");
            delete.setOnAction(e -> LadConfirmOverlay.ask(host, inUse::isSelected,
                    new LadConfirmOverlay().title("Delete the list?")
                            .message("It is in use. Deleting it removes it from every page that shows it.")
                            .secondary("Cancel", null)
                            .destructive("Delete", LadConfirmOverlay::close),
                    () -> outcome.setText("Deleted")));
            VBox page = new VBox(10, inUse, delete, outcome);
            page.setPadding(new Insets(16));
            host.getChildren().add(page);
            host.setStyle("-fx-border-color: -fx-box-border;");
            return new HBox(host);
        }).description("With the list not in use, Delete acts at once; in use, it asks first and acts only after Delete. "
                + "Narrow the pane: the card shrinks to it, less a margin.");
    }

    private static GridPane form() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(8);
        g.setPadding(new Insets(16));
        String[] names = {"Name", "Folder", "Copies"};
        for (int i = 0; i < names.length; i++) {
            LadTextField<String> f = LadTextField.forText();
            f.setLabel(names[i]);
            Label l = new Label(names[i]);
            l.setLabelFor(f);
            g.addRow(i, l, f);
        }
        return g;
    }
}
