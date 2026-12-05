package friends.monumentfloor.mixin;

import friends.monumentfloor.OverworldSeaLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class OverworldSeaLevelMixin {
    @Inject(method = "getSeaLevel", at = @At("HEAD"), cancellable = true)
    private void friends$useGeneratorSeaLevel(CallbackInfoReturnable<Integer> result) {
        Level level = (Level) (Object) this;
        if (!Level.OVERWORLD.equals(level.dimension())) return;
        if (level instanceof ServerLevel serverLevel) {
            var chunks = serverLevel.getChunkSource();
            if (chunks != null) result.setReturnValue(chunks.getGenerator().getSeaLevel());
        } else if (level.isClientSide()) {
            result.setReturnValue(OverworldSeaLevel.getClientSeaLevel());
        }
    }
}
