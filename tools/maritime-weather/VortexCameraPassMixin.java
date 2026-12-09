package friends.maritime.mixin;

import friends.maritime.CameraFeedPass;
import net.irisshaders.iris.Iris;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.maxenonyme.vortexengine.light.LightVolumes", remap = false)
abstract class VortexCameraPassMixin {
    // The global light index belongs to the world view. A feed can temporarily
    // use a different pipeline and must not change its lighting mode or draw state.
    @Inject(method = "onRenderStage", at = @At("HEAD"), cancellable = true)
    private static void friends$keepWorldLightingOutsideFeed(CallbackInfo ci) {
        if (CameraFeedPass.active() && Iris.getCurrentPack().isPresent()) ci.cancel();
    }
}
