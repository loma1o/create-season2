package friends.maritime.mixin;

import com.vinlanx.explosionoverhaul.client.ConcussionAudioEffect;
import friends.maritime.BlastClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ConcussionAudioEffect.class, remap = false)
abstract class BlastConcussionMixin {
    @Shadow private static double computePercent(float power, double distance, boolean cave) { throw new AssertionError(); }
    @Shadow private static double applyOcclusion(double percent) { throw new AssertionError(); }

    // Keep Explosion Overhaul's packet, falloff, cover and cave rules. Its stock start()
    // couples the low-pass roll to a two-pass full-screen blur, even when flash is off.
    @Inject(method = "start(FDZZ)V", at = @At("HEAD"), cancellable = true)
    private static void friends$blast(float power, double distance, boolean clear, boolean cave, CallbackInfo ci) {
        ci.cancel();
        if (!Float.isFinite(power) || power <= 0 || !Double.isFinite(distance) || distance < 0) return;
        double percent = computePercent(power, distance, cave);
        if (cave) percent = Math.min(100, percent * 1.5);
        if (!clear) percent = applyOcclusion(percent);
        if (percent > 0) BlastClient.hit(percent / 100, power);
    }

    @Inject(method = "stopAll()V", at = @At("HEAD"))
    private static void friends$stop(CallbackInfo ci) {
        BlastClient.clear();
    }
}
