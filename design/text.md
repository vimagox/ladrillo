# Text: fonts, text zoom and the font picker

Built: `Fonts` and `TextZoom` in `co.vimagox.ladrillo`; `LadFontPicker` in `co.vimagox.ladrillo.field`.

## `Fonts`

**The need.** An app that brings its own font (its brand's, or one that reads well at small sizes) writes the same
fifty lines, and meets the same surprises:

- `Font.loadFont` answers `null` when the file is missing or unreadable, and says nothing else; the app finds out when
  its text is in the wrong font.
- The name a stylesheet uses is the family inside the file, which is not the file's name.
- A bold or italic face that was never loaded quietly falls back to the regular one: `-fx-font-weight: bold` does
  nothing, and nothing says so.
- A font must be loaded before the stylesheet that names it is applied, and `@font-face` is unreliable on JavaFX 8.
- `Font.getFamilies()` leaves out the fonts the app loaded.
- A stylesheet cannot list fallbacks: `-fx-font-family` takes one family.

**Not in JavaFX.** `Font.loadFont`, `Font.getFamilies` and `Font.getFontNames`, and nothing above them.

**The design.** Static methods, as `Motion` and `Words` are:

- `load(owner, resources...)` loads one family's faces from the app's resources, each once however often it is called,
  and returns the family's name. It throws, naming the resource, when one is missing, is not a font, or is of another
  family.
- `families()` is every family, the system's and those loaded, sorted; `has(family)` and `faces(family)` read it.
- `hasBold(family)` and `hasItalic(family)` ask JavaFX for the face and check what it gave back.
- `firstAvailable(families...)` picks the first family there, or the default font's: the fallback a stylesheet cannot
  write.

**Decided.** Ladrillo brings no fonts: a font is the app's choice, with its own licence and size. Glyphs missing from a
family are JavaFX's to find in another; JavaFX has no way to ask whether a family covers a text, so `Fonts` does not
pretend to.

## `TextZoom`

**The need.** Larger text for the person who needs it, in the whole window, without the app sizing each control: the
browser's Ctrl and plus.

**Not in JavaFX.** Nothing. Modena sizes everything from the root's font size in `em`, so setting it is enough; what is
missing is the keys, the steps, keeping the app's own root style, following a new root, sharing one zoom between the
app's windows, and remembering it.

**The design.** `new TextZoom(store, key)`, then `attach(scene)` for each window (it returns what detaches it).
Ctrl or Cmd with plus or equals zooms in, with minus out, with zero back to the usual size; the steps are 80 % to
200 %. The size goes in the root's own style, after the app's, marked so it is found again; if the app sets the root's
style again, the size comes back; a new root takes it, and the old root is given back as it was. The scale is kept as
text in a `StateStore`.

**Decided.** Steps, not a free scale: a size the person can come back to. The root's style, not a stylesheet: a
stylesheet from a string needs a `data:` URL, which JavaFX 8 cannot read.

## `LadFontPicker`

**The need.** A settings page or an editor lets the person pick a font. JavaFX has a `ColorPicker` and no font picker;
a combo box of a few hundred family names is hard to use: the names say nothing of the faces, and there is no way to
type to the one wanted.

**The design.** A `LadComboBox<String>` of family names, so its checks, messages, `:pending` and submission are the
combo box's. Each cell shows the family's name in the usual font, so a family of symbols still reads, and a sample
("Aa Bb Cc 123", a word of `Words`) in the family's face. Typed letters pick the first family that starts with them,
as in a file list; a second's pause starts again. With no list given, it lists `Fonts.families()`.

**Left out.** Size and weight inside the picker: they are fields of their own (a `LadSpinner`, a `LadSegmentedControl`),
and `Fonts.hasBold` says whether a bold choice means anything. One control holding three values would be a form.
