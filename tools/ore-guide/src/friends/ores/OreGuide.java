package friends.ores;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import jeresources.api.restrictions.Restriction;
import jeresources.jei.JEIConfig;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class OreGuide implements IModPlugin {
    private final Set<Item> covered = new HashSet<>();

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("friends_ore_guide", "overworld");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        covered.clear();
        try (var reader = new InputStreamReader(
                Objects.requireNonNull(OreGuide.class.getResourceAsStream("/ore-guide.json")), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var page = element.getAsJsonObject();
                var stacks = new ArrayList<ItemStack>();
                for (var id : page.getAsJsonArray("items")) {
                    BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id.getAsString())).ifPresent(item -> {
                        covered.add(item);
                        stacks.add(new ItemStack(item));
                    });
                }
                if (!stacks.isEmpty()) {
                    registration.addItemStackInfo(stacks, Component.literal(page.get("text").getAsString()));
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read the season ore guide", e);
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        var manager = runtime.getRecipeManager();
        var type = JEIConfig.WORLD_GEN_TYPE;
        var oldGraphs = manager.createRecipeLookup(type).get()
                .filter(entry -> Objects.equals(entry.getDimension(), Restriction.OVERWORLD.getDimensionRestriction())
                        || Objects.equals(entry.getDimension(), Restriction.NONE.getDimensionRestriction()))
                .filter(entry -> entry.getBlocks().stream().anyMatch(stack -> covered.contains(stack.getItem())))
                .toList();
        manager.hideRecipes(type, oldGraphs);
    }
}
