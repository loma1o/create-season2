package friends.maritime;

import java.util.function.IntBinaryOperator;

/** Geometry only. The caller supplies already loaded heightmaps or a worldgen noise sampler. */
public final class AirRoute {
    private AirRoute() {}

    public static int radius(int viewChunks) {
        // Leave two chunks for the template, chunk rounding and the edge of the player ticket.
        return Math.max(16, 16 * (viewChunks - 2));
    }

    public static boolean clear(int x, int y, int z, double yaw, int distance, IntBinaryOperator height) {
        double dx = -Math.sin(yaw);
        double dz = -Math.cos(yaw);
        // Both models are 17 x 7 x 18. Check the wings and the ends of the route,
        // including the lowest cruise altitude, before committing an assembly.
        int clearance = Math.min(252, y) - 8;
        for (int step = -10; step <= distance + 10; step++) {
            double xx = x + 0.5 + step * dx;
            double zz = z + 0.5 + step * dz;
            for (int side = -10; side <= 10; side++) {
                int sx = (int) Math.floor(xx - side * dz);
                int sz = (int) Math.floor(zz + side * dx);
                if (height.applyAsInt(sx, sz) >= clearance) return false;
            }
        }
        return true;
    }

    public static int balloonY(int x, int z, int floor, int topExclusive, IntBinaryOperator surface) {
        // The 5 x 11 x 5 template rotates around its origin. All samples stay in its chunk.
        int ground = surface.applyAsInt(x, z);
        for (int dx : new int[]{-4, 4}) {
            for (int dz : new int[]{-4, 4}) {
                ground = Math.max(ground, surface.applyAsInt(x + dx, z + dz));
            }
        }
        return Math.min(topExclusive - 11, Math.max(floor, ground + 64));
    }
}
