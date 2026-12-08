package friends.maritime;

import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Probe the snow itself after transforming it into the world's water. */
public final class SnowWaterContact {
    private static final double[][] POINTS = {{0.5, 0.5}, {0.1, 0.1}, {0.1, 0.9}, {0.9, 0.1}, {0.9, 0.9}};

    public static boolean touches(BlockPos pos, int layers, Function<Vec3, Vec3> transform,
                                  Predicate<Vec3> water, Predicate<Vec3> dryCabin) {
        for (var point : POINTS) {
            Vec3 bottom = transform.apply(new Vec3(pos.getX() + point[0], pos.getY() + 0.03, pos.getZ() + point[1]));
            if (!water.test(bottom)) continue;
            Vec3 above = transform.apply(new Vec3(pos.getX() + point[0], pos.getY() + layers / 8.0 + 0.04, pos.getZ() + point[1]));
            // Snow can occupy a cell omitted by the compartment's air-cell set.
            if (!dryCabin.test(bottom) && !dryCabin.test(above)) return true;
        }
        return false;
    }
}
