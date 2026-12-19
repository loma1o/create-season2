package friends.nature;

import java.lang.ref.WeakReference;

/**
 * Render-thread only. Remember a miss for at most one client tick, including
 * during pause. No mob, player, predicate, result list or world is retained.
 */
public final class EmptyEffectScan {
    private static final long MAX_AGE_NANOS = 50_000_000L;
    private WeakReference<Object> level = new WeakReference<>(null);
    private boolean empty;
    private int viewer;
    private Object heldItem, bootsItem;
    private double x, y, z;
    private long tick, started, serial;

    // Zero reuses the previous miss. A positive ticket identifies this lookup
    // even if another render pass runs from inside a third-party predicate.
    public long begin(Object world, int viewerId, Object held, Object boots,
                      double cx, double cy, double cz, long gameTick, long now) {
        long age = now - started;
        if (empty && level.get() == world && world != null && viewer == viewerId
                && heldItem == held && bootsItem == boots
                && x == cx && y == cy && z == cz && tick == gameTick
                && age >= 0L && age < MAX_AGE_NANOS) return 0;
        // A failed or non-empty lookup must never suppress the next frame.
        empty = false;
        if (level.get() != world) level = new WeakReference<>(world);
        viewer = viewerId;
        heldItem = held;
        bootsItem = boots;
        x = cx;
        y = cy;
        z = cz;
        tick = gameTick;
        started = now;
        serial = serial == Long.MAX_VALUE ? 1 : serial + 1;
        return serial;
    }

    public void complete(long ticket, boolean noMatches) {
        if (ticket != 0 && ticket == serial) empty = noMatches;
    }
}
