# Widths from texts

Built: `Fit`, in `co.vimagox.ladrillo.field`.

## The need

A text field is as wide as its column count, a combo box as wide as the item it shows. Two widths are wanted again and
again: as wide as the text now (a name edited in place), or as wide as the widest text it could hold, so choosing another
does not resize it and two pickers side by side keep one width. Apps measure a text node by hand, before the stylesheet
has given the control its font, and add a fudge.

## Is it missing from JavaFX?

There is no "as wide as this text" or "as wide as the widest of these" on any control.

## The design

A helper, not a property of each field, so it works on any `TextField` or `ComboBox`, plain or Ladrillo's:

- `Fit.toText(field, minimumChars)`: follows the text, or the prompt when empty.
- `Fit.toSamples(control, samples...)` and `Fit.toItems(comboBox)`: the widest, kept as another is shown.
- `Fit.width(control, text)`: the measure itself, for an app's own layout.
- `Fit.stop(control)` gives the width back to JavaFX.

The measure uses the font and insets the control has after its stylesheet (and a combo box's arrow), and is the control's
preferred and minimum width; the maximum is left alone.

## Decided while building

- A combo box is measured only once its skin has made the cell that shows the value, with its CSS applied.
- The skin's own measures move by a pixel or two as another item is shown, so for samples and items the width only grows
  while the samples, items, prompt and font stay the same, and is measured afresh when they change.
- Its minimum width is set too: a skin's own minimum would otherwise win when it is wider.
