package friends.maritime;

import dev.ryanhcode.sable.companion.SableCompanion;
import java.util.*;
import net.antopfr.advancedweather.content.block.station.WeatherStationBlockEntity;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.antopfr.advancedweather.weather.LocalAtmosphere;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Keep the exact plot address of an instrument until the local air path has been resolved. */
public final class Readings {
    private Readings(){}
    private record Sample(long tick,float celsius){}
    private record Address(long world,long local){}
    private static final Map<ServerLevel,Map<Address,Sample>> air=new WeakHashMap<>();
    public static float temperature(ServerLevel level,BlockPos raw) {
        BlockPos world=Wind.measurementBlock(level,raw);
        if(!level.isInWorldBounds(world) || !level.hasChunkAt(world))return 0;
        // A wall-mounted gauge can occupy a blocked cell. Read the air at the dial face.
        if(level.hasChunkAt(raw)){
            var state=level.getBlockState(raw);
            var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if(id.getPath().equals("thermometer") &&
                (id.getNamespace().equals("advancedweather")||id.getNamespace().equals("create_avionics")) &&
                state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)){
                var front=raw.relative(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING));
                if(level.hasChunkAt(front) && level.getBlockState(front).isAir() &&
                   SableCompanion.INSTANCE.getContaining(level,front)==
                   SableCompanion.INSTANCE.getContaining(level,raw)){
                    raw=front;
                    world=Wind.measurementBlock(level,raw);
                    if(!level.isInWorldBounds(world) || !level.hasChunkAt(world))return 0;
                }
            }
        }
        var cache=air.computeIfAbsent(level,k->new LinkedHashMap<>());
        Address key=new Address(world.asLong(),raw.asLong());
        long tick=level.getGameTime();
        Sample s=cache.get(key);
        if(s!=null && tick>=s.tick && tick-s.tick<20)return s.celsius;
        // Never start a wide Cold Sweat scan at a chunk boundary that is not loaded.
        if(!level.hasChunksAt(world.offset(-32,0,-32),world.offset(32,0,32)))
            return LocalAtmosphere.getLocalTemperature(level,world);
        float c=(float)(CabinAir.temperature(level,world,raw)*25.0);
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
