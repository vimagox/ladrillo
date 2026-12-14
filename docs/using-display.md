# Using the display components

Values shown, not typed: a read-out beside the fields, digits that hold still, a line of description that never wraps.
The design is in [`design/display.md`](../design/display.md).

## `LadReadout`: a value with its unit and its freshness

```java
LadReadout<Double> load = LadReadout.forDecimal("0.00", "kg");
load.setLabel("Load");                          // what a screen reader says first
load.setWidestText("-000.00");                  // the widest value it will show: its width, kept
load.setStaleAfter(Duration.seconds(2));        // out of date when no value has come for 2 s

load.setFreshness(LadReadout.Freshness.READING);
load.setValue(12.5);                            // fresh again
load.setFreshness(LadReadout.Freshness.FAILED); // the last value stays, with the error border
```

It looks like a read-only `LadTextField`, at its height and on its baseline, so it sits in a column of fields. Any type and
format: `new LadReadout<>(v -> v.getName())`. Ctrl/Cmd+C or the context menu copies the text as shown.

| Freshness | Pseudo-class | Looks |
|---|---|---|
| `UNKNOWN` | `:unknown` | empty, paler |
| `READING` | `:reading` | tinted as a field waiting for an answer |
| `FRESH` | none | as a read-only field |
| `STALE` | `:stale` | paler |
| `FAILED` | `:failed` | the error border |

Restyle with the fields' colours (`-lad-pending`, `-lad-invalid`) or with rules of your own:

```css
.lad-readout:stale > .steady-digits { -fx-text-fill: #8a3b12; }
```

## `LadSteadyDigits`: a number that does not jump

```java
LadSteadyDigits speed = new LadSteadyDigits();
speed.setWidestText("-00.00");
speed.setText(String.format("%.2f", value));
```

Each digit takes the same width and a sign keeps its room, in the screen's own font. Style it with `-fx-font` and
`-fx-text-fill` on `.steady-digits`.

## `LadInfoLabel`: one line, the rest on hover

```java
LadInfoLabel where = new LadInfoLabel("Where the copies are kept, one folder per day");
LadInfoLabel copies = new LadInfoLabel("Copies");
copies.setDetails("Copies are made every night and kept for thirty days.");
```

When the text is cut, or there are details, an info glyph shows at the right and the tooltip has the whole. It never
widens its column and is one line tall even when empty. `.lad-info-label > .info-glyph` styles the glyph.

## `LadSparkline`: the last values, at a glance

```java
ObservableList<Number> load = FXCollections.observableArrayList();   // the app adds, and drops the oldest
LadSparkline line = new LadSparkline(load);
line.setMin(0);                                                       // a fixed range; NaN for the values' own
```

`.lad-sparkline > .line` is the stroke, `.end` the last value's dot; both are `-fx-accent` by default.

## The look

Each takes Modena's colours unless a stylesheet says otherwise.

### `LadReadout`

It also has the style classes `text-input` and `text-field`, so Modena draws it as a read-only text field, on the
background. Its pseudo-classes and their looks are in the table above.

| Style class | What it is |
|---|---|
| `lad-readout` | the read-out |
| `.steady-digits` | the value, in the field's text colour; paler while `:unknown` or `:stale` |
| `.unit` | the unit, a `Text` after the value, paler |

The colours are the fields', set with a rule on `.lad-readout`:

```css
.lad-readout {
    -lad-pending: #CDEAF5;   /* the fill while :reading */
    -lad-invalid: #C62828;   /* the border while :failed */
}
```

### `LadSteadyDigits`

Style class `steady-digits`: a label's text colour (`-fx-text-background-color`), so it reads on a light or a dark
background. `-fx-text-fill` and `-fx-font` change it.

### `LadInfoLabel`

Style class `lad-info-label` (and Modena's `label`). It has no stylesheet of its own, so the pane it sits in styles it.

| Style class | What it is |
|---|---|
| `.info-glyph` | the glyph at the right: the text's colour, paler, full on hover; a rule of yours wins |

| Pseudo-class | When | Look |
|---|---|---|
| `:cut` | the text does not fit and ends in an ellipsis | none of its own |
| `:empty` | there is no text | none of its own |

### `LadSparkline`

| Style class | What it is |
|---|---|
| `lad-sparkline` | the sparkline |
| `.line` | the line: `-fx-accent`, 1.25 wide |
| `.end` | the dot on the last value: `-fx-accent` |
