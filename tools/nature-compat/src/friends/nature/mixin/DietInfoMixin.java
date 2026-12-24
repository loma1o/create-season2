package friends.nature.mixin;

import friends.nature.PantryScreen;
import friends.relaxedaoc.client.ClientEvents;
import friends.relaxedaoc.client.NutritionScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientEvents.class,remap=false)
public abstract class DietInfoMixin {
    // Reuse the exact inventory/menu selected by the original AppleSeed entry point.
    @Inject(method="onOpen",at=@At("RETURN"))
    private static void friends$journal(ScreenEvent.Opening event,CallbackInfo ci){
        if(event.getNewScreen() instanceof NutritionScreen old){
            var menu=old.getMenu();
            event.setNewScreen(new PantryScreen(menu,menu.getPlayer().getInventory()));
        }
    }
}
