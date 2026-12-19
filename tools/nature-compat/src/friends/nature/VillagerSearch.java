package friends.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathfindingContext;

/** One normal, synchronous MCA navigation pass. Preserve the vanilla / NeoForge
 * path type queries, including the mutable position used for adjacent hazards. */
public final class VillagerSearch extends PathfindingContext {
    private final SearchWindow<BlockState> blocks;

    public VillagerSearch(PathNavigationRegion region, Mob mob, SearchWindow<BlockState> blocks) {
        super(region, mob);
        this.blocks = blocks;
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        long packed = pos.asLong();
        BlockState cached = blocks.read(packed);
        return cached != null ? cached : blocks.remember(packed, super.getBlockState(pos));
    }
}
