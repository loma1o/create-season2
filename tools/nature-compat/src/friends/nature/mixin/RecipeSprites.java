package friends.nature.mixin;

import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Match vanilla's recipe control by its own sprite set, never by position or translated label. */
@Mixin(ImageButton.class)
public interface RecipeSprites {
    @Accessor("sprites") WidgetSprites friends$recipeSprites();
}
