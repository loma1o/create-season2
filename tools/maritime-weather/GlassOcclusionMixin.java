package friends.maritime.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.maxenonyme.createsubmarine.submarine.compat.sodium.WaterOcclusionPatch", remap = false)
abstract class GlassOcclusionMixin {
    @Inject(method = "apply(Ljava/lang/String;ZLjava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
    private static void friends$keepGlass(String source, boolean early, String scale, CallbackInfoReturnable<String> ci) {
        String shader = ci.getReturnValue();
        String guard = "if (SableWaterOcclusionEnabled > 0.0) {";
        if (shader != null && shader.contains("bool friendsIsClearGlass(") && shader.contains(guard)) {
            ci.setReturnValue(shader.replace(guard, "if (SableWaterOcclusionEnabled > 0.0 && !friendsIsClearGlass()) {"));
        }
    }
}
