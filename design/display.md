# Display: values shown, not typed

Built: `LadReadout`, `LadSteadyDigits`, `LadInfoLabel` and `LadSparkline`, in `co.vimagox.ladrillo.display`.

## The need

A screen shows values it does not let the person change: a reading, a total, a count, a line of description. They sit
beside fields, in the same columns, and they change while the person looks at them.

- A **live value** changes several times a second. In a `Label`, each change moves its digits: a 1 is narrower than an 8,
  a minus sign comes and goes, and the eye cannot follow the number.
- A **value from elsewhere** may not be known yet, may be on its way, may be out of date, or may have failed. A `Label`
  says none of that; an app adds an icon or a colour of its own, differently on each screen.
- A value **beside fields** should look like one of them, at their height and on their baseline, or the column breaks.
  A read-only `TextField` looks right, but takes a caret, selects on a click, and is read by a screen reader as a field
  the person cannot edit.
- A **line of description** in a column of fixed width must not wrap and push the rows below, nor widen the column; the
  whole text must still be one hover away. A `Label` does the cut but not the rest.

## Is it missing from JavaFX?

No JavaFX control keeps digits still: every app that shows a reading either picks a monospaced font (and loses the
screen's face) or lives with the jitter. Nothing says how fresh a value is. A read-only text field is the usual stand-in
for a read-out, with the problems above. A `Label` cut with an ellipsis has no tooltip unless the app adds and removes one
itself, measuring the text to know when.

## The design

**`LadSteadyDigits`** is one line of text whose digits each take the widest digit's slot, so a number does not move as it
changes. A leading sign has a slot of its own; when the widest sample (`widestText`, e.g. `"-000.00"`) has a sign, room
for it is kept even while the value is positive. Its width is the larger of the text's and the sample's, so a column of
them stays put. Font and fill are styleable (`-fx-font`, `-fx-text-fill`), and a screen reader reads the text as it is.

**`LadReadout<T>`** shows a value with its unit, drawn as a read-only text field. It takes Modena's `text-input` and
`text-field` style classes, so it has a field's border, fill, padding, height and baseline on every JavaFX version, and an
app's styles for fields reach it too. Inside, the value is `LadSteadyDigits`, and the unit is drawn after it as in a
`LadTextField`.

- `value` and `format` (a `Function<T, String>`); `forDecimal(pattern, unit)` and `forInteger(unit)` build the usual ones.
- `freshness`: `UNKNOWN` (no value yet), `READING`, `FRESH`, `STALE`, `FAILED`, each a pseudo-class. Setting a value makes
  it fresh, even an equal one; `staleAfter` makes it stale when no value has come for that long.
- The looks reuse the fields' colours, so a screen has one vocabulary: reading is tinted as a field waiting for an answer
  (`-lad-pending`), failed takes the error border (`-lad-invalid`) and keeps the last value, unknown and stale are paler.
- It can take the focus (to copy from the keyboard), has no caret and selects nothing; Ctrl/Cmd+C and a context menu copy
  the text as shown.
- A screen reader reads "Label: 2.50 kg", then the freshness when it is not fresh ("reading", "may be out of date"), in
  `Words`.

**`LadInfoLabel`** is a `Label` that never wraps. Cut text ends in an ellipsis; then, or when it has `details` (a longer
text than the line's), a tooltip shows the whole and a small info glyph at the right edge says there is more. Its minimum
width is zero, so it never widens its column, and it is one line tall even when empty, so the rows below do not move when
its text comes later. `cut` is a read-only property, worked out at each layout.

## Consistency with the rest

- Words through `Words` (`readout.*`), in English and Spanish.
- Colours are looked up from the text's own (`derive(-fx-text-inner-color, 30%)`), so a dark theme takes them, and pale
  text still reads at 4.5:1 on Modena's read-only fill.
- Drawn parts are unmanaged children placed by the component, independent of a skin; right to left mirrors them.
- No submission: these show values, they do not take them.

## Decided while building

- The read-out's height and baseline are measured once per font from a real `TextField`, not computed: a field's text line
  is a pixel taller than the font's line on some versions, and the read-out must match it exactly.
- The info label's glyph sits in a transparent border at its right, outside the padding, so the text is cut before it and
  an app's padding stays its own.
- The info label has no stylesheet of its own: JavaFX uses the nearest user-agent stylesheet up the tree, so with one, a
  notice bar could not colour its text. Its glyph is the text's colour at 55 %, set from code, so CSS still overrides it.
- The pale parts were first at 45 %, below 4.5:1 on a read-only fill; they are at 30 %, also for the units of the fields.

## `LadSparkline`

**The need.** Beside a number, whether it climbs, falls or holds: the last minute of memory, of a reading, of a queue.
A chart is too much: axes, labels, legend and room.

**Not in JavaFX.** `LineChart`, which is a chart, slow with many points and large however it is styled.

**The design.** A region with a polyline and a dot for the last value, over a list the app keeps (a monitor's history),
drawn oldest first across the width; the range is the values' own, or a fixed `min` and `max` so a small change reads
as small. In the accent, as a theme sets it. A screen reader hears the last, the lowest and the highest values.

**Decided.** The app's list, not the sparkline's: the history belongs to whatever measures it, and several views can
share it. No area under the line and no axes: when it needs them it is a plot, which is for `ladrillo-plot`.
