package friends.nature;

import java.util.Locale;
import java.util.Map;
import net.appleseed.appleseed.common.data.group.DietGroups;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid="friends_nature_compat",value=Dist.CLIENT)
public final class DrinkGuide {
    private DrinkGuide(){}
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event){
        var player=event.getEntity();
        var stack=event.getItemStack();
        if(player==null||!Meals.extraDrink(player,stack))return;
        var grants=Meals.gains(player,stack.getItem(),Map.of());
        if(grants.isEmpty())return;
        event.getToolTip().add(Component.translatable("tooltip.appleseed.nutrition"));
        for(var group:DietGroups.getGroups(player.level())){
            float gain=grants.getOrDefault(group.getName(),0f);
            if(gain>0)event.getToolTip().add(Component.literal("  ").append(Component.translatable(group.getTranslationKey()))
                .append(String.format(Locale.ROOT," +%.1f%%",gain*100)).withStyle(s->s.withColor(group.getColor().toInt())));
        }
    }
}
