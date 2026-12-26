package friends.guide.client.mixin;

import friends.guide.FieldGuide;
import friends.guide.client.GuideLinks;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.common.book.Book;

/** Reuse the same hovered stack as Patchouli's R/U handler, including live recipe ingredients. */
@Mixin(value = GuiBook.class, remap = false)
abstract class GuideItemClick {
    @Shadow @Final public Book book;
    @Shadow private ItemStack tooltipStack;

    @Inject(method = "mouseClickedScaled(DDI)Z", at = @At("HEAD"), cancellable = true)
    private void friendsGuide$recipes(double x, double y, int button, CallbackInfoReturnable<Boolean> result) {
        if (button == 0 && tooltipStack != null && FieldGuide.BOOK.equals(book.id)
                && !Screen.hasShiftDown() && GuideLinks.show(tooltipStack)) {
            result.setReturnValue(true);
        }
    }
}
