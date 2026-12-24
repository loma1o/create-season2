package friends.maritime;

import java.util.WeakHashMap;
import net.antopfr.advancedweather.content.block.sensor.IWeatherSensor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The client may request its own temperature or that of a nearby, loaded thermometer. */
public final class InstrumentLink {
    private static final WeakHashMap<ServerPlayer,Integer> last=new WeakHashMap<>();
    public record Probe(BlockPos pos,boolean portable) implements CustomPacketPayload {
        static final Type<Probe> ID=new Type<>(ResourceLocation.parse("friends_maritime_weather:probe"));
        public Type<Probe> type(){return ID;}
    }
    public record Reading(BlockPos pos,boolean portable,float temperature,ResourceLocation dimension) implements CustomPacketPayload {
        static final Type<Reading> ID=new Type<>(ResourceLocation.parse("friends_maritime_weather:reading"));
        public Type<Reading> type(){return ID;}
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("1");
        registrar.playToServer(Probe.ID,StreamCodec.composite(BlockPos.STREAM_CODEC,Probe::pos,
            ByteBufCodecs.BOOL,Probe::portable,Probe::new),(probe,ctx)->{
            if(!(ctx.player() instanceof ServerPlayer player))return;
            var level=player.serverLevel();
            if(level.dimension()!=Level.OVERWORLD)return;
            int tick=player.tickCount;
            if(tick-last.getOrDefault(player,-100)<2)return;
            last.put(player,tick);
            BlockPos raw=probe.portable ? player.blockPosition() : probe.pos;
            if(!level.isInWorldBounds(raw) || !level.hasChunkAt(raw))return;
            BlockPos world=Wind.measurementBlock(level,raw);
            if(!level.isInWorldBounds(world) || !level.hasChunkAt(world) ||
               !world.closerThan(Wind.measurementBlock(level,player.blockPosition()),65))return;
            if(!probe.portable){
                var id=BuiltInRegistries.BLOCK.getKey(level.getBlockState(raw).getBlock());
                if(!id.getPath().equals("thermometer") ||
                   !(id.getNamespace().equals("advancedweather") || id.getNamespace().equals("powergrid") ||
                     id.getNamespace().equals("create_avionics")))return;
            }
            PacketDistributor.sendToPlayer(player,new Reading(raw,probe.portable,
                    Readings.temperature(level,world),level.dimension().location()));
        });
        registrar.playToClient(Reading.ID,StreamCodec.composite(BlockPos.STREAM_CODEC,Reading::pos,
            ByteBufCodecs.BOOL,Reading::portable,ByteBufCodecs.FLOAT,Reading::temperature,
            ResourceLocation.STREAM_CODEC,Reading::dimension,Reading::new),
            (packet,ctx)->ClientReadings.receive(packet));
    }
}
