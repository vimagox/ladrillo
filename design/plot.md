# The plot: many samples on a canvas

Built (first version): `LadPlot`, `LadTrace`, `Samples`, `PlotAxis`, `AxisRange`, `TickFormat`, `Marker` and `Cursors`
in `co.vimagox.ladrillo.plot`, in the module `ladrillo-plot`.

## The need

An app that records something writes, sooner or later, a plot of its own, because the built-in charts cannot keep up:

- **Many samples.** A recording of hundreds of thousands of samples per series, several series on one plot, shown whole
  and then examined closely; or a reading appended as it arrives, with the plot following the newest.
- **Zoom and pan that answer at once**: the wheel around the pointer, a dragged box, a double click back to the whole;
  ranges typed in by hand, and locked.
- **Two plots that move together** across, each with its own range up.
- **Reading values off the plot**: the nearest sample under the pointer; two pairs of measurement lines with their values
  and differences.
- **What the app places**: a reference line with its name and value, a line at a moment, a labelled point, a note.
- **A series drawn only between limits**, stopping exactly where it crosses one.
- **Axes that read well**: round ticks, a logarithmic axis with decades, engineering prefixes shared by an axis, a second
  axis at the right.
- **Light and dark**, matching the app's theme and a built-in chart beside it.

## What JavaFX has

`javafx.scene.chart` is made for a few hundred values that change with animation, and does that well. But each sample
is an `XYChart.Data` in an observable list, and may hold a node; there is no logarithmic axis, no second vertical axis,
no zoom, pan or measurement line. ChartFX and JFreeChart's JavaFX port draw many points on a canvas; Ladrillo's is worth
having for one artifact from JavaFX 8 to 25, nothing but JavaFX, themed by looked-up colours like the rest of Ladrillo,
and small: the plot above, not every kind of chart.

## The design

A module of its own, as most apps never need it. It depends on `ladrillo` for its words.

- **`Samples`**: primitive `double` arrays, never one object per sample. *Fixed* wraps a recording's arrays without
  copying them (`changed()` after the app changes them in place); a *ring* keeps the last `capacity` samples and takes
  `append` from any thread, one at a time or in batches. X is expected to grow; a y of `NaN` is a gap.
- **`LadTrace`**: one series: an id apart from its shown name (two names can be the same), its samples, line, points or
  both, width, dashes, a colour of its own or the palette's, the right axis, `visible`, `emphasised`, and lower and upper
  limits.
- **`PlotAxis`**: linear or logarithmic, a title, a `TickFormat` and a tick count.
- **`AxisRange`**: what is in view, as properties, with `auto` and `locked`. A model with no UI: two plots given the same
  one move together, and an app's fields bind to `min` and `max`. While auto, each plot that shares it reports the
  extent of its own data, and the range covers them all. A plot has one across and one up; the right axis shows the same
  part of its own series as the left one shows of the left's.
- **`TickFormat`**: the labels of an axis, all at once so they share a precision or a prefix, and a single value read off
  the plot. Built in: plain decimals with an optional unit, and engineering notation (one prefix for an axis, "50 ms,
  100 ms, 150 ms", while a single value carries its own). Numbers are written in the language of `Words`.
- **`Marker`**: a horizontal or vertical line with its name and value, a point, a note in a corner.
- **`Cursors`**: two vertical and two horizontal measurement lines as properties, shown or not, and their differences.

### Drawing

Two canvases, the size of the plot area: the data (grid, markers, series) and an overlay (measurement lines, the hover
guide), so a hover never redraws a million samples. A change from any thread marks the plot, and it draws once, at the
next pulse. The plot area, the numbers, titles, notes and read-outs are styled nodes; the canvas draws in the background
colours of hidden regions with style classes (`series-1` to `series-8`, `grid`, `minor-grid`, `cursor`, `marker`), so
CSS reaches the drawing too.

**Many samples.** Where a series has more samples in view than twice the plot's width, the visible part is found by
binary search, and each column of pixels keeps its first, lowest, highest and last sample, joined in the order they
came: a single sample far from the rest is never lost, at any zoom.

**Limits** are a clip: the line meets the limit exactly where it crosses.

**Dashes** on a series use the canvas's dashes, which JavaFX 8 lacks: a dashed series is solid there. Markers are dashed
by hand, on every version.

### Axes

Round ticks from the 1-2-5 sequence; decades on a logarithmic axis with a fainter line at 2 to 9 times each (a label on
every second or third decade when many are in view), and round ticks when less than two decades are; values at or below
zero are not drawn on it. An auto range up is the extent of the samples in view across, with a little room above and
below.

### The pointer and the keys

| | |
|---|---|
| Wheel | zoom around the pointer |
| Drag | zoom to the box (a box of a few pixels is a click) |
| Shift-drag, middle button | pan |
| Double click, Home | the whole data, following again |
| Plus, minus | zoom around the middle |
| Arrows | pan by a tenth |
| Click | `onTraceClicked` with the series under it, or null |
| Drag a measurement line | move it |

`zoomAxes` keeps the zoom and pan to one axis; a locked range does not move. While `following` with a `followSpan`, the
range across is the last span of x; a zoom or pan stops it, `reset()` starts it again.

### Reading values

**Hover** (`hoverReadout`, off by default): the nearest sample of each series at the pointer, in a small box that follows
it (not a tooltip, so there is no delay), each value written by its axis's format. **Measurement lines** are dragged; their
values and differences show in the plot's corner (`cursor-summary`) and are properties of `Cursors`.

### Look

Modena's by default: the plot area is a field's inside with the box border, the focus colour when focused; numbers and
titles in the text colour; the series in the built-in charts' palette (`CHART_COLOR_1` to `8`), so a plot matches a chart
beside it; the grid a step darker than the area on a light theme and lighter on a dark one; the measurement lines in the
accent. A dark theme is three looked-up colours on a parent. The style test (`LadPlotStyleTest`) reads them back.

**Motion**: data never animates; a reset jumps.

**Accessible**: the plot takes the focus and answers the keys; a screen reader hears its title, its series and the
ranges in view (`plot.accessible`). Samples are not read aloud.

## Not in it

- Where samples come from, and what a series means: the app fills `Samples`.
- The panel around a plot (range fields, toggles, a legend): the app builds it from Ladrillo's fields bound to
  `AxisRange`, `Cursors` and each series' `visible`.
- Statistics of the part in view, and what choosing a series does.
- Bar, pie and other charts of a few values: the built-in ones do them well. Saving a picture: `Node.snapshot`.

## Later

A pyramid of minimum and maximum per block for fixed series, so zooming out of ten million samples does not read them
all; bands (two-state series stacked, named on the axis); draggable markers; several plot areas over one axis across;
step and filled series; a scroll bar over a long recording; a short glide on reset with `Motion` on.

## Decided

- **`AxisRange` per axis, not one viewport for both**: two plots usually share the range across and not the one up.
- **Box zoom on a plain drag, pan with Shift or the middle button**: zooming is what a person does most.
- **A ring takes appends from any thread**, under a lock the plot draws under; a fixed series wraps the app's arrays.
- **A plot draws no title**: the app labels it as it labels any control; the title is for screen readers.
- **Pictures**: the drawing is checked by its pixels in the module's tests (a series in its colour, a single high sample
  kept among a million, a limit), not against approved pictures.
