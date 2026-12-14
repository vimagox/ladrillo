package co.vimagox.ladrillo.workbench;

import co.vimagox.abanico.app.Abanico;

/** Shows Ladrillo's components in all their variants: {@code ./gradlew :ladrillo-workbench:run}. */
public final class Workbench {

    private Workbench() {
    }

    public static void main(String[] args) {
        Abanico.create()
                .title("Ladrillo workbench")
                // the brand book's brick wordmark (copied from brand/ into ladrillo-variants): the second for the dark app
                .brand("Ladrillo", "/co/vimagox/ladrillo/variants/ladrillo-brick-wordmark-light.png",
                        "/co/vimagox/ladrillo/variants/ladrillo-brick-wordmark-dark.png")
                .sourceRoot("src/main/java")
                .theme("Dark", "/co/vimagox/ladrillo/workbench/dark.css")
                // Accept on each component's page writes the file; a person accepts, never an agent (AGENTS.md)
                .accepted("abanico/accepted.txt")
                .toAccept("0.1", "abanico/0.1.txt")
                .launch(args);
    }
}
