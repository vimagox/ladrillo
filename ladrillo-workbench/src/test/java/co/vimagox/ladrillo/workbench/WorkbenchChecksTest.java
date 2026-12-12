package co.vimagox.ladrillo.workbench;

import co.vimagox.abanico.test.AbanicoChecks;
import co.vimagox.abanico.test.AbanicoRunner;
import org.junit.runner.RunWith;

/**
 * Checks every variant of every component in the workbench: it builds, and breaks no accessibility rule. No pictures: the
 * look of each state is checked from its resolved styles in the library's tests, and by a person in the workbench.
 */
@RunWith(AbanicoRunner.class)
@AbanicoChecks(pictures = false)
public class WorkbenchChecksTest {
}
