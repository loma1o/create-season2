package friends.maritime;

import com.momosoftworks.coldsweat.util.world.WorldHelper;
import java.util.*;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.antopfr.advancedweather.weather.LocalAtmosphere;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** All input positions here are already in world coordinates, except stationPos. */
public final class Readings {
    private Readings(){}
    private record Sample(long tick,float celsius){}
    private static final Map<ServerLevel,Map<Long,Sample>> air=new WeakHashMap<>();
    public static float temperature(ServerLevel level,BlockPos world) {
        if(!level.isInWorldBounds(world) || !level.hasChunkAt(world))return 0;
        var cache=air.computeIfAbsent(level,k->new LinkedHashMap<>());
        long key=world.asLong(), tick=level.getGameTime();
        Sample s=cache.get(key);
        if(s!=null && tick>=s.tick && tick-s.tick<20)return s.celsius;
        // Never start a wide Cold Sweat scan at a chunk boundary that is not loaded.
        if(!level.hasChunksAt(world.offset(-32,0,-32),world.offset(32,0,32)))
            return LocalAtmosphere.getLocalTemperature(level,world);
        float c=(float)(WorldHelper.getTemperatureAt(level,world)*25.0);
        if(!Float.isFinite(c))return LocalAtmosphere.getLocalTemperature(level,world);
        if(cache.size()>=512)cache.remove(cache.keySet().iterator().next());
        cache.put(key,new Sample(tick,c));
        return c;
    }
    public static float pressure(ServerLevel level,BlockPos world) {
        float pressure=LocalAtmosphere.getLocalPressure(level,world);
        return inHpa(level,pressure);
    }
    public static float inHpa(Level level,float hpa){
        // AW uses y=64 as sea level. The weather simulation itself keeps its own datum.
        return level.dimension()==Level.OVERWORLD ? hpa+(level.getSeaLevel()-64)*0.12f : hpa;
    }
    public static BlockPos stationPos(Level level,BlockPos anchor,IWeatherSensor.SensorType type) {
        if(level.hasChunkAt(anchor) && level.getBlockEntity(anchor) instanceof WeatherStationBlockEntity station){
            var linked=station.getSensor(type);
            if(linked!=null)return linked.pos();
        }
        return anchor;
    }
    public static BlockPos worldSensor(Level level,BlockPos anchor,IWeatherSensor.SensorType type){
        return Wind.measurementBlock(level,stationPos(level,anchor,type));
    }
    public static float elevation(Level level,float y){
        return level.dimension()==Level.OVERWORLD ? y-level.getSeaLevel() : y;
    }
    public static double kmh(double metresPerSecond){return FaceUnits.kmh(metresPerSecond);}
}
