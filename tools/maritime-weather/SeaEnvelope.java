package friends.maritime;

/**
 * Render-only smoothing. Wind samples, fetch and tide change at tick/bucket
 * boundaries. Never low-pass phase or vertex position (would swim with the camera).
 */
public final class SeaEnvelope {
    private double last = Double.NaN, blend, dt;
    private double tide, regional;
    private final double[] heights = new double[8];

    public void reset() { last = Double.NaN; }

    public void begin(double now, double targetTide, double targetRegion) {
        boolean initial = Double.isNaN(last) || now < last;
        dt = initial ? Double.POSITIVE_INFINITY : Math.min(.1, now - last);
        last = now;
        blend = -Math.expm1(-dt / 1.8);
        tide = approach(tide, targetTide, .09);
        regional = approach(regional, targetRegion, .22);
    }

    private double approach(double previous, double target, double rate) {
        return previous + Math.clamp((target - previous) * blend, -rate * dt, rate * dt);
    }

    public float amplitude(int index, double target) {
        return (float)(heights[index] = approach(heights[index], target, .30));
    }

    public float tide() { return (float)tide; }
    public float region() { return (float)regional; }
}
