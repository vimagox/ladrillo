# Using search

The search parts help a screen find things: `TextMatch`, one rule for what a match is, and `LadSearchField`, a box that
reads as search. They are in `co.vimagox.ladrillo.search`. A list of results under the field comes next.

## What a match is

`TextMatch` decides whether a text matches a query, and where. Use the same rule for every search on a screen, so a list,
a tree and a page agree on what a query finds.

```java
TextMatch m = TextMatch.of("rate max");
m.matches("Max rate");      // true: every word of the query, in any order, case aside
m.matches("Max speed");     // false
m.spans("Max rate");        // [0, 3) and [4, 8): where the words are, to mark them
```

- `ignoringSeparators()` sets spaces, underscores and hyphens aside: `"maxrate"` finds `"max_rate"` and `"Max Rate"`.
- `ignoringAccents()` sets accents aside: `"cafe"` finds `"Café"`.
- A blank query matches every text and marks nothing, so an empty search box shows everything.
- It has no JavaFX in it: a long search may run off the FX thread.

## A search box

```java
LadSearchField search = new LadSearchField();
FilteredList<String> shown = new FilteredList<>(names);
shown.predicateProperty().bind(Bindings.createObjectBinding(
        () -> TextMatch.of(search.getQuery())::matches, search.queryProperty()));
```

- **It reads as search**: a magnifier, the prompt "Search" (change it with `setPromptText`), and a clear button that shows
  when there is text.
- **The query** is the text trimmed (`queryProperty()`). For a search that takes time, `setDebounce(Duration.millis(300))`
  makes the query wait until the typing pauses; emptying the field empties the query at once.
- **Escape** empties the text; with no text, it goes on, so a dialog still closes.
- **A key to reach it**: `search.focusOn(KeyCombination.keyCombination("Shortcut+F"), part)` puts the focus in the field,
  its text selected, when the key is pressed anywhere in `part`. A window with two lists gives each its own field and key;
  the part that has the focus takes it. When the field may be hidden (in a closed pane), pass what shows it:
  `search.focusOn(key, part, () -> pane.setExpanded(true))`.
- **It is a `LadTextField`**: a label, help, checks and the look of each state work as on any field.

## The look

At rest, a search field is Modena's text field with room for its glyphs. Its states are the text field's, themed with a
rule on `.lad-text-field`. The magnifier (`.search-glyph`) and the clear button (`.clear-button`, with its `.clear-glyph`)
are drawn in a paler shade of the text's colour, so a dark theme takes them too.
