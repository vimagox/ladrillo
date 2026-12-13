package co.vimagox.ladrillo.pane;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

/**
 * A card: a title, a line under it, a body, and a footer. With {@link #keepSlotsProperty() keepSlots} (on by default), a
 * card with no subtitle keeps a line's room for it, so titles, bodies and footers line up across a row of a
 * {@link LadCardGrid}; the body takes the room the row gives, so the footer sits at the bottom.
 *
 * <p>Style class {@code lad-card}, with {@code lad-card-title}, {@code lad-card-subtitle}, {@code lad-card-content} and
 * {@code lad-card-footer} inside; pseudo-classes {@code :selected} and {@code :selectable} from the grid. Its colours are
 * {@code -lad-card-background} and {@code -lad-card-edge}; a chosen card's edge is the accent.
 */
public class LadCard extends VBox {

    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final StackPane contentBox = new StackPane();
    private final StackPane footerBox = new StackPane();
    private final ObjectProperty<Node> content = new SimpleObjectProperty<>(this, "content");
    private final ObjectProperty<Node> footer = new SimpleObjectProperty<>(this, "footer");
    private final BooleanProperty keepSlots = new SimpleBooleanProperty(this, "keepSlots", true);
    // measures one line in the subtitle's font, for the room an empty subtitle keeps
    private final Text line = new Text("Hg");

    public LadCard() {
        getStyleClass().add("lad-card");
        title.getStyleClass().add("lad-card-title");
        subtitle.getStyleClass().add("lad-card-subtitle");
        title.setWrapText(true);
        subtitle.setWrapText(true);
        contentBox.getStyleClass().add("lad-card-content");
        footerBox.getStyleClass().add("lad-card-footer");
        contentBox.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        footerBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        setVgrow(contentBox, Priority.ALWAYS);
        content.addListener((o, was, now) -> slot(contentBox, now));
        footer.addListener((o, was, now) -> slot(footerBox, now));
        javafx.beans.InvalidationListener slots = o -> {
            boolean keep = keepSlots.get();
            subtitle.setManaged(keep || !subtitle.getText().isEmpty());
            subtitle.setVisible(subtitle.isManaged());
            footerBox.setManaged(keep || getFooter() != null);
        };
        subtitle.textProperty().addListener(slots);
        keepSlots.addListener(slots);
        footer.addListener(slots);
        subtitle.setText("");
        slots.invalidated(null);
        getChildren().addAll(title, subtitle, contentBox, footerBox);
        setAccessibleRole(AccessibleRole.LIST_ITEM);
        accessibleTextProperty().bind(title.textProperty());
        setMinWidth(0);
    }

    public LadCard(String title, String subtitle, Node content) {
        this();
        setTitle(title);
        setSubtitle(subtitle);
        setContent(content);
    }

    private static void slot(StackPane box, Node n) {
        if (n == null) {
            box.getChildren().clear();
        } else {
            box.getChildren().setAll(n);
        }
    }

    @Override
    protected double computePrefHeight(double width) {
        keepSubtitleRoom();
        return super.computePrefHeight(width);
    }

    @Override
    protected void layoutChildren() {
        keepSubtitleRoom();
        super.layoutChildren();
    }

    // an empty label's height differs by platform: an empty subtitle that keeps its slot gets one line of its own font
    private void keepSubtitleRoom() {
        if (getKeepSlots() && subtitle.getText().isEmpty()) {
            line.setFont(subtitle.getFont());
            line.setLineSpacing(subtitle.getLineSpacing());
            double h = line.getLayoutBounds().getHeight() + subtitle.snappedTopInset() + subtitle.snappedBottomInset();
            subtitle.setMinHeight(h);
        } else {
            subtitle.setMinHeight(USE_COMPUTED_SIZE);
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadCard.class.getResource("lad-card.css").toExternalForm();
    }

    public String getTitle() {
        return title.getText();
    }

    public void setTitle(String value) {
        title.setText(value);
    }

    public String getSubtitle() {
        return subtitle.getText();
    }

    public void setSubtitle(String value) {
        subtitle.setText(value == null ? "" : value);
    }

    /** The body. */
    public ObjectProperty<Node> contentProperty() {
        return content;
    }

    public Node getContent() {
        return content.get();
    }

    public void setContent(Node value) {
        content.set(value);
    }

    /** A row at the bottom: a status, buttons. */
    public ObjectProperty<Node> footerProperty() {
        return footer;
    }

    public Node getFooter() {
        return footer.get();
    }

    public void setFooter(Node value) {
        footer.set(value);
    }

    /** Whether an empty subtitle and footer keep their room, so cards line up: yes by default. */
    public BooleanProperty keepSlotsProperty() {
        return keepSlots;
    }

    public boolean getKeepSlots() {
        return keepSlots.get();
    }

    public void setKeepSlots(boolean value) {
        keepSlots.set(value);
    }

    /** The title label, for an app that styles it. */
    public Label titleLabel() {
        return title;
    }

    /** The subtitle label, for an app that styles it. */
    public Label subtitleLabel() {
        return subtitle;
    }
}
