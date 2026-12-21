package friends.maritime.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets={"net.antopfr.advancedweather.client.event.LightningFlashHandler"}, remap=false)
abstract class WeatherFlashMixin {
    @Shadow private static int flashTick;
    @Inject(method="triggerFlash(F)V", at=@At("RETURN"), require=1)
    private static void friends$noDazzle(float strength, CallbackInfo ci) { flashTick = 0; }
}
