package friends.controls.mixin;

import com.hollingsworth.arsnouveau.api.item.IRadialProvider;
import com.hollingsworth.arsnouveau.client.registry.ModKeyBindings;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.hollingsworth.arsnouveau.client.keybindings.KeyHandler", remap = false)
abstract class ArsModifierMixin {
    private static boolean friendsControls$modifier(KeyMapping mapping) {
        return mapping.getKeyModifier() == KeyModifier.NONE || mapping.getKeyModifier().isActive(KeyConflictContext.UNIVERSAL);
    }

    @Redirect(method = {"checkKeysPressed(I)V", "checkCasterKeys(I)V", "checkCurioHotkey(I)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;getKey()Lcom/mojang/blaze3d/platform/InputConstants$Key;"), require = 6, allow = 6)
    private static InputConstants.Key friendsControls$modifiedKey(KeyMapping mapping) {
        return friendsControls$modifier(mapping) ? mapping.getKey() : InputConstants.UNKNOWN;
    }

    @Redirect(method = "checkCasterKeys(I)V", at = @At(value = "INVOKE", target = "Lcom/hollingsworth/arsnouveau/api/item/IRadialProvider;forKey()I"), require = 1, allow = 1)
    private static int friendsControls$radialKey(IRadialProvider provider) {
        int key = provider.forKey();
        var radial = ModKeyBindings.OPEN_RADIAL_HUD;
        return key == radial.getKey().getValue() && !friendsControls$modifier(radial) ? -1 : key;
    }
}
