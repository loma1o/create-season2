package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.LocalSea;
import dev.ashok.sablewaves.WavesConfig;
import dev.ashok.sablewaves.compat.ExternalWeather;
import dev.ashok.sablewaves.ocean.OceanConditions;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ExternalWeather.class, remap = false)
abstract class SeaWeatherMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private static void surfaceWind(Level level, WavesConfig config, OceanConditions ocean,
                                    double x, double y, double z, double[] scratch, CallbackInfo ci) {
        if (Wind.active(level)) {
            LocalSea.weather(level, ocean, x, z);
            ci.cancel();
        }
    }
}
