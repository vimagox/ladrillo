package co.vimagox.ladrillo.field;

import co.vimagox.abanico.Catalog;
import co.vimagox.abanico.ComponentSpec;
import co.vimagox.abanico.VariantSet;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

/** A password: hidden, shown by its button, a Caps Lock warning, the checks of any field. */
public final class LadPasswordFieldVariants implements VariantSet {

    /** Ladrillo's, so another workbench that has these variants from a jar shows them in a group of that name. */
    @Override
    public String library() {
        return "Ladrillo";
    }

    @Override
    public void describe(Catalog catalog) {
        ComponentSpec field = catalog.component("Controls", "Fields", "LadPasswordField")
                .description("A password: hidden, with a button that shows it until the focus leaves, a warning while "
                        + "Caps Lock is on, and the checks, messages and commits of every Ladrillo field. Never copied, and "
                        + "marked so a recorder leaves it out.");
        field.variantWith("Sign in and a new password", ctx -> {
            ObservableValue<Boolean> revealable = ctx.bool("Can be shown", true);
            LadTextField<String> name = LadTextField.forText();
            name.setPromptText("Name");
            LadPasswordField password = new LadPasswordField();
            password.setLabel("Password");
            password.setPromptText("Password");
            password.revealableProperty().bind(revealable);
            Button signIn = new Button("Sign in");
            signIn.setDefaultButton(true);
            Label said = new Label();
            signIn.setOnAction(e -> {
                said.setText(password.getValue().isEmpty() ? "No password" : "Signed in; the field forgot it");
                password.forget();
            });
            LadPasswordField fresh = new LadPasswordField();
            fresh.setLabel("New password");
            fresh.validate("long", Validators.rule(s -> s != null && s.length() >= 8,
                    Message.error("At least 8 characters")));
            fresh.validate("guessable", Validators.rule(s -> s == null || !s.toLowerCase().contains("password"),
                    Message.warning("Easy to guess")));
            fresh.setCommitHandler(v -> {
                ctx.emit("new password", v.length() + " characters");
                return true;
            });
            LadPasswordField pending = new LadPasswordField();
            pending.setLabel("Pending");
            pending.setText("sent already");
            pending.setPending(true);
            LadPasswordField disabled = new LadPasswordField();
            disabled.setLabel("Disabled");
            disabled.setText("can't touch");
            disabled.setDisable(true);
            ctx.watch("caps lock", password.capsLockProperty());
            ctx.watch("shown", password.revealedProperty());
            GridPane g = new GridPane();
            g.setHgap(12);
            g.setVgap(10);
            g.setPadding(new Insets(16));
            g.addRow(0, new Label("Name"), name);
            g.addRow(1, new Label("Password"), password);
            g.addRow(2, new Label(""), signIn, said);
            g.addRow(3, new Label("New password"), fresh);
            g.addRow(4, new Label("Pending"), pending);
            g.addRow(5, new Label("Disabled"), disabled);
            return g;
        }).description("Type a password and press the eye: it shows, the caret where it was; Tab away and it hides "
                + "again. Turn Caps Lock on and type: a warning. The new password is checked as typed and sent only on "
                + "Enter, never by leaving. Sign in clears the password.");
    }
}
