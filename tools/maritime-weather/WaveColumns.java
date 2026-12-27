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
    private final long[] freshUntil = new long[keys.length];
    private final long[] patchUntil = new long[keys.length];
    private final int[] colours = new int[keys.length];
    private final double[] depths = new double[keys.length];
    private final double[] shores = new double[keys.length];
    private int selected = -1;
    private long expires;
    private int recorded;

    public WaveColumns() { clear(); }

    private static int slot(long key) {
        return ((int) (key >>> 32) & 255) | (((int) key & 255) << 8);
    }

    public Object read(LongMap<?> source, long key) {
        int i = slot(key);
        if (keys[i] != key) {
            if (keys[i] != Long.MIN_VALUE) invalidate(i);
            values[i] = source.get(key);
            keys[i] = key;
            freshUntil[i] = Long.MIN_VALUE;
        }
        return values[i];
    }

    public void write(LongMap<Object> source, long key, Object value) {
        write(source, key, value, Long.MIN_VALUE);
    }

    public void write(LongMap<Object> source, long key, Object value, long expiry) {
        source.put(key, value);
        if (key == Long.MIN_VALUE) return; // LongMap reserves the sentinel.
        int i = slot(key);
        invalidate(i);
        keys[i] = key;
        values[i] = value;
        freshUntil[i] = expiry;
    }

    // Both an edited column and a 256-block alias affect the same nine slots.
    private void invalidate(int i) {
        for (int dz = -256; dz <= 256; dz += 256) {
            int row = (i + dz) & 0xff00;
            patchUntil[row | ((i - 1) & 255)] = 0;
            patchUntil[row | (i & 255)] = 0;
            patchUntil[row | ((i + 1) & 255)] = 0;
        }
    }

    // A wet patch has four shared vertices. Its fixed colour, depth and shore
    // distance come from the original renderer. Wave heights, foam, tinting
    // and wakes still change every frame. Never reuse borrowed or pending data.
    public boolean reuse(int x, int z, long tick) {
        long key = ((long)x << 32) | (z & 0xffffffffL);
        selected = slot(key);
        return tick >= 0 && keys[selected] == key && patchUntil[selected] > tick;
    }

    public void capture(int x, int z, long tick) {
        selected = -1;
        if (tick < 0) return;
        long until = Long.MAX_VALUE;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                long key = ((long)(x + dx) << 32) | ((z + dz) & 0xffffffffL);
                int j = slot(key);
                if (keys[j] != key || freshUntil[j] <= tick) return;
                until = Math.min(until, freshUntil[j]);
            }
        }
        selected = (x & 255) | ((z & 255) << 8);
        recorded = 0;
        expires = until;
    }

    private int vertex(int a, int b) {
        return ((selected + a) & 255) | ((selected + (b << 8)) & 0xff00);
    }

    public int colour(int a, int b) {
        return colours[vertex(a,b)];
    }

    public double corner(int a, int b, int type) {
        return (type == 1 ? depths : shores)[vertex(a,b)];
    }

    public int saveColour(int a, int b, int value) {
        if (selected >= 0) {
            colours[vertex(a,b)] = value;
            recorded |= 1 << (a + 2*b);
        }
        return value;
    }

    public double saveCorner(int a, int b, int type, double value) {
        if (selected >= 0) {
            (type == 1 ? depths : shores)[vertex(a,b)] = value;
            recorded |= 1 << (4*type + a + 2*b);
            // Do not publish a half-filled patch if rendering was interrupted.
            if (recorded == 0xfff) patchUntil[selected] = expires;
        }
        return value;
    }

    public void clear() {
        Arrays.fill(keys, Long.MIN_VALUE);
        Arrays.fill(values, null);
        Arrays.fill(freshUntil, Long.MIN_VALUE);
        Arrays.fill(patchUntil, 0);
        selected = -1;
    }

    public static boolean visibleSwash(boolean enabled, double distanceSquared) {
        return enabled && distanceSquared <= 37.0 * 37.0;
    }

    public static boolean cullBehind(boolean enabled, float pitch) {
        // With a steep camera, water behind the yaw plane is visible below the player.
        return enabled && Math.abs(pitch) <= 30.0f;
    }
}
