package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ashok.sablewaves.SeaTags;
import dev.ashok.sablewaves.physics.WaterProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WaterProbe.class, remap = false)
abstract class CoastalProbeMixin {
    // Shared by native surface rendering and the hull force engine.
    @ModifyReturnValue(method = "isSeaBiome", at = @At("RETURN"))
    private static boolean friends$includeCoast(boolean sea, Level level, BlockPos pos) {
        if (sea || Math.abs(pos.getY() + 1 - level.getSeaLevel()) > 1) return sea;
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int distance = 8; distance <= 32; distance *= 2) {
                sample.set(pos.getX() + side.getStepX() * distance, level.getSeaLevel() - 1,
                           pos.getZ() + side.getStepZ() * distance);
                if (!level.hasChunkAt(sample) || !SeaTags.isSeaWater(level.getFluidState(sample))) break;
                if (SeaTags.isSeaBiome(level.getBiome(sample))) return true;
            }
        }
        return false;
    }
}
