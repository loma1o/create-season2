package friends.russian.mixin;

import friends.russian.PrintedText;
import friends.russian.Russian;
import net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BookAccess.class, remap = false)
abstract class AlmanacMixin {
    @Inject(method = "fromItem", at = @At("RETURN"), cancellable = true)
    private static void friendsRussian$read(ItemStack stack, CallbackInfoReturnable<BookAccess> ci) {
        var access = ci.getReturnValue();
        if (access == null || !stack.has(DataComponents.WRITTEN_BOOK_CONTENT) || !Russian.active()) return;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.contains("reelrivals") && data.copyTag().getCompound("reelrivals").getBoolean("guide")) {
            ci.setReturnValue(new BookAccess(PrintedText.almanac(access.pages())));
        }
    }
}
