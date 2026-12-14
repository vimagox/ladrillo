// The variants of every component in :ladrillo and :ladrillo-plot, as Abanico VariantSets (META-INF/services), each naming its
// library(): published as ladrillo-variants, so another app's workbench shows Ladrillo's components beside its own. Ladrillo's
// own workbench (:ladrillo-workbench) shows and checks them.
plugins {
    id("ladrillo-published")
}

description = "Ladrillo's variants: every component in all its variants, for an Abanico workbench."

dependencies {
    api(project(":ladrillo"))
    api(project(":ladrillo-plot"))
    api(libs.abanico.api)
}
