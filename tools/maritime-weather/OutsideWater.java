package friends.maritime;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;

// Read terrain storage directly: Deep Seas may mask world fluid queries inside a hull.
public final class OutsideWater {
    public static boolean at(ClientLevel level, Vec3 point) {
        BlockPos pos = BlockPos.containing(point);
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || level.isOutsideBuildHeight(pos)) return false;
        int section = chunk.getSectionIndex(pos.getY());
        var states = chunk.getSection(section);
        var fluid = states.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15).getFluidState();
        if (!fluid.is(FluidTags.WATER)) return false;
        if (point.y - pos.getY() < fluid.getOwnHeight()) return true;
        if (level.isOutsideBuildHeight(pos.above())) return false;
        int above = pos.getY() + 1;
        return chunk.getSection(chunk.getSectionIndex(above)).getBlockState(pos.getX() & 15, above & 15,
                pos.getZ() & 15).getFluidState().is(FluidTags.WATER);
    }
}
