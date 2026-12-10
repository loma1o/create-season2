package friends.maritime.mixin;

import com.vinlanx.explosionoverhaul.ExplosionOverhaul;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ExplosionOverhaul.class, remap = false)
abstract class ExplosionAudioQueueMixin {
    // The mod also sends local and cave sounds through ordinary Minecraft packets.
    @Inject(method = "addDelayedSound", at = @At("HEAD"), cancellable = true)
    private static void friends$skipExtraSounds(CallbackInfo ci) {
        ci.cancel();
    }
}
