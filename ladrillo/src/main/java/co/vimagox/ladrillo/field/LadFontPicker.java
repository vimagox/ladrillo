package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Fonts;
import co.vimagox.ladrillo.Words;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;

import java.util.List;
import java.util.Locale;

/**
 * A choice of a font family, each shown with a sample in its own face: a {@link LadComboBox} of family names, so its
 * checks, messages and submission are the combo box's. The name is in the usual font, so a family of symbols still reads;
 * the sample beside it is in the family's.
 *
 * <p>JavaFX has a colour picker and no font picker; and a list of a few hundred families needs typing to find: typed
 * letters pick the first family that starts with them, as in a file list, and a pause of a second starts again. The size
 * and the weight are fields of their own beside it (a {@link LadSpinner}, a {@link LadSegmentedControl}); see
 * {@code Fonts.hasBold} for whether a family has a bold face.
 *
 * <p>Style class {@code lad-font-picker} (and {@code lad-combo-box}); a cell's parts are {@code family} and {@code sample}.
 */
public class LadFontPicker extends LadComboBox<String> {

    private static final long PAUSE = 1_000_000_000L;

    private final StringBuilder typed = new StringBuilder();
    private long lastKey;

    /** Every family the system has, and the fonts the app loaded. */
    public LadFontPicker() {
        this(FXCollections.observableArrayList(Fonts.families()));
    }

    /** The families given: a short list the app offers. */
    public LadFontPicker(ObservableList<String> families) {
        super(families);
        getStyleClass().add("lad-font-picker");
        setCellFactory(l -> new FamilyCell());
        setButtonCell(new FamilyCell());
        addEventHandler(KeyEvent.KEY_TYPED, this::typed);
    }

    private void typed(KeyEvent e) {
        String c = e.getCharacter();
        if (c == null || c.isEmpty() || Character.isISOControl(c.charAt(0)) || e.isShortcutDown() || isPending()) {
            return;
        }
        long now = System.nanoTime();
        if (now - lastKey > PAUSE) {
            typed.setLength(0);
        }
        lastKey = now;
        typed.append(c);
        String found = find(getItems(), typed.toString());
        if (found != null) {
            getSelectionModel().select(found);
            e.consume();
        }
    }

    /** The first of {@code families} that starts with {@code prefix}, case aside; {@code null} for none. */
    static String find(List<String> families, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        for (String f : families) {
            if (f.toLowerCase(Locale.ROOT).startsWith(p)) {
                return f;
            }
        }
        return null;
    }

    private static final class FamilyCell extends ListCell<String> {
        private final Label family = new Label();
        private final Label sample = new Label();
        private final HBox box;

        FamilyCell() {
            family.getStyleClass().add("family");
            sample.getStyleClass().add("sample");
            sample.setMinWidth(Region.USE_PREF_SIZE);
            Region gap = new Region();
            HBox.setHgrow(gap, Priority.ALWAYS);
            box = new HBox(12, family, gap, sample);
            box.setAlignment(Pos.CENTER_LEFT);
            setGraphic(null);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            setText(null);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            family.setText(item);
            sample.setText(Words.get("fontPicker.sample"));
            double size = getFont() == null ? Font.getDefault().getSize() : getFont().getSize();
            sample.setFont(Font.font(item, size));
            setGraphic(box);
        }
    }
}
