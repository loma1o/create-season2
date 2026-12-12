package friends.enchant;

import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.network.chat.Component;

@Mod("friends_enchantment_rules")
public final class EnchantmentRules {
    public EnchantmentRules() {
        var bus=ModList.get().getModContainerById("thaumaturge").orElseThrow().getEventBus();
        bus.addListener((ModConfigEvent.Loading event)->WorldPolicy.configure(event.getConfig()));
        bus.addListener((ModConfigEvent.Reloading event)->WorldPolicy.configure(event.getConfig()));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event)->{
            if(!EnchantmentPolicy.printable(event.getItemStack()))event.getToolTip().add(Component.literal("Редкие/предельные чары: применять можно, тиражировать нельзя."));
        });
    }
}
