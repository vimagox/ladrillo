package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.search.TextMatch;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class PickerFilterTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /**
     * Settings > (Display > Brightness, Night light; Sound > Volume, Output), Help > (About, Shortcuts). Each page has
     * words the tree does not show.
     */
    private static final class Tree {
        final TreeItem<String> root = new TreeItem<>("Settings");
        final TreeItem<String> display = branch("Display");
        final TreeItem<String> brightness = new TreeItem<>("Brightness", new Label("*"));
        final TreeItem<String> night = new TreeItem<>("Night light");
        final TreeItem<String> sound = branch("Sound");
        final TreeItem<String> volume = new TreeItem<>("Volume");
        final TreeItem<String> output = new TreeItem<>("Output");
        final TreeItem<String> help = branch("Help");
        final TreeItem<String> about = new TreeItem<>("About");
        final TreeItem<String> shortcuts = new TreeItem<>("Shortcuts");
        final TreeView<String> view = new TreeView<>(root);
        final Map<String, List<String>> hidden = new HashMap<>();
        final PickerFilter<String> filter = PickerFilter.attach(view);

        Tree() {
            display.getChildren().addAll(brightness, night);
            sound.getChildren().addAll(volume, output);
            help.getChildren().addAll(about, shortcuts);
            root.getChildren().addAll(display, sound, help);
            root.setExpanded(true);
            display.setExpanded(true);          // sound and help closed
            hidden.put("Brightness", Arrays.asList("Auto brightness", "Contrast"));
            hidden.put("Output", Arrays.asList("Speakers", "Headphones"));
            hidden.put("Shortcuts", Arrays.asList("Keyboard shortcuts"));
            filter.setWords(i -> {
                List<String> w = new ArrayList<>();
                w.add(i.getValue());
                w.addAll(hidden.getOrDefault(i.getValue(), Collections.<String>emptyList()));
                return w;
            });
        }

        private static TreeItem<String> branch(String name) {
            return new TreeItem<>(name);
        }

        String shown() {
            return shown(root);
        }

        private String shown(TreeItem<String> i) {
            if (i.getChildren().isEmpty()) {
                return i.getValue();
            }
            return i.getValue() + (i.isExpanded() ? "" : "(closed)") + i.getChildren().stream().map(this::shown)
                    .collect(Collectors.joining(" ", "[", "]"));
        }
    }

    @Test
    public void showsTheMatchesAndTheWayToThemOpened() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            TreeItem<String> first = t.filter.filter("vol");
            assertSame(t.volume, first);
            assertEquals("Settings[Sound[Volume]]", t.shown());
            assertTrue(t.filter.isFiltering());
            return null;
        });
    }

    @Test
    public void wordsTheTreeDoesNotShow() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            t.filter.filter("headphones");
            assertEquals("Settings[Sound[Output]]", t.shown());
            t.filter.filter("contrast auto");
            assertEquals("every word, from any of its words", "Settings[Display[Brightness]]", t.shown());
            return null;
        });
    }

    @Test
    public void aBranchThatMatchesShowsAllItsChildrenUnlessTurnedOff() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            t.filter.filter("sound");
            assertEquals("Settings[Sound[Volume Output]]", t.shown());
            t.filter.setKeepsChildrenOfMatch(false);
            t.filter.filter("sound");
            assertEquals("Settings[Sound]", t.shown());
            return null;
        });
    }

    @Test
    public void clearingGivesTheTreeBackAsItWas() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            String before = t.shown();
            t.view.getSelectionModel().select(t.night);
            t.filter.filter("vol");
            t.filter.filter("short");
            assertSame("filtered out, still known", t.night, t.filter.getSelectionBefore());
            t.filter.clear();
            assertEquals("the same items, open and closed as they were", before, t.shown());
            assertSame("the same objects", t.brightness, t.display.getChildren().get(0));
            assertNotNull("graphics kept", t.brightness.getGraphic());
            assertSame("the selection as it was", t.night, t.view.getSelectionModel().getSelectedItem());
            assertFalse(t.filter.isFiltering());
            t.filter.filter("");
            assertEquals("a blank query clears", before, t.shown());
            return null;
        });
    }

    @Test
    public void aRowChosenWhileFilteredStaysAndTheFiltersOwnPickDoesNot() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            t.view.getSelectionModel().select(t.night);
            StringProperty query = new SimpleStringProperty("");
            t.filter.bindTo(query);
            query.set("ou");
            assertSame("the first match is selected", t.filter.find(v -> v.equals("Sound")),
                    t.view.getSelectionModel().getSelectedItem());
            query.set("");
            assertSame("the filter's pick is not the person's: as before", t.night, t.view.getSelectionModel().getSelectedItem());
            query.set("help");
            assertSame(t.help, t.view.getSelectionModel().getSelectedItem());
            t.view.getSelectionModel().select(t.shortcuts);
            query.set("");
            assertSame("the person's choice stays", t.shortcuts, t.view.getSelectionModel().getSelectedItem());
            assertTrue("and in sight", t.help.isExpanded());
            return null;
        });
    }

    @Test
    public void wordsMayChangeAndAreReadAtTheNextQuery() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            assertNull(t.filter.filter("bluetooth"));
            assertEquals("Settings", t.shown());
            t.hidden.put("Output", Arrays.asList("Bluetooth"));
            assertSame(t.output, t.filter.filter("bluetooth"));
            return null;
        });
    }

    @Test
    public void theWholeTreeIsReachableWhileFiltered() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            t.filter.filter("vol");
            assertSame(t.about, t.filter.find(v -> v.equals("About")));
            assertFalse(t.filter.isShown(t.about));
            assertTrue(t.filter.isShown(t.volume));
            assertFalse(t.filter.select(t.about));
            assertTrue(t.filter.select(t.volume));
            assertSame(t.volume, t.view.getSelectionModel().getSelectedItem());
            return null;
        });
    }

    @Test
    public void oneMatchPerWordInTheTreesOrder() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            t.filter.filter("help");
            List<PickerFilter.Match<String>> m = t.filter.matches("ou", 0);
            assertEquals(Arrays.asList("Sound", "Output", "About"),
                    m.stream().map(PickerFilter.Match::getWord).collect(Collectors.toList()));
            assertSame("hidden by the filter, found all the same", t.output, m.get(1).getItem());
            assertEquals(1, m.get(0).getSpans().get(0).getStart());
            assertEquals(3, m.get(0).getSpans().get(0).getEnd());
            List<PickerFilter.Match<String>> short_ = t.filter.matches("shortcuts", 0);
            assertEquals("one per word: a page found by two of its words is two", 2, short_.size());
            assertSame(short_.get(0).getItem(), short_.get(1).getItem());
            assertEquals(2, t.filter.matches("o", 2).size());
            assertTrue(t.filter.matches(" ", 0).isEmpty());
            return null;
        });
    }

    @Test
    public void theTreeChangedSafelyWhileFiltered() throws Exception {
        fx(() -> {
            Tree t = new Tree();
            String before = t.shown();
            t.filter.filter("vol");
            TreeItem<String> mute = new TreeItem<>("Mute");
            t.filter.changeTree(() -> t.sound.getChildren().add(mute));
            assertEquals("filtered again with the same query", "Settings[Sound[Volume]]", t.shown());
            assertSame(mute, t.filter.filter("mute"));
            t.filter.clear();
            assertEquals(before.replace("Output]", "Output Mute]"), t.shown());
            return null;
        });
    }
}
