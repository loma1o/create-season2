package friends.maritime.mixin;

import net.antopfr.advancedweather.compat.coldsweat.ColdSweatCompat;
import net.antopfr.advancedweather.weather.Weatherless;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ColdSweatCompat.class, remap = false)
abstract class DryDimensionsMixin {
    @Inject(method = "weatherDeltaCelsius", at = @At("HEAD"), cancellable = true)
    private static void weatherlessTemperature(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (Weatherless.in(level)) cir.setReturnValue(0f);
    }
}
