package co.vimagox.ladrillo.plot;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import co.vimagox.ladrillo.field.LadTextField;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** LadPlot: many samples, live samples, shared ranges, read-outs, markers, themes and the keys. */
public final class PlotVariants implements VariantSet {

    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec plot = catalog.component("Display", "Plots", "LadPlot")
                .description("A plot for many samples, drawn on a canvas: a recording shown whole and examined closely, "
                        + "or samples appended as they arrive. Wheel, box and keys zoom; Shift-drag and arrows pan; a "
                        + "double click or Home goes back to the whole. In the module ladrillo-plot.");

        plot.variantWith("Many samples, beside a built-in chart", ctx -> {
            ObjectProperty<Integer> count = ctx.choice("Samples per series", 1_000_000,
                    Arrays.asList(10_000, 100_000, 1_000_000));
            LadPlot p = new LadPlot();
            p.setTitle("A day in the bakery");
            p.getXAxis().setTitle("Time (min)");
            p.getYAxis().setTitle("Temperature (°C)");
            p.getY2Axis().setTitle("Humidity (%)");
            p.getY2Axis().setFormat(TickFormat.decimal("%"));
            p.setHoverReadout(true);
            LineChart<Number, Number> chart = builtIn();
            chart.setTitle("The built-in LineChart, 2,000 samples per series");
            Label took = new Label();
            took.textProperty().bind(p.drawMillisProperty().asString("Drawn in %.1f ms"));
            ctx.watch("Drawn in (ms)", p.drawMillisProperty());
            Runnable fill = () -> {
                int n = count.get();
                double[] x = new double[n];
                double[] oven = new double[n];
                double[] dough = new double[n];
                double[] humidity = new double[n];
                Random r = new Random(7);
                double o = 20;
                double d = 18;
                double h = 55;
                for (int i = 0; i < n; i++) {
                    x[i] = i * 1440.0 / n;
                    double target = x[i] % 240 < 180 ? 220 : 160;
                    o += (target - o) * 0.0004 * 1_000_000 / n + r.nextGaussian() * 0.6;
                    d += (26 - d) * 0.00002 * 1_000_000 / n + r.nextGaussian() * 0.05;
                    h += (60 - h) * 0.0001 * 1_000_000 / n + r.nextGaussian() * 0.15;
                    oven[i] = o;
                    dough[i] = d;
                    humidity[i] = h;
                }
                // one door opening, a single sample, which the plot keeps at any zoom
                oven[n / 3] = 95;
                LadTrace hum = new LadTrace("Humidity", Samples.of(x, humidity));
                hum.setRightAxis(true);
                hum.setDashed(true);
                p.getTraces().setAll(new LadTrace("Oven", Samples.of(x, oven)), new LadTrace("Dough", Samples.of(x, dough)), hum);
                chart.getData().setAll(Arrays.asList(series("Oven", x, oven, 2000), series("Dough", x, dough, 2000),
                        series("Humidity", x, humidity, 2000)));
                p.reset();
            };
            fill.run();
            count.addListener(o -> fill.run());
            VBox.setVgrow(p, Priority.ALWAYS);
            VBox box = new VBox(8, p, took, chart);
            box.setPadding(new Insets(12));
            box.setPrefSize(760, 760);
            return box;
        }).description("Three series of a day: the plot keeps each column's first, lowest, highest and last sample, so the "
                + "single low sample at a third of the day stays at any zoom. Humidity is read on the axis at the right. "
                + "Below, the built-in LineChart with every 500th sample, without symbols.");

        plot.variantWith("Live, a thousand samples a second", ctx -> {
            Samples ring = Samples.ring(120_000);
            LadPlot p = new LadPlot();
            p.setTitle("Dough on the scale");
            p.getXAxis().setTitle("Time (s)");
            p.getYAxis().setFormat(TickFormat.engineering("g"));
            p.getYAxis().setTitle("Weight");
            p.setFollowSpan(10);
            p.setHoverReadout(true);
            p.setZoomAxes(LadPlot.ZoomAxes.X);
            p.getTraces().add(new LadTrace("Weight", ring));
            bind(ctx.bool("Following", true), p.followingProperty());
            ScheduledExecutorService[] feed = {null};
            long[] start = {0};
            double[] w = {500};
            Random r = new Random(5);
            p.sceneProperty().addListener((o, was, now) -> {
                if (now == null && feed[0] != null) {
                    feed[0].shutdownNow();
                    feed[0] = null;
                } else if (now != null && feed[0] == null) {
                    feed[0] = Executors.newSingleThreadScheduledExecutor(task -> {
                        Thread t = new Thread(task, "plot-feed");
                        t.setDaemon(true);
                        return t;
                    });
                    if (start[0] == 0) {
                        start[0] = System.nanoTime();
                    }
                    // ten samples every ten milliseconds, appended from this thread, not the JavaFX one
                    feed[0].scheduleAtFixedRate(() -> {
                        double[] xs = new double[10];
                        double[] ys = new double[10];
                        double now0 = (System.nanoTime() - start[0]) / 1e9;
                        for (int i = 0; i < 10; i++) {
                            w[0] += r.nextGaussian() * 0.8 + Math.sin(now0 / 3) * 0.3;
                            xs[i] = now0 - (9 - i) * 0.001;
                            ys[i] = w[0];
                        }
                        ring.append(xs, ys);
                    }, 0, 10, TimeUnit.MILLISECONDS);
                }
            });
            VBox box = new VBox(8, p, new Label("A zoom or pan stops following; Home or a double click starts it again."));
            VBox.setVgrow(p, Priority.ALWAYS);
            box.setPadding(new Insets(12));
            box.setPrefSize(640, 400);
            return box;
        }).description("A ring of the last two minutes, appended ten samples at a time from a thread of its own; the plot "
                + "draws once per frame however often samples arrive, and shows the last 10 s. The zoom is kept to the "
                + "time axis.");

        plot.variantWith("Two plots, one range across", ctx -> {
            LadPlot top = new LadPlot();
            LadPlot bottom = new LadPlot();
            int n = 20_000;
            double[] x = new double[n];
            double[] oven = new double[n];
            double[] fan = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = i * 0.01;
                oven[i] = 180 + 25 * Math.sin(x[i] / 9) + 3 * Math.sin(x[i] * 2.1);
                fan[i] = 50 + 40 * Math.signum(Math.sin(x[i] / 14));
            }
            top.getTraces().add(new LadTrace("Oven", Samples.of(x, oven)));
            LadTrace f = new LadTrace("Fan", Samples.of(x, fan));
            f.setColor(Color.web("#3b7dd8"));
            bottom.getTraces().add(f);
            top.getYAxis().setTitle("Oven (°C)");
            bottom.getYAxis().setTitle("Fan (%)");
            bottom.getXAxis().setTitle("Time (min)");
            bottom.setXRange(top.getXRange());
            top.setTitle("Oven temperature");
            bottom.setTitle("Fan speed");
            LadTextField<Double> from = LadTextField.forDecimal("0.0", "min");
            LadTextField<Double> to = LadTextField.forDecimal("0.0", "min");
            AxisRange across = top.getXRange();
            // kept by the fields, so the bindings live as long as they do
            Property<Double> min = across.minProperty().asObject();
            Property<Double> max = across.maxProperty().asObject();
            from.getProperties().put("range", min);
            to.getProperties().put("range", max);
            from.valueProperty().bindBidirectional(min);
            to.valueProperty().bindBidirectional(max);
            from.setPrefColumnCount(7);
            to.setPrefColumnCount(7);
            CheckBox locked = new CheckBox("Locked");
            locked.selectedProperty().bindBidirectional(across.lockedProperty());
            CheckBox auto = new CheckBox("Whole");
            auto.selectedProperty().bindBidirectional(across.autoProperty());
            HBox fields = new HBox(8, new Label("From"), from, new Label("to"), to, auto, locked);
            fields.setAlignment(Pos.CENTER_LEFT);
            VBox.setVgrow(top, Priority.ALWAYS);
            VBox.setVgrow(bottom, Priority.ALWAYS);
            VBox box = new VBox(6, fields, top, bottom);
            box.setPadding(new Insets(12));
            box.setPrefSize(680, 560);
            return box;
        }).description("The plots share one AxisRange across, so a zoom in one moves the other; each keeps its own range "
                + "up. The fields are bound to the same range: type a value to show it, tick Locked to keep the person's "
                + "zoom from moving it.");

        plot.variantWith("Hover and measurement lines on a log axis", ctx -> {
            LadPlot p = new LadPlot();
            p.setTitle("Flour by grain size");
            p.getXAxis().setScale(PlotAxis.Scale.LOG);
            p.getXAxis().setFormat(TickFormat.engineering("m"));
            p.getXAxis().setTitle("Grain size");
            p.getYAxis().setFormat(TickFormat.decimal("%"));
            p.getYAxis().setTitle("Passing");
            int n = 400;
            double[] x = new double[n];
            double[] fine = new double[n];
            double[] coarse = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = Math.pow(10, -6 + 4.0 * i / (n - 1));
                fine[i] = 100 / (1 + Math.pow(60e-6 / x[i], 2.2));
                coarse[i] = 100 / (1 + Math.pow(300e-6 / x[i], 2.6));
            }
            p.getTraces().addAll(new LadTrace("Fine flour", Samples.of(x, fine)), new LadTrace("Semolina", Samples.of(x, coarse)));
            p.getTraces().get(1).setStyle(LadTrace.Style.LINE_AND_POINTS);
            p.getTraces().get(1).setWidth(1);
            bind(ctx.bool("Hover", true), p.hoverReadoutProperty());
            bind(ctx.bool("Lines across", true), p.getCursors().xShownProperty());
            bind(ctx.bool("Lines up", false), p.getCursors().yShownProperty());
            ctx.watch("x1", p.getCursors().x1Property());
            ctx.watch("x2", p.getCursors().x2Property());
            StackPane box = new StackPane(p);
            box.setPadding(new Insets(12));
            box.setPrefSize(640, 420);
            return box;
        }).description("Grain sizes from a micrometre to a centimetre: ticks at each power of ten, a fainter line at 2 to 9 "
                + "times it, and engineering prefixes. Drag the measurement lines; their values and the difference show in "
                + "the corner. Hover reads each series at the pointer.");

        plot.variantWith("Limits, reference lines and a note", ctx -> {
            LadPlot p = new LadPlot();
            p.setTitle("Proving dough");
            p.getXAxis().setTitle("Time (min)");
            p.getYAxis().setTitle("Height (%)");
            int n = 600;
            double[] x = new double[n];
            double[] y = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = i * 0.1;
                y[i] = 100 + 110 * (1 - Math.exp(-x[i] / 18)) + 4 * Math.sin(x[i] * 1.7);
            }
            LadTrace dough = new LadTrace("Dough", Samples.of(x, y));
            p.getTraces().add(dough);
            Marker target = Marker.horizontal(190, "Ready");
            target.setDashed(true);
            Marker start = Marker.horizontal(100, "Start");
            Marker knock = Marker.vertical(25, "Knocked back");
            Marker peak = Marker.point(x[n - 1], y[n - 1], "Last reading");
            Marker note = Marker.note(Pos.TOP_LEFT, "Batch 14, rye");
            p.getMarkers().addAll(start, target, knock, peak, note);
            javafx.beans.property.BooleanProperty limits = ctx.bool("Draw only between 120 and 190", true);
            Runnable apply = () -> {
                dough.setLowerLimit(limits.get() ? 120 : Double.NaN);
                dough.setUpperLimit(limits.get() ? 190 : Double.NaN);
            };
            apply.run();
            limits.addListener(o -> apply.run());
            // the theme's colour until a colour of its own is chosen
            javafx.beans.property.BooleanProperty own = ctx.bool("Reference line in a colour of its own", false);
            ObjectProperty<Color> c = ctx.color("Reference colour", Color.web("#5a5a5a"));
            target.colorProperty().bind(javafx.beans.binding.Bindings.when(own).then(c).otherwise((Color) null));
            StackPane box = new StackPane(p);
            box.setPadding(new Insets(12));
            box.setPrefSize(640, 420);
            return box;
        }).description("The line is drawn only between its limits, and stops exactly where it crosses one. Reference lines "
                + "carry their name and value; a line at a moment, a labelled point and a note in a corner.");

        plot.variantWith("Choosing series", ctx -> {
            LadPlot p = new LadPlot();
            p.setTitle("Five loaves cooling");
            p.getXAxis().setTitle("Time (min)");
            p.getYAxis().setTitle("Core (°C)");
            int n = 300;
            double[] x = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = i * 0.2;
            }
            VBox legend = new VBox(6);
            legend.setPadding(new Insets(0, 0, 0, 8));
            for (int k = 0; k < 5; k++) {
                double[] y = new double[n];
                for (int i = 0; i < n; i++) {
                    y[i] = 22 + (96 - k * 3 - 22) * Math.exp(-x[i] / (14 + k * 4));
                }
                LadTrace t = new LadTrace("loaf-" + k, "Loaf " + (k + 1), Samples.of(x, y));
                if (k == 4) {
                    t.setStyle(LadTrace.Style.POINTS);
                    t.setWidth(1);
                }
                p.getTraces().add(t);
                CheckBox shown = new CheckBox(t.getName());
                shown.selectedProperty().bindBidirectional(t.visibleProperty());
                shown.setGraphic(new javafx.scene.shape.Rectangle(12, 3, p.colorOf(t)));
                shown.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
                legend.getChildren().add(shown);
            }
            Label chosen = new Label("Click a line to choose it.");
            chosen.setWrapText(true);
            chosen.setMaxWidth(120);
            legend.getChildren().add(chosen);
            p.setOnTraceClicked(t -> {
                for (LadTrace each : p.getTraces()) {
                    each.setEmphasised(each == t);
                }
                chosen.setText(t == null ? "None chosen." : t.getName() + " (" + t.getId() + ")");
                ctx.emit("clicked", t == null ? "none" : t.getId());
            });
            p.sceneProperty().addListener((o, was, now) -> {
                if (now != null) {
                    javafx.application.Platform.runLater(() -> {
                        for (int k = 0; k < 5; k++) {
                            ((javafx.scene.shape.Rectangle) ((CheckBox) legend.getChildren().get(k)).getGraphic())
                                    .setFill(p.colorOf(p.getTraces().get(k)));
                        }
                    });
                }
            });
            HBox.setHgrow(p, Priority.ALWAYS);
            HBox box = new HBox(p, legend);
            box.setPadding(new Insets(12));
            box.setPrefSize(680, 400);
            return box;
        }).description("A click chooses the series under it, which the app draws heavier; the legend is the app's own, "
                + "check boxes bound to each series' visible. The last loaf is drawn as points.");

        plot.variantWith("Modena, the Ladrillo palette and dark", ctx -> {
            VBox rows = new VBox(16);
            rows.setPadding(new Insets(12));
            String[] names = {"Modena", "The Ladrillo palette", "Dark"};
            for (int i = 0; i < 3; i++) {
                LadPlot p = small();
                LineChart<Number, Number> chart = builtIn();
                for (LadTrace t : p.getTraces()) {
                    Samples s = t.getSamples();
                    double[] xs = new double[s.size()];
                    double[] ys = new double[s.size()];
                    for (int k = 0; k < xs.length; k++) {
                        xs[k] = s.x(k);
                        ys[k] = s.y(k);
                    }
                    chart.getData().add(series(t.getName(), xs, ys, xs.length));
                }
                chart.setLegendVisible(false);
                p.setPrefSize(340, 200);
                chart.setPrefSize(340, 200);
                HBox row = new HBox(12, p, chart);
                VBox block = new VBox(4, new Label(names[i]), row);
                block.setPadding(new Insets(8));
                if (i == 1) {
                    block.getStyleClass().add("ladrillo");
                    block.getStylesheets().add(PlotVariants.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
                } else if (i == 2) {
                    block.setStyle("-fx-base: #2b2b2b; -fx-background: #1f1f1f; -fx-control-inner-background: #262626;"
                            + " -fx-background-color: -fx-background;");
                }
                rows.getChildren().add(block);
            }
            ScrollPane scroll = new ScrollPane(rows);
            scroll.setFitToWidth(true);
            scroll.setPrefSize(760, 760);
            return scroll;
        }).description("The plot takes its colours from the theme: the area, grid, numbers and titles from Modena's looked-up "
                + "colours, and its series from the chart palette, so it matches a built-in chart beside it. Dark is three "
                + "looked-up colours set on a parent.");

        plot.variant("Keyboard only", () -> {
            LadPlot p = small();
            p.setTitle("A plot for the keyboard");
            Label keys = new Label("Tab to the plot, then: + and - zoom around the middle, the arrows pan, Home goes back "
                    + "to the whole.");
            keys.setWrapText(true);
            VBox box = new VBox(8, keys, p);
            VBox.setVgrow(p, Priority.ALWAYS);
            box.setPadding(new Insets(12));
            box.setPrefSize(560, 380);
            return box;
        }).description("The plot takes the focus, which its border shows, and answers the keys; a screen reader hears its "
                + "title, its series and the ranges in view.");
    }

    private static LadPlot small() {
        LadPlot p = new LadPlot();
        p.getXAxis().setTitle("Time (min)");
        p.getYAxis().setTitle("Weight (kg)");
        int n = 60;
        for (int k = 0; k < 4; k++) {
            double[] x = new double[n];
            double[] y = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = i;
                y[i] = 10 + k * 6 + 4 * Math.sin(i / (6.0 + k) + k);
            }
            p.getTraces().add(new LadTrace("Bin " + (k + 1), Samples.of(x, y)));
        }
        return p;
    }

    private static LineChart<Number, Number> builtIn() {
        NumberAxis x = new NumberAxis();
        NumberAxis y = new NumberAxis();
        x.setForceZeroInRange(false);
        y.setForceZeroInRange(false);
        LineChart<Number, Number> chart = new LineChart<>(x, y);
        chart.setCreateSymbols(false);
        chart.setAnimated(false);
        chart.setPrefHeight(260);
        return chart;
    }

    /** At most {@code most} of the samples, evenly picked: what a built-in chart can take. */
    private static XYChart.Series<Number, Number> series(String name, double[] x, double[] y, int most) {
        XYChart.Series<Number, Number> s = new XYChart.Series<>();
        s.setName(name);
        int every = Math.max(1, x.length / most);
        for (int i = 0; i < x.length; i += every) {
            s.getData().add(new XYChart.Data<>(x[i], y[i]));
        }
        return s;
    }

    private static void bind(javafx.beans.property.BooleanProperty input, javafx.beans.property.BooleanProperty target) {
        target.set(input.get());
        input.bindBidirectional(target);
    }
}
