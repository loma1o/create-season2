package friends.maritime;

import net.minecraft.world.level.ClipContext;

/** The terrain scanner shares the aircraft radar's raycaster. Only the
 * downward altimeter (including its debug view) should see liquid surfaces. */
public final class RadarSurface {
    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    public static boolean enter() {
        if (ACTIVE.get() != null) return false;
        ACTIVE.set(Boolean.TRUE);
        return true;
    }

    public static void leave(boolean outer) {
        if (outer) ACTIVE.remove();
    }

    public static ClipContext.Fluid mode(ClipContext.Fluid original) {
        return ACTIVE.get() != null ? ClipContext.Fluid.SOURCE_ONLY : original;
    }
}
