package friends.nature.mixin;

import com.teamabnormals.boatload.common.recipe.ChestVehicleRecipe;
import friends.nature.ChestBoats;
import net.minecraft.world.item.crafting.CraftingInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ChestVehicleRecipe.class, remap = false)
abstract class ChestVehicleMixin {
    // Use the same validated pair during prediction, matching and crafting.
    // Boatload retains its config gates and copies the original chest component.
    @ModifyVariable(method = {
        "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
        "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"
    }, at = @At("HEAD"), argsOnly = true, require = 2, allow = 2)
    private CraftingInput friends$specialInput(CraftingInput input) {
        return ChestBoats.specialInput(input);
    }
}
