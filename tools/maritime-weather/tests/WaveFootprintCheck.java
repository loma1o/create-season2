package friends.maritime;

/** Match Sable Waves 3.0.0, including its short-range current streaks and swash. */
public final class WaveFootprintCheck {
    public static void main(String[] args) {
        for (int sea : new int[]{-64, 0, 63, 144, 256}) {
            for (int eye = -256; eye <= 1024; eye++) {
                int y = WaveFootprint.probeY(eye, sea);
                if (y != Math.min(eye, sea + 16)) throw new AssertionError("vertical scan");
                if (eye >= sea + 16 && (y - 24 > sea - 8 || y + 8 < sea))
                    throw new AssertionError("high shore");
            }
        }
        for (double range : new double[]{1, 15.5, 16, 24, 55.8, 72, 96, 127.9, 128, 256}) {
            int r = WaveFootprint.radius(range);
            int surface = (int) Math.min(128, range);
            int streaks = (int) Math.ceil(Math.min(56, Math.max(16, range)));
            if (r > 132) throw new AssertionError("unbounded");
            for (int eye = -64; eye <= 64; eye++) {
                int min = (eye - r) >> 4, max = (eye + r) >> 4;
                for (int sign : new int[]{-1, 1}) {
                    for (int dist : new int[]{surface + 3 + 1, streaks + 1}) {
                        int chunk = (eye + sign * dist) >> 4;
                        if (chunk < min || chunk > max) throw new AssertionError("missed edge");
                    }
                }
            }
        }
        System.out.println("PASS wave footprint bounds");
    }
}
