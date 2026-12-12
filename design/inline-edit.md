# Text edited where it is shown

Built: `LadInlineEdit`, in `co.vimagox.ladrillo.field`.

## The need

A name that reads as plain text most of the time and is changed now and then: a page's title, a list entry, a saved
item's name. A box around every such name makes a screen look like a form; a "Rename" dialog is too much for one word.

## Is it missing from JavaFX?

There is no in-place edit control. A `TextField` styled as text lacks the hover pencil, the width that follows the text,
the grow on edit and Escape that restores; table and tree cells have an edit cycle, but only inside a cell.

## The design

`new LadInlineEdit(field)` holds a field the app made (a `TextField` or a `LadTextField`), so whatever listens to it
keeps listening.

- At rest the field is plain text, as wide as its text; a pencil shows after it while the pointer is over the text or
  the pencil (not the empty room beside them), and its room is kept when hidden, so nothing moves.
- A click on the text or the pencil, Enter or Space on the pencil, or Tab into the field starts the edit: the field takes
  the room the control was given, with its border and fill, the text in place and all selected (after the click, which
  would otherwise undo the selection).
- Enter and focus loss keep the text; Escape puts the old text back and is used up. With a `LadField`, Enter commits
  (an invalid value keeps the edit open, with the field's message) and Escape reverts.
- After the edit, the focus rests on the control, which is not a tab stop, so the next Tab goes on from there.
- The pencil's tooltip and accessible text are "Edit" from `Words`, or the app's (`pencilText`).

## Decided while building

- The resting look (no border, no fill, the padding kept) is the field's inline style, added after the app's own: a
  stylesheet rule could not reach a `LadTextField`, which has a stylesheet of its own.
- The control stays in the edit after Enter only while the field is invalid: a `LadField`'s `commit()` also returns false
  when there is nothing to commit.
- A window that opens puts the focus in its first field: an inline edit placed first then starts in the edit. The app
  gives the first focus elsewhere if that is not wanted.
