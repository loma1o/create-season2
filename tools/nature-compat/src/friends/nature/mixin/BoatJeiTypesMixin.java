package friends.nature.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.teamabnormals.boatload.core.api.BoatloadBoatType;
import friends.nature.ChestBoats;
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
}
