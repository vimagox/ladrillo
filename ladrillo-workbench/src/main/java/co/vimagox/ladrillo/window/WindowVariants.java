package co.vimagox.ladrillo.window;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.StateStore;
import co.vimagox.ladrillo.diagnostics.DiagnosticReport;
import co.vimagox.ladrillo.diagnostics.LadHeapMonitor;
import co.vimagox.ladrillo.diagnostics.LadPulseMonitor;
import co.vimagox.ladrillo.diagnostics.PulseWatch;
import co.vimagox.ladrillo.diagnostics.SceneCensus;
import co.vimagox.ladrillo.display.LadSparkline;
import co.vimagox.ladrillo.pane.LadStatusPill;
import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Status, diagnostics and windows: the status pill, the two monitors and their history, the diagnostic report, the
 * splash, the window frame and its remembered place.
 */
public final class WindowVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec pill = catalog.component("Display", "Values", "LadStatusPill")
                .description("One entry of a status bar: a dot for a state, a word or two, a count, and a click for "
                        + "more when there is more. The dot pulses while busy.");
        pill.variantWith("A status bar", ctx -> {
            ObservableValue<LadStatusPill.Status> status = ctx.choice("Sync status", LadStatusPill.Status.BUSY);
            ObservableValue<Number> count = ctx.integer("Messages", 2, 0, 99);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            LadStatusPill sync = new LadStatusPill("Sync", LadStatusPill.Status.BUSY);
            sync.statusProperty().bind(status);
            sync.setDetails("Sending the changes made since ten o'clock.");
            LadStatusPill messages = new LadStatusPill("Messages", LadStatusPill.Status.NEUTRAL);
            messages.countProperty().bind(count);
            messages.setOnAction(ctx.handler("messages"));
            LadStatusPill printer = new LadStatusPill("Printer", LadStatusPill.Status.ERROR);
            printer.setDetails("The printer is out of paper.");
            printer.setOnAction(ctx.handler("printer"));
            LadStatusPill spell = new LadStatusPill("Spelling", LadStatusPill.Status.GOOD);
            LadStatusPill draft = new LadStatusPill("Draft", LadStatusPill.Status.WARNING);
            Region gap = new Region();
            HBox.setHgrow(gap, Priority.ALWAYS);
            HBox bar = new HBox(4, sync, messages, gap, spell, draft, printer);
            bar.setAlignment(Pos.CENTER_LEFT);
            bar.setPadding(new Insets(4, 8, 4, 8));
            bar.setStyle("-fx-border-color: -fx-box-border transparent transparent transparent;");
            bar.setPrefWidth(560);
            VBox box = new VBox(new Label("A page above the bar"), bar);
            box.setSpacing(80);
            box.setPadding(new Insets(16));
            return box;
        }).description("Each status with its dot. Messages and Printer can be clicked (Tab reaches them; Enter or Space "
                + "presses); the rest read as text. Busy pulses; with motion off it is still.");

        ComponentSpec pulse = catalog.component("App-wide", "Diagnostics", "LadPulseMonitor")
                .description("Whether the UI thread keeps up: the gap between frames, the largest gap and the stalls, "
                        + "and a watchdog that reports a stall with where the UI thread was.");
        pulse.variantWith("Blocking the UI thread", ctx -> {
            PulseWatch watch = new PulseWatch();
            LadPulseMonitor monitor = new LadPulseMonitor(watch);
            monitor.setOnAction(e -> watch.reset());
            TextArea report = new TextArea();
            report.setEditable(false);
            report.setPrefRowCount(8);
            report.setAccessibleText("The watchdog's report");
            watch.onStall(s -> Platform.runLater(() -> report.setText(s.toString())));
            monitor.sceneProperty().addListener((o, was, now) -> {
                if (now == null) {
                    watch.stop();
                } else {
                    watch.start();
                }
            });
            Button block = new Button("Block the UI thread for half a second");
            block.setOnAction(e -> {
                long end = System.nanoTime() + 500_000_000L;
                while (System.nanoTime() < end) {
                    Math.sqrt(end);
                }
            });
            LadHeapMonitor heap = new LadHeapMonitor();
            heap.setCollectOnClick(true);
            List<byte[]> held = new ArrayList<>();
            Button fill = new Button("Hold 50 MB more");
            fill.setOnAction(e -> {
                held.add(new byte[50 * 1024 * 1024]);
                heap.refresh();
            });
            Button free = new Button("Let it go");
            free.setOnAction(e -> {
                held.clear();
                heap.collect();
            });
            VBox box = new VBox(10, new HBox(8, monitor, block), report, new HBox(8, heap, fill, free));
            box.setPadding(new Insets(16));
            return box;
        }).description("Block the UI thread: the monitor freezes, then shows the stall in red with the largest gap in "
                + "its tooltip; the watchdog's report shows where the thread was. Click the monitor to reset it. The "
                + "memory pill reads the heap; click it to collect.");

        report(catalog);
        splashes(catalog);

        ComponentSpec frame = catalog.component("Layout", "Windows", "LadWindowFrame")
                .description("A frameless window that looks like a card: rounded corners, a border above the content, a "
                        + "soft shadow; moved by its header, resized by its edges, square where transparency is missing.");
        frame.variantWith("Open a frameless window", ctx -> {
            ObservableValue<Boolean> resizable = ctx.bool("Resizable", true);
            Button open = new Button("Open it");
            open.setOnAction(e -> {
                Stage stage = new Stage();
                stage.setResizable(resizable.getValue());
                Label title = new Label("Welcome");
                title.setStyle("-fx-font-size: 1.3em; -fx-font-weight: bold; -fx-text-fill: white;");
                HBox header = new HBox(title);
                header.setPadding(new Insets(14, 16, 14, 16));
                header.setStyle("-fx-background-color: #2E7D32;");
                Button close = new Button("Close");
                close.setOnAction(a -> stage.close());
                Label body = new Label("Drag the green header to move this window; double-click it to maximize. "
                        + "Drag an edge to resize it.");
                body.setWrapText(true);
                VBox content = new VBox(header, new VBox(12, body, close));
                ((VBox) content.getChildren().get(1)).setPadding(new Insets(16));
                content.setPrefSize(360, 220);
                LadWindowFrame f = LadWindowFrame.install(stage, content);
                f.getMoveHandles().add(header);
                stage.show();
            });
            Label note = new Label("The window opens with a header that fills its top: the border and the corners stay "
                    + "above it.");
            note.setWrapText(true);
            note.setMaxWidth(320);
            VBox box = new VBox(10, open, note);
            box.setPadding(new Insets(16));
            return box;
        }).description("Open it over a light and a dark desktop: the border and the shadow read on both.");

        ComponentSpec geometry = catalog.component("Layout", "Windows", "WindowGeometry")
                .description("A window opens where it was, on a screen that still exists: kept, moved in or made to "
                        + "fit, or left at its default when its title bar would be out of reach.");
        geometry.variantWith("Saved places against made-up screens", ctx -> {
            ObservableValue<Number> x = ctx.number("Saved x", 1200, -2200, 1600);
            ObservableValue<Number> y = ctx.number("Saved y", 100, -200, 900);
            ObservableValue<Number> w = ctx.number("Saved width", 800, 100, 3000);
            ObservableValue<Boolean> second = ctx.bool("A second screen on the left", false);
            double scale = 0.12;
            Group drawing = new Group();
            Label verdict = new Label();
            Runnable draw = () -> {
                List<Rectangle2D> screens = new ArrayList<>(Arrays.asList(new Rectangle2D(0, 25, 1440, 875)));
                if (second.getValue()) {
                    screens.add(new Rectangle2D(-1920, 0, 1920, 1040));
                }
                Rectangle2D saved = new Rectangle2D(x.getValue().doubleValue(), y.getValue().doubleValue(),
                        w.getValue().doubleValue(), 600);
                Rectangle2D now = WindowGeometry.fit(saved, screens);
                drawing.getChildren().clear();
                Rectangle room = new Rectangle(-2300 * scale, -250 * scale, 4000 * scale, 1300 * scale);
                room.setFill(Color.TRANSPARENT);
                drawing.getChildren().add(room);
                for (Rectangle2D s : screens) {
                    drawing.getChildren().add(box(s, scale, Color.web("#E0E0E0"), Color.web("#757575")));
                }
                drawing.getChildren().add(box(saved, scale, Color.TRANSPARENT, Color.web("#C62828")));
                if (now != null) {
                    drawing.getChildren().add(box(now, scale, Color.web("#2E7D3240"), Color.web("#2E7D32")));
                }
                verdict.setText(now == null ? "Lost: it opens at its default place."
                        : now.equals(saved) ? "Kept where it was." : "Moved in or made to fit (green).");
            };
            for (ObservableValue<?> v : Arrays.<ObservableValue<?>>asList(x, y, w, second)) {
                v.addListener(o -> draw.run());
            }
            draw.run();
            Button remembered = new Button("Open a window that remembers its place");
            StateStore store = StateStore.inMemory();
            remembered.setOnAction(e -> {
                Stage s = new Stage();
                s.setTitle("Remembered");
                s.setScene(new javafx.scene.Scene(new VBox(new Label("Move me, resize me, close me, open me again.")),
                        320, 120));
                WindowGeometry.remember(s, store, "remembered");
                s.show();
            });
            VBox box = new VBox(10, drawing, verdict, remembered);
            box.setPadding(new Insets(16));
            return box;
        }).description("Red is the saved place, green where it goes now, grey the screens. Move it off the screen, above "
                + "its top, or onto a screen that is not there.");
    }

    /** How a start ends, in the splash's variants. */
    enum Ending {
        FINISHES, FAILS_AT_THE_SECOND_STEP
    }

    private static Node logo() {
        ImageView v = new ImageView(new Image(WindowVariants.class.getResourceAsStream(
                "/co/vimagox/ladrillo/workbench/ladrillo-brick-wordmark-light.png")));
        v.setFitHeight(36);
        v.setPreserveRatio(true);
        v.setSmooth(true);
        return v;
    }

    /** A splash with three steps of a second each, which report how far they have got; the second fails if asked. */
    private static LadSplash kitchen(boolean steps, boolean fail) {
        LadSplash s = new LadSplash("Kitchen", logo());
        s.setVersion("2.1");
        s.setShowSteps(steps);
        String[] names = {"Reading recipes", "Weighing flour", "Warming the oven"};
        for (int i = 0; i < names.length; i++) {
            boolean failing = fail && i == 1;
            s.addStep(names[i], p -> {
                for (int k = 1; k <= 10; k++) {
                    Thread.sleep(90);
                    if (failing && k == 6) {
                        throw new java.io.IOException("The scales did not answer");
                    }
                    p.accept(k / 10.0);
                }
            });
        }
        return s;
    }

    private static void splashes(Catalog catalog) {
        ComponentSpec splash = catalog.component("Layout", "Windows", "LadSplash")
                .description("The window an app shows while it starts: its logo, name and version, the step it is on "
                        + "and how far it has got. The steps run off the UI thread; a failed one says why and offers "
                        + "its details.");
        splash.variantWith("In the page", ctx -> {
            ObservableValue<Boolean> steps = ctx.bool("List the steps", true);
            ObservableValue<Ending> ending = ctx.choice("The start", Ending.FINISHES);
            VBox holder = new VBox();
            holder.setStyle("-fx-border-color: -fx-box-border;");
            holder.setMaxWidth(Region.USE_PREF_SIZE);
            Label after = new Label();
            Button again = new Button("Start again");
            Runnable run = () -> {
                LadSplash s = kitchen(steps.getValue(), ending.getValue() != Ending.FINISHES);
                s.setOnDone(() -> after.setText("Done: the app would show its main window now."));
                s.setOnFailed(e -> after.setText("Closed after: " + e.getMessage()));
                after.setText("");
                holder.getChildren().setAll(s);
                s.start();
            };
            again.setOnAction(e -> run.run());
            steps.addListener(o -> run.run());
            ending.addListener(o -> run.run());
            run.run();
            VBox box = new VBox(10, holder, new HBox(10, again, after));
            box.setPadding(new Insets(16));
            return box;
        }).description("The steps take a second each and report how far they have got. With the steps listed, each has a "
                + "mark: a ring before it runs, the accent while it runs, a check when done, a cross when it failed. "
                + "Make it fail: the status says which step and why, in red, with Copy details and Close.");

        splash.variant("One step that does not say how far", () -> {
            LadSplash s = new LadSplash("Kitchen", logo());
            s.setVersion("2.1");
            s.setMinimumTime(Duration.seconds(3));
            s.addStep("Opening the pantry", p -> Thread.sleep(2500));
            VBox holder = new VBox(s);
            holder.setStyle("-fx-border-color: -fx-box-border;");
            holder.setMaxWidth(Region.USE_PREF_SIZE);
            s.start();
            VBox box = new VBox(holder);
            box.setPadding(new Insets(16));
            return box;
        }).description("A single step that never reports: the bar moves back and forth until it ends, and the splash "
                + "stays its three seconds.");

        splash.variantWith("As the app's first window", ctx -> {
            ObservableValue<Ending> ending = ctx.choice("The start", Ending.FINISHES);
            ObservableValue<Boolean> motion = ctx.bool("Motion", true);
            motion.addListener((o, was, now) -> Motion.setEnabled(now));
            Button open = new Button("Start the app");
            open.setOnAction(e -> {
                LadSplash s = kitchen(false, ending.getValue() != Ending.FINISHES);
                s.setOnDone(() -> {
                    Stage main = new Stage();
                    main.setTitle("Kitchen");
                    Button close = new Button("Close");
                    close.setOnAction(a -> main.close());
                    VBox page = new VBox(12, new Label("The app's main window."), close);
                    page.setPadding(new Insets(24));
                    main.setScene(new javafx.scene.Scene(page, 360, 160));
                    main.show();
                });
                s.show();
            });
            Label note = new Label("A frameless card in the middle of the screen, which fades into the main window.");
            note.setWrapText(true);
            note.setMaxWidth(320);
            VBox box = new VBox(10, open, note);
            box.setPadding(new Insets(16));
            return box;
        }).description("Open it over a light and a dark desktop. With motion off it closes without fading.");
    }

    private static void report(Catalog catalog) {
        ComponentSpec report = catalog.component("App-wide", "Diagnostics", "DiagnosticReport")
                .description("What a bug report needs about where the app ran, as text: Java and JavaFX, the system, "
                        + "the screens and their scale, memory and the collectors, the windows and their nodes. Nothing "
                        + "about the person.");
        report.variant("History, nodes and the report", () -> {
            PulseWatch watch = new PulseWatch();
            LadPulseMonitor pulse = new LadPulseMonitor(watch);
            LadSparkline gaps = new LadSparkline(watch.getHistory());
            gaps.setMin(0);
            gaps.setAccessibleText("Largest gap of each second");
            LadHeapMonitor heap = new LadHeapMonitor();
            heap.setInterval(Duration.seconds(1));
            LadSparkline memory = new LadSparkline(heap.getHistory());
            memory.setMin(0);
            pulse.sceneProperty().addListener((o, was, now) -> {
                if (now == null) {
                    watch.stop();
                } else {
                    watch.start();
                }
            });
            VBox pile = new VBox();
            Label census = new Label();
            Runnable count = () -> census.setText(SceneCensus.take().isComplete()
                    ? SceneCensus.take().getNodeCount() + " nodes in all the windows"
                    : SceneCensus.countNodes(pile) + " nodes in the pile (this JavaFX cannot list windows)");
            Button add = new Button("Add 2,000 nodes");
            add.setOnAction(e -> {
                for (int i = 0; i < 200; i++) {
                    pile.getChildren().add(new HBox(new Region(), new Region(), new Region(), new Region(),
                            new Region(), new Region(), new Region(), new Region(), new Region()));
                }
                count.run();
            });
            Button drop = new Button("Let them go");
            drop.setOnAction(e -> {
                pile.getChildren().clear();
                count.run();
            });
            TextArea text = new TextArea();
            text.setEditable(false);
            text.setPrefRowCount(12);
            text.setAccessibleText("The diagnostic report");
            Button collect = new Button("Read the report");
            collect.setOnAction(e -> text.setText(DiagnosticReport.collect().add(watch).toString()));
            Button copy = new Button("Copy it");
            copy.setOnAction(e -> DiagnosticReport.collect().add(watch).copyToClipboard());
            count.run();
            HBox monitors = new HBox(8, pulse, gaps, heap, memory);
            monitors.setAlignment(Pos.CENTER_LEFT);
            VBox box = new VBox(10, monitors, new HBox(8, add, drop, census), new HBox(8, collect, copy), text);
            box.setPadding(new Insets(16));
            return box;
        }).description("Each monitor with its history beside it: the largest gap of each second, and the memory read "
                + "each second. Add nodes and let them go: the count follows; a count that only grows is a leak. The "
                + "report shows what a bug report would carry.");
    }

    private static Rectangle box(Rectangle2D r, double scale, Color fill, Color stroke) {
        Rectangle b = new Rectangle(r.getMinX() * scale, r.getMinY() * scale, r.getWidth() * scale,
                r.getHeight() * scale);
        b.setFill(fill);
        b.setStroke(stroke);
        return b;
    }
}
