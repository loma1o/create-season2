package friends.maritime.mixin;
import friends.maritime.FishingCrafting;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.inventory.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CraftingMenu.class)
public abstract class FishingCraftContextMixin {
    @WrapMethod(method="slotChangedCraftingGrid")
    private static void friends$player(AbstractContainerMenu menu,Level level,Player player,CraftingContainer grid,ResultContainer result,RecipeHolder<CraftingRecipe> recipe,Operation<Void> original) {
        var previous=FishingCrafting.PLAYER.get();
        if(player instanceof ServerPlayer serverPlayer)FishingCrafting.PLAYER.set(serverPlayer);
        try {original.call(menu,level,player,grid,result,recipe);}
        finally {if(previous==null)FishingCrafting.PLAYER.remove();else FishingCrafting.PLAYER.set(previous);}
    }
}
