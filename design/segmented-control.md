# The fourth field: one of a few words

Written with the first version, to be reviewed with it in the workbench.

## The need

A value that is one of a few short words, all of them worth seeing at once: a mode (Auto, Manual), a range (Low, Mid,
High), a unit, a view. A combo box hides the choice behind a click; a row of segments shows it and takes one click.

## Is it missing from JavaFX?

Yes. JavaFX has toggle buttons and a `ToggleGroup`, and Modena has pill classes (`left-pill`, `center-pill`, `right-pill`)
that draw toggle buttons as one row, but no control that is a value: a `ToggleGroup` lets a click take the chosen button off,
so none is chosen; it has no value of the app's type, no checks and no pending state. `LadSegmentedControl` is that control.

## The design

- `LadSegmentedControl<T> extends Control implements LadField<T>`: there is no JavaFX control to extend. Its skin is a row
  (`HBox`, style class `segments`) of `ToggleButton`s (style class `segment`, and Modena's pill class by place), one per
  item, written by the `converter` (by default `toString()`). `of(value, items...)` and `of(value, converter, items)` make
  one; `items` is a property holding a list, as a combo box's.
- **A click is a commit**: the value becomes the segment's item at once, then `onAction` runs. A segment's `fire()` (the
  mouse, the space bar, a screen reader's press) is the row's to take; a toggle button would take itself off when clicked
  again, a segment stays chosen: one is always chosen.
- **The keys** follow a radio group: the row is one Tab stop, on the chosen segment (or the first, with none); the arrow keys
  move the focus along the row (Left and Right follow the row's orientation), Home and End to the ends; none of them
  chooses, so moving across a submitted row sends nothing. Space chooses. Focus asked of the row goes to that stop.
- **The value stays when the items change**: the segments are made again, and the value's is chosen. A value not among the
  items has none, and is kept and marked invalid ("Not one of the choices"), as in a `LadComboBox`. `null` is no value yet.
- **Pending**: the clicked segment is chosen while the handler waits; the row takes no click and no key but Tab. When the
  wait is over it shows the value.
- **The look** is Modena's toggle buttons in a row at rest. Modena draws a segment from looked-up colours (`-fx-outer-border`,
  `-fx-body-color`), and the chosen one's border from `-fx-outer-border` too: `:invalid` gives every segment the error border
  and the others the error tint (the chosen one keeps its chosen body, so it still reads as chosen), `:warning` the warning
  border. Modena draws the chosen segment's body from `-fx-color`, darkened, so `:pending` sets that segment's fills itself:
  the highlight, the border and the pending fill. The wait cursor is the row's. `LadSegmentedControlStyleTest` reads them
  back, from a chosen segment and from one that is not.

- **A menu segment** (`addMenu(word, items)`, `getMenus()`): one common choice beside a family of others, as a split toggle
  button is drawn by hand. It comes after the plain segments and is chosen when the value is one of its items, showing
  that item's word, else its own. A click, Space or Down opens a menu of radio items, the chosen one checked, at least as
  wide as the segment. Its preferred width is that of its widest word, so a choice never resizes it; cramped, it cuts
  with an ellipsis. All segments share one height. The menu has its own style class, `lad-segment-menu`, and its own
  `-fx-color`, so the chosen segment's colours never reach its rows. A screen reader hears its word and "more choices".
- **Tiles** (`segmentGraphic`, `columns`): a choice shown as a picture. A graphic per plain segment, from its item; with
  `columns` above zero the segments are apart, the picture above the word, in a grid whose columns share the width, and
  Up and Down move by a row. The chosen tile has an accent edge and a pale accent fill; a region with style class
  `tile-mark` in a picture is drawn in the accent when its tile is chosen. Ladrillo ships no pictures: a grid of cells is a
  few lines of the app's.

## Open

- Segments are as wide as their words; equal widths may read better for a few short words. To decide in the workbench.
- A tooltip of a segment's own.
- A row lined up with another row's segment widths: a menu segment already keeps its own width still.
- A tree behind a menu segment: the tree picker's job.
