package friends.maritime.mixin;

import com.squishy.morepropulsion.content.engine.EngineMountBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EngineMountBlockEntity.class, remap = false, priority = 900)
abstract class JetLowThrottleMixin {
    // The table is introduced by Jet Chamber's mixin, so it cannot be a Shadow.
    // Read it once after the target's merged static initialization.
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void friends$linearThrottle(CallbackInfo ci) {
        try {
            var field = EngineMountBlockEntity.class.getDeclaredField("MUNURAK$TIERS");
            field.setAccessible(true);
            for (double[] tier : (double[][])field.get(null)) {
                tier[0] = tier[1] / 15.0;
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Unsupported Jet Chamber throttle table", error);
        }
    }
}
