package friends.maritime.mixin;
import friends.maritime.Wind;
import net.antopfr.advancedweather.content.WeatherRecord;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.weather.AtmosphericSystem;
import net.antopfr.advancedweather.weather.wind.WindScale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = WeatherRecord.class, remap = false)
abstract class ReportMixin {
    @Redirect(method = "capture", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/weather/AtmosphericSystem;getWindIntensity()F"))
    private static float recordedWind(AtmosphericSystem atmosphere, ServerLevel level, BlockPos pos, WeatherStationBlockEntity station) {
        return Wind.active(level) ? WindScale.kmhToIntensity(Wind.atInstrument(level, pos).speedKmh()) : atmosphere.getWindIntensity();
    }
}
