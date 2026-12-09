package friends.maritime.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.maritime.CameraFeedPass;
import java.util.UUID;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager", remap = false)
abstract class VistaFeedBudgetMixin {
    @Inject(method = "canUpdateFromCurrentPass", at = @At("HEAD"), cancellable = true)
    private static void friends$keepFeedUpdatesOutsideCameras(UUID id,
            CallbackInfoReturnable<Boolean> ci) {
        if (CameraFeedPass.active()) ci.setReturnValue(false);
    }

    @ModifyArg(method = "lambda$static$0", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/mehvahdjukaar/vista/client/AdaptiveUpdateScheduler$Builder;maxUpdatesPerSecond(D)Lnet/mehvahdjukaar/vista/client/AdaptiveUpdateScheduler$Builder;"))
    private static double friends$maxFeedRate(double configured) {
        return Math.min(configured, 6);
    }

    @ModifyArg(method = "lambda$static$0", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/mehvahdjukaar/vista/client/AdaptiveUpdateScheduler$Builder;minUpdatesPerSecond(D)Lnet/mehvahdjukaar/vista/client/AdaptiveUpdateScheduler$Builder;"))
    private static double friends$minFeedRate(double configured) {
        return Math.min(configured, 1);
    }
}
