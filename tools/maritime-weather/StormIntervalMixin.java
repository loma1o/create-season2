package friends.maritime.mixin;

import friends.maritime.DimensionWeatherHazard;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets="net.antopfr.advancedweather.server.event.LightningServerEvent", remap=false)
abstract class StormIntervalMixin {
    @ModifyConstant(method="tickLightning", constant=@Constant(intValue=100), require=1, allow=1)
    private static int friends$interval(int base) {
        // Advanced Weather resumes on the tick after its cooldown reaches zero.
        return DimensionWeatherHazard.LIGHTNING_COOLDOWN_MIN;
    }

    @ModifyConstant(method="tickLightning", constant=@Constant(intValue=200), require=1, allow=1)
    private static int friends$intervalRange(int base) {
        return DimensionWeatherHazard.LIGHTNING_COOLDOWN_RANGE;
    }

    @ModifyConstant(method="tickLightning", constant=@Constant(intValue=120), require=1, allow=1)
    private static int friends$netherCeiling(int base, ServerPlayer player, ServerLevel level, WeatherTypes weather) {
        return DimensionWeatherHazard.lightningCeiling(level.getMinBuildHeight(), level.getMaxBuildHeight(),
                level.dimensionType().logicalHeight());
    }
}
