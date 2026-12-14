# The plot

The design is in [`design/plot.md`](../design/plot.md). The plot is a module of its own, `ladrillo-plot`
(`co.vimagox.ladrillo:ladrillo-plot`), which brings `ladrillo` with it.

## A recording

```java
double[] time = ...;          // minutes, growing
double[] oven = ...;          // °C
LadPlot plot = new LadPlot();
plot.setTitle("Oven temperature");                     // for screen readers: the app labels the plot
plot.getXAxis().setTitle("Time (min)");
plot.getYAxis().setTitle("Temperature (°C)");
plot.getTraces().add(new LadTrace("Oven", Samples.of(time, oven)));
plot.setHoverReadout(true);                            // the nearest sample of each series at the pointer
```

The arrays are not copied. After changing them in place, call `samples.changed()`; to give new ones,
`samples.set(x, y)`. A y of `Double.NaN` is a gap in the line.

## Samples as they arrive

```java
Samples ring = Samples.ring(120_000);                  // the last two minutes at a thousand a second
plot.getTraces().add(new LadTrace("Weight", ring));
plot.setFollowSpan(10);                                // show the last 10 s
plot.getYAxis().setFormat(TickFormat.engineering("g"));

// from any thread, one at a time or in batches
ring.append(seconds, grams);
ring.append(xs, ys);
```

The plot draws once per frame however often samples arrive. A zoom or pan by the person stops following;
`plot.reset()` (or Home, or a double click) starts it again. `plot.followingProperty()` says which.

## Series

```java
LadTrace dough = new LadTrace("dough-2", "Dough", samples);   // an id apart from the shown name
dough.setStyle(LadTrace.Style.LINE_AND_POINTS);
dough.setDashed(true);                 // on JavaFX 9 and later
dough.setColor(Color.web("#3b7dd8"));  // otherwise the palette's colour for its place
dough.setRightAxis(true);              // read on the axis at the right, with a range of its own
dough.setLowerLimit(120);              // drawn only between the limits
dough.setUpperLimit(190);
```

A click on a series:

```java
plot.setOnTraceClicked(t -> {
    for (LadTrace each : plot.getTraces()) each.setEmphasised(each == t);   // drawn heavier, over the others
});
```

A legend is the app's own: a check box bound to each series' `visibleProperty()`, with `plot.colorOf(trace)` beside it.

## Axes

```java
plot.getXAxis().setScale(PlotAxis.Scale.LOG);                 // decades, a fainter line at 2 to 9 times each
plot.getXAxis().setFormat(TickFormat.engineering("m"));       // 1 µm, 10 µm ... 1 cm
plot.getYAxis().setFormat(TickFormat.decimal("%"));
```

A format of the app's own implements `TickFormat`: `labels(ticks, step)` writes a whole axis at once, and
`value(value, resolution)` one value read off the plot.

## Ranges

What is in view is an `AxisRange`, across and up. Two plots that move together across:

```java
bottom.setXRange(top.getXRange());
```

Fields that show and set it:

```java
LadTextField<Double> from = LadTextField.forDecimal("0.0", "min");
Property<Double> min = top.getXRange().minProperty().asObject();   // keep it: a binding is only as alive as it
from.valueProperty().bindBidirectional(min);
```

A value set from outside turns `auto` off; `range.reset()` follows the data again. `range.setLocked(true)` keeps the
person's zoom and pan from moving it. `plot.setZoomAxes(LadPlot.ZoomAxes.X)` keeps them to one axis.

## Markers and measurement lines

```java
plot.getMarkers().addAll(
        Marker.horizontal(190, "Ready"),              // "Ready 190", in the axis's format
        Marker.vertical(25, "Knocked back"),
        Marker.point(42, 201, "Last reading"),
        Marker.note(Pos.TOP_LEFT, "Batch 14"));

Cursors c = plot.getCursors();
c.setXShown(true);                                    // two vertical lines, put at a third and two thirds
c.dxProperty().addListener(o -> ...);                 // their difference
```

## Look

The plot's style class is `lad-plot`. It takes Modena's colours, and the series the built-in charts' palette, so a plot
matches a chart beside it. The colours the canvas draws in are the backgrounds of these parts:

```css
.lad-plot > .series-1 { -fx-background-color: #2E7D32; }    /* to .series-8 */
.lad-plot > .grid { -fx-background-color: #E0E0E0; }
.lad-plot > .minor-grid { -fx-background-color: #F0F0F0; }
.lad-plot > .cursor { -fx-background-color: -fx-accent; }   /* measurement lines */
.lad-plot > .marker { -fx-background-color: #555555; }      /* markers without a colour of their own */
```

The rest are styled nodes: `.plot-area`, `.tick-label`, `.axis-title`, `.marker-label`, `.note`, `.cursor-summary`,
`.hover` and `.zoom-box`. A dark plot is a dark theme: `-fx-base`, `-fx-background` and `-fx-control-inner-background`
set on a parent.
