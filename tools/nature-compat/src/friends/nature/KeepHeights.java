package friends.nature;

import friends.nature.mixin.KeepColumnAccess;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.function.Predicate;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** Reuse exact native height samples during Mimicry's paired settlement survey.
 * The forge alone evaluates up to 21 sites x 25 columns x 2 heightmaps twice. */
public final class KeepHeights implements Predicate<BlockState> {
    public static final boolean NATIVE = Boolean.getBoolean("friends.nativeKeepHeights");
    private static final ThreadLocal<KeepHeights> LAST = ThreadLocal.withInitial(KeepHeights::new);
    private static final long ABSENT = Long.MIN_VALUE;
    private final Long2LongOpenHashMap heights = new Long2LongOpenHashMap(128);
    private WeakReference<RandomState> noise = new WeakReference<>(null);
    private WeakReference<NoiseBasedChunkGenerator> generator = new WeakReference<>(null);
    private long chunk;
    private int min, height, liquidDepth;
    private boolean seenSurface;

    private KeepHeights() {
        heights.defaultReturnValue(ABSENT);
    }

    public static int get(NoiseBasedChunkGenerator generator, RandomState noise, LevelHeightAccessor bounds,
                          long chunk, int x, int z, Heightmap.Types type) {
        var scan = LAST.get();
        if (scan.noise.get() != noise || scan.generator.get() != generator || scan.chunk != chunk ||
                scan.min != bounds.getMinBuildHeight() || scan.height != bounds.getHeight()) {
            scan.heights.clear();
            scan.noise = new WeakReference<>(noise);
            scan.generator = new WeakReference<>(generator);
            scan.chunk = chunk;
            scan.min = bounds.getMinBuildHeight();
            scan.height = bounds.getHeight();
        }
        long key = ChunkPos.asLong(x, z);
        long pair = scan.heights.get(key);
        if (pair == ABSENT) {
            // Same downward traversal as getFirstOccupiedHeight. Count the
            // distance from the first non-air block to the first solid block.
            scan.seenSurface = false;
            scan.liquidDepth = 0;
            int floor = ((KeepColumnAccess)(Object) generator)
                    .friends$column(bounds, noise, x, z, null, scan).orElse(scan.min) - 1;
            int surface = floor + scan.liquidDepth;
            pair = ChunkPos.asLong(floor, surface);
            if (scan.heights.size() < 1024) scan.heights.put(key, pair);
        }
        return type == Heightmap.Types.OCEAN_FLOOR_WG ? (int) pair : (int)(pair >>> 32);
    }

    @Override public boolean test(BlockState state) {
        if (Heightmap.Types.OCEAN_FLOOR_WG.isOpaque().test(state)) return true;
        if (!seenSurface) seenSurface = Heightmap.Types.WORLD_SURFACE_WG.isOpaque().test(state);
        if (seenSurface) liquidDepth++;
        return false;
    }
}
