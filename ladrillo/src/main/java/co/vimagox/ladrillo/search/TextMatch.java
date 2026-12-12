package co.vimagox.ladrillo.search;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * What a match is: one rule for every search on a screen, so a list, a tree and a page agree on what a query finds.
 *
 * <p>The query is split into words at spaces; a text matches when it contains every word, in any order, case aside
 * ({@code "rate max"} finds {@code "Max rate"}). {@link #ignoringSeparators()} also sets spaces, underscores and hyphens
 * aside, in the query and the text, which are then compared as one run of letters ({@code "maxrate"} finds
 * {@code "max_rate"} and {@code "Max Rate"}). {@link #ignoringAccents()} sets accents aside ({@code "cafe"} finds
 * {@code "Café"}). {@link #spans(String)} says where the words are, in the text as given, for whoever marks them.
 *
 * <p>A blank query matches every text, and marks nothing. Immutable, and free of JavaFX: a long search may run off the FX
 * thread.
 */
public final class TextMatch {

    /** Where a match is in a text: from {@code start}, up to {@code end} (excluded). */
    public static final class Span {
        private final int start;
        private final int end;

        Span(int start, int end) {
            this.start = start;
            this.end = end;
        }

        public int getStart() {
            return start;
        }

        public int getEnd() {
            return end;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Span && ((Span) o).start == start && ((Span) o).end == end;
        }

        @Override
        public int hashCode() {
            return 31 * start + end;
        }

        @Override
        public String toString() {
            return "[" + start + ", " + end + ")";
        }
    }

    private final String query;
    private final boolean separators;
    private final boolean accents;
    private final List<String> words;

    private TextMatch(String query, boolean ignoreSeparators, boolean ignoreAccents) {
        this.query = query == null ? "" : query;
        this.separators = ignoreSeparators;
        this.accents = ignoreAccents;
        List<String> w = new ArrayList<>();
        if (ignoreSeparators) {
            String folded = fold(this.query).text;
            if (!folded.isEmpty()) {
                w.add(folded);
            }
        } else {
            for (String part : this.query.trim().split("\\s+")) {
                String folded = fold(part).text;
                if (!folded.isEmpty()) {
                    w.add(folded);
                }
            }
        }
        this.words = Collections.unmodifiableList(w);
    }

    /** The match for {@code query}: every word of it, in any order, case aside. {@code null} is a blank query. */
    public static TextMatch of(String query) {
        return new TextMatch(query, false, false);
    }

    /** The same match, with spaces, underscores and hyphens set aside: the query is one run of letters. */
    public TextMatch ignoringSeparators() {
        return new TextMatch(query, true, accents);
    }

    /** The same match, with accents set aside: {@code "e"} finds {@code "é"}. */
    public TextMatch ignoringAccents() {
        return new TextMatch(query, separators, true);
    }

    /** The query as given. */
    public String getQuery() {
        return query;
    }

    /** Whether the query has no words: it then matches every text. */
    public boolean isBlank() {
        return words.isEmpty();
    }

    /** Whether {@code text} has every word of the query. A {@code null} text matches only a blank query. */
    public boolean matches(String text) {
        if (words.isEmpty()) {
            return true;
        }
        if (text == null) {
            return false;
        }
        String folded = fold(text).text;
        for (String word : words) {
            if (!folded.contains(word)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Where the words of the query are in {@code text}, every place each is found, in order and joined where they touch or
     * overlap; empty when the text does not match, or the query is blank.
     */
    public List<Span> spans(String text) {
        if (words.isEmpty() || text == null || !matches(text)) {
            return Collections.emptyList();
        }
        Folded f = fold(text);
        boolean[] marked = new boolean[text.length()];
        for (String word : words) {
            int from = 0;
            int at;
            while ((at = f.text.indexOf(word, from)) >= 0) {
                int start = f.origin[at];
                int end = f.origin[at + word.length() - 1] + 1;
                // a separator inside the match (ignoring separators) is part of it, as the text shows it
                for (int i = start; i < end; i++) {
                    marked[i] = true;
                }
                from = at + 1;
            }
        }
        List<Span> spans = new ArrayList<>();
        int i = 0;
        while (i < marked.length) {
            if (marked[i]) {
                int start = i;
                while (i < marked.length && marked[i]) {
                    i++;
                }
                spans.add(new Span(start, i));
            } else {
                i++;
            }
        }
        return spans;
    }

    // ---- folding

    /** A text folded for comparing, and for each of its chars, the index of the char of the text it came from. */
    private static final class Folded {
        final String text;
        final int[] origin;

        Folded(String text, int[] origin) {
            this.text = text;
            this.origin = origin;
        }
    }

    private Folded fold(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int[] origin = new int[text.length() * 2 + 4];
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (separators && (Character.isWhitespace(c) || c == '_' || c == '-')) {
                continue;
            }
            String s = String.valueOf(c);
            if (accents) {
                s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
            }
            s = s.toLowerCase(Locale.ROOT);
            for (int k = 0; k < s.length(); k++) {
                if (out.length() == origin.length) {
                    int[] bigger = new int[origin.length * 2];
                    System.arraycopy(origin, 0, bigger, 0, origin.length);
                    origin = bigger;
                }
                origin[out.length()] = i;
                out.append(s.charAt(k));
            }
        }
        return new Folded(out.toString(), origin);
    }

    @Override
    public String toString() {
        return "TextMatch[" + query + (separators ? ", ignoring separators" : "") + (accents ? ", ignoring accents" : "") + "]";
    }
}
