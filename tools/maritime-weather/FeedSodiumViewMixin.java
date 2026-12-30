package friends.maritime.mixin;

import friends.maritime.CameraFeedPass;
import friends.maritime.FeedTerrainAccess;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SodiumWorldRenderer.class, remap = false, priority = 1500)
abstract class FeedSodiumViewMixin {
    @Shadow private RenderSectionManager renderSectionManager;

    @Inject(method = "setupTerrain", at = @At("HEAD"), cancellable = true)
    private void friends$feedTerrain(Camera camera, Viewport viewport, boolean spectator, boolean immediate, CallbackInfo ci) {
        if (CameraFeedPass.active() && renderSectionManager != null) {
            ((FeedTerrainAccess)renderSectionManager).friends$prepareFeedTerrain(viewport);
            ci.cancel();
        }
    }

    @Inject(method = "setupTerrain", at = @At("TAIL"))
    private void friends$dhMask(Camera camera, Viewport viewport, boolean spectator, boolean immediate, CallbackInfo ci) {
        if (renderSectionManager != null && !CameraFeedPass.active())
            friends.maritime.DhReadyMask.update(camera,((FeedTerrainAccess)renderSectionManager).friends$sections(),
                    ((FeedTerrainAccess)renderSectionManager).friends$lastVisibleFrame());
    }
}
