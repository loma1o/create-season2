package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.maritime.Wind;
import net.antopfr.advancedweather.api.AdvancedWeatherAPI;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.antopfr.advancedweather.weather.Weatherless;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.predicates.WeatherCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WeatherCheck.class, remap = false)
abstract class WeatherCheckMixin {
    @WrapOperation(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isThundering()Z"),
            require = 1)
    private boolean friends$predicateThunder(ServerLevel level, Operation<Boolean> original) {
        if (original.call(level)) return true;
        return Wind.active(level) && !Weatherless.in(level)
                && AdvancedWeatherAPI.getCurrentWeather(level) == WeatherTypes.THUNDERSTORM;
    }
}
