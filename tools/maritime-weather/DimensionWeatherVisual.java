package friends.maritime;

public final class DimensionWeatherVisual {
    public static final double LAVA_RADIUS = 23.0;
    public static final double LAVA_HEIGHT = 22.0;
    public static final float LAVA_ATTEMPTS = 60.0f;
    public static final double VOID_RADIUS = 26.0;
    public static final double VOID_HEIGHT = 12.0;
    public static final double VOID_SPREAD = 8.0;
    public static final float VOID_ATTEMPTS = 51.0f;
    public static final int MAX_LAVA_ATTEMPTS = 108;
    public static final int MAX_VOID_ATTEMPTS = 96;
    public static final double MAX_SHIFT = 36.0;

    private DimensionWeatherVisual() {}

    public static double driftTicks(double height, double downwardSpeed, double gravity) {
        double vertical = downwardSpeed, horizontal = 1.0, sum = 0.0;
        for(int tick=0; height>0.0 && tick<64; tick++) {
            vertical += gravity * 0.04;
            double fraction = Math.min(1.0, height / vertical);
            sum += horizontal * fraction;
            height -= vertical;
            vertical *= 0.98;
            horizontal *= 0.98;
        }
        return sum;
    }

    public static double compensationScale(double windX, double windZ, double height, boolean lava) {
        double speed = Math.hypot(windX, windZ);
        if (!Double.isFinite(speed) || speed == 0.0) return 0.0;
        double drift = driftTicks(Math.max(0.0,height), lava ? 0.75 : 0.85, lava ? 1.2 : 1.0);
        return Math.min(drift, MAX_SHIFT / speed);
    }

    public static int budget(int count, boolean reduced, int cap) {
        return Math.min(cap, Math.max(0, reduced ? Math.round(count * 0.67f) : count));
    }

    public static int ashCount(int count) { return count + 24; }

    public static int brimstoneCount(int count) {
        return count <= 0 ? 0 : count >= 128 ? count : Math.min(128, Math.round(count * 1.25f));
    }

    public static float overlay(float intensity) { return intensity * 0.55f; }
    public static float voidOverlay(float intensity) { return intensity * 0.70f; }
    public static float endMistAlpha(float alpha, boolean end) {
        return end && alpha < 0.85f ? Math.min(0.85f, alpha * 1.20f) : alpha;
    }
}
