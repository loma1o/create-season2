package friends.nature;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Authoritative counters. The only value accepted from the client is a requested page. */
public final class MealLedger extends SavedData {
    private final TableRanks.Book book=new TableRanks.Book();
    private final Map<ServerPlayer,Integer> last=new WeakHashMap<>();
    private static MealLedger get(ServerPlayer player){
        return player.server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(MealLedger::new,MealLedger::load),"friends_meals");
    }
    static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&!(p instanceof FakePlayer)){
            var ledger=get(p);
            if(ledger.book.rename(p.getUUID(),p.getGameProfile().getName()))ledger.setDirty();
        }
    }
    public static void consumed(Player player,Item item){
        if(!(player instanceof ServerPlayer p)||p instanceof FakePlayer||p.isSpectator())return;
        var id=BuiltInRegistries.ITEM.getKey(item);
        if(id==null||item==net.minecraft.world.item.Items.AIR)return;
        var ledger=get(p);
        ledger.book.serve(p.getUUID(),p.getGameProfile().getName(),id.toString());
        ledger.setDirty();
    }
    @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider lookup){
        var rows=new ListTag();
        book.each((id,d)->{
            var row=new CompoundTag();
            row.putUUID("player",id);
            row.putString("name",d.name);
            row.putLong("servings",d.count);
            var ids=new ListTag();
            for(String key:d.dishes)ids.add(StringTag.valueOf(key));
            row.put("dishes",ids);
            rows.add(row);
        });
        root.put("diners",rows);
        return root;
    }
    static MealLedger load(CompoundTag root,HolderLookup.Provider lookup){
        var ledger=new MealLedger();
        for(var tag:root.getList("diners",Tag.TAG_COMPOUND)){
            var row=(CompoundTag)tag;
            if(!row.hasUUID("player"))continue;
            var ids=new ArrayList<String>();
            for(var key:row.getList("dishes",Tag.TAG_STRING))ids.add(key.getAsString());
            ledger.book.restore(row.getUUID("player"),row.getString("name"),row.getLong("servings"),ids);
        }
        return ledger;
    }
    record Request(int page) implements CustomPacketPayload {
        static final Type<Request> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:table_request"));
        public Type<Request> type(){return ID;}
    }
    record Answer(TableRanks.Board board) implements CustomPacketPayload {
        static final Type<Answer> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:table_page"));
        public Type<Answer> type(){return ID;}
        private static void writeRows(RegistryFriendlyByteBuf buf,List<TableRanks.Row> rows){
            buf.writeVarInt(rows.size());
            for(var row:rows){
                buf.writeVarInt(row.rank());
                buf.writeUtf(row.name(),32);
                buf.writeVarLong(row.score());
                buf.writeBoolean(row.self());
            }
        }
        private static List<TableRanks.Row> rows(RegistryFriendlyByteBuf buf){
            int count=buf.readVarInt();
            if(count<0||count>TableRanks.PAGE)throw new IllegalArgumentException("Invalid diner count");
            var list=new ArrayList<TableRanks.Row>(count);
            for(int i=0;i<count;i++)list.add(new TableRanks.Row(buf.readVarInt(),buf.readUtf(32),buf.readVarLong(),buf.readBoolean()));
            return List.copyOf(list);
        }
        static void write(RegistryFriendlyByteBuf buf,Answer packet){
            var b=packet.board;
            buf.writeVarInt(b.page());buf.writeVarInt(b.size());
            buf.writeVarLong(b.ownServings());buf.writeVarInt(b.ownDishes());
            buf.writeVarInt(b.servingRank());buf.writeVarInt(b.dishRank());
            writeRows(buf,b.servings());writeRows(buf,b.dishes());
        }
        static Answer read(RegistryFriendlyByteBuf buf){
            return new Answer(new TableRanks.Board(buf.readVarInt(),buf.readVarInt(),buf.readVarLong(),
                buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),rows(buf),rows(buf)));
        }
    }
    static void register(PayloadRegistrar registrar){
        registrar.playToServer(Request.ID,StreamCodec.composite(ByteBufCodecs.VAR_INT,Request::page,Request::new),(message,ctx)->{
            if(!(ctx.player() instanceof ServerPlayer player))return;
            MealLedger ledger=get(player);
            int now=player.tickCount;
            if(now-ledger.last.getOrDefault(player,-20)<4)return;
            ledger.last.put(player,now);
            PacketDistributor.sendToPlayer(player,new Answer(ledger.book.read(player.getUUID(),message.page)));
        });
        registrar.playToClient(Answer.ID,StreamCodec.of(Answer::write,Answer::read),(packet,ctx)->PantryScreen.receive(packet.board));
    }
}
