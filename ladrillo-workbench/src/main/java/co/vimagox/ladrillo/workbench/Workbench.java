package co.vimagox.ladrillo.workbench;

import co.vimagox.abanico.app.Abanico;

/** Shows Ladrillo's components in all their variants: {@code ./gradlew :ladrillo-workbench:run}. */
public final class Workbench {

    private Workbench() {
    }

    public static void main(String[] args) {
        Abanico.create()
                .title("Ladrillo workbench")
                .sourceRoot("src/main/java")
                .checks("src/test/abanico", "build/abanico")
                .launch(args);
    }
}
