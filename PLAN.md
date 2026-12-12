# Ladrillo: the plan

Ladrillo is an open-source library of generic JavaFX components: a level above the built-in controls, still low-level enough
that you compose them into your own app-specific components. Abanico is where each one is built, shown in all its variants and
checked; Ladrillo is where the finished ones are published.

Brand book: https://claude.ai/artifact/2CHaw9751HBiv78NRQDtz9 (the same Sunset palette, Sora, Inter and JetBrains Mono as Abanico;
the logo is the L of bricks).

## Decided

- Repository `vimagox/ladrillo` (public, MIT), local at `~/git/x/ladrillo`.
- Maven `co.vimagox:ladrillo`, package `co.vimagox.ladrillo`.
- Java 8 bytecode (`--release 8`), tested on Java 8 (JavaFX bundled with the JDK) and on 17, 21 and 25 (OpenJFX), as Abanico is.
  `-Pladrillo.java` picks the JDK.
- Site at vimagox.co/ladrillo, built and published by CI the way vimagox.co/abanico is.

## Proposed (to confirm)

1. **No runtime dependencies but JavaFX.** fx uses Ikonli, which has no version that works on both JavaFX 8 and OpenJFX 11+, so
   an app would have to pick the right one. Ladrillo draws the dozen glyphs it needs (magnifier, clear, chevron, check, pencil,
   pin, close) as `SVGPath`s. No Gson, no JavaFX internals (the few calls that moved between 8 and 9 go through one class, as
   `FxCompat` does in fx).
2. **Names without a prefix**: `SearchField`, `SegmentedControl`, `InlineEdit`, in packages by kind (`co.vimagox.ladrillo.field`,
   `.pane`, `.overlay`, `.tree`, `.motion`, `.window`).
3. **Styled with CSS only, themable.** Each component brings its stylesheet (`getUserAgentStylesheet()`), with style classes
   and pseudo-classes documented. Colours are looked up from Modena's `-fx-accent`, `-fx-base` and `-fx-background`, so a
   component fits any app; the Ladrillo palette (`-ladrillo-*`) is an optional theme the site and the demos use.
4. **Accessible by default**: keyboard use for everything, a visible keyboard focus (`:key-focus`), accessible roles and text.
5. **Built in Abanico first.** A `ladrillo-workbench` module (the Abanico Gradle plugin, through `includeBuild("../abanico")`
   until Abanico is on Maven Central; CI checks out vimagox/abanico beside it). Each component gets its variants, its JUnit
   checks and its approved pictures there, then `abanico promote` moves it into `ladrillo`. A component is in Ladrillo only
   when every variant passes and its pictures are approved.
6. **Rewritten, not copied.** A component from fx is a starting point: Ladrillo's version gets a small public API, no app
   words (project, device, rail, factor), no singletons, and tests.

## Which components

What counts as generic and worth it:
- **Generic**: nothing in it is about one application; its words are UI words.
- **Missing from JavaFX**: it does something the built-in controls don't, or fixes one that is hard to get right
  (a tree that filters, a tooltip that shows in time).
- **Small**: a few properties, one job, composes with the others.
- **Earns its keep**: most JavaFX apps would want it.

Candidates from fx, by the release they would go into (the fx class in brackets):

**0.1, fields, feedback and overlays**
- `SearchField` [FxSearchField, FxSearchText]: a field that reads as search, with a clear button, Escape to clear,
  and matching that ignores case, spaces and underscores.
- `TreeFilter` [FxTreeSearchFilter]: filters a `TreeView` by text, keeping the ancestors of every match and opening them.
- `InlineEdit` [FxInlineEdit]: text edited in place, with a pencil on hover; Enter keeps the edit, Escape drops it.
- `SegmentedControl` [FxSegmentedControl]: one choice among a few words, and one is always chosen.
- `NumberField` [FxUnitField, NumericInput]: a number with its unit inside, strict parsing, committed on Enter or on focus loss.
- `SteadyDigits` [FxDigits]: a number whose digits don't move as it changes (a live reading).
- `InfoLabel` [FxInfoLabel]: one line that never wraps, with the whole text in a tooltip when it is cut.
- `BusyOverlay` [FxBusyOverlay, FxSpinner]: a veil and a spinner over a node while something runs.
- `ConfirmOverlay` [FxConfirmOverlay]: a confirmation inside the window (a scrim and a card), not a new window.
- `NoticeBar` [FxNoticeBar]: a slim message at the top of a pane, with actions and a close button.
- `OperationStatus` [FxOperationStatus]: one line: a spinner while working, a check that fades when done, an alert that stays.
- `KeyFocus` [FxKeyFocus]: the `:key-focus` pseudo-class, a focus ring only when the focus came from the keyboard.
- `Tooltips` [FxTooltip]: tooltips that show in time and stay long enough to read, on Java 8 too.

**0.2, layout and motion**
- `CardGrid` [FxCardGrid, FxFlowPane]: cards in as many columns as the width allows.
- `CollapsibleSidebar` [FxCollapsibleSidebar, FxSidebarToggle]: a side panel that slides open and shut.
- `ViewStack` [FxStepStack]: one view at a time, with a short move-and-fade forward and back.
- `Takeover` [FxTakeover]: a view in place of a pane's content (a picker that needs the room), and back.
- `Breadcrumb` [FxBreadcrumb]: where am I, with each step clickable.
- `ScrollFades` [ScrollEdgeFade, FxScrollBars]: content fading under a fixed header; scroll bars only when needed.
- `Motion` [FxReveal, FxPress, FxMotion]: reveal, press and slide, with one place to turn motion off.
- `CoachMark` [FxCoachCallout, FxCoachHint]: a callout with an arrow pointing at what to do next, and an in-page hint.

**0.3, trees and pickers**
- `ColumnBrowser` [FxColumnTreeSelect]: picks a leaf out of a tree one column at a time (Miller columns).
- `TreePicker` [FxSearchTreeSelectField]: a field whose dialog finds a leaf in a deep tree by search. The largest one in fx
  (about 1,200 lines), so it comes after a review of what to keep.
- `TreeFeel` [FxTreeFeel, FxTreeSlide, FxExpandAllButton]: a chevron that turns, children that slide in, expand and collapse all.
- `NavHistory` [FxNavHistory, FxPinStore]: back, forward, recent and pinned places, as a model with no UI.

**0.4, windows and diagnostics**
- `WindowGeometry` [FxWindowGeometry]: a window opens where it was, on a screen that still exists.
- `FramelessWindow` [FxRoundedWindowFrame]: rounded corners, a border and a shadow for an undecorated stage.
- `PulseMonitor`, `HeapMonitor` [FxThreadHealthMonitor, FxHeapMonitor]: small indicators that the UI thread is keeping up,
  and of memory.

**A module of its own, later: `ladrillo-plot`** [fx's plots]: a canvas plot with traces, axes, zoom and pan, much faster than
the built-in charts for many points. Worth it, but it is a library in itself.

**Maybe, after a look**: `Meter` and `Gauge` [FxMonitorBox, FxGauge] (a value over zones), `ActionCard`, `StatusPill`,
`ChoiceTile`, `SplitToggleButton`, `FitText`.

**Not for Ladrillo**: the help system, the monitor, datasets, submittable fields, load lifecycle and the app's workspace
(they are about one application); the wrappers that only set defaults (`FxButton`, `FxCheckBox`, `FxHBox`, `FxLabel`, `Fx`,
`FxPane`, the radio groups); `core` and `converters` (not UI); the test helpers (Abanico has its own).

## Phases

1. **Skeleton**: the repo, the Gradle build on Java 8/17/21/25, CI, the brand files from the brand book, `README.md`,
   `AGENTS.md`, the workbench module wired to Abanico, and an empty site at vimagox.co/ladrillo (a second deploy key on
   vimagox.co, for this repository's CI).
2. **0.1**: the first components, each through the workbench: variants, checks, approved pictures, then promoted.
3. **The site**: landing page, a page per component (its variants as pictures, its API, its style classes), and the catalog.
4. **Maven Central**: needs the `co.vimagox` namespace verified (a DNS TXT record on vimagox.co, which is on Cloudflare),
   a signing key, and Abanico published first or at the same time.
5. **0.2 to 0.4**, then `ladrillo-plot`.

## Questions

- The default look: Modena colours, with the Ladrillo palette as an option (proposed), or the Ladrillo palette by default?
- Is 0.1 the right first set, and is anything missing from the candidates (something your apps keep rebuilding)?
- Abanico to Maven Central before Ladrillo's phase 4, or both at once?
