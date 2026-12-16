package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import uk.niknik.coedeposits.client.DepositClientCache;

@Mixin(value = DepositClientCache.class, remap = false)
abstract class DepositMapMixin {
    @Shadow private static volatile boolean enabled;

    // Set the launch default once. The existing map button and key still toggle the layer.
    @Inject(method = "<clinit>", at = @At("RETURN"), require = 1)
    private static void friends$hideDeposits(CallbackInfo ci) {
        enabled = false;
    }
}
