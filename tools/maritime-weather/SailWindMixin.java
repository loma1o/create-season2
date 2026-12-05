package friends.maritime.mixin;
import friends.maritime.Wind;

import com.maxenonyme.highseas.wind.WindManager;
import com.maxenonyme.highseas.wind.WindSample;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WindManager.class, remap = false)
abstract class SailWindMixin {
    @Inject(method = "getWind(Lnet/minecraft/world/level/Level;DDD)Lcom/maxenonyme/highseas/wind/WindSample;",
            at = @At("HEAD"), cancellable = true)
    private static void localWind(Level level, double x, double y, double z, CallbackInfoReturnable<WindSample> cir) {
        if (Wind.active(level)) cir.setReturnValue(Wind.forSail(WindField.sample(level, x, y, z)));
    }
}
