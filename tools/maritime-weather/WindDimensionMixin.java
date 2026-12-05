package friends.maritime.mixin;

import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.antopfr.advancedweather.compat.sable.ContraptionWindCompat;
import net.antopfr.advancedweather.weather.Weatherless;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ContraptionWindCompat.class, remap = false)
abstract class WindDimensionMixin {
    @Inject(method = "onPhysicsTick", at = @At("HEAD"), cancellable = true)
    private static void weatherlessHull(SubLevelPhysicsSystem system, double step, CallbackInfo ci) {
        if (system.getLevel() != null && Weatherless.in(system.getLevel())) ci.cancel();
    }
}
