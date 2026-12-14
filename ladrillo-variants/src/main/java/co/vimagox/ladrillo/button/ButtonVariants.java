package co.vimagox.ladrillo.button;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** The buttons' variants: work that takes time, kinds, widths that hold still, toggles with two texts. */
public final class ButtonVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec button = catalog.component("Controls", "Buttons", "LadButton")
                .description("A button tied to the work it starts: busy without fading, never twice, always back; done "
                        + "for a moment, failed until the next press; kinds, attention, icon-only with a name, widths that "
                        + "hold still.");

        button.variantWith("Work that takes time", ctx -> {
            ObservableValue<Number> length = ctx.number("The work takes (ms)", 1500, 100, 6000);
            ObservableValue<Boolean> fails = ctx.bool("The work fails", false);
            Label result = new Label();
            LadButton fetch = LadButton.of("Fetch").busyText("Fetching").doneText("Fetched")
                    .widthFor("Fetching", "Fetched")
                    .action(() -> {
                        Thread.sleep(length.getValue().longValue());
                        if (fails.getValue()) {
                            throw new IllegalStateException("The server did not answer in time.");
                        }
                        return "42 rows";
                    })
                    .onDone(r -> result.setText("Got " + r))
                    .onFailed(x -> result.setText("Failed: " + x.getMessage()));
            LadButton capture = LadButton.of("Capture").action(() -> {
                Thread.sleep(8000);
                return null;
            });
            capture.setCancellable(true);
            capture.widthFor("Cancel");
            ctx.watch("Fetch", fetch.stateProperty());
            VBox box = new VBox(10, new HBox(10, fetch, capture), result);
            box.setPadding(new Insets(16));
            return box;
        }).description("Press Fetch twice quickly: the work starts once. It is busy, not faded, with a spinner; then "
                + "\"Fetched\" for a moment, or, failing, its reason in the tooltip until the next press. Capture runs "
                + "eight seconds; pressed again it cancels. Neither button changes width.");

        button.variant("Kinds", () -> {
            HBox row = new HBox(10, LadButton.of("Save").kind(ButtonKind.PRIMARY), LadButton.of("Cancel"),
                    LadButton.of("Details").kind(ButtonKind.QUIET), LadButton.of("Learn more").kind(ButtonKind.LINK),
                    LadButton.of("Delete").kind(ButtonKind.DESTRUCTIVE));
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("Primary, default, quiet (flat until pointed at), link and destructive, from Modena's colours.");

        button.variantWith("Attention, icons and asking first", ctx -> {
            LadButton update = LadButton.of("Update now");
            update.attentionProperty().bind(ctx.bool("Changes to apply", true));
            LadButton zoom = LadButton.icon(glyph("M6.5 1a5.5 5.5 0 1 0 3.2 10l3.6 3.6 1.4-1.4-3.6-3.6A5.5 5.5 0 0 0 6.5 1zm0 2a3.5 3.5 0 1 1 0 7 3.5 3.5 0 0 1 0-7z"), "Zoom in");
            LadButton clear = LadButton.of("Clear the list").kind(ButtonKind.DESTRUCTIVE).confirm("Clear the list?")
                    .action(() -> null).doneText("Cleared").widthFor("Cleared");
            HBox row = new HBox(10, update, zoom, clear);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            StackPane host = new StackPane(row);
            host.setPrefSize(480, 260);
            host.setAlignment(Pos.TOP_LEFT);
            return host;
        }).description("A dot while there are changes to apply. An icon-only button named by its tooltip. A destructive "
                + "button that asks first, inside the window.");

        ComponentSpec toggle = catalog.component("Controls", "Buttons", "LadToggleButton")
                .description("A toggle with a text, a graphic and a name for each state, as wide as its wider state.");
        toggle.variant("Two texts, two names", () -> {
            LadToggleButton lock = new LadToggleButton("Lock", "Unlock");
            LadToggleButton panel = LadToggleButton.icon(glyph("M1 2h14v12H1zm2 2v8h3V4z"), "Show the panel",
                    "Hide the panel");
            LadToggleButton wrap = new LadToggleButton("Wrap", "Wrapping");
            wrap.setKind(ButtonKind.QUIET);
            HBox row = new HBox(10, lock, panel, wrap, new Label("stays put"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            return row;
        }).description("Lock reads Unlock when on, and keeps one width; the panel toggle is named \"Show the panel\" or "
                + "\"Hide the panel\" by its state, in its tooltip and for a screen reader.");
    }

    private static SVGPath glyph(String path) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        return p;
    }
}
