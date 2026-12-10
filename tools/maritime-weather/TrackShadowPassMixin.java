package friends.maritime.mixin;

import friends.maritime.TrackShadows;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.irisshaders.iris.mixin.LevelRendererAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ShadowRenderer.class, remap = false)
abstract class TrackShadowPassMixin {
    @Shadow @Final private RenderBuffers buffers;

    @Inject(method = "renderShadows", at = @At(value = "FIELD", ordinal = 0,
        target = "Lnet/irisshaders/iris/shadows/ShadowRenderer;shouldRenderBlockEntities:Z"))
    private void friends$drawTracks(LevelRendererAccessor renderer, Camera camera, CallbackInfo ci) {
        TrackShadows.render(buffers, camera.getPosition());
    }
}
