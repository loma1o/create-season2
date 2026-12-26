package friends.guide.client;

import friends.guide.FieldGuide;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import vazkii.patchouli.api.IStyleStack;
import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.client.book.text.SpanState;
import vazkii.patchouli.common.util.ItemStackUtil;

/** Use Patchouli's span handler for prose and JEI's native output focus for all item links. */
@JeiPlugin
@EventBusSubscriber(modid = FieldGuide.MOD_ID, value = Dist.CLIENT)
public final class GuideLinks implements IModPlugin {
    private static volatile IJeiRuntime runtime;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> PatchouliAPI.get().registerFunction("cfitem", GuideLinks::link));
    }

    private static String link(String id, IStyleStack style) {
        if (!(style instanceof SpanState span) || !FieldGuide.BOOK.equals(span.book.id)) return "";
        var level = Minecraft.getInstance().level;
        if (level == null) return "";
        var stack = ItemStackUtil.loadStackFromString(id, level.registryAccess());
        // Patchouli's own $(/l) closes the cluster and restores the previous style.
        span.pushStyle(Style.EMPTY.withColor(0x13634F));
        span.cluster = new ArrayList<>();
        span.tooltip = stack.getHoverName().copy().append("  ·  JEI");
        span.onClick = () -> show(stack);
        return "";
    }

    @Override public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(FieldGuide.MOD_ID, "field_guide");
    }

    @Override public void onRuntimeAvailable(IJeiRuntime active) {
        runtime = active;
    }

    @Override public void onRuntimeUnavailable() {
        runtime = null;
    }

    public static boolean show(ItemStack stack) {
        var jei = runtime;
        if (jei == null || stack == null || stack.isEmpty()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(
                RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
        jei.getGuiRuntime().getRecipesGui().show(focus);
        return true;
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        // Only acquisition notes. All crafting and machine recipes still come directly from JEI.
        try (var stream = Objects.requireNonNull(GuideLinks.class.getResourceAsStream("/friends_guide/sources.tsv"));
             var text = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line; (line = text.readLine()) != null;) {
                if (line.isBlank()) continue;
                String[] pair = line.split("\t", 2);
                var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(pair[0]));
                if (item.isPresent()) registration.addIngredientInfo(
                        new ItemStack(item.get()), VanillaTypes.ITEM_STACK, Component.literal(pair[1].replace("\\n", "\n")));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
