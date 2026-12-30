package friends.controls.mixin;

import friends.controls.ContextKeys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "net.magister.bookofdragons.client.event.ClientForgeEvents", remap = false)
abstract class DragonLockMixin {
    @Redirect(method = "onClientTick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z", ordinal = 0), require = 1, allow = 1)
    private static boolean friendsControls$mountedLock(KeyMapping mapping) {
        if (ContextKeys.onDragon()) return mapping.consumeClick();
        while (mapping.consumeClick()) { }
        return false;
    }
}
