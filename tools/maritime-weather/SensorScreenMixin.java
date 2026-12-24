package friends.maritime.mixin;

import friends.maritime.Wind;
import net.antopfr.advancedweather.content.block.sensor.SensorScreen;
import net.antopfr.advancedweather.weather.wind.WindSample;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SensorScreen.class, remap = false)
abstract class SensorScreenMixin implements friends.maritime.WindDial.SensorView {
    @Override public BlockEntity friends$windSensor(){return sensorBe;}
    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String friends$bars(String text,Object[] args){return friends.maritime.FaceUnits.bar(text,args);}
    @Shadow @Final private BlockEntity sensorBe;

    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalTemperatureAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$air(Level level,BlockPos world) {
        return friends.maritime.ClientReadings.sensor(level,sensorBe.getBlockPos());
    }

    @Redirect(method="render",at=@At(value="INVOKE",target=
        "Lnet/antopfr/advancedweather/client/state/ClientAtmosphereState;getLocalPressureAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"),require=1)
    private float friends$pressure(Level level,BlockPos world) {
        return friends.maritime.Readings.inHpa(level,net.antopfr.advancedweather.client.state.ClientAtmosphereState.getLocalPressureAt(level,world));
    }

    // Exposure checks need the blocks around the sensor in its own plot.
    // Only the position used for the displayed measurement is projected.
    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/BlockEntity;getBlockPos()Lnet/minecraft/core/BlockPos;"))
    private BlockPos measurementPosition(BlockEntity sensor) {
        return Wind.measurementBlock(sensor.getLevel(), sensor.getBlockPos());
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/antopfr/advancedweather/weather/wind/WindField;sample(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/antopfr/advancedweather/weather/wind/WindSample;"))
    private WindSample windAtSensor(Level level, BlockPos worldBlock) {
        return friends.maritime.WindDial.at(level, sensorBe.getBlockPos());
    }
}
