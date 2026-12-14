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

0.1.0 is on its way to Maven Central. Until it is there, build it from the repository with `./gradlew publishToMavenLocal`
and add `mavenLocal()` to your repositories.

## A first field

```java
LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");
weight.setValue(2.5);                                         // shows 2.5, with kg inside the box
weight.valueProperty().addListener((o, was, now) -> apply(now));
```

The field is a `TextField`: put it anywhere one goes. What it adds is a value of your type, checks with their messages,
and a look for each state. [Using the fields](using-fields.md) has the rest.

## The look

Every component brings its own stylesheet and looks up Modena's `-fx-accent`, `-fx-base` and `-fx-background`, so a
dark theme or a colour of your own reaches it with nothing more to do. The Ladrillo palette, the colours of this site, is
optional, for a whole scene:

```java
scene.getStylesheets().add(LadTextField.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm());
```

Each component has a style class of its own (`lad-text-field`, `lad-plot`), so a stylesheet of yours can change it: the
look section at the end of each guide lists its parts, its pseudo-classes and the colours it looks up.

## Try them first

Every component is shown in all its variants in [the catalog](https://vimagox.co/ladrillo/catalog/). To try them running, in light and dark, with
the keyboard alone and with larger text, open Ladrillo's workbench:

```sh
git clone https://github.com/vimagox/ladrillo.git
cd ladrillo
./gradlew :ladrillo-workbench:run                          # Java 8
./gradlew :ladrillo-workbench:run -Pladrillo.java=21       # or 17, 25 with OpenJFX
```

If your app has an [Abanico](https://vimagox.co/abanico/) workbench of its own, add
`co.vimagox.ladrillo:ladrillo-variants` to it and Ladrillo's components show beside yours, in a group of their own.

## Where to go next

- [Using the fields](using-fields.md): text, numbers with a unit, check boxes, combo boxes, segmented controls, spinners
  and values sent somewhere that answers later.
- [Using search](using-search.md): a search box, its results, and matches marked on a page.
- [Other languages](languages.md): the few words the components write themselves, in English and Spanish, and yours.
