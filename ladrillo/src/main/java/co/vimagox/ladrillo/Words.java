package co.vimagox.ladrillo;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * The words Ladrillo's components write themselves (messages, prompts, accessible text), in the app's language.
 *
 * <p>An app in English does nothing. The language is the JVM's display locale unless {@link #setLocale(Locale)} picks
 * another. Ladrillo has English and Spanish; an app adds its own words or languages with {@link #addBundle(Function)},
 * or one sentence with {@link #put(String, String)}, and its words win over Ladrillo's, key by key. A component asks for
 * a word when it writes it, so a message made after a change of language is in the new one.
 *
 * <p>Values go in by position ({@code {0}}, {@code {1}}); nothing else in a sentence is special, an apostrophe included.
 */
public final class Words {

    private static final String BASE = "words";

    private static volatile Locale locale;
    private static final List<Function<Locale, ResourceBundle>> bundles = new CopyOnWriteArrayList<>();
    private static final Map<String, String> sentences = new ConcurrentHashMap<>();
    private static final Map<Locale, Properties> own = new ConcurrentHashMap<>();

    private Words() {
    }

    /** The sentence for {@code key} in the current language, with {@code values} in place of {@code {0}}, {@code {1}} ... */
    public static String get(String key, Object... values) {
        return fill(sentence(key), values);
    }

    /** The language the words are in: the one set, or else the JVM's display locale. */
    public static Locale getLocale() {
        Locale l = locale;
        return l != null ? l : Locale.getDefault(Locale.Category.DISPLAY);
    }

    /** Picks the language; {@code null} follows the JVM's display locale again. */
    public static void setLocale(Locale value) {
        locale = value;
    }

    /**
     * Adds an app's words, looked up before Ladrillo's and before the bundles added earlier: {@code bundles} gives the
     * bundle for a language ({@code locale -> ResourceBundle.getBundle("com.example.words", locale)}), or throws
     * {@link MissingResourceException} when there is none. A key it does not have falls back to the next. Returns what
     * takes it away again.
     */
    public static Runnable addBundle(Function<Locale, ResourceBundle> bundles) {
        Words.bundles.add(0, bundles);
        return () -> Words.bundles.remove(bundles);
    }

    /** One sentence of the app's for {@code key}, in every language; {@code null} takes it away. It beats every bundle. */
    public static void put(String key, String sentence) {
        if (sentence == null) {
            sentences.remove(key);
        } else {
            sentences.put(key, sentence);
        }
    }

    /** Takes away every bundle and sentence of the app's, and follows the JVM's locale again: for tests. */
    public static void reset() {
        bundles.clear();
        sentences.clear();
        locale = null;
    }

    private static String sentence(String key) {
        String s = sentences.get(key);
        if (s != null) {
            return s;
        }
        Locale l = getLocale();
        for (Function<Locale, ResourceBundle> b : bundles) {
            try {
                ResourceBundle bundle = b.apply(l);
                if (bundle != null && bundle.containsKey(key)) {
                    return bundle.getString(key);
                }
            } catch (MissingResourceException e) {
                // this one has no words for the language: the next
            }
        }
        for (Locale candidate : new Locale[]{l, new Locale(l.getLanguage()), Locale.ROOT}) {
            String found = ownWords(candidate).getProperty(key);
            if (found != null) {
                return found;
            }
        }
        return key;          // a key with no sentence shows as itself, so it is seen and fixed
    }

    /** Ladrillo's own words for exactly {@code l}, read once; never another language's, as a bundle's fallback would. */
    static Properties ownWords(Locale l) {
        return own.computeIfAbsent(l, x -> {
            Properties p = new Properties();
            String name = x.toString().isEmpty() ? BASE + ".properties" : BASE + "_" + x + ".properties";
            try (InputStream in = Words.class.getResourceAsStream(name)) {
                if (in != null) {
                    try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        p.load(r);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + name, e);
            }
            return p;
        });
    }

    private static String fill(String sentence, Object[] values) {
        if (values == null || values.length == 0 || sentence.indexOf('{') < 0) {
            return sentence;
        }
        StringBuilder out = new StringBuilder(sentence.length() + 16);
        int i = 0;
        while (i < sentence.length()) {
            char c = sentence.charAt(i);
            int close = c == '{' ? sentence.indexOf('}', i) : -1;
            if (close > i + 1) {
                String n = sentence.substring(i + 1, close);
                if (n.chars().allMatch(Character::isDigit)) {
                    int at = Integer.parseInt(n);
                    out.append(at < values.length ? String.valueOf(values[at]) : sentence.substring(i, close + 1));
                    i = close + 1;
                    continue;
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }
}
