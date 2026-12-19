package friends.maritime;

import dev.ashok.sablewaves.util.LongMap;
import java.util.Arrays;

/**
 * Direct index for the renderer's *existing* X/Z table. A 72-block view fits without
 * collisions; bigger views fall back to the real table on a full-key mismatch.
 * This holds only the native records, never borrowed neighbours or pending probes.
 * The renderer still evaluates its own age, refresh budget and world changes.
 */
public final class WaveColumns {
    private final long[] keys = new long[256 * 256];
    private final Object[] values = new Object[keys.length];

    public WaveColumns() { clear(); }

    private static int slot(long key) {
        return ((int) (key >>> 32) & 255) | (((int) key & 255) << 8);
    }

    public Object read(LongMap<?> source, long key) {
        int i = slot(key);
        if (keys[i] != key) {
            values[i] = source.get(key);
            keys[i] = key;
        }
        return values[i];
    }

    public void write(LongMap<Object> source, long key, Object value) {
        source.put(key, value);
        if (key == Long.MIN_VALUE) return; // LongMap reserves the sentinel.
        int i = slot(key);
        keys[i] = key;
        values[i] = value;
    }

    public void clear() {
        Arrays.fill(keys, Long.MIN_VALUE);
        Arrays.fill(values, null);
    }

    public static boolean visibleSwash(boolean enabled, double distanceSquared) {
        return enabled && distanceSquared <= 37.0 * 37.0;
    }

    public static boolean cullBehind(boolean enabled, float pitch) {
        // With a steep camera, water behind the yaw plane is visible below the player.
        return enabled && Math.abs(pitch) <= 30.0f;
    }
}
