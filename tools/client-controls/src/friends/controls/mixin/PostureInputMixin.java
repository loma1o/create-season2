package friends.controls.mixin;

import friends.controls.ContextKeys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.teamabnormals.personality.core.other.PersonalityClientEvents", remap = false)
abstract class PostureInputMixin {
    @Redirect(method = "onClientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"), require = 2, allow = 2)
    private static boolean friendsControls$ordinaryPosture(KeyMapping mapping) {
        return ContextKeys.posture() && mapping.isDown();
    }
}
