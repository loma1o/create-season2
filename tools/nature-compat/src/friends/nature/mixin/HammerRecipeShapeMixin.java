package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.zeith.hammerlib.core.adapter.recipe.RecipeShape", remap = false)
abstract class HammerRecipeShapeMixin {
    @Shadow @Final public List<String> shape;

    // HammerLib 21.1.45 builds the correct crafting grid but discards its
    // source. CloudWorks and Thaumaturge need that source to encode the recipe.
    // Keep the original grid, ingredient objects and network format intact.
    @ModifyExpressionValue(method = "build(Ljava/util/Map;)Lnet/minecraft/world/item/crafting/ShapedRecipePattern;",
        at = @At(value = "INVOKE", target = "Ljava/util/Optional;empty()Ljava/util/Optional;"),
        require = 0, allow = 1)
    private Optional<ShapedRecipePattern.Data> friends$keepPattern(
            Optional<ShapedRecipePattern.Data> original, Map<Character, Ingredient> dictionary) {
        if (original.isPresent() || dictionary.containsKey(' ')) return original;
        for (String row : shape) {
            for (int i = 0; i < row.length(); i++) {
                char symbol = row.charAt(i);
                if (symbol != ' ' && dictionary.get(symbol) == null) return original;
            }
        }
        return Optional.of(new ShapedRecipePattern.Data(Map.copyOf(dictionary), List.copyOf(shape)));
    }
}
