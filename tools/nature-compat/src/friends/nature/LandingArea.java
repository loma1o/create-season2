package friends.nature;

/** Match the one-block collision margin and rounding in Lithium 0.15.4. */
public final class LandingArea {
    private LandingArea() {}

    @FunctionalInterface
    public interface Ready {
        boolean at(int chunkX, int chunkZ);
    }

    public static boolean loaded(double minX, double minZ, double maxX, double maxZ, Ready ready) {
        int left = ((int) Math.floor(minX - 1.0e-7) - 1) >> 4;
        int right = ((int) Math.floor(maxX + 1.0e-7) + 1) >> 4;
        int back = ((int) Math.floor(minZ - 1.0e-7) - 1) >> 4;
        int front = ((int) Math.floor(maxZ + 1.0e-7) + 1) >> 4;
        for (int x = left; x <= right; x++)
            for (int z = back; z <= front; z++)
                if (!ready.at(x, z)) return false;
        return true;
    }
}
