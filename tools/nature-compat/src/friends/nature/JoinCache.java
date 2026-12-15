package friends.nature;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class JoinCache {
    private static final ThreadLocal<JoinCache> ACTIVE = new ThreadLocal<>();
    private final Map<Object, Map<?, ?>> outputs = new IdentityHashMap<>();
    private int requests;

    public static void during(Runnable sync) {
        JoinCache previous = ACTIVE.get();
        JoinCache current = new JoinCache();
        long start = System.nanoTime();
        ACTIVE.set(current);
        try {
            sync.run();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
            System.getLogger("Friends login").log(System.Logger.Level.INFO,
                "[Friends login] deposits " + (System.nanoTime() - start) / 1_000_000
                + " ms, requests=" + current.requests + ", builds=" + current.outputs.size());
        }
    }

    public static Map<?, ?> resolve(Object manager, Supplier<Map<?, ?>> build) {
        JoinCache current = ACTIVE.get();
        if (current == null) return build.get();
        current.requests++;
        return current.outputs.computeIfAbsent(manager, ignored -> build.get());
    }
}
