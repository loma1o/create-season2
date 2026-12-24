package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.Readings;
import net.minecraft.core.BlockPos;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor.SensorType;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.antopfr.advancedweather.content.block.station.WeatherStationDisplaySource;
import net.antopfr.advancedweather.weather.LocalAtmosphere;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WeatherStationDisplaySource.class, remap = false)
abstract class DisplayMixin {
    @Redirect(method="provideText",at=@At(value="INVOKE",target=
        "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return friends.maritime.FaceUnits.bar(text,args);}
    @Redirect(method="provideText",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalTemperature(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$temperature(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalTemperature(level,pos);
        var world=Readings.worldSensor(level,pos,SensorType.THERMOMETER);
        return Readings.temperature(level,world);
    }
    @Redirect(method="provideText",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalPressure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$pressure(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalPressure(level,pos);
        var world=Readings.worldSensor(level,pos,SensorType.BAROMETER);
        return Readings.pressure(level,world);
    }
    @Redirect(method="provideText",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getLocalHumidity(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$humidity(ServerLevel level,BlockPos pos){
        if(!Wind.active(level))return LocalAtmosphere.getLocalHumidity(level,pos);
        var world=Readings.worldSensor(level,pos,SensorType.HYGROMETER);
        return LocalAtmosphere.getLocalHumidity(level,world);
    }
    @Redirect(method = "provideText", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/weather/LocalAtmosphere;getWindKmh(Lnet/minecraft/server/level/ServerLevel;)F"))
    private float windAtSource(ServerLevel level, DisplayLinkContext context, DisplayTargetStats stats) {
        return Wind.active(level) ? Wind.atInstrument(level, context.getSourcePos()).speedKmh() : LocalAtmosphere.getWindKmh(level);
    }

    @Inject(method = "provideText", at = @At("RETURN"), cancellable = true)
    private void bearing(DisplayLinkContext context, DisplayTargetStats stats, CallbackInfoReturnable<List<MutableComponent>> cir) {
        if (!Wind.active(context.level()) || cir.getReturnValue().isEmpty()) return;
        var result = new ArrayList<>(cir.getReturnValue());
        int i = result.size() - 1;
        var air = Wind.atInstrument(context.level(), context.getSourcePos());
        result.set(i, result.get(i).copy().append(Wind.label(Wind.bearing(air))));
        cir.setReturnValue(result);
    }
}
