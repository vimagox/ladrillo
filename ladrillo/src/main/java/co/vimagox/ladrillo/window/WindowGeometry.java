package co.vimagox.ladrillo.window;

import co.vimagox.ladrillo.StateStore;
import javafx.animation.PauseTransition;
import javafx.beans.InvalidationListener;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A window that opens where it was, at the size it was, and maximized if it was, on a screen that still exists.
 *
 * <p>{@link #remember(Stage, StateStore, String)} puts a window back under its name and keeps it from then on: every move or
 * resize is written after a short pause, so a drag writes once and a crash keeps the last place. The size is not kept
 * while maximized, so un-maximizing after the next start gives back the size the person chose. A window that cannot be
 * resized keeps its own size.
 *
 * <p>{@link #fit} is the rule, a pure function: a saved place is used only if enough of its title band is on one screen
 * to grab it (a window whose title bar is above the top of every screen is lost too); it is then made no larger than that
 * screen's usable area, and moved in if it hangs out. No screen: the window keeps its default place and size.
 */
public final class WindowGeometry {

    /** How tall the band at a window's top that the person grabs is: 40 pixels. */
    public static final double TITLE_BAND = 40;
    /** How much of the title band must be on one screen, across: 100 pixels (or the whole window, if narrower). */
    public static final double MIN_VISIBLE_TITLE = 100;
    /** The smallest a window is made: 200 pixels each way. */
    public static final double MIN_SIZE = 200;

    private WindowGeometry() {
    }

    /** A window's place, size and whether it was maximized. */
    public static final class Geometry {
        private final Rectangle2D bounds;
        private final boolean maximized;

        public Geometry(Rectangle2D bounds, boolean maximized) {
            this.bounds = bounds;
            this.maximized = maximized;
        }

        public Rectangle2D getBounds() {
            return bounds;
        }

        public boolean isMaximized() {
            return maximized;
        }

        /** As text: {@code x,y,width,height,maximized}. */
        public String toText() {
            return String.format(Locale.ROOT, "%.0f,%.0f,%.0f,%.0f,%b", bounds.getMinX(), bounds.getMinY(),
                    bounds.getWidth(), bounds.getHeight(), maximized);
        }

        /** From {@link #toText()}; {@code null} for text that does not read. */
        public static Geometry fromText(String text) {
            if (text == null) {
                return null;
            }
            String[] p = text.split(",");
            if (p.length != 5) {
                return null;
            }
            try {
                return new Geometry(new Rectangle2D(Double.parseDouble(p[0]), Double.parseDouble(p[1]),
                        Double.parseDouble(p[2]), Double.parseDouble(p[3])), Boolean.parseBoolean(p[4]));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    /**
     * Where a window saved at {@code saved} can go now, given the screens' usable areas: kept, moved in or made to fit; or
     * {@code null} when its title band is not reachably on any screen.
     */
    public static Rectangle2D fit(Rectangle2D saved, List<Rectangle2D> screens) {
        if (saved == null || saved.getWidth() <= 0 || saved.getHeight() <= 0) {
            return null;
        }
        Rectangle2D band = new Rectangle2D(saved.getMinX(), saved.getMinY(), saved.getWidth(),
                Math.min(TITLE_BAND, saved.getHeight()));
        double need = Math.min(MIN_VISIBLE_TITLE, saved.getWidth());
        Rectangle2D best = null;
        double bestArea = -1;
        for (Rectangle2D s : screens) {
            double across = Math.min(band.getMaxX(), s.getMaxX()) - Math.max(band.getMinX(), s.getMinX());
            boolean topOn = band.getMinY() >= s.getMinY() && band.getMinY() < s.getMaxY();
            if (across >= need && topOn) {
                double area = overlap(saved, s);
                if (area > bestArea) {
                    best = s;
                    bestArea = area;
                }
            }
        }
        if (best == null) {
            return null;
        }
        double w = Math.min(saved.getWidth(), best.getWidth());
        double h = Math.min(saved.getHeight(), best.getHeight());
        w = Math.min(best.getWidth(), Math.max(w, MIN_SIZE));
        h = Math.min(best.getHeight(), Math.max(h, MIN_SIZE));
        double x = Math.max(best.getMinX(), Math.min(saved.getMinX(), best.getMaxX() - w));
        double y = Math.max(best.getMinY(), Math.min(saved.getMinY(), best.getMaxY() - h));
        return new Rectangle2D(x, y, w, h);
    }

    private static double overlap(Rectangle2D a, Rectangle2D b) {
        double w = Math.min(a.getMaxX(), b.getMaxX()) - Math.max(a.getMinX(), b.getMinX());
        double h = Math.min(a.getMaxY(), b.getMaxY()) - Math.max(a.getMinY(), b.getMinY());
        return w > 0 && h > 0 ? w * h : 0;
    }

    /** The usable areas of the screens there are now. */
    public static List<Rectangle2D> screens() {
        List<Rectangle2D> out = new ArrayList<>();
        for (Screen s : Screen.getScreens()) {
            out.add(s.getVisualBounds());
        }
        return out;
    }

    /**
     * Puts {@code stage} back where it was under {@code name} in {@code store}, and keeps it there from now on. Call it
     * before the stage shows. Use a store of the app's own, so two apps never share a slot.
     */
    public static void remember(Stage stage, StateStore store, String name) {
        Geometry saved = Geometry.fromText(store.get(name));
        if (saved != null) {
            Rectangle2D place = fit(saved.getBounds(), screens());
            if (place != null) {
                stage.setX(place.getMinX());
                stage.setY(place.getMinY());
                if (stage.isResizable()) {
                    stage.setWidth(place.getWidth());
                    stage.setHeight(place.getHeight());
                }
            }
            stage.setMaximized(saved.isMaximized());
        }
        Rectangle2D[] normal = {saved == null ? null : saved.getBounds()};
        PauseTransition pause = new PauseTransition(Duration.millis(300));
        pause.setOnFinished(e -> {
            if (!stage.isMaximized() && !stage.isIconified() && stage.getWidth() > 0) {
                normal[0] = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
            }
            if (normal[0] != null) {
                store.put(name, new Geometry(normal[0], stage.isMaximized()).toText());
            }
        });
        InvalidationListener changed = o -> {
            if (stage.isShowing()) {
                pause.playFromStart();
            }
        };
        stage.xProperty().addListener(changed);
        stage.yProperty().addListener(changed);
        stage.widthProperty().addListener(changed);
        stage.heightProperty().addListener(changed);
        stage.maximizedProperty().addListener(changed);
        stage.addEventHandler(javafx.stage.WindowEvent.WINDOW_HIDING, e -> {
            pause.stop();
            pause.getOnFinished().handle(null);
        });
    }

    /**
     * Places a new window with no saved place inside the usable area of its owner's screen (or the main screen), at most
     * that area less {@code margin} on each side, so its title bar shows.
     */
    public static void fitToScreen(Stage stage, double margin) {
        Window owner = stage.getOwner();
        Screen screen = Screen.getPrimary();
        if (owner != null) {
            List<Screen> on = Screen.getScreensForRectangle(owner.getX(), owner.getY(), Math.max(1, owner.getWidth()),
                    Math.max(1, owner.getHeight()));
            if (!on.isEmpty()) {
                screen = on.get(0);
            }
        }
        Rectangle2D area = screen.getVisualBounds();
        double w = Math.min(Double.isNaN(stage.getWidth()) ? area.getWidth() : stage.getWidth(),
                area.getWidth() - 2 * margin);
        double h = Math.min(Double.isNaN(stage.getHeight()) ? area.getHeight() : stage.getHeight(),
                area.getHeight() - 2 * margin);
        stage.setWidth(w);
        stage.setHeight(h);
        stage.setX(area.getMinX() + (area.getWidth() - w) / 2);
        stage.setY(area.getMinY() + Math.max(margin, (area.getHeight() - h) / 2));
    }
}
