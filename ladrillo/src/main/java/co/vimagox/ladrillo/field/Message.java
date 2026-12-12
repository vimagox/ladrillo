package co.vimagox.ladrillo.field;

import java.util.Objects;

/** What a check says about a value: its text, for a person, and how much it matters. */
public final class Message {

    /** How much a message matters: an error stops a commit; a warning and an info do not. */
    public enum Severity { ERROR, WARNING, INFO }

    private final Severity severity;
    private final String text;

    private Message(Severity severity, String text) {
        this.severity = Objects.requireNonNull(severity);
        this.text = Objects.requireNonNull(text);
    }

    public static Message error(String text) {
        return new Message(Severity.ERROR, text);
    }

    public static Message warning(String text) {
        return new Message(Severity.WARNING, text);
    }

    public static Message info(String text) {
        return new Message(Severity.INFO, text);
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getText() {
        return text;
    }

    public boolean isError() {
        return severity == Severity.ERROR;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Message && ((Message) o).severity == severity && ((Message) o).text.equals(text);
    }

    @Override
    public int hashCode() {
        return severity.hashCode() * 31 + text.hashCode();
    }

    @Override
    public String toString() {
        return severity + ": " + text;
    }
}
