# Ladrillo: the direction

What Ladrillo is for, how it is layered, and what its components treat as first class. This is the document to agree on
before any component is built; `PLAN.md` says what comes when, and each component gets a design note of its own
(`submitting-field.md` is the first).

## Why it exists

JavaFX gives the controls: text in, a click, a choice from a list. It stays out of what an app does with its data on
purpose, and since JavaFX 9 it has added almost no controls. So every app writes the same things again around them:

- a field with a typed value, its unit, and checks with messages, instead of a string;
- a value that is asked for and answered later (a device, a server), with a pending state, a timeout and a revert;
- a screen made from a description of its fields, instead of by hand.

Libraries fill some of that (ControlsFX has validation marks, AtlantaFX has themes), but none has the second and third, and
they come in one version for Java 8 and another for 11+. Ladrillo is one artifact for JavaFX 8 to 25 with no dependency
but JavaFX.

**Every component has to justify itself** in its design note, by answering:

1. What does an app write today without it? (Seen in a real app, not imagined.)
2. Is it in JavaFX 8, or in the latest OpenJFX? If it is in some versions only, Ladrillo may bring it to the others; if it
   is in all of them, it is not a Ladrillo component.
3. Is it in a library an app would already use? Then what makes Ladrillo's worth having anyway?
4. What does it spare the app: lines, races, inconsistencies between screens?

## Three layers

```
  ladrillo-form   a schema (Java objects; JSON as one way to load it) -> fields, laid out, wired, checked
        |  uses only the public knobs of the fields
  ladrillo        LadTextField, LadCheckBox, LadChoice, ...   each value either plain or submitted
        |
  JavaFX          TextField, CheckBox, ChoiceBox, ...
```

1. **The fields** (`ladrillo`). Each is a JavaFX control with a typed value, checks, a unit, a look and its states. A field
   knows nothing of schemas, metadata or JSON. It has every knob a form needs, as JavaFX properties, so anything outside
   (a form, a binding layer, an agent's code) can drive it.
2. **Where the value goes**, chosen per field: **plain** (the value is the field's, as in any control), or **submitted**
   (the value is a request; the field waits for the answer; see `submitting-field.md`). The waiting is a model with no UI
   (`Submission<T>`), attached by one call (`submission.attach(field)`) through two hooks every field has (`LadField`: a
   commit handler, and `pending`), so the submission is written once for every kind of field and a field knows nothing of
   it. A field with nothing attached is a plain field: it acts as its JavaFX control does, and pays nothing for the other mode.
3. **The form** (`ladrillo-form`, a module of its own, later). It reads a schema and builds fields, sets their knobs, binds
   the ones that depend on others, lays them out and gathers their state ("all valid", "any edited", "submit all"). It is
   one user of the fields; an app may write its own instead.

The model and the UI depend one way only: the fields use `Submission`, which knows nothing of them; the form uses the
fields, which know nothing of it.

## Names

- Every component starts with `Lad`, as Swing's start with `J`: `LadTextField`, `LadCheckBox`, `LadSearchField`. It says what
  is Ladrillo's, and it never clashes with the JavaFX class beside it in the same file.
- A field **extends** its JavaFX control (`LadTextField extends TextField`): it goes wherever the control goes and keeps its
  style class (`.text-field`) and its behaviour. It adds, and never breaks what the parent promises: code that sees a
  `TextField` must still be right.
- What is not a control (a model, a helper) carries the prefix only where it would clash or be unclear: `Submission<T>`,
  `Validator<T>`, `LadField<T>`.
- Packages by kind: `co.vimagox.ladrillo.field`, `.submit`, `.search`, `.display`, `.button`, `.pane`, `.overlay`, `.nav`, `.tree`, `.window`, `.diagnostics`; what
  serves every node (`Words`, `KeyFocus`, `Tooltips`, `Motion`) in `co.vimagox.ladrillo` itself; the form in
  `co.vimagox.ladrillo.form`.

## What a field treats as first class

Every field implements one contract, `LadField<T>`, so a form, a test or an agent handles any of them the same way. Every
entry below is a JavaFX property (bindable, observable) or a plain function, never a string to be interpreted.

**The value**
- `value`: the typed value (`T`), and `null` when empty, if the field allows empty. A field does not say which Java types it
  supports: it is generic in `T`, the app's type, and holds the mapping between `T` and what the control shows. A
  `LadCheckBox<T>` shows on or off and holds an `on` and an `off` value (`true`/`false` by default; `1`/`0`, `"ON"`/`"OFF"`
  or any two values of `T`); a `LadTextField<T>` holds a converter between `T` and text; a `LadChoice<T>` holds items of `T`
  and how to label one.
- `text ↔ value`: a parser and a formatter (a `StringConverter<T>` for text fields), so number, hexadecimal, date or any type
  is a converter, not a new field.
- **The edit**: `edited` (differs from the value it started from), `revert()`, `commit()`; and when the value is taken:
  on Enter and focus loss (default), on every keystroke, or only when asked.
- **Submitted or plain** (layer 2): `submission` (none by default).

**The constraints** (properties, so a form binds them to other fields; this is how "max is field X / 4" works without a
language)
- `required`, `minimum`, `maximum`, `step`, allowed values, length and pattern for text.
- Out of range is **invalid with a message**, never silently clamped.

**Validation**
- Checks are functions: `Validator<T>`: a value in, nothing or a `Message` out. A field holds an ordered list; a form, an
  app or an agent adds, removes or replaces them (by a name it gives, so a schema can refer to "the app's rule
  `evenOnly`").
- A `Message` has its text and a **severity** (error stops the commit; warning and info do not), so "different messages for
  different checks" is the norm.
- The built-in constraints are validators too, each with a default message that can be replaced (and translated).
- `valid`, `messages`: what the checks say now, for the field and for a form summing them up.
- Checks that need time (asking a server) are **later**: the shape leaves room for them (the same `Message`), the first
  version does not have them.

**The description** (what a person reads, and what the form or an assistive tool reads)
- `label`, `help`, `promptText` (the placeholder), `unit`. The field shows the unit and the prompt itself; the label and the
  help are for whoever lays it out (a form puts them beside it), and they make the field's accessible text.
- `id` and user data are JavaFX's own: enough for a form, a test or an agent to find a field.

**Units and numbers**
- A unit shown inside the field ("12.5 kg"), typed or not; a display unit apart from the value's unit, through a scale
  (milli ↔ unit) that the converter does, exactly in decimal.
- Precision and pattern; the locale's decimal separator, by choice (a fixed `.` is common in technical apps).
- Radix: hexadecimal with or without `0x`, padded to a width.

**States and looks** (pseudo-classes only, styled by CSS)
- `:edited`, `:invalid`, `:warning`, `:pending`, `:read-only`, `:disabled`, `:key-focus`.
- **Rendering options**, as properties and style classes: alignment, width in characters, density (`compact`, `regular`),
  read-only drawn as plain text (`as-text`), where the message shows (under the field, in a tooltip, or nowhere: the form
  shows it).
- **Themes**: Modena's colours by default; the Ladrillo palette as an optional stylesheet; every colour a looked-up colour
  (`-lad-invalid`, `-lad-pending`), so an app re-themes with a few lines and dark themes work.
- **Motion**: every animation goes through one switch that turns motion off.

**Events** a form needs: value committed (and by whom: the person or code), edit cancelled, the checks changed, the
submission settled (confirmed, corrected, updated, timed out).

**Text**: every message and every word a component shows comes from one replaceable source, so an app translates them.

## Every component

What each component has, or says why it has not:

- **A need JavaFX does not meet**, written in its design note: a missing behaviour, or a few lines every app would write
  again.
- **Words** from `Words`, never fixed in the code, in English and Spanish; an app's own words through `Words.addBundle`.
  A component that shows only the app's words has none of its own.
- **Themes**: Modena's colours by default, and every colour of its own a looked-up colour, made from the theme's where it
  can be (`-fx-background`, `-fx-text-background-color`), so a dark theme works without a line of code. Pale text still
  reads at 4.5:1. The error, warning and pending colours are the fields' (`-lad-invalid`, `#B26A00`, `-lad-pending`).
- **A stylesheet only where it is needed.** JavaFX uses the nearest user-agent stylesheet up the tree. A component that
  sits inside others (a label, a line of text) does without one and is coloured from code, so the component it sits in
  can style it.
- **Accessible**: a role and a text a screen reader reads, in `Words`; keys for everything the mouse does.
- **Right to left**: what it draws is placed by layout, so it mirrors.
- **Motion** through `Motion`; timing that is not motion (a delay before a spinner) stays when motion is off.
- **Checks and submission** where it takes a value (`LadField`); none where it only shows one.
- **Listening only while in a scene** when it listens to something that outlives it.
- **Tests**: its behaviour in `ladrillo`, its look in a style test in the workbench, its variants in the workbench.

## Hooks, not a language

Anything that is logic is a Java function given to a field: validators, converters, the input filter, the commit rule, what
a submission sends. A form layer maps names in a schema to functions an app registers; an agent writes a function, not an
expression. If many apps keep writing the same small function, it becomes a built-in (a new validator, a new constraint).
A language for expressions is not planned; it would be added only if names and bindings stop being enough, and then as
its own module.

## The schema, later and small

**The schema describes the value, never the component.** It says "an integer, 0 or 1", "a decimal from 0 to 5 in kg", "one of
A, B or C"; the form picks the field from that, by rules an app can replace (two values: a check box; a few: toggle
buttons; many: a choice; a number: a text field with a number converter). Where the pick is not what a screen wants, the
schema may carry a presentation hint (`x-presentation: "toggles"`): a preference the form may follow, never something the
value needs to be understood.

The form layer starts with a small schema and grows by cases seen in real apps: field type, constraints, unit and
format, label and help, messages per check, read-only and enabled-when (one field's value), and named rules. It follows
JSON Schema where JSON Schema has the word (`type`, `minimum`, `maximum`, `enum`, `pattern`, `title`, `description`,
`default`) and adds its own (`x-unit`, `x-messages`, `x-rule`, `x-enabledWhen`) only where it does not. The schema is Java
objects; reading it from JSON is one way to make them, and needs a small reader of Ladrillo's own (no JSON dependency) or
a module of its own. What the schema needs is being gathered from a real app: `briefs/metadata-needs.md`.

## Not for Ladrillo

- FXML: no support and nothing modelled on it. Components have no-argument constructors and properties, as all JavaFX
  controls do, and nothing more.
- An expression language (see above).
- Application words in any name, message or schema key.
- Test helpers: Abanico has its own.
- Data binding to a backend: Ladrillo has the hook (`Submission`'s handler and `answer`); the app writes the transport.

## Open

- What `LadField<T>` holds exactly, once the first field is built; it is kept small and grows with the second and third.
- Whether `ladrillo-form` is part of 0.1 or follows it (the fields first, the form when the metadata needs are in).
- Warning severity: does a warning block a submission? Proposed: no.
