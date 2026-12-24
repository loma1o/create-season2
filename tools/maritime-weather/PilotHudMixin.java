package friends.maritime.mixin;

import friends.maritime.Readings;
import dev.simulated_team.simulated.content.blocks.altitude_sensor.AltitudeSensorBlockEntity;
import dev.simulated_team.simulated.content.blocks.velocity_sensor.VelocitySensorBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets="com.cxw.aeroengineering.content.client.EngineMonitorHelmetHud",remap=false)
abstract class PilotHudMixin {
    @Redirect(method="createSnapshot",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/altitude_sensor/AltitudeSensorBlockEntity;getWorldHeight()F"))
    private static float friends$elevation(AltitudeSensorBlockEntity sensor){
        return Readings.elevation(sensor.getLevel(),sensor.getWorldHeight());
    }
    @Redirect(method="createSnapshot",at=@At(value="INVOKE",target=
        "Ldev/simulated_team/simulated/content/blocks/velocity_sensor/VelocitySensorBlockEntity;getAdjustedVelocity()F"))
    private static float friends$speed(VelocitySensorBlockEntity sensor){
        return (float)Readings.kmh(sensor.getAdjustedVelocity());
    }
    @ModifyConstant(method={"createSnapshot","createTapeData"},constant=@Constant(stringValue="m/s"),require=2)
    private static String friends$units(String old){return "km/h";}
}
