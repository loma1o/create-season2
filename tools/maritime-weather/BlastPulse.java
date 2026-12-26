package friends.maritime;

/** One client-tick envelope for both senses. Never queue durations from an artillery salvo. */
final class BlastPulse {
    private static final int RISE = 2;
    private static final int HOLD = 7;
    private int age, length;
    private float from, peak, previous, current;

    void hit(double exposure, double duration) {
        if (!Double.isFinite(exposure) || !Double.isFinite(duration) || duration <= 0 || exposure <= 0.08) return;
        float t = (float) Math.min(1, (exposure - 0.08) / 0.75);
        float next = t * t * (3 - 2 * t);
        if (next < 0.01f || next < current || (age < RISE && next < peak)) return;
        from = current;
        peak = next;
        length = Math.clamp(Math.round((24 + 36 * peak) * duration), HOLD + 2, 60);
        age = 0;
    }

    boolean active() {
        return length != 0 || previous > 0;
    }

    float advance() {
        previous = current;
        if (length == 0) return 0;
        if (++age >= length) {
            length = 0;
            peak = current = 0;
        } else if (age <= RISE) {
            current = from + (peak - from) * age / RISE;
        } else if (age > HOLD) {
            float t = (length - age) / (float) (length - HOLD);
            current = peak * t * t * (3 - 2 * t);
        }
        return current;
    }

    float sample(float partial) {
        return previous + (current - previous) * Math.clamp(partial, 0f, 1f);
    }

    void reset() {
        age = length = 0;
        from = peak = previous = current = 0;
    }
}
