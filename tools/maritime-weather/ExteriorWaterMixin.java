package friends.maritime.mixin;

import com.maxenonyme.createsubmarine.submarine.compat.iris.ShaderpackSupport;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import friends.maritime.OutsideWater;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = ShaderpackSupport.class, remap = false)
abstract class ExteriorWaterMixin {
    @Redirect(method = "bindHull", at = @At(value = "INVOKE", target =
        "Lcom/maxenonyme/createsubmarine/submarine/client/SubmarineFogHandler;shouldFog()Z"))
    private static boolean friends$exteriorWater() {
        var mc = Minecraft.getInstance();
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        return HullFogAccessor.friends$exteriorWater() || mc.level != null &&
                OutsideWater.at(mc.level, eye) && CompartmentTracker.isInSealedExact(mc.level, eye);
    }
}
