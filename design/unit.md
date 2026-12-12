# A field's unit, and where it is shown

Built: `UnitPlacement`, and `unit` and `unitPlacement` on `LadTextField` and `LadSpinner`.

## The need

A number on a screen usually has a unit: 2.5 kg, 40 %, 12 px, 15 min. Where the unit sits is a choice a screen makes,
and screens make it differently:

- **In the text**, "2.5 kg", as one string. It reads naturally, but the person selects and copies the unit with the
  number, the caret can go into it, and every edit must keep it or drop it.
- **Inside the box, after the text**, drawn apart from it: the person types and copies only the number, and the unit
  stays put whatever they do. Most current interfaces do this.
- **Outside the box**, beside it: a column of fields with their units in a column of their own, so the boxes line up
  whatever the unit's length.

Today a `LadTextField`'s unit is part of its converter (`Converters.decimal(pattern, unit)`), so only the first is possible,
and the field does not know it has a unit: a screen reader, a form or a message cannot ask it.

## Is it missing from JavaFX?

A `TextField` has no unit. An app puts it in the converter's text, or in a `Label` it lays out beside the field and keeps
in step by hand. No JavaFX control draws a fixed piece of text inside a text field's box.

## The design

The unit becomes **a property of the field**, and where it is shown another.

```java
LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");    // the unit is the field's
weight.setUnitPlacement(UnitPlacement.INSIDE);                             // drawn after the text, inside the box
```

- `unit`: a `StringProperty`, empty for none. `forDecimal(pattern, unit)` sets it, and its converter is then for the
  number alone. Any field with a converter may have one.
- `unitPlacement`, one of three:

| `UnitPlacement` | Looks like | The text is |
|---|---|---|
| `IN_TEXT` | `[ 2.5 kg ]` | "2.5 kg": the number and the unit |
| `INSIDE` | `[ 2.5      kg ]` | "2.5": the unit is drawn after it, inside the box |
| `OUTSIDE` | `[ 2.5 ]  kg` | "2.5": the unit is beside the box, placed by the layout |

- **The field handles the unit, not the converter.** Under `IN_TEXT` it writes the number and then the unit, with a space;
  under every placement it reads typed or pasted text with or without the unit ("2.5", "2.5 kg", "2.5kg"), and the unit
  must be exactly the field's. Converters stay about numbers. `Converters.decimal(pattern, unit)` remains for places where
  the text is all there is (a combo box's items).

### `INSIDE`

- The unit is a `Text` the field adds beside its skin's children, as the search field adds its glyphs: no JavaFX skin is
  extended. It sits at the end of the box, on the text's baseline. The room for it is a transparent right border as wide
  as the unit and a gap: the text area is that much narrower and the padding stays the stylesheet's. (A stylesheet that
  sets the field's border takes that room away.) Style class `unit`, drawn
  in a paler shade of the text's colour, so a dark theme takes it.
- It cannot be selected or typed into. A click on it puts the caret at the end of the number.
- The field's preferred width grows by the unit's width, so the number keeps its room.
- The number keeps the field's alignment. A right-aligned number next to its unit reads well in a column; the field does
  not force it.

### `OUTSIDE`

- A control does not draw past its own box, so the field draws nothing. `unitLabel()` gives a `Label` bound to the unit
  (style class `lad-unit`, `labelFor` the field) for the layout to place: the next cell of a grid, or beside the field.
  A form, later, does the same.

### The same for every placement

- **Accessible text**: the field's accessible text is its label and its unit ("Weight, kg"), so a screen reader says the
  unit whether or not it is in the text.
- **Messages**: the checks a field builds itself name the unit (a spinner's "From 0 to 100 %"). The common validators
  (`Validators.atMost(5)`) do not know their field; whether they should say the unit is open.
- **A spinner** has the same two properties, given to its editor: under `INSIDE`, the unit sits between the number and
  the arrows.

## Not in it

- A display unit apart from the value's unit (a value in grams shown in kilograms): a scale in the converter, for a note
  of its own.
- Units on a combo box's or a segmented control's items: they are text the converter writes.
- Choosing the unit (a unit menu beside the field).

## The variants (in the workbench)

1. One value in each placement, one under the other, with the states.
2. A column of fields with units of different lengths (kg, %, px, min), `INSIDE` and `OUTSIDE`, to see them line up.
3. Typing and pasting "2.5", "2.5 kg", "2.5kg" and "2.5 g" into each.
4. A spinner with its unit inside.

## Decided

- The default placement is `INSIDE`: it keeps the text a number, and makes copying and typing simpler.
- A change of unit or placement rewrites the text only when it is the field's own; an edit in progress stays as typed.
- A unit is case-sensitive: "2.5 KG" is not 2.5 kg (m and M differ).

## Open

- Should `Validators` with a bound name the field's unit in their messages ("At most 5 kg")? It would need the field
  to pass its unit to its checks.
