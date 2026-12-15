package friends.monumentfloor;

import java.util.Arrays;

public final class CityDepth {
    private CityDepth() {}
    public static int anchor(int[] samples, int sea, int min, int max) {
        int center = samples[0];
        Arrays.sort(samples);
        // Keep the main level near the central seabed even beside a steep trench.
        int floor = Math.clamp(samples[2], center - 6, center + 6);
        return Math.clamp(Math.min(floor - 4, sea - 24), min, max);
    }
}
