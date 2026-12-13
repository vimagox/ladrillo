package co.vimagox.ladrillo;

import java.util.HashMap;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * Where a component keeps what it remembers between runs (a panel's width, a window's place), as text under a key.
 * A store that cannot be read or written is ignored, never an error: the component starts from its defaults.
 */
public interface StateStore {

    /** The text under {@code key}, or {@code null}. */
    String get(String key);

    /** Keeps {@code value} under {@code key}; {@code null} removes it. */
    void put(String key, String value);

    /** A store in {@code node} of Java's preferences, flushed on every write; use a node of the app's own. */
    static StateStore preferences(Preferences node) {
        return new StateStore() {
            @Override
            public String get(String key) {
                try {
                    return node.get(key, null);
                } catch (RuntimeException e) {
                    return null;
                }
            }

            @Override
            public void put(String key, String value) {
                try {
                    if (value == null) {
                        node.remove(key);
                    } else {
                        node.put(key, value);
                    }
                    node.flush();
                } catch (Exception e) {
                    // a store that cannot be written is ignored
                }
            }
        };
    }

    /** A store that lasts as long as the app: for tests, or for state not worth keeping. */
    static StateStore inMemory() {
        Map<String, String> values = new HashMap<>();
        return new StateStore() {
            @Override
            public String get(String key) {
                return values.get(key);
            }

            @Override
            public void put(String key, String value) {
                if (value == null) {
                    values.remove(key);
                } else {
                    values.put(key, value);
                }
            }
        };
    }
}
