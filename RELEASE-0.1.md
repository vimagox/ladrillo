# 0.1: what goes out, and whose look is accepted

Every component Ladrillo has goes out in 0.1: the fields, feedback and overlays planned for it (`PLAN.md`), and the
layout, navigation, trees, windows, diagnostics, text and the plot built since, as the jar holds them all. Each is to be
tried in the workbench
(`./gradlew :ladrillo-workbench:run`, with `-Pladrillo.java=17|21|25` for OpenJFX) and its look accepted by a person: in
light and dark, with the keyboard alone, and with larger text. Agents never tick a box here.

**All accepted by the maintainer on 2026-12-13, at once.**

**Where** is the component's place in the workbench's tree; **Variants** how many it has; **Style test** the test in
`ladrillo-workbench` that checks its resolved look (`AGENTS.md`); *no look* is a component that draws nothing of its
own.

## Fields

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadTextField` | Controls › Fields | 8 | `LadTextFieldStyleTest` | idle, edited, invalid with its message, submitting, read-only, disabled; the unit inside, in the text and beside |
| [x] | `LadCheckBox` | Controls › Fields | 5 | `LadCheckBoxStyleTest` | on, off, no value yet, beside Modena's; any two values; submitted; the Ladrillo palette |
| [x] | `LadComboBox` | Controls › Fields | 5 | `LadComboBoxStyleTest` | a value, the prompt, a value no longer in the list (invalid), beside Modena's |
| [x] | `LadSegmentedControl` | Controls › Fields | 7 | `LadSegmentedControlStyleTest` | the chosen segment, focus, the menu segment, tiles with pictures |
| [x] | `LadSpinner` | Controls › Fields | 8 | `LadSpinnerStyleTest` | arrows stacked and side by side, a value between steps, beside Modena's |
| [x] | `LadPasswordField` | Controls › Fields | 1 | `LadPasswordFieldStyleTest` | hidden and shown, the Caps Lock warning |
| [x] | `LadInlineEdit` | Controls › Fields | 2 | `LadInlineEditStyleTest` | shown, the pencil on hover, editing |

## Search

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadSearchField` | Navigation › Search | 3 | `LadSearchFieldStyleTest` | the glyph, the clear button, focus |
| [x] | `SearchResults` | Navigation › Search | 4 | `SearchResultsStyleTest` | the list under the field, the previewed row, the match marked |
| [x] | `TreeFilter` | Navigation › Trees | 3 | Modena's tree | the tree filtered and opened, and given back as it was |
| [x] | `SearchHighlight` | Navigation › Search | 1 | `SearchHighlightStyleTest` | the marks, the current one, the section opened around it |
| [x] | `TextMatch` | Navigation › Search | 1 | no look | what matches (every word, any order, case aside) |

## Buttons and labels

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadButton` | Controls › Buttons | 3 | `ButtonStyleTest` | the kinds, busy without fading, attention, icon-only, widths that hold still |
| [x] | `LadToggleButton` | Controls › Buttons | 1 | `LadToggleButtonStyleTest` | on and off, with its two texts |
| [x] | `LadLabel`, `LabelColumn` | Controls › Labels | 3 | `LadLabelStyleTest`, `LabelColumnStyleTest` | the qualifier, the reference, the help; labels lined up across boxes |
| [x] | `Fit` | Controls › Labels | 1 | no look | widths that do not move when the text changes |

## Display

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadReadout` | Display › Values | 2 | `DisplayStyleTest` | beside a field: the same height and baseline; how fresh it is |
| [x] | `LadSteadyDigits` | Display › Values | 1 | `LadSteadyDigitsStyleTest` | digits that hold still as the number changes |
| [x] | `LadInfoLabel` | Display › Values | 1 | `DisplayStyleTest` | one line, cut, with the whole text in a tooltip |
| [x] | `LadSparkline` | Display › Values | 2 | `TextStyleTest` | the line, light and dark |

## Feedback and overlays

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadNoticeBar` | Feedback › Notices | 2 | `PaneStyleTest` | each kind, its actions, closing |
| [x] | `LadOperationStatus` | Feedback › Notices | 2 | `PaneStyleTest` | working, done (the check fades), failed (the alert stays) |
| [x] | `LadBusyOverlay` | Feedback › Overlays | 2 | `OverlayStyleTest` | the veil and the spinner, and the content after |
| [x] | `LadConfirmOverlay` | Feedback › Overlays | 2 | `OverlayStyleTest` | the scrim, the card, the buttons; a narrow pane |

## App-wide

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `KeyFocus` | App-wide › Keys and focus | 1 | `KeyFocusStyleTest` | the ring with the keyboard, none with the mouse |
| [x] | `Tooltips` | Feedback › Guidance | 2 | Modena's tooltip | shown in time and long enough to read, on Java 8 too |
| [x] | `Motion` | App-wide › Motion | 1 | no look | the switch: every move off at once |

## Also in the jar: layout, navigation, trees, windows, diagnostics and text

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadCardGrid`, `LadCard` | Layout › Panes | 1 | `LayoutStyleTest` | cards in as many columns as fit, lined up with or without a subtitle; chosen |
| [x] | `LadSidebar` | Layout › Panes | 1 | `LayoutStyleTest` | opening and shutting, pushing the content |
| [x] | `ScrollFades` | Layout › Panes | 2 | `LayoutStyleTest` | the fade under a fixed header, quiet scroll bars |
| [x] | `LadSplash` | Layout › Windows | 3 | `LadSplashStyleTest` | the steps, progress, a failure that says why |
| [x] | `LadWindowFrame` | Layout › Windows | 1 | `WindowStyleTest` | the rounded corners, border and shadow |
| [x] | `WindowGeometry` | Layout › Windows | 1 | no look | the window opening where it was |
| [x] | `LadViewStack`, `Takeover` | Navigation › Pages | 2 | no look (`Motion`'s moves) | one view at a time, a side trip that gives a value back |
| [x] | `LadBreadcrumb` | Navigation › Pages | 1 | `LadBreadcrumbStyleTest` | each step clickable, the last one where you are |
| [x] | `NavHistory` | Navigation › Pages | 1 | no look | back, forward, recent and pinned |
| [x] | `LadColumnBrowser` | Navigation › Trees | 1 | `TreeStyleTest` | a leaf picked one column at a time |
| [x] | `LadTreePicker` | Navigation › Trees | 1 | `TreeStyleTest` | a leaf found by search, recent picks |
| [x] | `TreeFeel` | Navigation › Trees | 1 | `TreeStyleTest` | how a tree is clicked and walked |
| [x] | `LadCoachMark` | Feedback › Guidance | 1 | `LadCoachMarkStyleTest` | the callout and its arrow |
| [x] | `LadHint` | Feedback › Guidance | 1 | `LadHintStyleTest` | smaller and fainter than the text around it, larger with it |
| [x] | `LadStatusPill` | Display › Values | 1 | `WindowStyleTest` | a status bar entry, each tone |
| [x] | `LadPulseMonitor`, `LadHeapMonitor` | App-wide › Diagnostics | 1 | as `LadStatusPill` | keeping up, falling behind; memory |
| [x] | `DiagnosticReport`, `SceneCensus` | App-wide › Diagnostics | 1 | no look | what a bug report needs |
| [x] | `TextZoom`, `Fonts` | App-wide › Text | 1 | `TextStyleTest` | larger text for a whole window |
| [x] | `LadFontPicker` | Controls › Fields | 2 | `TextStyleTest` | each family shown in its own look |
| [x] | `Motion`'s moves | App-wide › Motion | (above) | no look | reveal, hide, turn, size and pulse |

## The plot (`ladrillo-plot`)

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [x] | `LadPlot` | Display › Plots | 8 | `LadPlotStyleTest` | many samples, live, shared ranges, hover and measurement lines, limits, light and dark |

0.1's plan: 27 components, 74 variants; with the rest of the jar and the plot, every one of the workbench's 106.

## Before the release, besides the boxes

- `ladrillo`, `ladrillo-plot` and `ladrillo-variants` go out together, at 0.1.0 (`RELEASING.md`).
