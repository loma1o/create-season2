import dev.ashok.sablewaves.util.LongMap;
import friends.maritime.WaveColumns;

import java.util.Random;

/** Run with the pinned Sable Waves jar and Maritime jar. No level/renderer required. */
public final class WaveColumnsCheck {
    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        var nativeMap = new LongMap<Object>(1);
        var index = new WaveColumns();
        var original = new LongMap<Object>(1);
        Object value = new Object();
        for (long key : new long[]{0, -1, Long.MIN_VALUE, Long.MAX_VALUE,
                key(17, -1), key(273, 255), key(-239, -257), key(-29999999, 29999999)}) {
            check(index.read(nativeMap, key) == null);
            index.write(nativeMap, key, value);
            original.put(key, value);
            check(index.read(nativeMap, key) == original.get(key));
            Object replace = new Object();
            index.write(nativeMap, key, replace);
            original.put(key, replace);
            check(index.read(nativeMap, key) == original.get(key));
        }
        // Populate beyond 140k, force resizes, reuse low bytes, then change levels.
        for (int i = 0; i < 145000; i++) {
            var k = key(i - 70000, 173 * i);
            var column = new Object();
            index.write(nativeMap, k, column);
            original.put(k, column);
        }
        var random = new Random(661);
        for (int i = 0; i < 500000; i++) {
            int p = random.nextInt(165000);
            long k = key(p - 70000, p * 173);
            check(index.read(nativeMap, k) == original.get(k));
            if ((i & 7) == 0) {
                Object column = new Object();
                index.write(nativeMap, k, column);
                original.put(k, column);
            }
            check(index.read(nativeMap, k) == original.get(k));
        }
        nativeMap.clear();
        index.clear();
        for (int i = 0; i < 165000; i++)
            check(index.read(nativeMap, key(i - 70000, 173 * i)) == null);
        long origin = key(-70000, 0);
        index.write(nativeMap, origin, value);
        check(index.read(nativeMap, origin) == value);
        check(!WaveColumns.cullBehind(false, 0));
        check(WaveColumns.cullBehind(true, -30) && WaveColumns.cullBehind(true, 30));
        check(!WaveColumns.cullBehind(true, 31) && !WaveColumns.cullBehind(true, -65));
        check(!WaveColumns.visibleSwash(false, 0) && WaveColumns.visibleSwash(true, 37 * 37)
                && !WaveColumns.visibleSwash(true, 37 * 37 + 0.01));
        System.out.println("PASS: native reads, writes, misses, collisions, growth, clear, pitch and beach bounds");
    }
}
