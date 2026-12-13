package co.vimagox.ladrillo.diagnostics;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * How many windows are open and how many nodes each holds, now: the JavaFX signs of a leak, which a profiler does not
 * name. A count that only ever grows, as the person opens and closes the same view, is a view that is never let go.
 *
 * <p>{@link #take()} counts every window, on JavaFX 9 and later; on JavaFX 8, which cannot list them, it counts none and
 * is not {@link #isComplete() complete}, and {@link #of(Collection)} counts the windows the app gives. Take it on the UI
 * thread.
 */
public final class SceneCensus {

    /** One window: its title (or its kind), whether it is showing, and its nodes. */
    public static final class Entry {
        private final String name;
        private final boolean showing;
        private final int nodes;

        Entry(String name, boolean showing, int nodes) {
            this.name = name;
            this.showing = showing;
            this.nodes = nodes;
        }

        public String getName() {
            return name;
        }

        public boolean isShowing() {
            return showing;
        }

        public int getNodes() {
            return nodes;
        }

        @Override
        public String toString() {
            return name + ": " + nodes + " nodes" + (showing ? "" : " (hidden)");
        }
    }

    private final List<Entry> entries;
    private final boolean complete;

    private SceneCensus(List<Entry> entries, boolean complete) {
        this.entries = Collections.unmodifiableList(entries);
        this.complete = complete;
    }

    /** Every window JavaFX has; none on JavaFX 8, where it cannot list them. */
    public static SceneCensus take() {
        try {
            Object all = Window.class.getMethod("getWindows").invoke(null);
            List<Window> windows = new ArrayList<>();
            for (Object w : (Collection<?>) all) {
                windows.add((Window) w);
            }
            return new SceneCensus(entries(windows), true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return new SceneCensus(new ArrayList<>(), false);
        }
    }

    /** The windows given. */
    public static SceneCensus of(Collection<? extends Window> windows) {
        return new SceneCensus(entries(windows), true);
    }

    private static List<Entry> entries(Collection<? extends Window> windows) {
        List<Entry> out = new ArrayList<>();
        for (Window w : windows) {
            Scene s = w.getScene();
            out.add(new Entry(name(w), w.isShowing(), s == null || s.getRoot() == null ? 0 : countNodes(s.getRoot())));
        }
        return out;
    }

    private static String name(Window w) {
        if (w instanceof Stage && ((Stage) w).getTitle() != null && !((Stage) w).getTitle().isEmpty()) {
            return ((Stage) w).getTitle();
        }
        return w instanceof PopupWindow ? "Popup " + w.getClass().getSimpleName() : w.getClass().getSimpleName();
    }

    /** The nodes under {@code root}, itself and the parts of controls' skins included. */
    public static int countNodes(Node root) {
        int n = 0;
        Deque<Node> todo = new ArrayDeque<>();
        todo.push(root);
        while (!todo.isEmpty()) {
            Node node = todo.pop();
            n++;
            if (node instanceof Parent) {
                for (Node c : ((Parent) node).getChildrenUnmodifiable()) {
                    todo.push(c);
                }
            }
            if (node instanceof SubScene && ((SubScene) node).getRoot() != null) {
                todo.push(((SubScene) node).getRoot());
            }
        }
        return n;
    }

    /** The windows counted. */
    public List<Entry> getEntries() {
        return entries;
    }

    /** The nodes of every window counted. */
    public int getNodeCount() {
        return entries.stream().mapToInt(Entry::getNodes).sum();
    }

    /** Whether every window was counted: false from {@link #take()} on JavaFX 8. */
    public boolean isComplete() {
        return complete;
    }

    @Override
    public String toString() {
        if (!complete) {
            return "Windows cannot be listed on this JavaFX";
        }
        StringBuilder b = new StringBuilder(entries.size() + " windows, " + getNodeCount() + " nodes");
        for (Entry e : entries) {
            b.append(System.lineSeparator()).append("  ").append(e);
        }
        return b.toString();
    }
}
