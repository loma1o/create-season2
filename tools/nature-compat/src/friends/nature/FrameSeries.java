package friends.nature;

import java.util.Arrays;
import java.util.Locale;

final class FrameSeries {
    private final long[] nanos = new long[120000];
    private int size;
    private long elapsed;
    boolean add(long dt) {
        if (dt <= 0 || size == nanos.length) return false;
        nanos[size++] = dt;
        elapsed += dt;
        return true;
    }
    int size() { return size; }
    String csv() {
        StringBuilder out = new StringBuilder("elapsed_us,frame_us\n");
        long time = 0;
        for (int i=0; i<size; i++) {
            time += nanos[i];
            out.append(time/1000).append(',').append(nanos[i]/1000).append('\n');
        }
        return out.toString();
    }
    String summary() {
        if (size == 0) return "No completed frames";
        long[] sorted = Arrays.copyOf(nanos,size);
        Arrays.sort(sorted);
        int tail = (size+99)/100;
        long slow = 0;
        for (int i=size-tail; i<size; i++) slow+=sorted[i];
        return String.format(Locale.ROOT,
            "seconds=%.2f frames=%d avg_fps=%.2f slowest_1pct_fps=%.2f p99_ms=%.2f max_ms=%.2f",
            elapsed/1e9,size,size*1e9/elapsed,tail*1e9/slow,
            sorted[(int)Math.ceil(size*.99)-1]/1e6,sorted[size-1]/1e6);
    }
}
