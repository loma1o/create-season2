package friends.maritime;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Conservative early exit for Sable Waves 3.0.0's native surface mesh. */
public final class WaveFootprint {
    private static final Predicate<BlockState> FLUID = state -> !state.getFluidState().isEmpty();
    private WaveFootprint() {}

    public static int probeY(int cameraY, int sea) {
        return Math.min(cameraY, sea + 16);
    }

    static int radius(double configured) {
        // The quality controller can only shrink the configured square. Current
        // streaks reach at least 16, beach swash probes 3 and a borrowed column 1.
        return (int) Math.ceil(Math.max(16, Math.min(128, configured))) + 4;
    }

    public static boolean dry(ClientLevel level, Vec3 eye, int sea, double range) {
        if (!(range > 0) || !Double.isFinite(range) || !Double.isFinite(eye.x)
                || !Double.isFinite(eye.y) || !Double.isFinite(eye.z)) return false;
        int x = (int) Math.floor(eye.x), z = (int) Math.floor(eye.z);
        int y = probeY((int) Math.floor(eye.y), sea);
        int r = radius(range);
        // columnSurface looks from y+8 through y-24, inclusive. A waterlogged
        // block, a possible mod fluid or a missing client chunk keeps drawing on.
        int lo = y - 24, hi = y + 8;
        if (lo < level.getMinBuildHeight() || hi >= level.getMaxBuildHeight()) return false;
        int first = level.getSectionIndex(lo), last = level.getSectionIndex(hi);
        int centreX = x >> 4, centreZ = z >> 4;
        // Test the camera chunk first so the open-water path is cheap.
        int budget = inspect(level, centreX, centreZ, first, last, lo, hi, 8192);
        if (budget < 0) return false;
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) {
            for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
                if (cx == centreX && cz == centreZ) continue;
                budget = inspect(level, cx, cz, first, last, lo, hi, budget);
                if (budget < 0) return false;
            }
        }
        return true;
    }

    // Return the remaining boundary-scan budget, or -1 if the mesh must run.
    private static int inspect(ClientLevel level, int x, int z, int first, int last,
                               int lo, int hi, int budget) {
        LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
        if (chunk == null) return -1;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = first; i <= last; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(FLUID)) continue;
            // A cave below the scan floor may share a palette with the dry
            // surface. Never cache a negative result across frames.
            int from = i == first ? lo & 15 : 0;
            int to = i == last ? hi & 15 : 15;
            if (from == 0 && to == 15) return -1;
            budget -= (to - from + 1) * 256;
            if (budget < 0) return -1;
            for (int dy = to; dy >= from; dy--)
                for (int dz = 0; dz < 16; dz++)
                    for (int dx = 0; dx < 16; dx++)
                        if (!section.getFluidState(dx, dy, dz).isEmpty()) return -1;
        }
        return budget;
    }
}
