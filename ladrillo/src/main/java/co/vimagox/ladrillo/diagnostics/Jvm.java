package co.vimagox.ladrillo.diagnostics;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the JVM tells of itself through {@code java.lang.management}, read through reflection: a runtime made without
 * that module still runs, and reads nothing.
 */
final class Jvm {

    /** One garbage collector: its name, how many collections and how long they took in all. */
    static final class Collector {
        final String name;
        final long count;
        final long millis;

        Collector(String name, long count, long millis) {
            this.name = name;
            this.count = count;
            this.millis = millis;
        }
    }

    private Jvm() {
    }

    /** The collectors, or none when the module is missing. */
    static List<Collector> collectors() {
        try {
            Class<?> factory = Class.forName("java.lang.management.ManagementFactory");
            Class<?> bean = Class.forName("java.lang.management.GarbageCollectorMXBean");
            Method name = Class.forName("java.lang.management.MemoryManagerMXBean").getMethod("getName");
            Method count = bean.getMethod("getCollectionCount");
            Method time = bean.getMethod("getCollectionTime");
            List<?> beans = (List<?>) factory.getMethod("getGarbageCollectorMXBeans").invoke(null);
            List<Collector> out = new ArrayList<>();
            for (Object b : beans) {
                out.add(new Collector((String) name.invoke(b), Math.max(0, (Long) count.invoke(b)),
                        Math.max(0, (Long) time.invoke(b))));
            }
            return out;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return Collections.emptyList();
        }
    }

    /** How long the JVM has run, in milliseconds, or -1. */
    static long uptime() {
        Object v = read("getRuntimeMXBean", "java.lang.management.RuntimeMXBean", "getUptime");
        return v instanceof Long ? (Long) v : -1;
    }

    /** How many threads are alive, or -1. */
    static int threads() {
        Object v = read("getThreadMXBean", "java.lang.management.ThreadMXBean", "getThreadCount");
        return v instanceof Integer ? (Integer) v : -1;
    }

    private static Object read(String factoryMethod, String type, String getter) {
        try {
            Object bean = Class.forName("java.lang.management.ManagementFactory").getMethod(factoryMethod).invoke(null);
            return Class.forName(type).getMethod(getter).invoke(bean);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return null;
        }
    }
}
