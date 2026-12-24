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
            var recent=new ListTag();
            for(String key:d.recent)recent.add(StringTag.valueOf(key));
            row.put("recent",recent);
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
            var saved=row.getList("recent",Tag.TAG_STRING);
            var recent=new ArrayList<String>(Math.min(TableRanks.WINDOW,saved.size()));
            for(int i=Math.max(0,saved.size()-TableRanks.WINDOW);i<saved.size();i++)recent.add(saved.getString(i));
            ledger.book.restore(row.getUUID("player"),row.getString("name"),row.getLong("servings"),ids,recent);
        }
        return ledger;
    }
    record Request(int page) implements CustomPacketPayload {
        static final int PERSONAL=-1;
        static final Type<Request> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:table_request"));
        public Type<Request> type(){return ID;}
    }
    // The client receives only the winner and its fraction, never the individual meal history.
    private static void writeFavorite(RegistryFriendlyByteBuf buf,TableRanks.Favorite f){
        buf.writeVarInt(f.sample());
        if(f.empty())return;
        buf.writeUtf(f.dish());
        buf.writeVarInt(f.hits());
    }
    private static TableRanks.Favorite readFavorite(RegistryFriendlyByteBuf buf){
        int size=buf.readVarInt();
        return size==0?TableRanks.Favorite.NONE:new TableRanks.Favorite(buf.readUtf(),buf.readVarInt(),size);
    }
    record Taste(TableRanks.Favorite favorite) implements CustomPacketPayload {
        static final Type<Taste> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:table_favorite"));
        public Type<Taste> type(){return ID;}
        static void write(RegistryFriendlyByteBuf buf,Taste packet){writeFavorite(buf,packet.favorite);}
        static Taste read(RegistryFriendlyByteBuf buf){return new Taste(readFavorite(buf));}
    }
    record Answer(TableRanks.Board board) implements CustomPacketPayload {
        static final Type<Answer> ID=new Type<>(ResourceLocation.parse("friends_nature_compat:table_page"));
        public Type<Answer> type(){return ID;}
        private static void writeRow(RegistryFriendlyByteBuf buf,TableRanks.Row row){
            buf.writeUtf(row.name(),32);
            buf.writeVarLong(row.servings());
            buf.writeVarInt(row.dishes());
            buf.writeVarInt(row.servingRank());
            buf.writeVarInt(row.dishRank());
            buf.writeBoolean(row.self());
            writeFavorite(buf,row.favorite());
        }
        private static TableRanks.Row readRow(RegistryFriendlyByteBuf buf){
            return new TableRanks.Row(buf.readUtf(32),buf.readVarLong(),buf.readVarInt(),buf.readVarInt(),
                buf.readVarInt(),buf.readBoolean(),readFavorite(buf));
        }
        private static void writeRows(RegistryFriendlyByteBuf buf,List<TableRanks.Row> rows){
            buf.writeVarInt(rows.size());
            for(var row:rows)writeRow(buf,row);
        }
        private static List<TableRanks.Row> rows(RegistryFriendlyByteBuf buf){
            int count=buf.readVarInt();
            if(count<0||count>TableRanks.PAGE)throw new IllegalArgumentException("Invalid diner count");
            var list=new ArrayList<TableRanks.Row>(count);
            for(int i=0;i<count;i++)list.add(readRow(buf));
            return List.copyOf(list);
        }
        static void write(RegistryFriendlyByteBuf buf,Answer packet){
            var b=packet.board;
            buf.writeVarInt(b.page());buf.writeVarInt(b.size());
            writeRow(buf,b.own());
            writeRows(buf,b.servings());writeRows(buf,b.dishes());
        }
        static Answer read(RegistryFriendlyByteBuf buf){
            return new Answer(new TableRanks.Board(buf.readVarInt(),buf.readVarInt(),readRow(buf),rows(buf),rows(buf)));
        }
    }
    static void register(PayloadRegistrar registrar){
        registrar.playToServer(Request.ID,StreamCodec.composite(ByteBufCodecs.VAR_INT,Request::page,Request::new),(message,ctx)->{
            if(!(ctx.player() instanceof ServerPlayer player))return;
            MealLedger ledger=get(player);
            int now=player.tickCount;
            if(now-ledger.last.getOrDefault(player,-20)<4)return;
            ledger.last.put(player,now);
            if(message.page==Request.PERSONAL)
                PacketDistributor.sendToPlayer(player,new Taste(ledger.book.favorite(player.getUUID())));
            else PacketDistributor.sendToPlayer(player,new Answer(ledger.book.read(player.getUUID(),message.page)));
        });
        registrar.playToClient(Taste.ID,StreamCodec.of(Taste::write,Taste::read),(packet,ctx)->PantryScreen.receiveFavorite(packet.favorite));
        registrar.playToClient(Answer.ID,StreamCodec.of(Answer::write,Answer::read),(packet,ctx)->PantryScreen.receive(packet.board));
    }
}
