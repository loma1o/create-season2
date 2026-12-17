package friends.nature.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.cloudworks.api.recipeparser.RecipeParser;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = RecipeParser.class, remap = false)
abstract class CloudIndexMixin {
    @Shadow @Final private Map<String, ?> templateIndex;

    // CloudWorks 1.0.4 already increments skippedCount for null IDs.
    // Avoid a warning and an exception per unsupported recipe in this loop only.
    @Redirect(method = "buildIndexes", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeHolder;id()Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation friends$indexableId(RecipeHolder<?> holder) {
        ResourceLocation id = holder.id();
        if (id == null) return null;
        try {
            String key = RecipeParser.getRecipeTypeKey(holder.value()).replace(':', '_');
            return templateIndex.containsKey(key) ? id : null;
        } catch (RuntimeException unexpected) {
            // Leave malformed third-party entries to the parser's own error handler.
            return id;
        }
    }
}