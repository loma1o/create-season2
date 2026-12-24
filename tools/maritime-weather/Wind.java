package friends.maritime;

import com.maxenonyme.highseas.config.HighSeasConfig;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.antopfr.advancedweather.weather.wind.WindSample;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

public final class Wind {
    public static boolean active(Level level) {
        return level != null && Level.OVERWORLD.equals(level.dimension());
    }

    public static WindSample atInstrument(Level level, BlockPos pos) {
        return atInstrument(level,pos,false);
    }

    static WindSample atInstrument(Level level, BlockPos pos, boolean apparent) {
        if (level.getBlockEntity(pos) instanceof WeatherStationBlockEntity station) {
            var sensor = station.getSensor(IWeatherSensor.SensorType.ANEMOMETER);
            if (sensor != null) pos = sensor.pos();
        }
        var point = worldCenter(level, pos);
        WindSample air=WindField.sample(level, point.x, point.y, point.z);
        if(!apparent || !active(level))return air;
        var ship=SableCompanion.INSTANCE.getContaining(level,pos);
        return ship==null ? air : relative(air,SableCompanion.INSTANCE.getVelocity(level,ship,pos.getCenter()));
    }

    static WindSample relative(WindSample air, net.minecraft.world.phys.Vec3 v) {
        if(!Double.isFinite(v.x) || !Double.isFinite(v.z) || v.x*v.x+v.z*v.z<1e-10)return air;
        var d=air.direction();
        var flow=AirVector.apparent(d.x,d.z,air.speedKmh(),v.x,v.z);
        double kmh=flow.speed();
        if(!Double.isFinite(kmh))return air;
        if(kmh<1e-5)return new WindSample(net.minecraft.world.phys.Vec3.ZERO,0,air.gust());
        return new WindSample(new net.minecraft.world.phys.Vec3(flow.x()/kmh,0,flow.z()/kmh),(float)kmh,air.gust());
    }

    public static BlockPos measurementBlock(Level level, BlockPos pos) {
        if (level == null) return pos;
        var center = worldCenter(level, pos);
        return BlockPos.containing(center.x, center.y, center.z);
    }

    private static Vector3d worldCenter(Level level, BlockPos pos) {
        var point = new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        var sub = SableCompanion.INSTANCE.getContaining(level, pos);
        if (sub != null) sub.logicalPose().transformPosition(point);
        return point;
    }

    // High Seas uses a dimensionless breeze of length 1; AW reports km/h.
    public static com.maxenonyme.highseas.wind.WindSample forSail(WindSample air) {
        double strength = HighSeasConfig.baseWind * air.speedKmh() / 20.0;
        return new com.maxenonyme.highseas.wind.WindSample(air.direction().scale(strength),
                1.0, 1.0, 1.0, 1.0, air.gust());
    }

    public static int bearing(WindSample air) {
        var dir = air.direction();
        return AirVector.bearing(dir.x,dir.z,air.speedKmh());
    }

    public static String label(int bearing) {
        return bearing < 0 ? "" : " \u2192 " + bearing + "\u00b0";
    }
}
