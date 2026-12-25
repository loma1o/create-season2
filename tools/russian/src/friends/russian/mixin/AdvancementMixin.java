package friends.russian.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import friends.russian.PrintedText;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Some advancement displays use literals. Translate at the three readers, outside DisplayInfo and its codecs. */
@Mixin(value = {AdvancementWidget.class, AdvancementTab.class, AdvancementToast.class}, remap = false)
abstract class AdvancementMixin {
    @ModifyExpressionValue(method = {"<init>", "render"}, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/advancements/DisplayInfo;getTitle()Lnet/minecraft/network/chat/Component;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/advancements/DisplayInfo;getDescription()Lnet/minecraft/network/chat/Component;")
    })
    private Component friendsRussian$display(Component value) {
        return PrintedText.advancement(value);
    }
}
