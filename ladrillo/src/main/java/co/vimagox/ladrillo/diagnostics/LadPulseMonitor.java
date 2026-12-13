package co.vimagox.ladrillo.diagnostics;

import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.pane.LadStatusPill;
import javafx.beans.binding.Bindings;

/**
 * Whether the UI thread is keeping up, as a status pill: a dot that is good, slow or stalled, and the last gap between
 * frames; the largest gap and the count of stalls are in its tooltip. It freezes while the UI thread is blocked, as that
 * is the signal, and keeps the largest gap afterwards.
 *
 * <p>Made with no watch, it counts only while it is in a scene; given a {@link PulseWatch}, the app starts and stops it.
 * It takes no clicks unless an {@code onAction} is set (say, to {@link PulseWatch#reset() reset} it). Style class
 * {@code lad-pulse-monitor} (and {@code lad-status-pill}).
 */
public class LadPulseMonitor extends LadStatusPill {

    private final PulseWatch watch;

    /** A monitor with a watch of its own, counting while it is in a scene. */
    public LadPulseMonitor() {
        this(new PulseWatch());
        sceneProperty().addListener((o, was, now) -> {
            if (now == null) {
                watch.stop();
            } else {
                watch.start();
            }
        });
    }

    /** A monitor showing {@code watch}, which the app starts and stops. */
    public LadPulseMonitor(PulseWatch watch) {
        this.watch = watch;
        getStyleClass().add("lad-pulse-monitor");
        pulseProperty().unbind();
        pulseProperty().set(false);
        labelProperty().bind(Bindings.createStringBinding(
                () -> Words.get("monitor.gap", Math.round(watch.getGap())), watch.gapProperty()));
        statusProperty().bind(Bindings.createObjectBinding(() -> {
            switch (watch.getLevel()) {
                case SLOW:
                    return Status.WARNING;
                case STALLED:
                    return Status.ERROR;
                default:
                    return watch.isRunning() ? Status.GOOD : Status.NEUTRAL;
            }
        }, watch.levelProperty(), watch.runningProperty()));
        detailsProperty().bind(Bindings.createStringBinding(() -> Words.get("monitor.pulseDetails",
                Math.round(watch.getMaxGap()), watch.getStallCount()), watch.maxGapProperty(),
                watch.stallCountProperty()));
        setMouseTransparent(true);
        onActionProperty().addListener((o, was, now) -> setMouseTransparent(now == null));
    }

    /** The watch it shows. */
    public PulseWatch getWatch() {
        return watch;
    }
}
