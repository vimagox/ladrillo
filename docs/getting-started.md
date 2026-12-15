# Getting started

Ladrillo is a library of generic JavaFX components: fields with a typed value, search, buttons tied to their work, overlays,
notices, layout, navigation, trees, windows and a fast plot. Each one extends or composes the built-in controls, takes
Modena's colours so it fits any app, and depends on nothing but JavaFX.

## Add it

One artifact runs on Java 8 (with the JavaFX its JDK bundles) and on Java 11 to 25 with OpenJFX 17, 21 or 25. Ladrillo
never brings JavaFX itself: your app does, as it does today.

```kotlin
// build.gradle.kts
dependencies {
    implementation("co.vimagox.ladrillo:ladrillo:0.1.0")
    implementation("co.vimagox.ladrillo:ladrillo-plot:0.1.0")   // only for the plot
}
```

```xml
<!-- pom.xml -->
<dependency>
  <groupId>co.vimagox.ladrillo</groupId>
  <artifactId>ladrillo</artifactId>
  <version>0.1.0</version>
</dependency>
```

Ladrillo is on Maven Central: `mavenCentral()` among your repositories is all it takes.

## A first field

```java
LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");
weight.setValue(2.5);                                         // shows 2.5, with kg inside the box
weight.valueProperty().addListener((o, was, now) -> apply(now));
```

The field is a `TextField`: put it anywhere one goes. What it adds is a value of your type, checks with their messages,
and a look for each state. [Using the fields](using-fields.md) has the rest.

## The look

Ladrillo ships no themes: your app's theme is yours to bring, and the components follow it. Each one brings its own
stylesheet and looks up Modena's colours, so the stylesheet of your light or dark theme reaches every component with
nothing more to do. A dark theme sets at least these, on `.root`:

```css
.root {
    -fx-base: #2B2B2B;                        /* controls */
    -fx-background: #1E1E1E;                  /* windows and panes */
    -fx-control-inner-background: #252525;    /* the inside of fields, lists and cards */
    -fx-selection-bar-non-focused: #3A3A3A;   /* a selected row in a list that is not focused */
}
```

The components also read `-fx-accent`, `-fx-focus-color` and the text colours Modena derives from these. The stylesheet
above is the one Ladrillo's own checks run every component in; it is an example, not a theme Ladrillo ships.

The Ladrillo palette, the colours of this site, is optional, for a whole scene:

```java
scene.getStylesheets().add(LadTextField.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
```

Each component has a style class of its own (`lad-text-field`, `lad-plot`), so a stylesheet of yours can change it: the
look section at the end of each guide lists its parts, its pseudo-classes and the colours it looks up.

## Try them first

Every component is shown in all its variants in [the catalog](https://vimagox.co/ladrillo/catalog/). To try them running, in light and dark, with
the keyboard alone and with larger text, open Ladrillo's workbench. You need git and a JDK 17, 21 or 25 as your `java`; put its
number in place of 25:

```sh
git clone https://github.com/vimagox/ladrillo.git
cd ladrillo
./gradlew :ladrillo-workbench:run -Pladrillo.java=25       # or 17, 21: OpenJFX comes from Maven Central
./gradlew :ladrillo-workbench:run                          # Java 8, with a JDK 8 that bundles JavaFX installed too
```

If your app has an [Abanico](https://vimagox.co/abanico/) workbench of its own, add
`co.vimagox.ladrillo:ladrillo-variants:0.1.0` to it and Ladrillo's components show beside yours, in a group of their own.

## Where to go next

- [Using the fields](using-fields.md): text, numbers with a unit, check boxes, combo boxes, segmented controls, spinners
  and values sent somewhere that answers later.
- [Using search](using-search.md): a search box, its results, and matches marked on a page.
- [Other languages](languages.md): the few words the components write themselves, in English and Spanish, and yours.
