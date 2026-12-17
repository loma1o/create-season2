package friends.nature.mixin;

import aqario.fowlplay.common.entity.bird.FlyingBirdEntity;
import aqario.fowlplay.common.util.CylindricalRadius;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "aqario.fowlplay.common.util.TargetingUtils", remap = false)
abstract class LoadedFlightTarget {
    // At this point Fowl Play has resolved the absolute candidate. The remaining height
    // and air checks stay in this column. The caller already handles a missing target.
    @Inject(method = "tryFindAir", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"),
        cancellable = true, require = 1)
    private static void friends$skipUnloadedColumn(FlyingBirdEntity bird, CylindricalRadius radius,
            BlockPos offset, CallbackInfoReturnable<BlockPos> callback, @Local(ordinal = 1) BlockPos candidate) {
        if (bird.level() instanceof ServerLevel level
                && level.getChunkSource().getChunkNow(candidate.getX() >> 4, candidate.getZ() >> 4) == null) {
            callback.setReturnValue(null);
        }
    }
}
