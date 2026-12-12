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

## `LadMeter`: a value against its range

```java
LadMeter disk = new LadMeter(0, 128, Zone.fromMarks(0, 128, Double.NaN, Double.NaN, 96, 115));
disk.setLabel("Disk");
disk.setValue(used);                              // NaN: no value, no tick
disk.kindProperty().addListener((o, was, zone) -> ...);   // GOOD, WARNING, CRITICAL: for the words beside it
```

Restyle the zones with `-lad-meter-good`, `-lad-meter-warning` and `-lad-meter-critical` on `.lad-meter`. The design is
in [`design/meter.md`](../design/meter.md).
