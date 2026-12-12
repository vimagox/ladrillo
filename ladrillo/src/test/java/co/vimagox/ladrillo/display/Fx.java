package co.vimagox.ladrillo.display;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/** Runs a test's work on the FX thread, and lays nodes out in a scene. */
final class Fx {

    private Fx() {
    }

    static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    static VBox laidOut(double width, javafx.scene.Node... nodes) {
        VBox root = new VBox(nodes);
        new Scene(root, width, 200);
        root.applyCss();
        root.layout();
        return root;
    }

    static void again(Parent root) {
        root.applyCss();
        root.layout();
        root.applyCss();
        root.layout();
    }
}
