package friends.maritime;

import net.minecraft.world.phys.Vec3;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;

/** Wind-blown grains under an exposed hull; never a physical snow layer. */
public final class UndersideSnow {
    public static double wind(Vec3 normal, double windX, double windZ) {
        // Eddies can reach a downward face; a tilted windward face receives more.
        return Math.max(Math.max(0, normal.x * windX + normal.z * windZ),
                0.35 * Math.hypot(windX, windZ));
    }

    public static boolean exterior(Vec3 localStart, double hullBottom, BiPredicate<Vec3, Vec3> shipBlocked) {
        // A floor or another hull surface below this face identifies an interior ceiling.
        Vec3 below = new Vec3(localStart.x, Math.min(localStart.y - 0.01, hullBottom - 1), localStart.z);
        return !shipBlocked.test(localStart, below);
    }

    public static boolean exposed(Vec3 localStart, Vec3 worldStart, double windX, double windZ,
                                  UnaryOperator<Vec3> toLocal, BiPredicate<Vec3, Vec3> shipBlocked,
                                  BiPredicate<Vec3, Vec3> terrainBlocked) {
        Vec3 incoming = new Vec3(windX, 0, windZ);
        if (incoming.lengthSqr() < 0.000001) return false;
        // Trace sideways under the hull, rather than upwards into its own floor.
        Vec3 end = worldStart.add(incoming.normalize().scale(8));
        return !shipBlocked.test(localStart, toLocal.apply(end)) && !terrainBlocked.test(worldStart, end);
    }

    private UndersideSnow() {}
}
