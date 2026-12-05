package friends.maritime;

import dev.ashok.sablewaves.SeaTags;
import net.antopfr.advancedweather.api.AdvancedWeatherAPI;
import net.antopfr.advancedweather.api.AdvancedWeatherClientAPI;
import net.minecraft.server.level.ServerLevel;
import dev.ashok.sablewaves.ocean.OceanConditions;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import java.util.Map;
import java.util.WeakHashMap;

public final class LocalSea {
    public static boolean thunderstorm(Level level) {
        var weather = level instanceof ServerLevel server ? AdvancedWeatherAPI.getCurrentWeather(server)
                                                          : AdvancedWeatherClientAPI.getCurrentWeather();
        return weather == net.antopfr.advancedweather.weather.WeatherTypes.THUNDERSTORM;
    }

    // Separate maps per physics/render thread. Values never hold the weak keys.
    private static final ThreadLocal<Map<Object, OceanConditions>> OCEANS =
            ThreadLocal.withInitial(WeakHashMap::new);
    private static final ThreadLocal<Map<OceanConditions, Exposure>> EXPOSURES =
            ThreadLocal.withInitial(WeakHashMap::new);
    private record Exposure(long tick, int x, int z, double factor) {}

    public static OceanConditions forObject(Object key, Level level, double x, double z, OceanConditions shared) {
        var map = OCEANS.get();
        var ocean = map.get(key);
        if (ocean == null || shared.config() != ocean.config()) {
            ocean = new OceanConditions(shared.config());
            map.put(key, ocean);
        }
        weather(level, ocean, x, z);
        return ocean;
    }

    private record Sample(long tick, int x, int z) {}
    private static final ThreadLocal<Map<OceanConditions, Sample>> SAMPLES =
            ThreadLocal.withInitial(WeakHashMap::new);

    public static void weather(Level level, OceanConditions ocean, double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        long now = level.getGameTime();
        var samples = SAMPLES.get();
        var sample = samples.get(ocean);
        if (sample != null && sample.tick == now && sample.x == bx && sample.z == bz) return;
        samples.put(ocean, new Sample(now, bx, bz));
        int surface = level.getSeaLevel();
        var air = WindField.sample(level, x, surface + 12.0, z);
        var dir = air.direction();
        double speed = air.speedKmh() / 3.6;
        ocean.supplyExternalWind(dir.x * speed, dir.z * speed);
        var weather = level instanceof ServerLevel server ? AdvancedWeatherAPI.getCurrentWeather(server)
                                                            : AdvancedWeatherClientAPI.getCurrentWeather();
        double storm = switch (weather) {
            case THUNDERSTORM -> 1.0;
            case BLIZZARD -> 0.75;
            case HEAVY_RAIN, HAIL -> 0.55;
            case FREEZING_RAIN -> 0.35;
            default -> 0.0;
        };
        ocean.supplyExternalStorm(storm);
        var exposures = EXPOSURES.get();
        var old = exposures.get(ocean);
        if (old == null || now < old.tick || now - old.tick >= 20
                || Math.abs(bx - old.x) >= 8 || Math.abs(bz - old.z) >= 8) {
            double factor = 1.0;
            var config = ocean.config();
            if (config.fetchEnabled && speed > 0.1) {
                double reach = Math.max(32.0, config.maxFetchBlocks);
                for (int step = 6; step <= reach; step += 6) {
                    var p = BlockPos.containing(x - step * dir.x, surface - 1, z - step * dir.z);
                    if (!level.hasChunkAt(p)) break; // Wind must never generate a chunk.
                    if (!SeaTags.isSeaWater(level.getFluidState(p))) {
                        double minimum = Math.clamp(config.minFetchFactor, 0.0, 1.0);
                        factor = minimum + (1.0 - minimum) * Math.sqrt(step / reach);
                        break;
                    }
                }
            }
            old = new Exposure(now, bx, bz, factor);
            exposures.put(ocean, old);
        }
        ocean.supplyFetch(old.factor);
    }
}
