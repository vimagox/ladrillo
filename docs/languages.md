# Other languages

Ladrillo's components write a few words of their own: messages ("Not a number", "At most 5"), a prompt ("Search"), the
accessible text of a button they draw ("Clear"). They are in English and Spanish, in the language of the JVM
(`Locale.getDefault(Locale.Category.DISPLAY)`); any other language gets English.

**An app in English writes nothing.**

## Another language, or words of your own

```java
Words.setLocale(new Locale("es"));                                                    // not the JVM's
Words.addBundle(locale -> ResourceBundle.getBundle("com.example.app.words", locale)); // your words, your languages
Words.put("field.required", "Please fill this in");                                  // one sentence, every language
```

- **Your words win, key by key.** A key your bundle has not falls back to Ladrillo's, so you may change a few sentences
  and keep the rest. `put` beats every bundle.
- **The keys** are in [`words.properties`](../ladrillo/src/main/resources/co/vimagox/ladrillo/words.properties), with
  the English sentence of each. Values go in by position, `{0}`, `{1}`; an apostrophe is an apostrophe.
- **Words are read when written.** A message made after a change of language is in the new one; a prompt a component
  set when it was made stays until you set it again.
- **One component's words** are still its own: `setPromptText`, a check's message (`Validators.atMost(5, ...)`), a
  converter's (`Converters.decimal(pattern, unit, message)`) beat `Words`.

## Numbers

`Converters.decimal(pattern, unit)` writes and reads a `.` whatever the language, so an English app, and text a program
reads back, never change with the machine. To write numbers the way a language does:

```java
LadTextField<Double> weight = new LadTextField<>(Converters.decimal("#,##0.0##", Locale.GERMANY));
weight.setUnit("kg");                // shows "1.250,5", with kg inside the box
```

The person may type the grouping or leave it out (`1.250,5` or `1250,5`); a mark in the wrong place (`2.5` in German) is
not a number, so it is never read as 25.

## Right to left

Set `setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT)` on the scene or a parent, as for any JavaFX control. What
Ladrillo draws itself follows: a field's unit is drawn at the left of the number, the search field's magnifier at the
right and its clear button at the left.
