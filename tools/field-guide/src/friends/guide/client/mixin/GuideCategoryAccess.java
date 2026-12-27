package friends.guide.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import vazkii.patchouli.client.book.BookCategory;
import vazkii.patchouli.client.book.gui.GuiBookCategory;

/** The book has same-named categories in the main guide and in the enchantment catalogue. */
@Mixin(value = GuiBookCategory.class, remap = false)
public interface GuideCategoryAccess {
    @Accessor("category")
    BookCategory friendsGuide$getCategory();
}
