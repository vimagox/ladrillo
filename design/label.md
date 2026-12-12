# A field's label

Built: `LadLabel` and `LabelColumn`, in `co.vimagox.ladrillo.field`.

## The need

A field's name is often more than a name:

- a **qualifier**, a few words that are not part of the name: "Copies (each)", "Pages (test mode only)";
- a **reference**, the name of the same thing elsewhere, in a manual or a file: `PRINT_COPIES`;
- **help**, a sentence that explains it, on demand.

And the label belongs to its field. When the field is disabled, hidden, read-only, required or invalid, so is its label,
and a click on the words should reach the field. In a form of several boxes, the labels of every box should be as wide as
the widest, so the fields line up.

## Is it missing from JavaFX?

A `Label` has one text and one style. Parts in other styles mean a `TextFlow` that does not wrap with the label's width, or
several labels in an `HBox` that do not wrap at all. `labelFor` gives the mnemonic, but nothing else follows the field:
each screen binds `disable` and `visible`, and forgets `managed`. A click on a label does nothing. A `GridPane` lines
labels up only inside itself.

## The design

**`LadLabel`** extends `Label`, so it fits wherever a label does, and is a plain label until it has parts.

- `qualifier` (lighter, in brackets by default), `reference` (smaller, monospaced, breaking after `_`, `.` and `/`) and
  `help` (an info glyph, a tooltip, the accessible help; `onHelp` makes the glyph a button). The parts are one `TextFlow`
  drawn by the label and wrapping with its width.
- `follow(field)` (or `LadLabel.forField(field)`): `labelFor`, disabled, visible and managed with the field. A `LadField`'s
  label and help become the label's; a field without a label takes the label's words. A plain control without an
  accessible text takes the label's words as its name. The label mirrors `:read-only`, `:invalid`, `:edited` and
  `:required` (a field with a `"required"` check), and draws an asterisk for required.
- A click on the words focuses the field, and toggles a check box, as on the web (`clickFocusesField`).
- A screen reader reads "Copies, each, PRINT_COPIES".
- `LadLabel.idFrom("Max rate (each)")` is `max-rate-each`: a stable id from words, for tests and agents.

**`LabelColumn`** lines labels up across boxes and grids: every label in it is as wide as the widest, kept so as texts,
fonts and parts change, and wrapping past `maxWidth`. It has no UI of its own.

## Consistency with the rest

- Colours come from the label's own text colour (`-lad-label-text`), so a dark theme takes them; the pale parts read at
  4.5:1. One rule hides the references on a screen: `.lad-label .reference { visibility: hidden; }`.
- No words of its own: its text and help are the app's (or the field's).

## Left out

Marking the letters of a search inside a label: `SearchHighlight` marks the whole label.
