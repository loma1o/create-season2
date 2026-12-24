package friends.maritime.mixin;

import friends.maritime.ClientReadings;
import friends.maritime.Wind;
import net.antopfr.advancedweather.client.render.SensorBlockRenderer;
import net.antopfr.advancedweather.client.state.ClientAtmosphereState;
import net.antopfr.advancedweather.weather.wind.WindSample;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=SensorBlockRenderer.class,remap=false)
abstract class InstrumentFacesMixin {
    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalTemperatureAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"))
    private float friends$air(Level l,BlockPos raw){return ClientReadings.sensor(l,raw);}

    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalPressureAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"))
    private float friends$airPressure(Level l,BlockPos raw){return ClientReadings.pressure(l,raw);}

    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalHumidityAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"))
    private float friends$humidity(Level l,BlockPos raw){
        return ClientAtmosphereState.getLocalHumidityAt(l,Wind.measurementBlock(l,raw));
    }

    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/weather/wind/WindField;sample(Lnet/minecraft/world/level/Level;DDDF)Lnet/antopfr/advancedweather/weather/wind/WindSample;"))
    private WindSample friends$wind(Level l,double x,double y,double z,float partial){
        return friends.maritime.WindDial.at(l,BlockPos.containing(x,y,z));
    }
}
