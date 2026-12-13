# Motion: one switch, shared timing, a few moves

Built: `Motion`, in `co.vimagox.ladrillo`.

## The need

Every animated component writes the same rules by hand, and each forgets one: ask whether motion is wanted; do not
animate a node that is not in a showing window; stop the running animation before starting another on the same node;
put back what was touched at the end, so a node shown again later is not left half faded. Durations and curves are
written again as numbers in each place, a little different each time.

## Is it missing from JavaFX?

JavaFX has the transitions and `Interpolator.SPLINE`, but no shared timing, no switch, and no rule for a second animation
on the same node. A system "reduce motion" preference is not readable on JavaFX 8.

## The design

- **The switch**: `Motion.enabledProperty()`, on unless the system property `ladrillo.reduceMotion` is `true` (a launcher
  that reads the system's preference passes it on). An app may set or bind it at any time. With motion off, a move ends
  at once in its end state; timing that is not motion (a delay before a spinner, a time-out) is not touched.
- **Tokens**: `SHORT` (150 ms), `MEDIUM` (250 ms), `LONG` (700 ms); `EASE_OUT` for what arrives, `PANEL` for what opens
  and shuts; `NEAR` (8 px) and `FAR` (32 px). Components use these, not numbers of their own.
- **The rules, written once**: `Motion.play(node, kind, animation)` stops the node's running move of that kind first
  (so the new one starts where the old one stood) and, when the node cannot animate (`canAnimate`), jumps to the end and
  runs the end handler at once.
- **Moves**: `reveal` (a fade in with a small lift), `hide` (a fade out with no input, then the caller's action),
  `turn` (to an angle, never by one, so quick calls cannot over-turn), `size` (a region opened or shut through its
  minimum, preferred and maximum size together and a clip, so its parent gives it the room each frame and its content is
  uncovered, not squeezed) and `pulse` (opacity between full and a third until stopped; it stops when the node leaves
  its window and goes on when it is shown again; with motion off it does not pulse).

## Decided while building

- One switch, not a scene property: one global value an app binds to its own setting is what every app seen did.
- With motion off, there is no short cross-fade in place of a move: the switch means none.
- Not built from the notes: a press (a control that sinks when pressed), a glide, a dimming of the rest, a sweep. Each
  waits for a component that uses it.
