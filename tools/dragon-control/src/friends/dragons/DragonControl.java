package friends.dragons;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("friends_dragon_control")
public final class DragonControl {
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, "friends_dragon_control");
    static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<DragonBookCopyRecipe>> COPY =
            RECIPES.register("book_copy", () -> new SimpleCraftingRecipeSerializer<>(DragonBookCopyRecipe::new));

    public DragonControl(IEventBus modBus) {
        RECIPES.register(modBus);
    }
}
