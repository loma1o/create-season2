import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.magister.bookofdragons.item.ModItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;

/** Call from a test fixture after the pinned items and recipe serializers have registered. */
public final class BookCopyCheck {
    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }

    private static com.google.gson.JsonElement data(String path) throws Exception {
        try (var in = BookCopyCheck.class.getResourceAsStream("/data/friends_dragon_control/" + path + ".json")) {
            if (in == null) throw new AssertionError("Missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    public static void verify() throws Exception {
        var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var ops = access.createSerializationContext(JsonOps.INSTANCE);
        String path = "book_copy_manual_only";
        var recipe = (CraftingRecipe) Recipe.CODEC.parse(ops, data("recipe/" + path)).getOrThrow();
        var advancement = Advancement.CODEC.parse(ops, data("advancement/recipes/misc/book_copy")).getOrThrow();
        check(advancement.rewards().recipes().contains(
                ResourceLocation.fromNamespaceAndPath("friends_dragon_control", path)), "recipe unlock");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            Recipe.STREAM_CODEC.encode(buffer, recipe);
            var client = (CraftingRecipe) Recipe.STREAM_CODEC.decode(buffer);
            check(!buffer.isReadable() && client.getSerializer() == recipe.getSerializer(), "recipe sync");
            verifyGrid(recipe, access);
            verifyGrid(client, access);
        } finally {
            buffer.release();
        }
    }

    private static void verifyGrid(CraftingRecipe recipe, RegistryAccess access) {
        var guide = ModItems.BOOK_OF_DRAGONS.get();
        check(!recipe.isSpecial() && recipe.getIngredients().size() == 2, "visible recipe");
        check(recipe.getResultItem(access).is(guide) && !recipe.canCraftInDimensions(1, 1), "result preview");
        var original = new ItemStack(guide);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("Original"));
        var blank = new ItemStack(Items.BOOK, 64);
        int layouts = 0;
        for (int w : new int[]{2, 3}) {
            for (int a = 0; a < w*w; a++) for (int b = 0; b < w*w; b++) {
                if (a == b) continue;
                var cells = new ArrayList<>(Collections.nCopies(w*w, ItemStack.EMPTY));
                cells.set(a, original);
                cells.set(b, blank);
                var positioned = CraftingInput.ofPositioned(w, w, cells);
                var input = positioned.input();
                check(recipe.matches(input, null), "valid grid");
                var copy = recipe.assemble(input, access);
                check(copy.is(guide) && copy.getCount() == 1 && copy.getMaxStackSize() == 1
                        && !copy.has(DataComponents.CUSTOM_NAME), "one clean copy");
                var remaining = recipe.getRemainingItems(input);
                int slot = (a/w - positioned.top()) * input.width() + a%w - positioned.left();
                check(remaining.size() == input.size() && remaining.stream().filter(s -> !s.isEmpty()).count() == 1,
                        "only the guide is returned");
                check(remaining.get(slot) != original && ItemStack.matches(remaining.get(slot), original),
                        "preserve components and position");
                layouts++;
            }
        }
        check(layouts == 84 && blank.getCount() == 64 && original.getCount() == 1, "all grids, no input mutation");
        var source = original.copy();
        var paperbacks = new ItemStack(Items.BOOK, 3);
        for (int i = 0; i < 3; i++) {
            var input = CraftingInput.of(2, 1, List.of(source, paperbacks));
            check(recipe.matches(input, null), "reuse a returned original");
            var page = recipe.assemble(input, access);
            var rest = recipe.getRemainingItems(input);
            source.shrink(1);
            paperbacks.shrink(1);
            source = rest.get(0);
            check(ItemStack.matches(source, original) && rest.get(1).isEmpty(), "one book consumed per copy");
            check(page.is(guide) && !page.has(DataComponents.CUSTOM_NAME), "a new copy has no custom name");
            check(recipe.matches(CraftingInput.of(2, 1, List.of(page, blank)), null), "a copy works as a template");
        }
        check(paperbacks.isEmpty() && !recipe.matches(CraftingInput.of(2, 1, List.of(source, paperbacks)), null),
                "stop when ordinary books run out");
        for (var invalid : List.of(List.of(original), List.of(blank, blank), List.of(original, original),
                List.of(original, new ItemStack(Items.PAPER)), List.of(original, new ItemStack(Items.WRITTEN_BOOK)),
                List.of(original, blank, blank), List.of(original, blank, new ItemStack(Items.DIAMOND)))) {
            check(!recipe.matches(CraftingInput.of(invalid.size(), 1, invalid), null), "invalid input");
        }
    }
}
