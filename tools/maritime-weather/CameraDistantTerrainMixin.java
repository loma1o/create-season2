package friends.maritime.mixin;

import friends.maritime.CameraFeedPass;
import friends.maritime.PanelPerspective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.ClientApi", remap = false)
abstract class CameraDistantTerrainMixin {
    @Inject(method = {"renderLods", "renderDeferredLodsForShaders", "renderFadeOpaque", "renderFadeTransparent"},
            at = @At("HEAD"), cancellable = true)
    private void friends$skipCameraTerrain(CallbackInfo ci) {
        if (CameraFeedPass.active() && !PanelPerspective.drawingPanel()) ci.cancel();
    }
}
