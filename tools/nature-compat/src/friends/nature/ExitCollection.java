package friends.nature;

/** Joins one DH unload request with the local server's cleanup, in either thread order. */
final class ExitCollection {
    enum Decision { RUN, DEFER, REUSE }
    private static final long NONE = Long.MIN_VALUE;
    private static final long WINDOW_MS = 5_000L;
    private long leavingAt = NONE, startedAt = NONE, completedAt = NONE;
    private long previousCount = -1;
    private boolean local, deferred;

    synchronized void opened(boolean integrated) {
        local = integrated;
        deferred = false;
        previousCount = -1;
        leavingAt = startedAt = completedAt = NONE;
    }

    synchronized void leaving(long now) {
        if (local && leavingAt == NONE) leavingAt = now;
    }

    synchronized void start(long now, long count) {
        if (!local) return;
        leavingAt = startedAt = now;
        previousCount = count;
    }

    private static boolean recent(long time, long now) {
        return time != NONE && time <= now && now - time <= WINDOW_MS;
    }

    private static long spare(long used, long limit) {
        return used < 0 || limit <= 0 || used > limit ? 0 : limit - used;
    }

    private static boolean enough(long used, long limit) {
        return spare(used, limit) >= Math.max(1536L << 20, limit / 4);
    }

    // True means that DH already deferred its request but we couldn't verify a safe collection.
    // The caller runs that one request outside the lock. Never retain a server, world or callback.
    synchronized boolean complete(long now, long collectedAt, long count, long used, long limit) {
        if (!local) return false;
        long observed = NONE;
        if (startedAt != NONE) {
            if (collectedAt >= startedAt && recent(collectedAt, now)) observed = collectedAt;
            else if (previousCount >= 0 && count > previousCount && recent(startedAt, now)) observed = startedAt;
        }
        boolean fallback = deferred && (observed == NONE || !enough(used, limit));
        completedAt = deferred ? NONE : observed;
        local = deferred = false;
        leavingAt = startedAt = NONE;
        previousCount = -1;
        return fallback;
    }

    synchronized Decision request(long now, long used, long limit) {
        if (local && !deferred && recent(leavingAt, now) && spare(used, limit) >= (512L << 20)) {
            deferred = true;
            return Decision.DEFER;
        }
        long time = completedAt;
        completedAt = NONE;
        return recent(time, now) && enough(used, limit) ? Decision.REUSE : Decision.RUN;
    }
}
