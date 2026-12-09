package friends.maritime.mixin;

import friends.maritime.CameraFeedPass;
import net.irisshaders.iris.Iris;
import net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl$RenderDispatcherImpl", remap = false)
abstract class VistaFlywheelPassMixin {
    // The television renders a second world view with the vanilla pipeline.
    // Flywheel's frame plan and completion flags belong to the main view.
    @Inject(method = {"onStartLevelRender", "afterEntities", "beforeCrumbling"}, at = @At("HEAD"), cancellable = true)
    private void friends$keepMainFrameOutsideTelevision(CallbackInfo ci) {
        if (CameraFeedPass.active() && VistaLevelRenderer.isRenderingCameraFeed() && Iris.getCurrentPack().isPresent()) {
            ci.cancel();
        }
    }
}
