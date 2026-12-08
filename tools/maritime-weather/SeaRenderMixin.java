package friends.maritime.mixin;

import friends.maritime.ShaderSea;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, remap = false)
abstract class SeaRenderMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V", shift = At.Shift.AFTER))
    private void friends$sampleSea(DeltaTracker tracker, CallbackInfo ci) {
        if (ModList.get().isLoaded("iris")) {
            ShaderSea.update(tracker);
            if(ModList.get().isLoaded("distanthorizons")) friends.maritime.DhSnowBridge.update(tracker);
        }
    }
}
