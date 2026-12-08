package friends.maritime;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class SnowShelter {
    public static boolean covered(ClientLevel level, Vec3 point) {
        var pos = BlockPos.containing(point);
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return true;
        // LevelChunk.getHeight returns the Y of the top block. Resolve the shape
        // in that last cell so slabs, panes and stairs do not expose their insides.
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        if (top != pos.getY()) return top > pos.getY();
        var shape = chunk.getBlockState(pos).getShape(level, pos);
        Vec3 local = point.subtract(Vec3.atLowerCornerOf(pos));
        for (var box : shape.toAabbs()) {
            if (local.x >= box.minX && local.x < box.maxX && local.z >= box.minZ && local.z < box.maxZ
                    && local.y < box.maxY) return true;
        }
        return false;
    }
}
