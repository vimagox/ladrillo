# Words: Ladrillo in other languages

Built: `Words`, the words Ladrillo writes itself, in English and Spanish, and decimals written the way a language writes
them (`Converters.decimal(pattern, locale)`).

## The need

A component writes some words of its own: a message ("Not a number", "At most 5"), a prompt ("Search"), a button's
accessible text ("Clear"). An app in English wants them as they are and should write nothing for that. An app in another
language wants all of them in its language, set once for the whole app, and now and then one sentence of its own.

Today those words are English strings in the code. An app can replace a check's message (every validator takes one), but
not a converter's "Not a number" or a field's "Search" without setting it on each instance.

## What JavaFX does

JavaFX translates its own few words (a dialog's OK and Cancel, a text field's context menu) from bundles inside the
JavaFX jar, for a fixed set of languages, chosen by the JVM's default locale. An app has no way to add a language to
them or change a word. Java's `ResourceBundle` is the standard way to keep words apart from code; `MessageFormat`
formats a sentence with values, but treats an apostrophe as a quote, so "isn't" silently loses text.

## The design

**One place for Ladrillo's words: `Words`** (package `co.vimagox.ladrillo`).

- Every word a component writes itself is a key in one bundle, `co/vimagox/ladrillo/words.properties`, in English, with
  a Spanish translation beside it. Keys say where the word is used: `field.notANumber`, `field.atMost`,
  `spinner.range`, `search.prompt`.
- A component asks for a word **when it writes it** (`Words.get("field.atMost", "5")`), never once at start-up: a message
  made after the language changes is in the new language.
- Values go in by position, `{0}`, `{1}`, and nothing else is special: an apostrophe is an apostrophe.

**The language** is the JVM's display locale (`Locale.getDefault(Locale.Category.DISPLAY)`), as JavaFX's own words.
`Words.setLocale(locale)` picks another; `null` goes back to the JVM's.

**An app's words win over Ladrillo's**, key by key:

```java
Words.addBundle(locale -> ResourceBundle.getBundle("com.example.app.words", locale));   // the app's, any language
Words.put("field.required", "Please fill this in");                                     // or one sentence
```

- A bundle the app adds is looked up first, in the current language, then Ladrillo's. A key it does not have falls back
  to Ladrillo's, so an app may translate a few words and leave the rest.
- The app loads its bundle itself, in its own code, so it works on the class path and from a named module alike.
- Ladrillo reads its own files directly, for exactly the language asked, then the language without its country, then
  English: never the machine's language in place of a language it has not (as `ResourceBundle`'s fallback would).
- `put` is for one sentence, and beats every bundle.

**What an English app writes: nothing.** No call is needed for the words to be there.

**Per component, as before.** A field's prompt, a check's message and a button's text are still properties or arguments:
what an app sets on one instance beats `Words`.

### Why a static default

Ladrillo has no singletons, so that every component can be made and tested alone. The words are an exception, as the
JVM's default locale is: they are a setting the whole app shares, a component reads them when it writes, a test sets them
and sets them back, and nothing in a component holds on to them. No component has a "words" property to pass around.

### Numbers

- `Converters.decimal(pattern, unit)` keeps writing and reading a `.` in every language, so text a program reads back,
  and an English app, never change with the machine's settings.
- `Converters.decimal(pattern, locale)` writes and reads the number the way `locale` does: "2,5" in Spanish, with the
  grouping it uses ("1.250,5"). Its unit is the field's (`design/unit.md`).
- The numbers in Ladrillo's messages ("At most 5") are written with a `.`; a message of an app's own can write them its
  way.

### Text written right to left

JavaFX mirrors a node whose effective orientation is right to left: its children are laid out from the right. What
Ladrillo draws itself (a field's unit, the search field's glyphs, a spinner's arrows) is placed in the field's own
coordinates, so it is mirrored with the rest: the unit is drawn at the left of the number, the clear button at the left
of the box. A test per component checks it.

## Not in it

- Translating an app's own words (labels, items): they are the app's, in its bundles.
- Plural rules ("1 result", "2 results") beyond what a key can hold: a component that needs one has two keys
  (`search.results.one`, `search.results.other`).
- More languages than English and Spanish in the jar. A language is a file; one added by a person who speaks it is welcome.

## Checks

- Every key of `words.properties` is in every translation, and no translation has a key the English has not (a test).
- Each component's built-in words come from `Words`: switching the locale changes them (a test per component).
- Right to left: the drawn parts are mirrored (a test per component that draws parts of its own).

## Open

- Should the numbers in Ladrillo's messages follow the language ("At most 2,5")? Proposed: only when the field's own
  converter is written in that language; until then, `.`.
