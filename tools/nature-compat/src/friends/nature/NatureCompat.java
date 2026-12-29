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
    public record Request(int period) implements CustomPacketPayload {
        static final Type<Request> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:request"));
        public Type<Request> type(){return ID;}
    }
    public record Results(String text) implements CustomPacketPayload {
        static final Type<Results> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:results"));
        public Type<Results> type(){return ID;}
    }
    private final Map<ServerPlayer,Integer> last=new WeakHashMap<>();
    public NatureCompat(IEventBus bus){ProwlerNest.REGISTRY.register(bus);RodStand.ITEMS.register("incomplete_mithril_weave",()->new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties()));AnglerPouch.register();RodStand.register(bus);Colossus.register(bus);DeepHunter.register(bus);Meals.register(bus);bus.addListener(this::register);bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, NatureCompat::filterTab);}
    private static void filterTab(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent tab) {
        var visible = new java.util.ArrayList<>(tab.getParentEntries());
        visible.addAll(tab.getSearchEntries());
        for (var stack : visible) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (DisplayRules.retiredPack(id.getNamespace(), id.getPath())) {
                tab.remove(stack, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
        }
    }

    private void register(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("12");
        MealLedger.register(registrar);
        Reel.register(registrar.versioned("13"));
        registrar.playToServer(Request.ID,StreamCodec.composite(ByteBufCodecs.VAR_INT,Request::period,Request::new),(packet,ctx)->{
            if(!(ctx.player() instanceof ServerPlayer player))return;
            int tick=player.tickCount;
            if(tick-last.getOrDefault(player,-100)<4)return;
            last.put(player,tick);
            Reel.stats(player);
            var ledger=FishingLedger.get(player.server);
            String data=((Journal.Source)(Object)ledger).friends$snapshot(player.getUUID(),packet.period());
            if(packet.period()==-1){
                var board=player.server.getScoreboard();
                var objective=board.getObjective("rr.caught");
                if(objective!=null){
                    var scores=new HashMap<String,Integer>();
                    for(var row:board.listPlayerScores(objective))scores.put(row.owner(),row.value());
                    data=Journal.historicCounts(data,scores);
                }
            }
            PacketDistributor.sendToPlayer(player,new Results(data));
        });
        registrar.playToClient(Results.ID,StreamCodec.composite(ByteBufCodecs.stringUtf8(60000),
            Results::text,Results::new),(packet,ctx)->AtlasScreen.receive(packet.text()));
    }
}
