package friends.maritime.mixin;

import friends.maritime.ShipCover;
import friends.maritime.ShipShaderCover;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value=ExtendedShader.class,remap=false)
abstract class IrisShipCoverMixin {
    @Inject(method="apply",at=@At("TAIL"))
    private void friends$afterUniforms(CallbackInfo ci) {
        // Iris may upload PER_FRAME cover after Sable has already entered the ship pass.
        if (ShipCover.renderingShip) ShipShaderCover.apply((ShaderInstance)(Object)this,true,true);
    }
}
