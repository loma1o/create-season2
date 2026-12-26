package friends.maritime.mixin;

import friends.maritime.BlastSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.sonicether.soundphysics.SoundPhysics", remap = false)
abstract class BlastAcousticsMixin {
    @Shadow private static int directFilter0;

    // TAIL skips the early return when Sound Physics is disabled. The gain envelope
    // also works independently on systems without a direct low-pass filter.
    @Inject(method = "setEnvironment(IFFFFFFFFFF)V", at = @At("TAIL"))
    private static void friends$baseFilter(int source, float s0, float s1, float s2, float s3,
            float c0, float c1, float c2, float c3, float hf, float gain, CallbackInfo ci) {
        BlastSound.environment(source, directFilter0, hf, gain);
    }
}
