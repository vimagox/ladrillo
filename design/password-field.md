# A password: `LadPasswordField`

Built: `LadPasswordField` in `co.vimagox.ladrillo.field`.

## The need

A password field in a form, written the same way in each app: the checks and messages of the other fields (too short,
easy to guess); a button that shows the text; a warning while Caps Lock is on; a field that forgets the text after a
sign-in; and never sent by a Tab when a submission is attached.

## Is it missing from JavaFX?

`PasswordField` masks the text and blocks copy and cut. Nothing more: no checks or states, no way to show the text (the
masking is the skin's, for a `PasswordField` only), no Caps Lock (JavaFX can tell from 17 only, through
`Platform.isKeyLocked`).

## The design

- **A composite**, `LadPasswordField extends Control implements LadField<String>`: a `PasswordField` and a `TextField` on
  one another, sharing one text, one showing at a time, and a toggle button with an eye inside their right end. Showing
  the text swaps the fields and keeps the caret and the focus. The shown field never copies or cuts either.
- **Shown only while used**: the text hides again when the focus leaves the field and its button, when the window loses
  the focus, and on `forget()`. `revealable` takes the button away.
- **The field contract**, through the same `FieldSupport` as the other fields: checks, messages in the tooltip and the
  accessible help, `:edited`, `:invalid`, `:warning`, `:pending`. The value is the text. Plain, the value follows the
  text while no check says error; with a commit handler, Enter or `commit()` sends it, never leaving the field. Escape
  drops the edit. While pending it takes no input.
- **Caps Lock**: `capsLock`, asked of JavaFX where it can tell (found by reflection, so the same bytecode runs on 8),
  otherwise read from the letters typed against Shift, and toggled by the key itself. While on and focused, a warning
  message, so it shows as any other warning.
- **The look is the text field's**: the inner fields are `lad-text-field`s and the field's stylesheet carries the same
  rules; `LadPasswordFieldStyleTest` checks each state against a `LadTextField` in that state, so they cannot drift.
- **Sensitive**: the field and its parts carry the node property `ladrillo.sensitive`, for a recorder or a bug report to
  leave out.

## Left out

- A strength meter: a check with a warning says it in words; a bar would need rules no library should pick.
- Keeping the text out of memory: JavaFX keeps a field's text as a `String`, so `forget()` clears it but cannot wipe it.
