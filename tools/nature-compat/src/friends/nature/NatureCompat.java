package friends.nature;

import friends.maritime.FishingLedger;
import java.util.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod("friends_nature_compat")
public final class NatureCompat {
    public record Request() implements CustomPacketPayload {
        static final Type<Request> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:request"));
        public Type<Request> type(){return ID;}
    }
    public record Results(String text) implements CustomPacketPayload {
        static final Type<Results> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:results"));
        public Type<Results> type(){return ID;}
    }
    private final Map<ServerPlayer,Integer> last=new WeakHashMap<>();
    public NatureCompat(IEventBus bus){bus.addListener(this::register);}
    private void register(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("1");
        registrar.playToServer(Request.ID,StreamCodec.unit(new Request()),(packet,ctx)->{
            if(!(ctx.player() instanceof ServerPlayer player))return;
            int tick=player.tickCount;
            if(tick-last.getOrDefault(player,-100)<10)return;
            last.put(player,tick);
            var ledger=FishingLedger.get(player.server);
            var data=new StringBuilder().append(ledger.seasonNumber);
            for(boolean all:List.of(false,true))for(var fish:Atlas.ALL)
                for(var entry:ledger.top(all,fish.id()))
                    data.append('\n').append(all?"A":"S").append(fish.id()).append('\t')
                        .append(entry.name().replaceAll("\\p{Cntrl}","")).append('\t').append(entry.grams());
            PacketDistributor.sendToPlayer(player,new Results(data.toString()));
        });
        registrar.playToClient(Results.ID,StreamCodec.composite(ByteBufCodecs.stringUtf8(60000),
            Results::text,Results::new),(packet,ctx)->AtlasScreen.receive(packet.text()));
    }
}
