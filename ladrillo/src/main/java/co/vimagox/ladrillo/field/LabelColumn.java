package co.vimagox.ladrillo.field;

import javafx.beans.InvalidationListener;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.Label;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lines labels up: every label in the column is as wide as the widest, across boxes and grids, so the fields after them
 * start at the same place. It keeps them so when a text, a font or a part changes. Past {@link #maxWidthProperty()
 * maxWidth} the labels wrap. A screen makes one per column it wants aligned. No UI of its own.
 */
public final class LabelColumn {

    private final List<Label> labels = new ArrayList<>();
    private final DoubleProperty maxWidth = new SimpleDoubleProperty(this, "maxWidth", Double.MAX_VALUE);
    private final InvalidationListener refit = o -> fit();
    private boolean fitting;

    /** A column of {@code labels}. */
    public static LabelColumn of(Label... labels) {
        LabelColumn c = new LabelColumn();
        c.add(labels);
        return c;
    }

    public LabelColumn() {
        maxWidth.addListener(refit);
    }

    /** Adds labels to the column. */
    public void add(Label... more) {
        for (Label l : more) {
            labels.add(l);
            l.textProperty().addListener(refit);
            l.fontProperty().addListener(refit);
            l.graphicProperty().addListener(refit);
            l.needsLayoutProperty().addListener(refit);
            l.visibleProperty().addListener(refit);
        }
        fit();
    }

    /** Takes labels out of the column; they size themselves again. */
    public void remove(Label... some) {
        for (Label l : some) {
            if (labels.remove(l)) {
                l.textProperty().removeListener(refit);
                l.fontProperty().removeListener(refit);
                l.graphicProperty().removeListener(refit);
                l.needsLayoutProperty().removeListener(refit);
                l.visibleProperty().removeListener(refit);
                l.setMinWidth(Label.USE_COMPUTED_SIZE);
                l.setPrefWidth(Label.USE_COMPUTED_SIZE);
            }
        }
        fit();
    }

    /** The labels in the column. */
    public List<Label> getLabels() {
        return Arrays.asList(labels.toArray(new Label[0]));
    }

    /** The column's width now: the widest label's, up to {@code maxWidth}. */
    public double getWidth() {
        double w = 0;
        for (Label l : labels) {
            if (l.isVisible()) {
                double own = l.getPrefWidth();
                l.setPrefWidth(Label.USE_COMPUTED_SIZE);
                w = Math.max(w, l.prefWidth(-1));
                l.setPrefWidth(own);
            }
        }
        return Math.min(Math.ceil(w), getMaxWidth());
    }

    private void fit() {
        if (fitting) {
            return;
        }
        fitting = true;
        try {
            double w = getWidth();
            for (Label l : labels) {
                if (l.getMinWidth() != w) {
                    l.setMinWidth(w);
                }
                if (l.getPrefWidth() != w) {
                    l.setPrefWidth(w);
                }
            }
        } finally {
            fitting = false;
        }
    }

    /** The widest the column grows; past it, the labels wrap. No limit by default. */
    public DoubleProperty maxWidthProperty() {
        return maxWidth;
    }

    public double getMaxWidth() {
        return maxWidth.get();
    }

    public void setMaxWidth(double value) {
        maxWidth.set(value);
    }
}
