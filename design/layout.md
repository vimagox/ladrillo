# Layout: scroll fades, the card grid, the side panel

Built, in `co.vimagox.ladrillo.pane`: `ScrollFades`, `LadCardGrid` and `LadCard`, `LadSidebar` and `LadSidebarToggle`;
and `StateStore`, in `co.vimagox.ladrillo`, for what a component remembers between runs.

## `ScrollFades`: an edge that shows there is more, and quiet scroll bars

**The need.** The same scroll pane set up again and again (fit to width, no horizontal bar), and slim scroll bars written
three times in one app's stylesheet, each a little different. A hard line where content meets a fixed header, even when
nothing is hidden.

**Not in JavaFX.** `ScrollPane` has the policies; nothing draws an edge fade, and Modena's bars are full width with arrows.

**The design.** `new ScrollFades(scrollPane)` goes where the scroll pane would: two gradient regions over the viewport,
from `-lad-fade-color` (the background) to transparent, shown only where there is content beyond that edge, taking no
clicks; `:more-above` and `:more-below` on the scroll pane. `ScrollFades.fit(pane)` is the common set-up.
`ScrollFades.quiet(control)` puts slim bars on any scroll pane, list, tree or table (a transparent track, no arrows, a
thin thumb that darkens on hover and press) by adding a style class and the stylesheet to that control only;
`QUIET_STYLESHEET` does it for a whole scene.

**Decided.** A wrapper, not a helper that reaches into the scroll pane's skin: the fades need a place in the scene, and the
skin's children are not public. Fades top and bottom only; sideways fades wait for a need.

## `LadCardGrid` and `LadCard`

**The need.** A row of cards that never wraps and cuts the last ones off in a narrow window; cards without a subtitle
that break the line across the row; a chosen card that cannot be reached by keyboard.

**Not in JavaFX.** `FlowPane` wraps but keeps each child's width; `TilePane` makes every tile the size of the largest and
does not stretch; `GridPane` needs its columns redone on every resize; nothing chooses one card out of many.

**The design.** `LadCardGrid`, a region: as many columns as fit at `minColumnWidth`, each the same width, stretched to
the row; `maxColumns`, `hgap`, `vgap`; each row as tall as its tallest card, or all as the tallest (`uniformRows`); its
height follows its width. `selectionMode` (`NONE`, `SINGLE`, `MULTIPLE`): a click or Space chooses, the arrows move by row
and column, Home and End go to the ends; the cards become focusable, with `:selected` and `:selectable`; any node can be
a card. `LadCard`: title, subtitle, body and footer; with `keepSlots` an empty subtitle keeps a line's room and the body
takes the row's height, so bodies and footers line up. Its colours are `-lad-card-background` and `-lad-card-edge`; a
chosen card's edge is the accent.

**Left out.** Virtualising thousands of cards; sorting, filtering, drag to reorder.

## `LadSidebar` and `LadSidebarToggle`

**The need.** A list or a group of settings at one side, hidden to give the main content the room, on several screens:
it pushes rather than covers, its content does not rewrap as it moves, it can be dragged wider, it is remembered between
runs, and its toggle stays reachable when it is shut.

**Not in JavaFX.** `SplitPane` gives a divider but no open and shut. ControlsFX's `HiddenSidesPane` covers the content.

**The design.** `LadSidebar`, in a `BorderPane` side or at the end of an `HBox`: `open` is the one source of truth;
`openWidth`, `side`, `resizable` (a handle on the inner edge, between `minOpenWidth` and `maxOpenWidth`),
`closeOnEscape`. The width moves through `Motion` (`MEDIUM`, `PANEL`); the content keeps its open width against the
outer edge and is cut by the inner one. Shut, the content is hidden, so Tab cannot reach it, and a focus inside moves
out. `setOpenImmediately` and `remember(store, key)` put a state back without motion; `installShortcut(scene, keys)`.
`LadSidebarToggle` is a `ToggleButton` bound both ways to `open`, saying what a press will do ("Hide the panel"), its
glyph mirrored for a panel on the right.

**Left out.** A shut state with a strip of icons; opening on hover; floating or docking.

## `StateStore`

A key and a text, read and written by a component; `StateStore.preferences(node)` (flushed on every write) and
`StateStore.inMemory()`. A store that cannot be read or written is ignored: the component starts from its defaults.
