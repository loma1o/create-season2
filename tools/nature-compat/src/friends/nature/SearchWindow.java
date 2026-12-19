package friends.nature;

import java.util.Arrays;

/** Per-evaluator scratch, valid only for a single prepare/done pair. */
public final class SearchWindow<T> {
    private final long[] keys = new long[1024];
    private final Object[] values = new Object[keys.length];

    // BlockPos.asLong stores X/Z/Y at bits 38/12/0. Fit a 16x16x4 neighbourhood.
    private static int slot(long packed) {
        return ((int) (packed >>> 38) & 15) | ((int) (packed >>> 8) & 240) | (((int) packed & 3) << 8);
    }

    @SuppressWarnings("unchecked")
    public T read(long packed) {
        int i = slot(packed);
        return keys[i] == packed ? (T) values[i] : null;
    }

    public T remember(long packed, T value) {
        int i = slot(packed);
        keys[i] = packed;
        values[i] = value;
        return value;
    }

    public void clear() {
        Arrays.fill(values, null);
    }
}
