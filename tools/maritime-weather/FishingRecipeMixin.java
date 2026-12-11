package friends.maritime.mixin;
import friends.maritime.FishingCrafting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.core.HolderLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShapelessRecipe.class)
public abstract class FishingRecipeMixin {
    @Inject(method="matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",at=@At("HEAD"),cancellable=true)
    private void friends$matches(CraftingInput input,Level level,CallbackInfoReturnable<Boolean> ci) {
        if(!level.isClientSide&&!FishingCrafting.allowed(this))ci.setReturnValue(false);
    }
    @Inject(method="assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",at=@At("HEAD"),cancellable=true)
    private void friends$assemble(CraftingInput input,HolderLookup.Provider lookup,CallbackInfoReturnable<ItemStack> ci) {
        if(!FishingCrafting.allowed(this))ci.setReturnValue(ItemStack.EMPTY);
    }
}
