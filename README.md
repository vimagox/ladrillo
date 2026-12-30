<picture>
  <source media="(prefers-color-scheme: dark)" srcset="brand/ladrillo-brick-wordmark-dark.svg">
  <img src="brand/ladrillo-brick-wordmark-light.svg" alt="Ladrillo" width="280">
</picture>

**The building blocks for your JavaFX app.**<br>
**Ready to use, ready to build on.**

Ladrillo is an open-source library of generic JavaFX components, a level above the built-in controls, ready to go straight into
your app or to compose into your own app-specific components. One artifact for JavaFX 8 to 25, with no dependency but JavaFX.

The docs and every component in all its variants are at [vimagox.dev/ladrillo](https://vimagox.dev/ladrillo/);
[`docs/getting-started.md`](docs/getting-started.md) is the place to start. [`docs/using-fields.md`](docs/using-fields.md) shows how to use the fields: `LadTextField`, `LadPasswordField`, `LadCheckBox`, `LadComboBox`, `LadSegmentedControl`, `LadSpinner`,
`LadLabel`, `LadInlineEdit` and `Fit`.
[`docs/using-search.md`](docs/using-search.md) shows the search parts: `TextMatch`, `LadSearchField`, `SearchResults` and `SearchHighlight`.
[`docs/using-display.md`](docs/using-display.md) shows the display components: `LadReadout`, `LadSteadyDigits`, `LadInfoLabel` and `LadSparkline`.
[`docs/using-focus-and-tooltips.md`](docs/using-focus-and-tooltips.md) shows `KeyFocus` and `Tooltips`.
[`docs/using-overlays.md`](docs/using-overlays.md) shows `LadBusyOverlay` and `LadConfirmOverlay`.
[`docs/using-feedback.md`](docs/using-feedback.md) shows `LadNoticeBar` and `LadOperationStatus`.
[`docs/using-buttons.md`](docs/using-buttons.md) shows `LadButton` and `LadToggleButton`.
[`docs/using-navigation.md`](docs/using-navigation.md) shows `LadViewStack`, `Takeover`, `LadBreadcrumb` and `NavHistory`.
[`docs/using-motion.md`](docs/using-motion.md) shows `Motion`'s switch and moves.
[`docs/using-trees.md`](docs/using-trees.md) shows `TreeSource`, `TreeFeel`, `LadColumnBrowser` and `LadTreePicker`.
[`docs/using-layout.md`](docs/using-layout.md) shows `ScrollFades`, `LadCardGrid`, `LadSidebar`, `LadHint` and `LadCoachMark`.
[`docs/using-windows.md`](docs/using-windows.md) shows `WindowGeometry`, `LadWindowFrame`, `LadSplash`, `LadStatusPill`, the monitors and `DiagnosticReport`.
[`docs/using-text.md`](docs/using-text.md) shows `Fonts`, `TextZoom` and `LadFontPicker`.
[`docs/using-plot.md`](docs/using-plot.md) shows `LadPlot`, in its own module: many samples on a canvas, with zoom, pan and measurement lines.
[`docs/languages.md`](docs/languages.md) shows how the components speak another language (English and Spanish are in).
[`design/direction.md`](design/direction.md) says what Ladrillo is and how its components are layered;
[`PLAN.md`](PLAN.md) says what comes when.

## Quick start

Add it to your app, from Maven Central. There is nothing to clone or build:

```kotlin
// build.gradle.kts
implementation("co.vimagox.ladrillo:ladrillo:0.1.0")
```

```java
import co.vimagox.ladrillo.field.LadTextField;

LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");
weight.setValue(2.5);       // 2.5, with kg inside the box
```

The field is a `TextField`: put it anywhere one goes. [Getting started](docs/getting-started.md) has Maven, the look, and how to
build components of your own on Ladrillo.

With an agent, in your app's folder:

```text
Add Ladrillo to this app, following https://vimagox.dev/ladrillo/docs/getting-started.html and
https://vimagox.dev/ladrillo/docs/using-fields.html: co.vimagox.ladrillo:ladrillo:0.1.0, from Maven Central. Find a field where
people type a number, make it a LadTextField with its unit and its limits, and run the build. Tell me what changed, and which
other fields would gain from the same.
```

Other ways to start:

- **You are starting an app**: [Cimiento](https://vimagox.dev/cimiento/) makes one with Ladrillo already in it.
- **You only want to look**: every component is online, in [the catalog](https://vimagox.dev/ladrillo/catalog/).
- **You want to try them running**: open Ladrillo's workbench, from a clone, as [below](#building).

## Building

Ladrillo is built with [Abanico](https://github.com/vimagox/abanico), the workbench where each component is shown in all its
variants and checked before it comes into the library; the build takes Abanico from Maven Central. Gradle runs on Java 17 to 25
(the wrapper is Gradle 9; set `JAVA_HOME` to one of them), whatever Java the build compiles and tests with:

```sh
git clone https://github.com/vimagox/ladrillo.git
cd ladrillo
./gradlew build                         # Java 8 (a JDK that bundles JavaFX: Liberica Full, Zulu FX)
./gradlew build -Pladrillo.java=21      # or 17, 25 with OpenJFX
./gradlew :ladrillo-workbench:run       # the workbench
```

To work on Abanico at the same time, build it from a clone instead: `-Pabanico.source=../abanico` (and `-Pabanico.java=` the
same as `-Pladrillo.java`, as that build has its own setting).

| Module | What it is |
|---|---|
| `ladrillo` | The library: what apps depend on (`co.vimagox.ladrillo:ladrillo`). Java 8 bytecode, no dependency but JavaFX. |
| `ladrillo-plot` | The plot (`co.vimagox.ladrillo:ladrillo-plot`): many samples drawn on a canvas. A module of its own, as most apps never need it. |
| `ladrillo-variants` | Every component in all its variants (`co.vimagox.ladrillo:ladrillo-variants`), for an [Abanico](https://github.com/vimagox/abanico) workbench: add it to yours and Ladrillo's components show beside your own. |
| `ladrillo-workbench` | Ladrillo's own workbench: the variants, to try them, with Abanico's checks (each variant builds and is accessible), and the style tests. |
| `ladrillo-site` | The site, vimagox.dev/ladrillo: `site/` and `docs/` rendered, with the workbench's catalog (`./gradlew :ladrillo-site:site`). Never published. |

`ladrillo`, `ladrillo-plot` and `ladrillo-variants` are published to Maven Central in the group `co.vimagox.ladrillo`: see
[`RELEASING.md`](RELEASING.md).

Ladrillo's siblings are [Huella](https://vimagox.dev/huella/), which records what a person does in a JavaFX app as readable steps and
plays them back, and [Cimiento](https://vimagox.dev/cimiento/), a command line that makes a JavaFX app with Ladrillo, Huella
and Abanico wired together.

## License

MIT
