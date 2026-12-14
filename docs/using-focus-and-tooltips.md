# Focus rings and tooltips

## A focus ring only for the keyboard: `KeyFocus`

```java
KeyFocus.install(scene);                              // sets :key-focus on the focus owner when the keyboard is used
scene.getStylesheets().add(KeyFocus.STYLESHEET);     // optional: Modena's ring on plain controls only then
```

After a click there is no ring; after Tab or an arrow key there is. A text field you can type in has the ring whenever it is focused.
Give the ring your colour:

```css
.root { -lad-focus-color: #7A3E9D; -lad-faint-focus-color: #7A3E9D22; }
```

Your own controls can draw a ring on `:key-focus` instead of `:focused`. The design is in
[`design/key-focus.md`](../design/key-focus.md).

## Tooltips in time: `Tooltips`

```java
Tooltips.install(printButton, "Print");                                     // shows after 100 ms, stays 30 s
Tooltips.install(listToggle, Bindings.when(listToggle.selectedProperty())
        .then("Hide the list").otherwise("Show the list"));                 // follows a value
Tooltips.setShowDelay(Duration.millis(300));                                // the app's default
```

The same timing on JavaFX 8 and later. Moving along a row of buttons, each tooltip shows at once after the first. A press
hides it. Long text wraps. A button with no accessible text of its own is named by its tooltip. The design is in
[`design/tooltips.md`](../design/tooltips.md).

## The look

`KeyFocus` adds no style class and draws nothing: the ring is Modena's own, and without `KeyFocus.STYLESHEET` every
control keeps Modena's ring on `:focused`. With the stylesheet, a focused control draws its ring in its border's colour,
so it shows only with `:key-focus`.

| Pseudo-class | When | Look |
|---|---|---|
| `:key-focus` | the focus owner, when the last input was a key press; an editable text field, combo box or spinner whenever it is focused | with the stylesheet, Modena's ring in the focus colour |

The colours are looked-up colours, which you set on `.root` (or on any parent of the controls):

```css
.root {
    -lad-focus-color: #7A3E9D;          /* the ring */
    -lad-faint-focus-color: #7A3E9D22;  /* the soft glow around it */
}
```

A tooltip that `Tooltips` shows has the style class `lad-tooltip` beside Modena's `tooltip`, and Modena's look: Ladrillo
gives it no stylesheet. Its text wraps at 32 times its font size.

| Style class | What it is |
|---|---|
| `lad-tooltip` | a tooltip installed with `Tooltips` (`.lad-tooltip { -fx-font-size: 1.1em; }`) |
