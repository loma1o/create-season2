package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.StationReading;

import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = WeatherStationBlockEntity.class, remap = false)
abstract class StationMixin implements StationReading {
    @Unique private float friends$speed = -1;
    @Unique private int friends$bearing = -1;
    public float friends$speed() { return friends$speed; }
    public int friends$bearing() { return friends$bearing; }

    public boolean friends$update(float speed, int bearing) {
        if (Math.abs(friends$speed - speed) < 0.05f && friends$bearing == bearing) return false;
        friends$speed = speed;
        friends$bearing = bearing;
        return true;
    }

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void refresh(Level level, BlockPos pos, BlockState state, WeatherStationBlockEntity be, CallbackInfo ci) {
        if (!Wind.active(level) || !be.sensorAvailable(IWeatherSensor.SensorType.ANEMOMETER)) return;
        if (Math.floorMod(level.getGameTime() + pos.asLong(), 20) != 0) return;
        var air = Wind.atInstrument(level, pos);
        if (((StationReading)be).friends$update(air.speedKmh(), Wind.bearing(air))) {
            level.sendBlockUpdated(pos, state, state, 2);
        }
    }

    @Inject(method = "getUpdateTag", at = @At("RETURN"))
    private void writeReading(HolderLookup.Provider lookup, CallbackInfoReturnable<CompoundTag> cir) {
        var be = (WeatherStationBlockEntity)(Object)this;
        if (friends$speed < 0 || !be.sensorAvailable(IWeatherSensor.SensorType.ANEMOMETER)) return;
        cir.getReturnValue().putFloat("FriendsWindKmh", friends$speed);
        cir.getReturnValue().putInt("FriendsWindBearing", friends$bearing);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void readReading(CompoundTag tag, HolderLookup.Provider lookup, CallbackInfo ci) {
        friends$speed = tag.contains("FriendsWindKmh") ? tag.getFloat("FriendsWindKmh") : -1;
        friends$bearing = tag.contains("FriendsWindBearing") ? tag.getInt("FriendsWindBearing") : -1;
    }
}
