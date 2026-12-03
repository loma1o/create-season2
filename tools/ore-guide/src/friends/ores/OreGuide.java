package friends.ores;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class OreGuide implements IModPlugin {
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new MiningChart(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("friends_ore_guide", "overworld");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var charts = new ArrayList<MiningChart.Profile>();
        try (var reader = new InputStreamReader(
                Objects.requireNonNull(OreGuide.class.getResourceAsStream("/ore-guide.json")), StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                var page = element.getAsJsonObject();
                var stacks = new ArrayList<ItemStack>();
                for (var id : page.getAsJsonArray("items")) {
                    BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id.getAsString())).ifPresent(item -> {
                        stacks.add(new ItemStack(item));
                    });
                }
                if (!stacks.isEmpty()) {
                    registration.addItemStackInfo(stacks, Component.literal(page.get("text").getAsString()));
                    charts.add(MiningChart.Profile.from(stacks, page.getAsJsonArray("bands")));
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read the season ore guide", e);
        }
        registration.addRecipes(MiningChart.TYPE, charts);
    }
}
