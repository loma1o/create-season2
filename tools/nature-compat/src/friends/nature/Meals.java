package friends.nature;

import java.util.*;
import net.appleseed.appleseed.common.capability.DietData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Keep registered effects and containers. Clients and servers use the same default component patch. */
public final class Meals {
    private Meals() {}

    public static void register(net.neoforged.bus.api.IEventBus bus){
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Meals::prepare);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Meals::finish);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MealLedger::login);
    }
    private static void prepare(ModifyDefaultComponentsEvent event){
        Map<String,Item> items=new HashMap<>();
        Map<String,MealPlan.Portion> nativeFood=new HashMap<>();
        for(String id:MealPlan.BOOK.keySet()){
            Item item=BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null);
            if(item==null)continue;
            FoodProperties f=item.components().get(DataComponents.FOOD);
            if(f==null)continue;
            items.put(id,item);
            nativeFood.put(id,new MealPlan.Portion(f.nutrition(),f.saturation()));
        }
        var totals=MealPlan.portions(nativeFood);
        int adjusted=0;
        for(var row:items.entrySet()){
            Item item=row.getValue();
            var f=item.components().get(DataComponents.FOOD);
            var p=totals.get(row.getKey());
            if(p==null||f==null)continue;
            int food=(int)Math.ceil(p.food());
            if(food==f.nutrition()&&p.saturation()<=f.saturation())continue;
            var revised=new FoodProperties(food,p.saturation(),f.canAlwaysEat(),f.eatSeconds(),f.usingConvertsTo(),f.effects());
            event.modify(item,patch->patch.set(DataComponents.FOOD,revised));
            adjusted++;
        }
        System.getLogger("Create Friends").log(System.Logger.Level.INFO,
            "Meal components: "+adjusted+" adjusted, "+items.size()+" recognized foods");
    }

    private static String key(Item item){return BuiltInRegistries.ITEM.getKey(item).toString();}
    public static Map<String,Float> gains(Player player,Item item,Map<String,Float> original){
        return MealPlan.gains(key(item),original,player==null?Map.of():DietData.getAllValues(player));
    }
    public static void accept(Player player,Item item){
        if(player.level().isClientSide())return;
        var grants=gains(player,item,Map.of());
        grants.forEach((key,value)->DietData.addValue(player,key,value));
        if(!grants.isEmpty())DietData.syncToClient(player);
    }
    public static boolean extraDrink(Player p,ItemStack stack){
        if(stack.isEmpty())return false;
        var entry=MealPlan.BOOK.get(key(stack.getItem()));
        return entry!=null&&entry.kind().equals("sip")&&stack.getFoodProperties(p)==null
            &&stack.getUseAnimation()==UseAnim.DRINK;
    }
    private static void finish(LivingEntityUseItemEvent.Finish event){
        if(!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p))return;
        var serving=event.getItem();
        if(serving.isEmpty())return;
        // Finished use carries the original serving, even if a bowl or bottle is returned.
        // Never count a potion, shield, tool or unfinished bite.
        if(extraDrink(p,serving))accept(p,serving.getItem());
        else if(serving.getFoodProperties(p)==null)return;
        MealLedger.consumed(p,serving.getItem());
    }
}
