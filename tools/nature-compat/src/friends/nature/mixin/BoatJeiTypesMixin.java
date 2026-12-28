package friends.nature.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.teamabnormals.boatload.core.api.BoatloadBoatType;
import friends.nature.ChestBoats;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.teamabnormals.boatload.integration.jei.BoatloadPlugin", remap = false)
abstract class BoatJeiTypesMixin {
    @ModifyExpressionValue(method = "registerItemSubtypes", at = @At(value = "INVOKE",
            target = "Lcom/teamabnormals/boatload/core/api/BoatloadBoatType;values()Lcom/google/common/collect/ImmutableList;"),
            require = 1, allow = 1)
    private ImmutableList<BoatloadBoatType> friends$types(ImmutableList<BoatloadBoatType> all) {
        return ChestBoats.available(all, false);
    }
}

@Pseudo
@Mixin(targets = "com.teamabnormals.boatload.integration.jei.ChestVehicleRecipeMaker", remap = false)
abstract class BoatJeiRecipesMixin {
    @ModifyExpressionValue(method = "addRecipes(Ljava/util/List;Lnet/minecraft/world/item/crafting/Ingredient;Ljava/lang/String;)V",
            at = @At(value = "INVOKE",
            target = "Lcom/teamabnormals/boatload/core/api/BoatloadBoatType;values()Lcom/google/common/collect/ImmutableList;"),
            require = 1, allow = 1)
    private static ImmutableList<BoatloadBoatType> friends$recipes(ImmutableList<BoatloadBoatType> all) {
        return ChestBoats.available(all, true);
    }

    // Boatload hides the original shapeless recipes in JEI. Mirror their
    // actual chest ingredients instead of advertising every chest for every
    // boat. Quark's shaped minecart and disabled wood recipes stay untouched.
    @WrapOperation(method = "addRecipes(Ljava/util/List;Lnet/minecraft/world/item/crafting/Ingredient;Ljava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Lcom/teamabnormals/boatload/integration/jei/ChestVehicleRecipeMaker;addRecipe(Ljava/util/List;Ljava/lang/String;Lnet/minecraft/world/item/crafting/Ingredient;Lnet/minecraft/world/level/ItemLike;Lnet/minecraft/world/level/ItemLike;Ljava/lang/String;)V"),
            require = 2, allow = 2)
    private static void friends$ingredients(List<?> recipes, String name, Ingredient chest, ItemLike vehicle,
            ItemLike output, String suffix, Operation<Void> add,
            @Share("vehicleRecipes") LocalRef<Map<Item, List<ShapelessRecipe>>> lookup) {
        var client = Minecraft.getInstance();
        var connection = client.getConnection();
        if (suffix != null || connection == null || client.level == null) {
            // Ender chests use the special recipe, not a shapeless recipe.
            add.call(recipes, name, chest, vehicle, output, suffix);
            return;
        }
        var byOutput = lookup.get();
        if (byOutput == null) {
            byOutput = new IdentityHashMap<>();
            var registries = client.level.registryAccess();
            for (var holder : connection.getRecipeManager().getRecipes()) {
                if (holder.value() instanceof ShapelessRecipe r && r.getIngredients().size() == 2) {
                    Item key = r.getResultItem(registries).getItem();
                    byOutput.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
                }
            }
            lookup.set(byOutput);
        }
        var base = new ItemStack(vehicle);
        for (var recipe : byOutput.getOrDefault(output.asItem(), List.of())) {
            var inputs = recipe.getIngredients();
            for (int i = 0; i < 2; i++) {
                if (inputs.get(i).test(base)) {
                    add.call(recipes, name, inputs.get(1 - i), vehicle, output, suffix);
                    return;
                }
            }
        }
    }
}
