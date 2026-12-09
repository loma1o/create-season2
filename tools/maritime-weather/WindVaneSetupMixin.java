package friends.maritime.mixin;

import com.maxenonyme.highseas.client.WindVaneClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WindVaneClient.class, remap = false)
abstract class WindVaneSetupMixin {
    // The block cutout layer is already set. The remainder registers only the arrow instance.
    @Inject(method = "lambda$onClientSetup$1", at = @At(value = "FIELD", target =
        "Lcom/maxenonyme/highseas/CreateHighSeas;WIND_VANE_BE:Ljava/util/function/Supplier;"), cancellable = true)
    private static void useBlockEntityRenderer(CallbackInfo ci) {
        ci.cancel();
    }
}
