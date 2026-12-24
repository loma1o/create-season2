package friends.maritime.mixin;
import friends.maritime.Wind;
import net.antopfr.advancedweather.client.state.ClientAtmosphereState;
import net.antopfr.advancedweather.compat.catnip.Smoothed;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor.SensorType;
import net.minecraft.core.BlockPos;

import net.antopfr.advancedweather.client.wind.ClientWind;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.content.block.station.WeatherStationScreen;
import net.antopfr.advancedweather.util.Key;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = WeatherStationScreen.class, remap = false)
abstract class StationScreenMixin {
    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return friends.maritime.FaceUnits.bar(text,args);}
    @Shadow @Final private WeatherStationBlockEntity station;

    @Shadow @Final private Smoothed displayTemp;
    @Shadow @Final private Smoothed displayPressure;
    @Shadow @Final private Smoothed displayHumidity;
    @Shadow @Final private Smoothed displayWind;

    @Unique
    private BlockPos friends$position(SensorType type) {
        var sensor = station.getSensor(type);
        var pos = sensor == null ? station.getBlockPos() : sensor.pos();
        return Wind.measurementBlock(station.getLevel(), pos);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/compat/catnip/Smoothed;getValue(F)F"), require = 4)
    private float instrumentValue(Smoothed field, float partialTick) {
        var level = station.getLevel();
        if (field == displayTemp) return friends.maritime.ClientReadings.sensor(level,
            friends.maritime.Readings.stationPos(level,station.getBlockPos(),SensorType.THERMOMETER));
        if (field == displayPressure) return friends.maritime.Readings.inHpa(level,ClientAtmosphereState.getLocalPressureAt(level, friends$position(SensorType.BAROMETER)));
        if (field == displayHumidity) return ClientAtmosphereState.getLocalHumidityAt(level, friends$position(SensorType.HYGROMETER));
        if (field == displayWind) return friends.maritime.WindDial.at(level, station.getBlockPos()).speedKmh();
        return field.getValue(partialTick);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalTemperature()F"))
    private float comfortTemperature() {
        return instrumentValue(displayTemp, 0);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalHumidity()F"))
    private float comfortHumidity() {
        return station.sensorAvailable(SensorType.HYGROMETER) ? instrumentValue(displayHumidity, 0) : ClientAtmosphereState.getLocalHumidity();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/client/wind/ClientWind;regionalKmh()F"))
    private float comfortWind() {
        return station.sensorAvailable(SensorType.ANEMOMETER) ? instrumentValue(displayWind, 0) : ClientWind.regionalKmh();
    }

    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/content/block/station/WeatherStationScreen;drawStat(Lnet/minecraft/client/gui/GuiGraphics;IIILjava/lang/String;Ljava/lang/String;ILjava/lang/String;I)V"))
    private void showBearing(Args args) {
        if (Wind.active(station.getLevel()) && Key.t("advancedweather.wind").equals(args.get(4))
                && !"-".equals(args.get(5))) {
            String value = args.get(5);
            String reading=value+Wind.label(Wind.bearing(friends.maritime.WindDial.at(station.getLevel(),station.getBlockPos())));
            args.set(5,reading);
            var font=net.minecraft.client.Minecraft.getInstance().font;
            String suffix=args.get(7);
            int space=(int)args.get(2)-(int)args.get(1)-font.width((String)args.get(4))-font.width(reading)-10;
            if(font.width(suffix)>space)
                args.set(7,space>font.width("…")?font.plainSubstrByWidth(suffix,space-font.width("…"))+"…":"");
        }
    }
}
