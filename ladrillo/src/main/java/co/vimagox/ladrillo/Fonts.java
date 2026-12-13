package co.vimagox.ladrillo;

import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fonts an app brings with it, loaded so that a stylesheet can use them, and what a family really has.
 *
 * <p>JavaFX leaves the hard parts to each app: {@code Font.loadFont} answers {@code null} when it fails, and says nothing
 * else; the name a stylesheet must use is the family inside the file, not the file's; a bold or italic face that was
 * never loaded quietly falls back to the regular one; a font must be loaded before the stylesheet that names it is
 * applied; and {@code @font-face} is unreliable on JavaFX 8. {@link #load(Class, String...)} loads a family's faces once,
 * fails loudly naming the face that did not load, and gives the family's name; {@link #hasBold(String)} and
 * {@link #hasItalic(String)} say whether those faces exist; {@link #firstAvailable(String...)} picks the first family
 * the system has, as a stylesheet cannot list fallbacks.
 *
 * <p>Ladrillo brings no fonts of its own.
 */
public final class Fonts {

    private static final Map<String, Font> loaded = new ConcurrentHashMap<>();
    private static final Font NONE = Font.font(12);

    private Fonts() {
    }

    /**
     * Loads the faces of one family from resources found from {@code owner} ({@code "fonts/Inter-Regular.ttf"},
     * {@code "fonts/Inter-Bold.ttf"}), each once however often it is called, and returns the family's name, the one a
     * stylesheet uses. Call it before the stylesheets that use it are applied: in {@code init()} or at the start of
     * {@code start()}.
     *
     * @throws IllegalArgumentException naming the resource that is missing or is not a font, or when the faces are of
     *                                  more than one family
     */
    public static String load(Class<?> owner, String... resources) {
        if (resources.length == 0) {
            throw new IllegalArgumentException("No faces to load");
        }
        URL[] urls = new URL[resources.length];
        for (int i = 0; i < resources.length; i++) {
            urls[i] = owner.getResource(resources[i]);
            if (urls[i] == null) {
                throw new IllegalArgumentException("No font at " + resources[i] + " (from " + owner.getName() + ")");
            }
        }
        return load(resources, urls);
    }

    /** Loads the faces at {@code urls}, named {@code names} in errors. */
    static String load(String[] names, URL[] urls) {
        String family = null;
        for (int i = 0; i < urls.length; i++) {
            String u = urls[i].toExternalForm();
            Font font = loaded.computeIfAbsent(u, x -> {
                Font f = Font.loadFont(x, 12);
                return f == null ? NONE : f;
            });
            String f = font.getFamily();
            if (font == NONE) {
                loaded.remove(u);
                throw new IllegalArgumentException("Not a font JavaFX can read: " + names[i]);
            }
            if (family != null && !family.equals(f)) {
                throw new IllegalArgumentException("Faces of two families: " + family + " and " + f + " (" + names[i]
                        + ")");
            }
            family = f;
        }
        return family;
    }

    /**
     * Every family: the system's and those loaded through {@link #load(Class, String...)}, which JavaFX's own list
     * leaves out; sorted, each once.
     */
    public static List<String> families() {
        java.util.TreeSet<String> all = new java.util.TreeSet<>(Font.getFamilies());
        for (Font f : loaded.values()) {
            if (f != NONE) {
                all.add(f.getFamily());
            }
        }
        return new ArrayList<>(all);
    }

    /** Whether the system has {@code family}, or it was loaded. */
    public static boolean has(String family) {
        return families().contains(family);
    }

    /** The faces of {@code family}, by their full names ("Inter Bold"); none when there is no such family. */
    public static List<String> faces(String family) {
        java.util.TreeSet<String> all = new java.util.TreeSet<>(Font.getFontNames(family));
        for (Font f : loaded.values()) {
            if (f != NONE && f.getFamily().equals(family)) {
                all.add(f.getName());
            }
        }
        return new ArrayList<>(all);
    }

    /** Whether {@code family} has a bold face, rather than falling back to its regular one. */
    public static boolean hasBold(String family) {
        Font f = Font.font(family, FontWeight.BOLD, 12);
        return f.getFamily().equals(family) && weighty(f.getStyle());
    }

    /** Whether {@code family} has an italic face, rather than falling back to an upright one. */
    public static boolean hasItalic(String family) {
        Font f = Font.font(family, FontPosture.ITALIC, 12);
        String s = f.getStyle().toLowerCase(java.util.Locale.ROOT);
        return f.getFamily().equals(family) && (s.contains("italic") || s.contains("oblique"));
    }

    private static boolean weighty(String style) {
        String s = style.toLowerCase(java.util.Locale.ROOT);
        return s.contains("bold") || s.contains("black") || s.contains("heavy");
    }

    /** The first of {@code families} that is there, or the default font's family when none is. */
    public static String firstAvailable(String... families) {
        List<String> all = families();
        for (String f : families) {
            if (all.contains(f)) {
                return f;
            }
        }
        return Font.getDefault().getFamily();
    }
}
