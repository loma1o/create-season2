package friends.maritime.mixin;

import net.irisshaders.iris.shadows.ShadowRenderingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.qwxon.bitsntracks.client.BntChainOutline", remap = false)
abstract class TrackOutlineShadowMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void friends$keepOutlineOutOfShadow(CallbackInfo ci) {
        if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) ci.cancel();
    }
}
