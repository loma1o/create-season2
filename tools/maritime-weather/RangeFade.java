package friends.maritime;

/** Master distance envelope for the long-range paths. Keeps small propellers
 * local. Zero value AND slope at the end avoid chopping a sustained loop. */
public final class RangeFade {
    public static final double LIMIT = 512.0;
    private RangeFade() {}

    // Do not change train whistles, station horns or other unrelated emitters.
    public static double aircraft(double distance, double range) {
        return .62 * gain(distance, Math.min(128, range));
    }

    public static double gain(double distance, double range) {
        if (!Double.isFinite(distance) || !Double.isFinite(range) || range <= 0) return 0;
        double end = Math.min(range, LIMIT);
        if (distance >= end) return 0;
        if (distance <= end * 0.75) return 1;
        double t = (end - distance) * 4.0 / end;
        return t * t * (3.0 - 2.0 * t);
    }
}
