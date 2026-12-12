package co.vimagox.ladrillo.submit;

/**
 * How a {@link Submission} came back to idle: why, what was asked for, and what the value is now.
 *
 * @param <T> the value's type
 */
public final class Settlement<T> {

    /** Why a submission settled. */
    public enum Reason {
        /** The other side answered with the value asked for. */
        CONFIRMED,
        /** The other side answered with another value than the one asked for. */
        CORRECTED,
        /** The other side changed the value with no request out (a refresh). */
        UPDATED,
        /** No answer came in time: the value is what was answered last. */
        TIMED_OUT,
        /** The sender threw: the request is dropped. */
        FAILED,
        /** The request was cancelled from code. */
        CANCELLED;

        /** Whether the value is now what the other side said (CONFIRMED, CORRECTED, UPDATED), not the old one kept. */
        public boolean isAnswer() {
            return this == CONFIRMED || this == CORRECTED || this == UPDATED;
        }
    }

    private final Reason reason;
    private final T requested;
    private final T value;
    private final Throwable error;

    Settlement(Reason reason, T requested, T value, Throwable error) {
        this.reason = reason;
        this.requested = requested;
        this.value = value;
        this.error = error;
    }

    public Reason getReason() {
        return reason;
    }

    /** What was asked for; {@code null} for {@link Reason#UPDATED}, where nothing was. */
    public T getRequested() {
        return requested;
    }

    /** The answered value, now. */
    public T getValue() {
        return value;
    }

    /** What the sender threw, for {@link Reason#FAILED}; {@code null} otherwise. */
    public Throwable getError() {
        return error;
    }

    @Override
    public String toString() {
        return reason + (requested != null ? " (asked " + requested + ")" : "") + ": " + value;
    }
}
