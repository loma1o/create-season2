package friends.dragons;

import net.magister.bookofdragons.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** One ordinary book becomes a fresh guide. Only the original keeps its custom data. */
public final class DragonBookCopyRecipe extends ShapelessRecipe {
    private final Item original;

    DragonBookCopyRecipe(CraftingBookCategory category) {
        this(category, ModItems.BOOK_OF_DRAGONS.get());
    }

    private DragonBookCopyRecipe(CraftingBookCategory category, Item original) {
        super("", category, new ItemStack(original),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(original), Ingredient.of(Items.BOOK)));
        this.original = original;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var remainder = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(original)) {
                remainder.set(i, stack.copyWithCount(1));
                break;
            }
        }
        return remainder;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return DragonControl.COPY.get();
    }
}
