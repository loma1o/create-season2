package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compat.iris.ShaderpackSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = ShaderpackSupport.class, remap = false)
abstract class ExteriorWaterMixin {
    @Redirect(method = "bindHull", at = @At(value = "INVOKE", target =
        "Lcom/maxenonyme/createsubmarine/submarine/client/SubmarineFogHandler;shouldFog()Z"))
    private static boolean friends$exteriorWater() {
        return HullFogAccessor.friends$exteriorWater();
    }
}
