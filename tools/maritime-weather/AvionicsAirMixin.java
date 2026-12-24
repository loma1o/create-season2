package friends.maritime.mixin;

import ink.astrius.create_avionics.content.instrument.Atmosphere;
import friends.maritime.Readings;
import net.antopfr.advancedweather.weather.LocalAtmosphere;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value=Atmosphere.class,remap=false)
abstract class AvionicsAirMixin {
    @Inject(method="temperature",at=@At("HEAD"),cancellable=true,require=1)
    private static void friends$temp(Level level,BlockPos world,CallbackInfoReturnable<Atmosphere.Reading> ci) {
        if(level instanceof ServerLevel server && level.dimension()==Level.OVERWORLD && level.hasChunkAt(world))
            ci.setReturnValue(new Atmosphere.Reading(Readings.temperature(server,world),"cold_sweat"));
    }
    @Inject(method="pressure",at=@At("HEAD"),cancellable=true,require=1)
    private static void friends$press(Level level,BlockPos world,CallbackInfoReturnable<Atmosphere.Reading> ci) {
        if(level instanceof ServerLevel server && level.dimension()==Level.OVERWORLD)
            ci.setReturnValue(new Atmosphere.Reading(Readings.pressure(server,world),"advancedweather"));
    }
    @Inject(method="humidity",at=@At("HEAD"),cancellable=true,require=1)
    private static void friends$humidity(Level level,BlockPos world,CallbackInfoReturnable<Atmosphere.Reading> ci) {
        if(level instanceof ServerLevel server && level.dimension()==Level.OVERWORLD && level.hasChunkAt(world))
            ci.setReturnValue(new Atmosphere.Reading(LocalAtmosphere.getLocalHumidity(server,world)/100.0,"advancedweather"));
    }
}
