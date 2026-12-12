# The first component: a field that submits

A proposal, to be reviewed before anything is built. It is designed from needs and a behaviour report (what the fields of
another app do, in words; no code of theirs was read to write this), not from any code.

## The need

Some values on a screen are not the app's to change: they belong to something that answers later (a device, a server, a
slow model). A person's edit is then a request. The field has to:

- send the new value and show, at once, that it is waiting for the answer;
- take no second edit while it waits, without losing the keyboard focus;
- show what the other side answers, whether it is what was asked for, something else (it corrected the value), or a
  change nobody asked for (a background refresh);
- go back to the last answered value when no answer comes in time;
- accept the answer from any thread, and also while the request is still being sent (a handler that answers at once).

The states the field supports are those of the original family, kept as they are:

| State | When | What the field shows |
|---|---|---|
| idle | nothing is pending | the last answered value; ready for input |
| submitting | a request is out, the timer runs | the asked-for value, the busy look, input refused, focus kept |
| updating | an answer arrived (asked for or not) | the answered value, at once; then idle |
| reverting | the timer ran out | the last answered value again; then idle |

`updating` and `reverting` last no time: in Ladrillo they are events with a reason (`CONFIRMED`, `CORRECTED`, `UPDATED`,
`TIMED_OUT`), so an app or a cue can react to them, and the observable state is `IDLE` or `SUBMITTING`. Besides those, a
text field has its edit marks: **edited** (the text differs from the answered value and parses) and **invalid** (it does
not parse or does not pass the checks), with a message.

## Is it missing from JavaFX?

From JavaFX 8u40 to 25, `TextFormatter` gives a text field a typed value apart from its text: the value is committed on
Enter and on focus loss, Escape puts the text back, and a filter can refuse keystrokes. That is the editing half, and
Ladrillo uses it rather than redoing it. Nothing in JavaFX has the other half: a value that is asked for and answered,
a pending state, a timeout, a revert, or a way to tell a request from an answer. Every app that talks to a device or a
server writes that again, usually once per control. That is what the field adds (the claims about `TextFormatter` become
checks in the workbench, run on 8 and on 25, before the design relies on them).

What it spares an app: the state machine and its timer, double submits, the race of an answer that arrives during the send,
the busy look and the input gate, the revert, and keeping several controls consistent with each other.

## The design

**One model, many controls.** The report counts the same four-state machine written seven times, one per control, with
the copies drifting apart (some block a second edit, some don't; one overwrites the text being typed, one drops the
update). Ladrillo writes it once, as a model with no UI, and each control only adapts to it:

- `Submission<T>`, the model: the answered value, the pending value, the state, the timeout (5 s by default, per
  instance), the handler that sends a request, and the events. `submit(value)` sends; `answer(value)` is the other side
  speaking (any thread: on the UI thread it runs at once, so a handler may answer inside the send; elsewhere it hops). Every
  `answer` counts, also the same value twice. The timer stops on every settle, and `cancel()` stops it for good, so a
  forgotten field is not kept alive by its timer.
- `LadTextField<T>`, the first control: a `TextField` with a `TextFormatter<T>` (a strict `StringConverter<T>`). With no
  submission it is a plain field; with one attached (`submission.attach(field)`), its committed value goes to the `Submission<T>`.
  Then a check box, a choice and toggle buttons follow, each attaching the same model through the same glue (0.1 or 0.1.x,
  decided after the first one is through the workbench). See `direction.md` for the layers.

**Decisions the report showed were needed** (each one is a fix of something the report calls inconsistent or surprising):

1. **Input is refused the same way in every control while submitting**: keyboard and mouse, popups included; the focus
   stays. Code that sets the control's value while submitting is ignored there too.
2. **An answer while the person is typing does not lose the typing**: the answered value is taken, the text is left alone,
   and the edit is now measured against the new value (Escape shows it). Proposed; the alternative is to overwrite.
3. **Nothing is changed silently.** Out of range is invalid, with a message ("at most 5"), not clamped. A request made by
   code (a bound that moved, a list that changed) uses `submit` like the person's, and the app decides when to make one.
4. **Checks run on what was typed**, before any conversion: one function that returns a message or nothing. Empty text is
   either a value (`null`) or invalid with a message, as the converter says.
5. **The answered value is kept as answered**, not as parsed back from its formatted text, so a value with more digits than
   the pattern shows is never re-sent rounded by a stray key press.
6. **Units and scaling are the converter's**, not the field's: a number field with its unit (`NumberField` of the plan) is
   a converter and a field, and the scaling between what is shown and what is sent is a mapping the app gives.
7. **Cues are pseudo-classes**, for CSS only: `:pending` (named for the field, which knows nothing of submitting), `:edited`, `:invalid`, `:read-only`, colours from Modena
   (the busy look from `-fx-accent`). A short `:timed-out` cue after a revert is proposed, to try in the variants.

**Left out**, as one app's: the description of a field as data for tooling, a unit catalogue, the record of user actions,
scripted input with its result (a test helper; Abanico has its own), the outside busy source, the mirror of the busy state
into a flag (an app binds `submission.stateProperty()`), the lock look, and the extra disable flag.

## The variants (in the workbench)

1. Every look side by side: idle, edited, invalid with its message, submitting, read-only, disabled.
2. A handler that answers at once with what was asked; one that answers with something else (corrected); one that never
   answers (timed out, reverted).
3. Answers from outside: a refresh while idle, and one while the person is typing.
4. Checks and messages: a range, a pattern, empty text.
5. A number with a unit, and hexadecimal, as converters.
6. The Ladrillo palette on, beside Modena.

The checks: every path ends idle; a second edit while submitting does nothing; an answer during the send; the same answer
twice; a timeout; `cancel()` lets the field be collected; the `TextFormatter` claims above, on Java 8 and 25.

## Names

Decided in `direction.md`: the `Lad` prefix, the field extends its JavaFX control (`LadTextField extends TextField`), the
model is `Submission<T>` in `co.vimagox.ladrillo.submit`. A submitting text field is a `LadTextField` with a submission,
not a class of its own. Other words considered for the model: *confirm* (reads as a dialog), *sync* (two-way replication),
*remote* (says where, not what), *ack* (jargon).

## As built (first pass)

`co.vimagox.ladrillo.submit`: `Submission<T>`, `Settlement<T>` (reasons `CONFIRMED`, `CORRECTED`, `UPDATED`, `TIMED_OUT`,
`FAILED`: the sender threw, `CANCELLED`: `cancel()`). `co.vimagox.ladrillo.field`: `LadField<T>`, `LadTextField<T>`,
`Validator<T>`, `Validators`, `Message`, `Converters`. Decisions made while building:

- **No input while submitting** is done by ignoring edits (`replaceText`, `replaceSelection`: typing, paste and delete all go
  through them), not by turning `editable` off: `editable` stays the app's, and an app that makes the field read-only while
  a request is out is not overruled when the answer comes.
- **Enter** commits an edit; it is consumed only when the edit is invalid (so a dialog's default button never acts on what is
  not a value) and goes on otherwise. **Escape** is consumed only when there is an edit to drop. **Leaving the field**
  commits a valid edit and leaves an invalid one as typed, marked.
- **Another way to write the same value** ("2.50" for 2.5) changes nothing: no submission, the text is written again.
- **The tints are fixed colours**, pale steps of Modena's accent (`-lad-edited`, `-lad-pending`, `-lad-invalid-tint`): JavaFX
  CSS can brighten a colour but not pale it, so they cannot be derived from `-fx-accent`. A theme sets them on
  `.lad-text-field` (the Ladrillo palette does, in Plum); set on a parent alone they do not reach the field.
- **Messages** show in the field's tooltip by default (`MessageDisplay.TOOLTIP`, an enum of its own since the check box shares it), and are its accessible help; `NONE` leaves
  them to whoever lays the field out. Default message texts are English, and every built-in check takes its own text.

### Second pass: a plain field by default, and the submission behind `LadField`

- **Two hooks on every field** (`LadField`): a `CommitHandler<T>`, which takes the person's commits in place of the field's
  value, and `pending`, while the field waits (it shows what was committed, takes no input, shows `:pending`, and shows its
  value again when the wait is over). `Submission.attach(field)` and `detach(field)` work through them alone, so the field
  package knows nothing of submissions, every later field gets them for nothing, and an app can use either hook for a wait
  of its own. One submission may be shown in several fields.
- **`CommitPolicy.AUTO`, the default**: without a commit handler the field acts as a `TextField` does: the value follows the
  text whenever it is a value no check says error about, and what the person types is never rewritten while they type
  (Enter or leaving writes it the value's way). With a handler, an edit waits for Enter or leaving.
- **An edit is text that is not the value**: "3" when the value is 3.0 is no edit (no tint, Escape goes on), "2.50" for 2.5
  neither.
- **What the app set stays the app's**: its tooltip, accessible text and accessible help. The field shows its messages in
  the tooltip and the accessible help while there are any and the app's again after; the label is the accessible text only
  when the app set none.
- The field listens to what its checks depend on, and to its own properties, in a way that keeps hearing every change
  (a JavaFX observable that is not read after a change says nothing more).

Not yet: a replaceable source for the default texts (translation), hexadecimal, the commit event with its origin (the
person or code), and checks that need time.
