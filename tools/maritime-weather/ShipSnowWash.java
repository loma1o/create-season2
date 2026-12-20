package friends.maritime;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.List;

@EventBusSubscriber(modid = "friends_maritime_weather")
public final class ShipSnowWash {
    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        // Snapshot only the due ships before the first block mutation.
        java.util.ArrayList<ServerSubLevel> due = null;
        long tick = level.getGameTime();
        for (var ship : container.getAllSubLevels()) {
            if (ship.isRemoved() || Math.floorMod(tick + ship.getUniqueId().hashCode(), 10) != 0) continue;
            if (due == null) due = new java.util.ArrayList<>();
            due.add(ship);
        }
        if (due != null) for (var ship : due) if (!ship.isRemoved()) wash(level, ship);
    }

    private static void wash(ServerLevel level, ServerSubLevel ship) {
        // Loaded ship chunks only. Never load terrain or touch stationary terrain snow.
        var pose = ship.logicalPose();
        var pos = new BlockPos.MutableBlockPos();
        for (var holder : List.copyOf(ship.getPlot().getLoadedChunks())) {
            var chunk = holder.getChunk();
            var chunkPos = chunk.getPos();
            if (!ship.getPlot().contains(chunkPos)
                    || ship.getPlot().getChunk(ship.getPlot().toLocal(chunkPos)) != chunk) continue;
            for (int sectionIndex = 0; sectionIndex < chunk.getSections().length; sectionIndex++) {
                var section = chunk.getSection(sectionIndex);
                if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Blocks.SNOW))) continue;
                int baseY = chunk.getSectionYFromSectionIndex(sectionIndex) << 4;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    var state = section.getBlockState(x, y, z);
                    if (!state.is(Blocks.SNOW)) continue;
                    pos.set((chunkPos.x << 4) + x, baseY + y, (chunkPos.z << 4) + z);
                    if (SnowWaterContact.touches(pos, state.getValue(SnowLayerBlock.LAYERS), pose::transformPosition,
                            point -> waterAt(level, point), point -> CompartmentTracker.isInSealedExact(level, point))) {
                        // Use the ordinary server update path (including Sable synchronization), no item drops.
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    private static boolean waterAt(ServerLevel level, Vec3 point) {
        var pos = BlockPos.containing(point);
        if (level.isOutsideBuildHeight(pos)) return false;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        // Raw terrain palette bypasses Deep Seas' dry-pocket masking of fluid queries.
        var fluid = chunk.getSection(chunk.getSectionIndex(pos.getY()))
                .getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15).getFluidState();
        if (!fluid.is(FluidTags.WATER)) return false;
        if (point.y - pos.getY() < fluid.getOwnHeight()) return true;
        int above = pos.getY() + 1;
        return !level.isOutsideBuildHeight(above) && chunk.getSection(chunk.getSectionIndex(above))
                .getBlockState(pos.getX() & 15, above & 15, pos.getZ() & 15).getFluidState().is(FluidTags.WATER);
    }
}
