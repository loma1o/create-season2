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
        if (level.getBlockEntity(pos) instanceof WeatherStationBlockEntity station) {
            var sensor = station.getSensor(IWeatherSensor.SensorType.ANEMOMETER);
            if (sensor != null) pos = sensor.pos();
        }
        var point = worldCenter(level, pos);
        return WindField.sample(level, point.x, point.y, point.z);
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
        if (air.speedKmh() < 0.5f) return -1;
        var dir = air.direction();
        return Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(dir.x, -dir.z))), 360);
    }

    public static String label(int bearing) {
        return bearing < 0 ? "" : " \u2192 " + bearing + "\u00b0";
    }
}
