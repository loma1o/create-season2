package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.Readings;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor.SensorType;
import net.antopfr.advancedweather.weather.LocalAtmosphere;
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
    @Redirect(method="capture",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalTemperature(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private static float friends$temperature(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalTemperature(level,pos);
        return Readings.temperature(level,Readings.stationPos(level,pos,
                net.antopfr.advancedweather.content.block.sensor.IWeatherSensor.SensorType.THERMOMETER));
    }
    @Redirect(method="capture",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalPressure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private static float friends$pressure(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalPressure(level,pos);
        var world=Wind.measurementBlock(level,pos);
        return Readings.pressure(level,world);
    }
    @Redirect(method="capture",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalHumidity(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private static float friends$humidity(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalHumidity(level,pos);
        var world=Wind.measurementBlock(level,pos);
        return LocalAtmosphere.getLocalHumidity(level,world);
    }
    @Redirect(method = "capture", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/weather/AtmosphericSystem;getWindIntensity()F"))
    private static float recordedWind(AtmosphericSystem atmosphere, ServerLevel level, BlockPos pos, WeatherStationBlockEntity station) {
        return Wind.active(level) ? WindScale.kmhToIntensity(Wind.atInstrument(level, pos).speedKmh()) : atmosphere.getWindIntensity();
    }
}
