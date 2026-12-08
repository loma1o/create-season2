package friends.maritime.mixin;

import dev.ryanhcode.sable.sublevel.render.dispatcher.FancySubLevelRenderDispatcher;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FancySubLevelRenderDispatcher.class, remap = false)
abstract class FancyShipWeatherMixin {
    @Inject(method = "getDynamicProgram", at = @At("RETURN"))
    private void friends$ownSurface(ShaderInstance source, CallbackInfoReturnable<ShaderProgram> ci) {
        var program = ci.getReturnValue();
        if (program == null || !program.isValid()) return;
        // These programs belong exclusively to Sable and are never used to draw terrain.
        for (String prefix : friends.maritime.ShipCover.PREFIXES) {
            var snow = program.getUniform(prefix+"AwSnow");
            var frost = program.getUniform(prefix+"AwFrost");
            if (snow != null && !friends.maritime.ShipCover.sand) snow.setVector(0f,0f,0f,0f);
            if (frost != null) frost.setVector(0f,0f,0f,0f);
        }
    }
}
