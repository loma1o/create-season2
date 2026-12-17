package friends.maritime;

/** Render thread only. No level references retained after disconnect. */
public final class WeatherClock {
    private static Object world;
    private static long last;
    private static double time, x, z;
    private static boolean stopped;
    public static double seconds() { return time; }
    public static double driftX() { return x; }
    public static double driftZ() { return z; }

    public static void frame(Object level, long now, boolean paused, double target, double windX, double windZ) {
        if (world != level) {
            world = level;
            time = target;
            x = windX;
            z = windZ;
        } else if (level != null && !paused && !stopped) {
            // Discard the stall itself. Approach the server phase without a jump or reverse motion.
            double dt = Math.clamp((now - last) * 1e-9, 0.0, 0.1);
            time += dt;
            time += dt * Math.clamp((target - time) * 0.4, -0.10, 0.10);
            // AW transmits accumulated displacement, including corrections between packets.
            double dx = windX - x, dz = windZ - z;
            double blend = Math.min(-Math.expm1(-dt * 5), dt * 32 / Math.max(1e-9, Math.hypot(dx, dz)));
            x += dx * blend;
            z += dz * blend;
        }
        stopped = paused;
        last = now;
    }
}
