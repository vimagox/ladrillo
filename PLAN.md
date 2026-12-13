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
- **Words**: every word a component writes itself comes from `Words`, in English and Spanish, with an app's words first
  (`design/words.md`); an English app writes nothing.
- **Default look**: Modena's colours (`-fx-accent`, `-fx-base`, `-fx-background`), so a component fits any app; the Ladrillo
  palette (`-ladrillo-*`) is an optional theme that the site and the demos turn on.
- The points of "The shape of the library", below.
- **The direction**: `design/direction.md`: why Ladrillo exists, its three layers (fields; plain or submitted values;
  forms from a schema in `ladrillo-form`), what a field treats as first class, hooks rather than a language, no FXML.

## The shape of the library (decided)

1. **No runtime dependencies but JavaFX.** Icon libraries such as Ikonli have no version that works on both JavaFX 8 and
   OpenJFX 11+, so an app would have to pick the right one. Ladrillo draws the dozen glyphs it needs (magnifier, clear,
   chevron, check, pencil, pin, close) as `SVGPath`s. No JavaFX internals: the few calls that moved between 8 and 9 go
   through one class.
2. **Names with the `Lad` prefix**, as Swing's `J`: `LadTextField`, `LadSearchField`, `LadSegmentedControl`. A field extends
   its JavaFX control and never breaks what the parent promises. Packages by kind (`co.vimagox.ladrillo.field`, `.submit`, `.search`,
   `.pane`, `.overlay`, `.nav`, `.tree`, `.window`, `.diagnostics`). The needs below keep their short names; each gets the prefix.
3. **Styled with CSS only, themable.** Each component brings its stylesheet (`getUserAgentStylesheet()`), with style classes
   and pseudo-classes documented. Colours are looked up from Modena's `-fx-accent`, `-fx-base` and `-fx-background`, so a
   component fits any app; the Ladrillo palette (`-ladrillo-*`) is an optional theme the site and the demos use.
4. **Accessible by default**: keyboard use for everything, a visible keyboard focus (`:key-focus`), accessible roles and text.
5. **Built in Abanico first.** A `ladrillo-workbench` module (the Abanico Gradle plugin, through `includeBuild("../abanico")`
   until Abanico is on Maven Central; CI checks out vimagox/abanico beside it). The component itself is written in `ladrillo`, in
   its final package (Ladrillo is already the library, so there is nothing to promote); the workbench holds its variants and
   checks. A component is released only when every variant passes and a person has tried it there and accepted its look.
7. **The look is checked from styles, not pictures.** Approved pictures prove a look is unchanged, not that it is right,
   and they differ from one machine to the next. Instead, a style test per component, in the workbench with Abanico's `ResolvedLook`,
   reads back what JavaFX resolved for each state (border, fill, cursor; the palette; an app's override) and runs on every JavaFX version in CI. A person looks
   at the real thing: in the workbench while building, and before each release on each JavaFX version
   (`./gradlew :ladrillo-workbench:run -Pladrillo.java=8|17|21|25`). A component that is drawn rather than styled
   (`ladrillo-plot`) reads its colours from styled parts, and its tests check the drawing by its pixels (a series in its
   colour, a peak kept), not against approved pictures.
6. **Fresh implementations.** Ladrillo starts from the needs below, not from existing code: each component is designed and
   written new, with a small public API, no application words, no singletons, and tests.

## Which components

What counts as generic and worth it:
- **Generic**: nothing in it is about one application; its words are UI words.
- **Missing from JavaFX**: it does something the built-in controls don't, or fixes one that is hard to get right
  (a tree that filters, a tooltip that shows in time).
- **Small**: a few properties, one job, composes with the others.
- **Earns its keep**: most JavaFX apps would want it.

The needs, by the release they would go into:

**0.1, fields, feedback and overlays**
- The fields, each a `LadField` (one contract, the same two hooks for a submission; `design/direction.md`):
  - `LadTextField`: text that stands for a value of any type, through a converter (built; a number with its unit is
    `LadTextField.forDecimal`, so there is no `NumberField`; the unit is shown inside the box, in the text or beside
    it: `design/unit.md`).
  - `LadCheckBox`: one of two values of any type (built; `design/check-box.md`).
  - `LadComboBox`: one of many items (built; `design/combo-box.md`), on `ComboBox` rather than `ChoiceBox`, which has no
    cells, no prompt text and weaker accessibility. A value no longer among the items is invalid, not changed.
  - `LadSegmentedControl`: one of a few words, and one is always chosen (built; `design/segmented-control.md`). A
    row of Modena's toggle buttons, as JavaFX has no segmented control.
  - `LadSpinner`: a value stepped or typed, with a choice of what happens to a value between steps (built;
    `design/spinner.md`).
- **Search** (a category of its own, package `.search`; `design/search.md`; the whole category built):
  - `TextMatch`: what a match is, shared by every search on a screen: every word in any order, case aside, and
    optionally spaces, underscores and hyphens aside.
  - `LadSearchField`: a `LadTextField` that reads as search, with a clear button, Escape to clear and a focus key for its
    part of the window; `SearchResults`, attached to it, lists matches under it, previewed by the keys and taken with Enter.
  - `TreeFilter`: filters a `TreeView` by text, keeping the ancestors of every match and opening them, and gives the tree
    back as it was.
  - `SearchHighlight`: marks the matches on a page, scrolls to the current one and opens the section around it.
- `LadButton` and `LadToggleButton`: a button tied to the work it starts (busy without fading, never twice, always back),
  kinds, attention, icon-only with a name, widths that hold still; a toggle with two texts (built; `design/buttons.md`).
- `LadPasswordField`: a password with the checks of any field, a button that shows it while in use, a Caps Lock
  warning, and `forget()` (built; `design/password-field.md`).
- `LadInlineEdit`: text edited in place, with a pencil on hover; Enter keeps the edit, Escape drops it (built;
  `design/inline-edit.md`).
- **Display** (package `.display`; `design/display.md`; built): `LadReadout`, a value shown as a read-only field, with
  its unit and how fresh it is; `LadSteadyDigits`, a number whose digits don't move as it changes; `LadInfoLabel`, one
  line that never wraps, with the whole text in a tooltip when it is cut; `LadSparkline`, a small line of recent values.
- `LadLabel` and `LabelColumn`: a field's label with a qualifier, a reference and help, following its field, and labels
  lined up across boxes (built; `design/label.md`).
- `LadBusyOverlay`: a veil and a spinner over a node while something runs (built; `design/overlays.md`).
- `LadConfirmOverlay`: a confirmation inside the window (a scrim and a card), not a new window (built).
- `Motion`, the one switch for motion, came early with the overlays.
- `LadNoticeBar`: a slim message at the top of a pane, with actions and a close button (built; `design/feedback.md`).
- `LadOperationStatus`: one line: a spinner while working, a check that fades when done, an alert that stays (built).
- `KeyFocus`: the `:key-focus` pseudo-class, a focus ring only when the focus came from the keyboard (built;
  `design/key-focus.md`).
- `Tooltips`: tooltips that show in time and stay long enough to read, on Java 8 too (built; `design/tooltips.md`).

**0.2, layout and motion**
- `LadCardGrid` and `LadCard`: cards in as many columns as the width allows (built; `design/layout.md`).
- `LadSidebar`: a side panel that slides open and shut (built; `design/layout.md`).
- `LadViewStack`, `Takeover`, `LadBreadcrumb` (built; `design/navigation.md`): one view at a time with a short move, a
  side trip that gives a value back, and where am I, with each step clickable.
- `ScrollFades`: content fading under a fixed header; quiet scroll bars (built; `design/layout.md`).
- `Motion`'s shared timing and moves: reveal, hide, turn, size and pulse (built; `design/motion.md`).
- `LadCoachMark` and `LadHint`: a callout with an arrow pointing at what to do next, and an in-page hint (built;
  `design/guidance.md`).

**0.3, trees and pickers**
- `LadColumnBrowser`, `LadTreePicker` and `TreeFeel` (built; `design/trees.md`): a leaf picked one column at a time, a
  field that finds a leaf by search with recent picks, and how a tree is clicked and walked.
- `NavHistory`: back, forward, recent and pinned places, as a model with no UI (built; `design/navigation.md`).

**0.4, windows and diagnostics**
- `WindowGeometry`: a window opens where it was, on a screen that still exists (built; `design/windows.md`).
- `LadWindowFrame`: rounded corners, a border and a shadow for an undecorated stage (built).
- `LadPulseMonitor`, `LadHeapMonitor` over `PulseWatch`: small indicators that the UI thread is keeping up, and of
  memory (built).
- `LadStatusPill`: a status bar entry, which the monitors are (built).
- `LadSplash`: the window an app shows while it starts, with its steps, progress and a failure that says why (built;
  `design/windows.md`).
- `SceneCensus` and `DiagnosticReport`: windows and their nodes, and what a bug report needs about where the app ran;
  the monitors count the collections and keep a history for a `LadSparkline` (built).
- `Fonts`, `TextZoom` and `LadFontPicker`: an app's own fonts loaded and checked, larger text for a whole window, and a
  font family picked by its look (built; `design/text.md`).

**A module of its own: `ladrillo-plot`**: a canvas plot with series, axes, zoom and pan, much faster than the
built-in charts for many samples; samples fixed or appended from any thread, a logarithmic axis and one at the right,
engineering prefixes, ranges shared by plots, hover, measurement lines and markers (first version built;
`design/plot.md`, which lists what comes later).

**Built early**: `Fit` (widths from texts; `design/fit.md`).

**Maybe**: `ActionCard` (an in-page decision). A choice shown as a picture and a split toggle button are
`LadSegmentedControl`'s tiles and menu segment (built; `design/segmented-control.md`).

**Not for Ladrillo**: anything about one application, wrappers that only set defaults, non-UI utilities, and test
helpers (Abanico has its own). Installers: building them (`jpackage`, signing, notarizing) happens at build time, and
belongs in a Gradle plugin or an app template beside Abanico's, not in a library of components. What an installed app
needs at run time may come to Ladrillo: the folder for its data on each system, one running copy that brings the first
to the front, a notice of a newer version. Profiling (heap dumps, allocation) is for Java Flight Recorder, Mission
Control and VisualVM.

## Phases

1. **Skeleton** (done 2026-12-11, but CI and the site, which wait for the first push): the repo, the Gradle build on Java 8/17/21/25, CI, the brand files from the brand book, `README.md`,
   `AGENTS.md`, the workbench module wired to Abanico, and an empty site at vimagox.co/ladrillo (a second deploy key on
   vimagox.co, for this repository's CI).
2. **0.1**: the first components, each written in `ladrillo` with its variants and checks in the workbench.
   `LadTextField` (with `Submission`), `LadCheckBox`, `LadComboBox`, `LadSegmentedControl` and `LadSpinner` are in `ladrillo`, with
   their style tests in the workbench; their looks wait for a person.
3. **The site**: landing page, a page per component (its variants as pictures, its API, its style classes), and the catalog.
4. **Maven Central**: needs the `co.vimagox` namespace verified (a DNS TXT record on vimagox.co, which is on Cloudflare),
   a signing key, and Abanico published first or at the same time. With it, the jars carry their sources (`withSourcesJar()`,
   for Abanico's Source tab), and the variants are published as `ladrillo-variants`, from a module of their own, so another
   app's workbench shows Ladrillo's components in a group of their own (each variant set already names its `library()`).
5. **0.2 to 0.4**, and the first `ladrillo-plot`.

## Questions

- The direction (`design/direction.md`): agreed as written?
- The first schema: what a field description must hold, gathered from a real app (`design/briefs/metadata-needs.md`,
  the result in `design/metadata-needs.md`).
- The first field: `LadTextField`, plain and submitted (`design/submitting-field.md`). An answer that comes while the
  person is typing: keep the typing (proposed) or overwrite it?
- Is 0.1 the right first set, given the fields and the form?
