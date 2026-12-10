package friends.maritime;

public final class BeltSlopeRuts {
    private BeltSlopeRuts() {}
    private static final class State { double pressure = -1; }
    private static final ThreadLocal<State> PRESS = ThreadLocal.withInitial(State::new);
    public static double slope(double upY) {
        if (!Double.isFinite(upY) || upY <= 0) return 0;
        double y = Math.min(1, upY);
        double grade = Math.sqrt(Math.max(0, 1-y*y)) / Math.max(0.1, y);
        double t = Math.clamp((grade-0.09)/0.41, 0, 1);
        return t*t*(3-2*t);
    }
    public static double speed(double slope) { return 0.25-0.17*slope; }
    public static double spacingSquared(double slope) {
        double spacing = 0.12-0.06*slope;
        return spacing*spacing;
    }
    public static boolean active() { return PRESS.get().pressure >= 0; }
    public static double enter(double slope) { State state=PRESS.get(); double old=state.pressure; state.pressure=slope; return old; }
    public static void restore(double old) { PRESS.get().pressure=old; }
    public static int depth(int original, int cap, double mass, double threshold, boolean belt) {
        double slope=PRESS.get().pressure;
        if (!belt || slope<0 || !Double.isFinite(mass) || mass<=0 || !Double.isFinite(threshold)) return original;
        // A real loaded belt must deform soft terrain even below the old per-contact threshold.
        int base = mass >= Math.max(0,threshold) ? 2 : 1;
        int requested = base + (int)Math.floor(2*slope+1e-9);
        return Math.max(original, Math.min(cap, requested));
    }
}
