# Moving between views: the view stack, the side trip, the breadcrumb, the history

Built, in `co.vimagox.ladrillo.nav`: `LadViewStack`, `Takeover`, `LadBreadcrumb`, `NavHistory`.

## `LadViewStack`: one view at a time

**The need.** A guide of steps in one window, or screens that show one of several panes chosen by a key. Apps keep all
views as children with one visible (and hidden views still laid out unless also unmanaged), or replace one slot's content;
both are written again per screen. A move that says where you went is wanted, and with it the rules every hand-written
one gets wrong: a second click on Next during a move, a move asked for while one runs, a view left half faded.

**Not in JavaFX.** `StackPane` stacks but has no "one on show" and no transitions; `Pagination` brings its own buttons.

**The design.** `show(view, FORWARD | BACKWARD | NONE)`, with `LIFT` (rises into place; back falls, a little quicker) or
`SLIDE` (from the side, mirrored right to left). A view that implements `LadViewStack.View` names its moving parts; the
rest stays still while the new view fades in over the old one, which stays drawn until the move ends, so a shared header
does not flicker. Input is blocked during a move; a new `show` finishes the running move first; nothing moves outside a
showing window or with motion off; showing the view on show does nothing. After a move, the old view is removed and every
node touched is back at full opacity and no offset. The focus goes to the new view's `initialFocus` or first focusable
node, and on the way back to where it was when the view was left. `keyed(views, order)` builds views on first use, keeps
them, and moves forward or back by their order. Pseudo-class `:moving`.

**Decided.** Old views are dropped (the app keeps what it wants back); blocking input is not optional.

## `Takeover`: a side trip

**The need.** A form field whose value is picked in a view that needs much more room than a pop-up: the picker takes the
body's place for a moment and gives it back, with what was typed in the form still there, the focus where it was, Enter
pressing the picker's own default button, and Escape going back. Trips may nest.

**Not in JavaFX.** `Dialog` and `Popup` open a window or a floating layer; nothing takes a pane's place and restores it.

**The design.** A small model over a `LadViewStack`, not a new pane: `open(view, onUse)` slides the view in and returns a
`Trip`, whose `use(value)` goes back and hands the value to `onUse`, and `close()` (or Escape) goes back changing nothing.
A trip that is over ignores both. `depth` tells a host when to show its own Back button. As the view replaced is out of
the scene during the trip, the picker's default button is the one Enter presses, with no code. Pseudo-class
`:taken-over` on the stack.

**Left out.** A card that grows to the picker's height in the same motion; the host's header showing the trip's title.

## `LadBreadcrumb`: where a page is

**The need.** A page header's path and a picker's path, written separately in one app with different looks, neither
reachable by keyboard. A long path must lose its start, not the current step.

**Not in JavaFX.** No breadcrumb. ControlsFX's `BreadCrumbBar` is a dependency built on `TreeItem`s.

**The design.** `LadBreadcrumb<T>`: a `path` list, a `label` function, `onStep`, and which steps are links
(`ALL_BUT_LAST` by default, `ALL`, `LAST_ONLY`, `NONE`). Parents are faint (`-lad-breadcrumb-faint`, readable at 4.5:1
on light and dark themes), the current step bold. Clickable steps are `Hyperlink`s: Tab reaches them, Enter or Space
presses, Left and Right move between them. When the path does not fit, the first steps give way to an ellipsis that
lists them in a menu; the current step is cut only when it alone does not fit. The whole path is the tooltip and is
copied with Ctrl/Cmd+C. A `leading` node (a coloured mark) sits before the first step, centred, and stays when the path
changes. Separators are drawn chevrons, so copying gives the text with `›` between steps.

## `NavHistory`: back, forward, recent and pinned

**The need.** Back and forward as a browser has, recent places, pinned places kept between runs, and places that go
away: each screen with many pages writes them a little differently.

**Not in JavaFX.** Only `WebView`'s `WebHistory`, for web pages.

**The design.** A model with no UI. `go` adds a step and drops the steps forward; `replace` changes the place without a
step; `back` and `forward` return the place or `null`, and `canGoBack`/`canGoForward` are for buttons to bind. Places are
the same when their keys are equal. `recent` (latest first, each once, `recentLimit` 10) and `pinned` (in the person's
order: `pin`, `unpin`, `movePin`). `remove` and `retain` take gone places out of every list. `snapshot` and `restore`
keep recent and pinned as text, skipping texts that no longer resolve; back and forward are not kept.

**Decided.** Going back counts as seeing a place, so it moves to the top of recent. A pinned place may also be recent.
