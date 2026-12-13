// A plot for many samples, drawn on a canvas: a module of its own, as most apps never need it. Java 8 bytecode, no
// dependency but JavaFX and Ladrillo.
plugins {
    id("ladrillo-java-library")
}

description = "Ladrillo's plot: many samples on a canvas, with axes, zoom, pan and measurement lines."

dependencies {
    api(project(":ladrillo"))
}
