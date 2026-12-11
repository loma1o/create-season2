package friends.maritime;

import java.util.*;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.scores.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

@EventBusSubscriber(modid="friends_maritime_weather")
public final class FishingService {
    private FishingService() {}
    public static int score(MinecraftServer server,String owner,String objective) {
        var board=server.getScoreboard();var obj=board.getObjective(objective);
        if(obj==null)return 0;var value=board.getPlayerScoreInfo(ScoreHolder.forNameOnly(owner),obj);return value==null?0:value.value();
    }
    private static void set(MinecraftServer server,ScoreHolder owner,String objective,int value) {
        var board=server.getScoreboard();var obj=board.getObjective(objective);
        if(obj!=null)board.getOrCreatePlayerScore(owner,obj).set(value);
    }
    private static int scaled(int old) {return (int)Math.min(Integer.MAX_VALUE,Math.max(0L,old*100L));}
    public static int migrate(CommandSourceStack source) {
        var server=source.getServer();var ledger=FishingLedger.get(server);var board=server.getScoreboard();
        set(server,ScoreHolder.forNameOnly("#1000"),"rr.const",1000);
        if(!ledger.migrated) {
            for(String name:List.of("rr.pb","cf.fish.season","cf.fish.alltime","rr.rec","rr.score")) {
                var obj=board.getObjective(name);if(obj==null)continue;
                if(name.equals("rr.score")&&score(server,"#mode","rr.t")==3)continue;
                for(var entry:List.copyOf(board.listPlayerScores(obj))) {
                    if(name.equals("rr.rec")&&(!entry.owner().startsWith("#rec.")||entry.owner().endsWith(".kg")||entry.owner().endsWith(".day")))continue;
                    if(name.equals("rr.rec")&&FishingSpecies.NAMES.containsKey(entry.owner().substring(5))&&entry.value()>0)
                        ledger.legacyRecords.put(entry.owner().substring(5),scaled(entry.value()));
                    set(server,ScoreHolder.forNameOnly(entry.owner()),name,scaled(entry.value()));
                }
            }
            if(score(server,"#mode","rr.t")!=3)set(server,ScoreHolder.forNameOnly("#best"),"rr.t",scaled(score(server,"#best","rr.t")));
            ledger.migrated=true;ledger.setDirty();
        }
        for(String name:List.of("cf.fish.season","cf.fish.alltime")) {
            var obj=board.getObjective(name);if(obj!=null)obj.setDisplayName(Component.literal(name.endsWith("season")?"Рекорд сезона (г)":"Рекорд за всё время (г)"));
        }
        return 1;
    }
    public static int weigh(CommandSourceStack source,int oldMin,int oldMax) {
        if(!(source.getEntity() instanceof ItemEntity item)||oldMax<oldMin)return 0;
        int min=Math.multiplyExact(oldMin,100),max=Math.multiplyExact(oldMax,100);
        int weight=roll(min,max,item.getRandom()::nextInt);
        set(source.getServer(),item,"rr.w",weight);return weight;
    }
    public static int roll(int min,int max,java.util.function.IntUnaryOperator random) {
        int weight=max;
        for(int i=0;i<3;i++)weight=Math.min(weight,min+random.applyAsInt(max-min+1));
        return weight;
    }
    public static int format(CommandSourceStack source) {
        if(source.getEntity()==null)return 0;
        int grams=score(source.getServer(),source.getEntity().getScoreboardName(),"rr.w");
        var storage=source.getServer().getCommandStorage();var id=ResourceLocation.parse("reelrivals:tmp");
        var tag=storage.get(id).copy();tag.putInt("kg",grams/1000);tag.putString("fr",String.format(Locale.ROOT,"%03d",grams%1000));tag.putInt("w",grams);storage.set(id,tag);return 1;
    }
    private static int capture(CommandSourceStack source,String species) {
        if(!(source.getEntity() instanceof ServerPlayer player)||!FishingSpecies.NAMES.containsKey(species))return 0;
        int grams=score(source.getServer(),"#last","rr.t");
        FishingLedger.get(source.getServer()).caught(player.getUUID(),player.getGameProfile().getName(),species,grams);return 1;
    }
    private static int feedback(CommandSourceStack source,String display,boolean tournament) {
        if(!(source.getEntity() instanceof ServerPlayer player))return 0;
        String text=display+" — "+FishingLedger.kg(score(source.getServer(),"#last","rr.t"))+" кг";
        if(tournament)text+=" | Очки: "+score(source.getServer(),player.getScoreboardName(),"rr.score");
        player.displayClientMessage(Component.literal(text),true);return 1;
    }
    private static int announce(CommandSourceStack source,String display) {
        if(!(source.getEntity() instanceof ServerPlayer player))return 0;
        source.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Новый рекорд! "+player.getGameProfile().getName()+": "+display+" — "+FishingLedger.kg(score(source.getServer(),"#last","rr.t"))+" кг"),false);return 1;
    }
    public static List<Component> lines(MinecraftServer server,boolean lifetime,String species) {
        var data=FishingLedger.get(server);var rows=new ArrayList<Component>();
        rows.add(Component.literal((lifetime?"Все сезоны":"Сезон "+data.seasonNumber)+" · "+(species.isEmpty()?"Лучшие уловы":FishingSpecies.name(species))));
        var top=data.top(lifetime,species);
        for(int i=0;i<3;i++) {
            if(i>=top.size())rows.add(Component.literal((i+1)+". —"));
            else {var c=top.get(i);rows.add(Component.literal((i+1)+". "+c.name()+" · "+FishingLedger.kg(c.grams())+" кг"+(species.isEmpty()?" · "+FishingSpecies.name(c.species()):"")));}
        }return rows;
    }
    private static int records(CommandSourceStack source,boolean lifetime,String species) {
        for(var line:lines(source.getServer(),lifetime,species))source.sendSuccess(()->line,false);return 1;
    }
    public static List<Component> holderLines(FishingLedger data,boolean lifetime) {
        var rows=new ArrayList<Component>();
        rows.add(Component.literal((lifetime?"Все сезоны":"Сезон "+data.seasonNumber)+" · Владельцы рекордов"));
        var holders=data.recordHolders(lifetime);
        for(int i=0;i<3;i++) {
            if(i>=holders.size())rows.add(Component.literal((i+1)+". —"));
            else {var h=holders.get(i);rows.add(Component.literal((i+1)+". "+h.name()+" · "+h.records()+"/"+FishingSpecies.NAMES.size()));}
        }
        return rows;
    }
    private static int holders(CommandSourceStack source,boolean lifetime) {
        for(var line:holderLines(FishingLedger.get(source.getServer()),lifetime))source.sendSuccess(()->line,false);return 1;
    }
    /** Legacy tenths remain recognizable forever; sale converts numerically without rescanning containers. */
    public static int grams(CompoundTag reel) {
        int w=reel.getInt("w");if(w<=0)return 0;return reel.getBoolean("grams")?w:scaled(w);
    }
    public static boolean migrateItem(ItemStack stack) {
        var data=stack.get(DataComponents.CUSTOM_DATA);if(data==null)return false;
        var tag=migrateData(data.copyTag());if(tag==null)return false;
        int grams=tag.getCompound("reelrivals").getInt("w");
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        var lore=stack.get(DataComponents.LORE);
        if(lore!=null)stack.set(DataComponents.LORE,new ItemLore(migrateLore(lore.lines(),grams)));
        return true;
    }
    public static CompoundTag migrateData(CompoundTag original) {
        var tag=original.copy();var reel=tag.getCompound("reelrivals");
        if(!reel.getBoolean("weighed")||reel.getBoolean("grams")||!FishingSpecies.NAMES.containsKey(reel.getString("species"))||grams(reel)<=0)return null;
        int grams=grams(reel);reel.putInt("w",grams);reel.putBoolean("grams",true);tag.put("reelrivals",reel);
        return tag;
    }
    public static List<Component> migrateLore(List<Component> lore,int grams) {
        return lore.stream().map(line->line.getString().matches("Weight: [0-9]+\\.[0-9]+ kg")
            ?Component.literal("Weight: "+FishingLedger.kg(grams)+" kg").withStyle(line.getStyle()):line).toList();
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        var inv=player.getInventory();for(int i=0;i<inv.getContainerSize();i++)migrateItem(inv.getItem(i));inv.setChanged();
    }
    @SubscribeEvent public static void close(PlayerContainerEvent.Close event) {
        if(!(event.getEntity() instanceof ServerPlayer))return;
        for(var slot:event.getContainer().slots)if(migrateItem(slot.getItem()))slot.setChanged();
    }
    public static long saleValue(CompoundTag reel,int count,CompoundTag bounty) {
        if(!reel.getBoolean("weighed")||!FishingSpecies.NAMES.containsKey(reel.getString("species")))return 0;
        long amount=(long)grams(reel)*count;
        if(bounty.getBoolean("active")&&bounty.getString("species").equals(reel.getString("species")))amount*=2;
        return amount;
    }
    private static int sell(CommandSourceStack source,boolean all) {
        if(!(source.getEntity() instanceof ServerPlayer player))return 0;
        var inv=player.getInventory();var bounty=source.getServer().getCommandStorage().get(ResourceLocation.parse("reelrivals:bounty"));
        long mass=0;int count=0;
        // Main inventory + offhand only; armor and nested container contents are not sold.
        for(int i=0;i<inv.getContainerSize();i++) {
            if(i>=36&&i<40)continue;
            if(!all&&i!=inv.selected)continue;
            var stack=inv.getItem(i);var custom=stack.get(DataComponents.CUSTOM_DATA);if(custom==null)continue;
            long value=saleValue(custom.copyTag().getCompound("reelrivals"),stack.getCount(),bounty);
            if(value<=0)continue;mass=Math.addExact(mass,value);count+=stack.getCount();inv.setItem(i,ItemStack.EMPTY);
        }
        if(count==0){source.sendSuccess(()->Component.literal("Возьми взвешенную рыбу с известным весом."),false);return 0;}
        var ledger=FishingLedger.get(source.getServer());long paid=ledger.addCredit(player.getUUID(),mass);
        long remaining=paid;
        while(remaining>0) {int n=(int)Math.min(64,remaining);var reward=new ItemStack(Items.EMERALD,n);if(!inv.add(reward))player.drop(reward,false);remaining-=n;}
        int sold=score(source.getServer(),player.getScoreboardName(),"rr.sold");set(source.getServer(),player,"rr.sold",(int)Math.min(Integer.MAX_VALUE,sold+paid));
        inv.setChanged();player.containerMenu.broadcastChanges();
        String message="Продано рыб: "+count+". Изумруды: "+paid+". Остаток: "+ledger.credit(player.getUUID())+"/1000 изумруда.";
        source.sendSuccess(()->Component.literal(message),false);return count;
    }
    private static int stats(CommandSourceStack source) {
        if(!(source.getEntity() instanceof ServerPlayer p))return 0;
        source.sendSuccess(()->Component.literal("Уловов: "+score(source.getServer(),p.getScoreboardName(),"rr.caught")+" · Личный рекорд: "+FishingLedger.kg(score(source.getServer(),p.getScoreboardName(),"rr.pb"))+" кг"),false);
        source.sendSuccess(()->Component.literal("Турниров: "+score(source.getServer(),p.getScoreboardName(),"rr.played")+" · Побед: "+score(source.getServer(),p.getScoreboardName(),"rr.wins")+" · Заказов: "+score(source.getServer(),p.getScoreboardName(),"rr.bounties")+" · Изумрудов за рыбу: "+score(source.getServer(),p.getScoreboardName(),"rr.sold")),false);
        var earned=new ArrayList<String>();
        for(String rod:List.of("angler","master","naturalist","champion","legend","grandmaster"))
            if(p.getRecipeBook().contains(ResourceLocation.parse("reelrivals:rod_"+rod)))earned.add(rod);
        source.sendSuccess(()->Component.literal("Открытые удочки: "+(earned.isEmpty()?"пока нет":String.join(", ",earned))),false);
        var bounty=source.getServer().getCommandStorage().get(ResourceLocation.parse("reelrivals:bounty"));
        source.sendSuccess(()->Component.literal("Текущий заказ: "+(bounty.getBoolean("active")?FishingSpecies.name(bounty.getString("species")):"нет")),false);return 1;
    }
    private static int legacy(CommandSourceStack source) {
        source.sendSuccess(()->Component.literal("Архив до обновления: прежние общие рекорды; состав тройки игроков тогда не сохранялся."),false);
        for(var e:FishingLedger.get(source.getServer()).legacyRecords.entrySet()) {
            if(e.getValue()>0)source.sendSuccess(()->Component.literal(FishingSpecies.name(e.getKey())+": "+FishingLedger.kg(e.getValue())+" кг"),false);
        }return 1;
    }
    private static int nextSeason(CommandSourceStack source) {
        FishingLedger.get(source.getServer()).nextSeason();var board=source.getServer().getScoreboard();var obj=board.getObjective("cf.fish.season");
        if(obj!=null)for(var e:List.copyOf(board.listPlayerScores(obj)))board.resetSinglePlayerScore(ScoreHolder.forNameOnly(e.owner()),obj);
        source.sendSuccess(()->Component.literal("Начат новый сезон рыбалки. Общие рекорды и деньги сохранены."),true);return 1;
    }
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        var root=Commands.literal("friends_fishing")
            .then(Commands.literal("sell").executes(c->sell(c.getSource(),false)))
            .then(Commands.literal("sellall").executes(c->sell(c.getSource(),true)))
            .then(Commands.literal("stats").executes(c->stats(c.getSource())))
            .then(Commands.literal("legacy").executes(c->legacy(c.getSource())))
            .then(Commands.literal("holders").executes(c->holders(c.getSource(),false))
                .then(Commands.argument("period",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(List.of("season","alltime"),b))
                    .executes(c->holders(c.getSource(),StringArgumentType.getString(c,"period").equals("alltime")))))
            .then(Commands.literal("records").executes(c->records(c.getSource(),false,""))
                .then(Commands.argument("period",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(List.of("season","alltime"),b))
                    .executes(c->records(c.getSource(),StringArgumentType.getString(c,"period").equals("alltime"),""))
                    .then(Commands.argument("species",StringArgumentType.word()).suggests((c,b)->SharedSuggestionProvider.suggest(FishingSpecies.NAMES.keySet(),b))
                        .executes(c->records(c.getSource(),StringArgumentType.getString(c,"period").equals("alltime"),StringArgumentType.getString(c,"species"))))))
            .then(Commands.literal("next_season").requires(s->s.hasPermission(2)).executes(c->nextSeason(c.getSource())))
            .then(Commands.literal("migrate").requires(s->s.hasPermission(2)).executes(c->migrate(c.getSource())))
            .then(Commands.literal("format").requires(s->s.hasPermission(2)).executes(c->format(c.getSource())))
            .then(Commands.literal("weigh").requires(s->s.hasPermission(2))
                .then(Commands.argument("min",IntegerArgumentType.integer(1,10000)).then(Commands.argument("max",IntegerArgumentType.integer(1,10000))
                    .executes(c->weigh(c.getSource(),IntegerArgumentType.getInteger(c,"min"),IntegerArgumentType.getInteger(c,"max"))))))
            .then(Commands.literal("catch").requires(s->s.hasPermission(2)).then(Commands.argument("species",StringArgumentType.string()).executes(c->capture(c.getSource(),StringArgumentType.getString(c,"species")))))
            .then(Commands.literal("feedback").requires(s->s.hasPermission(2)).then(Commands.argument("name",StringArgumentType.string()).executes(c->feedback(c.getSource(),StringArgumentType.getString(c,"name"),false))))
            .then(Commands.literal("feedback_t").requires(s->s.hasPermission(2)).then(Commands.argument("name",StringArgumentType.string()).executes(c->feedback(c.getSource(),StringArgumentType.getString(c,"name"),true))))
            .then(Commands.literal("announce").requires(s->s.hasPermission(2)).then(Commands.argument("name",StringArgumentType.string()).executes(c->announce(c.getSource(),StringArgumentType.getString(c,"name")))));
        event.getDispatcher().register(root);
    }
}
