# A value against its range: the meter

Built: `LadMeter` and `Zone`, in `co.vimagox.ladrillo.display`.

## The need

A value that matters by where it falls: a disk filling up, a queue growing, a level between a low and a high mark. The
number alone makes the person do the sum; a bar with zones answers at a glance.

## Is it missing from JavaFX?

`ProgressBar` is a fraction from 0 to 1 in one colour: no zones, no value past the range, and no "no value" other than
indeterminate, which means "working". Gauge libraries exist, large and not on every JavaFX version Ladrillo supports.

## The design

- `value` (`NaN` for none), `minimum`, `maximum`, and `zones`, a list of `Zone(from, to, kind)` with kinds `GOOD`,
  `WARNING`, `CRITICAL`, `NEUTRAL`. `Zone.fromMarks(min, max, criticalLow, warningLow, warningHigh, criticalHigh)` makes
  them from up to four marks; a mark not set or outside the range leaves its zone out.
- `kind`: the zone the value is in, also a pseudo-class (`:good`, `:warning`, `:critical`), with `:no-value` and
  `:off-scale`, so a read-out beside it can follow.
- A tick where the value is, sliding through `Motion`. Past the range, the tick stays at the end and an arrow points
  beyond: "far too high" does not look like "just at the top". No value: no tick, not a zero.
- No click and no focus. A screen reader reads "Disk: 82.5, near the limit, range 0 to 128", in `Words`.
- The number and the unit are a `LadReadout`'s; a screen lays the two out.

## Consistency with the rest

Zone colours `-lad-meter-good`, `-lad-meter-warning`, `-lad-meter-critical`: a green, and lighter shades of the fields'
amber and red, so the tick, in the text's colour, stands out on each.
