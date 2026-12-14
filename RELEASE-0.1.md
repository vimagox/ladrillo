# 0.1: what goes out, and whose look is accepted

The components of 0.1 (`PLAN.md`: fields, feedback and overlays), each to be tried in the workbench
(`./gradlew :ladrillo-workbench:run`, with `-Pladrillo.java=17|21|25` for OpenJFX) and its look accepted by a person: in
light and dark, with the keyboard alone, and with larger text. Agents never tick a box here.

**Where** is the component's place in the workbench's tree; **Variants** how many it has; **Style test** the test in
`ladrillo-workbench` that checks its resolved look (`AGENTS.md`): *none* is a gap to fill before the release, *no look* a
component that draws nothing of its own.

## Fields

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `LadTextField` | Controls › Fields | 8 | `LadTextFieldStyleTest` | idle, edited, invalid with its message, submitting, read-only, disabled; the unit inside, in the text and beside |
| [ ] | `LadCheckBox` | Controls › Fields | 5 | `LadCheckBoxStyleTest` | on, off, no value yet, beside Modena's; any two values; submitted; the Ladrillo palette |
| [ ] | `LadComboBox` | Controls › Fields | 5 | `LadComboBoxStyleTest` | a value, the prompt, a value no longer in the list (invalid), beside Modena's |
| [ ] | `LadSegmentedControl` | Controls › Fields | 7 | `LadSegmentedControlStyleTest` | the chosen segment, focus, the menu segment, tiles with pictures |
| [ ] | `LadSpinner` | Controls › Fields | 8 | `LadSpinnerStyleTest` | arrows stacked and side by side, a value between steps, beside Modena's |
| [ ] | `LadPasswordField` | Controls › Fields | 1 | `LadPasswordFieldStyleTest` | hidden and shown, the Caps Lock warning |
| [ ] | `LadInlineEdit` | Controls › Fields | 2 | `LadInlineEditStyleTest` | shown, the pencil on hover, editing |

## Search

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `LadSearchField` | Navigation › Search | 3 | `LadSearchFieldStyleTest` | the glyph, the clear button, focus |
| [ ] | `SearchResults` | Navigation › Search | 4 | `SearchResultsStyleTest` | the list under the field, the previewed row, the match marked |
| [ ] | `TreeFilter` | Navigation › Trees | 3 | Modena's tree | the tree filtered and opened, and given back as it was |
| [ ] | `SearchHighlight` | Navigation › Search | 1 | `SearchHighlightStyleTest` | the marks, the current one, the section opened around it |
| [ ] | `TextMatch` | Navigation › Search | 1 | no look | what matches (every word, any order, case aside) |

## Buttons and labels

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `LadButton` | Controls › Buttons | 3 | `ButtonStyleTest` | the kinds, busy without fading, attention, icon-only, widths that hold still |
| [ ] | `LadToggleButton` | Controls › Buttons | 1 | **none** | on and off, with its two texts |
| [ ] | `LadLabel`, `LabelColumn` | Controls › Labels | 3 | `LadLabelStyleTest` (`LabelColumn`: **none**) | the qualifier, the reference, the help; labels lined up across boxes |
| [ ] | `Fit` | Controls › Labels | 1 | no look | widths that do not move when the text changes |

## Display

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `LadReadout` | Display › Values | 2 | `DisplayStyleTest` | beside a field: the same height and baseline; how fresh it is |
| [ ] | `LadSteadyDigits` | Display › Values | 1 | **none** | digits that hold still as the number changes |
| [ ] | `LadInfoLabel` | Display › Values | 1 | `DisplayStyleTest` | one line, cut, with the whole text in a tooltip |
| [ ] | `LadSparkline` | Display › Values | 2 | `TextStyleTest` | the line, light and dark |

## Feedback and overlays

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `LadNoticeBar` | Feedback › Notices | 2 | `PaneStyleTest` | each kind, its actions, closing |
| [ ] | `LadOperationStatus` | Feedback › Notices | 2 | `PaneStyleTest` | working, done (the check fades), failed (the alert stays) |
| [ ] | `LadBusyOverlay` | Feedback › Overlays | 2 | `OverlayStyleTest` | the veil and the spinner, and the content after |
| [ ] | `LadConfirmOverlay` | Feedback › Overlays | 2 | `OverlayStyleTest` | the scrim, the card, the buttons; a narrow pane |

## App-wide

| Accepted | Component | Where | Variants | Style test | Look at |
|---|---|---|---|---|---|
| [ ] | `KeyFocus` | App-wide › Keys and focus | 1 | `KeyFocusStyleTest` | the ring with the keyboard, none with the mouse |
| [ ] | `Tooltips` | Feedback › Guidance | 2 | Modena's tooltip | shown in time and long enough to read, on Java 8 too |
| [ ] | `Motion` | App-wide › Motion | 1 | no look | the switch: every move off at once |

27 components, 74 variants.

## Before the release, besides the boxes

- **Style tests to write**: `LadToggleButton`, `LadSteadyDigits` and `LabelColumn`.
- **What the jar carries.** `ladrillo` is one artifact: 0.1.0 holds every component built, 0.2 to 0.4's too (layout,
  navigation, trees, windows, diagnostics, text), whose looks are not in this list. Either they go out with 0.1 and are
  accepted too, or they wait, out of the jar, for their own release.
- **`ladrillo-plot` and `ladrillo-variants`** are published beside it (`RELEASING.md`): the plot with 0.1 or later, the
  variants with whatever the jar holds.
