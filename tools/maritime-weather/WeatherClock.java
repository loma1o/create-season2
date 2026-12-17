package friends.maritime;

/** Updated by the render thread at frame start. */
public final class WeatherClock {
    private static Object world;
    private static long last;
    private static double waveTime, cloudTime;
    private static boolean stopped;

    public static double seconds() { return waveTime; }
    public static double cloudSeconds() { return cloudTime; }

    public static void frame(Object level, long now, boolean paused, double target) {
        if (world != level) {
            world = level;
            waveTime = target;
            cloudTime = 0;
        } else if (level != null && !paused && !stopped) {
            double elapsed = Math.clamp((now - last) * 1e-9, 0.0, 0.1);
            // Clouds have a constant local drift. World and weather changes only affect their appearance.
            cloudTime += elapsed;
            waveTime += elapsed;
            waveTime += elapsed * Math.clamp((target - waveTime) * 0.4, -0.10, 0.10);
        }
        stopped = paused;
        last = now;
    }
}
