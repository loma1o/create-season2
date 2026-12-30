package friends.maritime;

import java.util.function.IntPredicate;

public final class DimensionWeatherHazard {
    public static final int ROOF_REACH = 50;
    public static final float BURN_CHANCE = 0.25f;
    public static final float BURN_SECONDS = 2.0f;
    public static final int LIGHTNING_COOLDOWN_MIN = 10 * 20 - 1;
    public static final int LIGHTNING_COOLDOWN_RANGE = (30 - 10) * 20 + 1;

    private DimensionWeatherHazard() {}

    public static boolean roofWithinReach(double headY, int minY, int maxYExclusive, IntPredicate blocksMotion) {
        if (!Double.isFinite(headY) || maxYExclusive <= minY) return false;
        int first = Math.max(minY, (int) Math.ceil(headY));
        int last = Math.min(maxYExclusive - 1, (int) Math.floor(headY + ROOF_REACH));
        for (int y = first; y <= last; y++) {
            if (blocksMotion.test(y)) return true;
        }
        return false;
    }

    public static int lightningCeiling(int minY, int maxYExclusive, int logicalHeight) {
        return Math.max(minY, Math.min(maxYExclusive - 1, minY + logicalHeight - 8));
    }
}
