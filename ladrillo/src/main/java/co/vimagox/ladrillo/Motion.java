package co.vimagox.ladrillo;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.util.Duration;

/**
 * The one switch for motion: every fade and slide in Ladrillo asks it for its length, so turning it off makes them
 * instant, for a person who asks for less motion, for tests, or for a slow machine. Timing that is not motion (a delay
 * before a spinner shows) does not ask it.
 */
public final class Motion {

    private static final BooleanProperty ENABLED = new SimpleBooleanProperty(Motion.class, "enabled", true);

    private Motion() {
    }

    /** Whether motion is on: on by default. */
    public static BooleanProperty enabledProperty() {
        return ENABLED;
    }

    public static boolean isEnabled() {
        return ENABLED.get();
    }

    public static void setEnabled(boolean on) {
        ENABLED.set(on);
    }

    /** {@code length} while motion is on, zero when off. */
    public static Duration of(Duration length) {
        return isEnabled() ? length : Duration.ZERO;
    }
}
