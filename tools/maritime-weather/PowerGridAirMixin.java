package friends.maritime.mixin;

import friends.maritime.Readings;
import friends.maritime.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="org.patryk3211.powergrid.equipment.thermometer.ThermometerBlockEntity",remap=false)
abstract class PowerGridAirMixin {
    // Only the fallback air reading. A connected component reports its own temperature.
    @Redirect(method="temperature",at=@At(value="INVOKE",target=
        "Lorg/patryk3211/powergrid/electricity/base/ThermalBehaviour;getAmbientTemperature(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$ambient(Level level,BlockPos raw){
        if(level.dimension()!=Level.OVERWORLD)
            return org.patryk3211.powergrid.electricity.base.ThermalBehaviour.getAmbientTemperature(level,raw);
        return level instanceof ServerLevel server?Readings.temperature(server,Wind.measurementBlock(level,raw)):
            friends.maritime.ClientReadings.sensor(level,raw);
    }
}
