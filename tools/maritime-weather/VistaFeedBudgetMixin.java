package friends.maritime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.vista.client.textures.perspective.LiveFeedTexturesManager", remap = false)
abstract class VistaFeedBudgetMixin {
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
