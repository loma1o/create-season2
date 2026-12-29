package friends.nature;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Sound queries only. Never change water physics, breathing or the actual world. */
public final class DryFooting {
    private DryFooting() {}

    private static Vec3 feet(Entity entity) {
        return Sable.HELPER.projectOutOfSubLevel(entity.level(),entity.position()).add(0, .08, 0);
    }

    private static BlockState sample(SubLevel ship, Vec3 point) {
        if (ship == null || ship.getPlot() == null) return null;
        var pos = BlockPos.containing(ship.logicalPose().transformPositionInverse(point));
        var plot = ship.getPlot();
        var chunk = plot.getChunk(plot.toLocal(new ChunkPos(pos)));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    public static boolean dry(Entity entity) {
        var level = entity.level();
        var feet = feet(entity);
        // Test actual compartment air, not the larger visual mask (it includes the hull).
        if (CompartmentTracker.isInSealedExact(level,feet)) return true;
        var regions = WaterOcclusionContainer.getContainer(level);
        if (regions == null || !regions.isOccluded(feet)) return false;
        // A bucket, waterlogged step or a flooded hold still makes a wet footstep.
        var block = sample(Sable.HELPER.getTrackingOrVehicleSubLevel(entity),feet);
        return block == null || block.getFluidState().isEmpty();
    }

    public static BlockState floor(Entity entity) {
        var ship = Sable.HELPER.getTrackingOrVehicleSubLevel(entity);
        Vec3 at = feet(entity);
        for (double offset : new double[]{.23, .68, 1.03}) {
            var state = sample(ship, at.subtract(0,offset,0));
            if (state != null && !state.isAir() && state.getFluidState().isEmpty()) return state;
        }
        return null;
    }
}
