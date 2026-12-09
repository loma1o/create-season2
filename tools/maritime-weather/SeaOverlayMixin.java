package friends.maritime.mixin;

import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import dev.ashok.sablewaves.client.WaveOverlayRenderer;
import dev.ashok.sablewaves.ocean.OceanConditions;
import friends.maritime.ShaderSea;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WaveOverlayRenderer.class, remap = false)
abstract class SeaOverlayMixin {
    // Anchor the native renderer's bounded water-column scan to sea level from a high shore.
    @ModifyVariable(method = "columnSurface", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int friends$coastalScan(int cameraY, @Local(argsOnly = true) ClientLevel level) {
        return Math.min(cameraY, level.getSeaLevel() + 16);
    }

    @ModifyReturnValue(method = "shape", at = @At("RETURN"))
    private static double friends$visualAmplitude(double height) {
        return height * 0.85;
    }

    // The local vanilla boat controller consumes this via ClientBoatOwner.
    @Inject(method = "activeOcean", at = @At("HEAD"), cancellable = true)
    private static void friends$physicalSurface(CallbackInfoReturnable<OceanConditions> ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.setReturnValue(ShaderSea.activeOcean());
    }

    @Inject(method = "onRenderStage", at = @At("HEAD"), cancellable = true)
    private void friends$oneSurface(RenderLevelStageEvent event, CallbackInfo ci) {
        if (ModList.get().isLoaded("iris") && ShaderSea.replacesOverlay()) ci.cancel();
    }
}
