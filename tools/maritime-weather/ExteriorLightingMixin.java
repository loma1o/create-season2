package friends.maritime.mixin;

import friends.maritime.OutsideWater;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.maxenonyme.vortexengine.light.LightVolumes", remap = false)
abstract class ExteriorLightingMixin {
    @Redirect(method = "seaward", at = @At(value = "INVOKE", target =
        "Lcom/maxenonyme/createsubmarine/submarine/client/SubmarineFogHandler;shouldFog()Z"))
    private static boolean friends$outsideLight() {
        var mc = Minecraft.getInstance();
        return HullFogAccessor.friends$exteriorWater() || mc.level != null &&
                OutsideWater.at(mc.level, mc.gameRenderer.getMainCamera().getPosition());
    }
}
