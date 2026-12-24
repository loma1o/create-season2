package friends.maritime.mixin;

import friends.maritime.Readings;
import dev.simulated_team.simulated.content.blocks.altitude_sensor.AltitudeSensorBlockEntity;
import dev.simulated_team.simulated.content.blocks.velocity_sensor.VelocitySensorBlockEntity;
import dev.simulated_team.simulated.content.display_sources.AltitudeSensorDisplaySource;
import dev.simulated_team.simulated.content.display_sources.VelocitySensorDisplaySource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

// Display paths only. Redstone thresholds, computer protocols and servo control stay in SI units.
@Mixin(value=AltitudeSensorBlockEntity.class,remap=false)
abstract class ElevationGogglesMixin {
    @Redirect(method="addToGoggleTooltip",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/altitude_sensor/AltitudeSensorBlockEntity;getWorldHeight()F"))
    private float friends$elevation(AltitudeSensorBlockEntity sensor){
        return Readings.elevation(sensor.getLevel(),sensor.getWorldHeight());
    }
    @ModifyConstant(method="addToGoggleTooltip",constant=@Constant(stringValue="%.2f"))
    private String friends$metres(String old){return "%.2f m";}
}

@Mixin(value=AltitudeSensorDisplaySource.class,remap=false)
abstract class ElevationDisplayMixin {
    @Redirect(method="provideLine",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/altitude_sensor/AltitudeSensorBlockEntity;getWorldHeight()F"))
    private float friends$elevation(AltitudeSensorBlockEntity sensor){
        return Readings.elevation(sensor.getLevel(),sensor.getWorldHeight());
    }
    @ModifyConstant(method="provideLine",constant=@Constant(stringValue="%.2f"))
    private String friends$metres(String old){return "%.2f m";}
}

@Mixin(value=VelocitySensorBlockEntity.class,remap=false)
abstract class SpeedGogglesMixin {
    @Redirect(method="addToGoggleTooltip",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/velocity_sensor/VelocitySensorBlockEntity;getAdjustedVelocity()F"))
    private float friends$speed(VelocitySensorBlockEntity sensor){
        return (float)Readings.kmh(sensor.getAdjustedVelocity());
    }
    @ModifyConstant(method="addToGoggleTooltip",constant=@Constant(stringValue=" m/s"))
    private String friends$units(String old){return " km/h";}
}

@Mixin(value=VelocitySensorDisplaySource.class,remap=false)
abstract class SpeedDisplayMixin {
    @Redirect(method="provideLine",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/velocity_sensor/VelocitySensorBlockEntity;getAdjustedVelocity()F"))
    private float friends$speed(VelocitySensorBlockEntity sensor){
        return (float)Readings.kmh(sensor.getAdjustedVelocity());
    }
    @ModifyConstant(method="provideLine",constant=@Constant(stringValue=" m/s"))
    private String friends$units(String old){return " km/h";}
}
