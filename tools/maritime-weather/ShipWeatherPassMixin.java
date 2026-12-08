package friends.maritime.mixin;

import dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher;
import friends.maritime.ShipCover;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = VanillaSubLevelRenderDispatcher.class, remap = false)
abstract class ShipWeatherPassMixin {
    @Inject(method = "setupDynamicEffects", at = @At("RETURN"))
    private static void friends$localCover(ShaderInstance shader, boolean renderingShip, boolean upload, CallbackInfo ci) {
        // Wet/sheltered ship faces are handled by the local overlay. Restore the exact
        // original values when Sable returns this shared program to the world renderer.
        if (!ShipCover.sand && ShipCover.snow[0] > 0) TerrainCoverAccessor.friends$set(shader, "AwSnow", renderingShip ? ShipCover.ZERO : ShipCover.snow);
        if (ShipCover.frost[0] > 0) TerrainCoverAccessor.friends$set(shader, "AwFrost", renderingShip ? ShipCover.ZERO : ShipCover.frost);
        if (upload) {
            var snow = shader.getUniform("AwSnow");
            var frost = shader.getUniform("AwFrost");
            if (snow != null && !ShipCover.sand && ShipCover.snow[0] > 0) snow.upload();
            if (frost != null && ShipCover.frost[0] > 0) frost.upload();
        }
    }
}
