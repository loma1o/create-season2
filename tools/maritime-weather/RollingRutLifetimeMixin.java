package friends.maritime.mixin;

import dev.throughmud.CopycatTerrainCompat;
import dev.throughmud.NativeTerrain;
import dev.throughmud.SoilWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = {SoilWorld.class, NativeTerrain.class, CopycatTerrainCompat.class}, remap = false)
abstract class RollingRutLifetimeMixin {
    // Only fresh rolling contacts pass through these callers. Saved absolute deadlines
    // are read by RutMemory.load and must never be extended on world reload.
    @ModifyArg(method = "*", at = @At(value = "INVOKE", target =
        "Ldev/throughmud/RutMemory;remember(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;J)V"),
        index = 2, require = 1)
    private static long friends$twoDays(long originalDeadline) {
        return originalDeadline - 2400L + 48000L;
    }
}
