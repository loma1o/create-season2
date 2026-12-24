package friends.maritime;

import java.util.LinkedHashMap;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.antopfr.advancedweather.client.state.ClientAtmosphereState;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientReadings {
    private record Value(long sent,long received,float c){}
    private static final LinkedHashMap<Long,Value> values=new LinkedHashMap<>();
    private static WeakReference<Level> current=new WeakReference<>(null);
    private static final long HAND=Long.MIN_VALUE+1;
    private static long next;
    private static void reset(Level level) {
        if(level!=current.get()){values.clear();next=0;current=new WeakReference<>(level);}
    }
    public static void receive(InstrumentLink.Reading reading){
        var level=Minecraft.getInstance().level;
        if(level==null || !level.dimension().location().equals(reading.dimension()))return;
        reset(level);
        long now=level.getGameTime();
        values.put(reading.portable()?HAND:reading.pos().asLong(),new Value(now,now,reading.temperature()));
    }
    public static float portable(){
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null)return ClientAtmosphereState.getLocalTemperature();
        return query(mc.level,mc.player.blockPosition(),true);
    }
    public static float sensor(Level level,BlockPos raw){
        return query(level,raw,false);
    }
    public static float pressure(){
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null)return ClientAtmosphereState.getLocalPressure();
        return pressure(mc.level,mc.player.blockPosition());
    }
    public static float pressure(Level level,BlockPos raw){
        return Readings.inHpa(level,ClientAtmosphereState.getLocalPressureAt(level,Wind.measurementBlock(level,raw)));
    }
    public static float humidity(){
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null)return ClientAtmosphereState.getLocalHumidity();
        return ClientAtmosphereState.getLocalHumidityAt(mc.level,Wind.measurementBlock(mc.level,mc.player.blockPosition()));
    }
    public static float wind(){
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !Wind.active(mc.level))return net.antopfr.advancedweather.client.wind.ClientWind.localKmh();
        return net.antopfr.advancedweather.weather.wind.WindField.sample(mc.level,
                Wind.measurementBlock(mc.level,mc.player.blockPosition())).speedKmh();
    }
    private static float query(Level level,BlockPos raw,boolean portable){
        var mc=Minecraft.getInstance();
        var world=Wind.measurementBlock(level,raw);
        if(mc.level!=level || mc.player==null || mc.getConnection()==null || level.dimension()!=Level.OVERWORLD
            || !world.closerThan(Wind.measurementBlock(level,mc.player.blockPosition()),65))
            return portable?ClientAtmosphereState.getLocalTemperature():ClientAtmosphereState.getLocalTemperatureAt(level,world);
        reset(level);
        long key=portable?HAND:raw.asLong(), now=level.getGameTime();
        Value value=values.get(key);
        if(now>=next && (value==null || now-value.sent()>=20)){
            next=now+2;
            if(values.size()>=256)values.remove(values.keySet().iterator().next());
            values.put(key,new Value(now,value==null?-100:value.received(),value==null?0:value.c()));
            PacketDistributor.sendToServer(new InstrumentLink.Probe(raw.immutable(),portable));
        }
        if(value!=null && now-value.received()<=60)return value.c();
        return portable?ClientAtmosphereState.getLocalTemperature():ClientAtmosphereState.getLocalTemperatureAt(level,world);
    }
}
