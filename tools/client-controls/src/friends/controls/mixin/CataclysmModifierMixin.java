package friends.controls.mixin;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.client.event.ClientEvent", remap = false)
abstract class CataclysmModifierMixin {
    @Inject(method = "isKeyDown0(Lnet/minecraft/client/KeyMapping;)Z", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private static void friendsControls$requireModifier(KeyMapping mapping, CallbackInfoReturnable<Boolean> cir) {
        if (mapping.getKeyModifier() != KeyModifier.NONE && !mapping.getKeyModifier().isActive(KeyConflictContext.UNIVERSAL)) cir.setReturnValue(false);
    }
}
