# Fonts, text zoom and the font picker

The design is in [`design/text.md`](../design/text.md).

## An app's own font

Load it before the stylesheets that use it are applied, in `init()` or at the start of `start()`:

```java
String inter = Fonts.load(MyApp.class, "fonts/Inter-Regular.ttf", "fonts/Inter-Bold.ttf");
scene.getRoot().setStyle("-fx-font-family: \"" + inter + "\";");
```

A missing face, or one that is not a font, throws with its name. Whether a family really has a bold or an italic face:

```java
if (!Fonts.hasBold(inter)) { ... }      // bold would be drawn regular
```

The first of several families the system has (a stylesheet cannot list fallbacks):

```java
String mono = Fonts.firstAvailable("JetBrains Mono", "Menlo", "Consolas", "Monospaced");
```

## Larger text for the whole window

```java
TextZoom zoom = new TextZoom(StateStore.preferences(MyApp.class), "textZoom");
zoom.attach(mainScene);
zoom.attach(settingsDialog.getScene());   // the app's windows share one zoom
```

Ctrl (Cmd on a Mac) with plus, minus and zero. `zoomIn()`, `zoomOut()` and `reset()` are for a menu; `scaleProperty()`
for a setting. Size things in `em` and they grow with the text.

## Picking a font

```java
LadFontPicker family = new LadFontPicker();            // every family, the app's loaded ones included
LadSpinner<Integer> size = LadSpinner.forInteger(6, 72);
size.setUnit("px");
LadSegmentedControl<String> weight = LadSegmentedControl.of("Regular", "Regular", "Bold");
preview.fontProperty().bind(Bindings.createObjectBinding(() -> Font.font(family.getValue(),
        "Bold".equals(weight.getValue()) ? FontWeight.BOLD : FontWeight.NORMAL, size.getValue()),
        family.valueProperty(), size.valueProperty(), weight.valueProperty()));
```

`new LadFontPicker(families)` offers the app's own few. It is a `LadComboBox`: `validate`, `Submission.attach` and the
rest work as they do there. Type a family's first letters to jump to it.

## The look

`Fonts` and `TextZoom` draw nothing and add no style class. `TextZoom` sets `-fx-font-size` in the scene root's own
style, after what the app put there, so it wins over a stylesheet's font size on the root; give sizes in `em` and they
follow it.

The font picker looks like Modena's combo box. Each row is a family's name, with a sample in that family's font on the
right. It has the states of a `LadComboBox` (`:invalid`, `:warning`, `:pending`) and their colours, as
[Using the fields](using-fields.md#the-look) shows.

| Style class | What it is |
|---|---|
| `lad-font-picker` | the picker, beside `lad-combo-box` |
| `family` | a cell's family name |
| `sample` | a cell's sample, drawn in the family's own font: style its colour, not its font |
