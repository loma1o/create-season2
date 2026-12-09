package friends.maritime.mixin;

import net.mehvahdjukaar.vista.integration.CompatHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.tonicarter.cameramonitoring.entity.CameraViewEntity;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import friends.maritime.CameraFeedPass;
import friends.maritime.PanelPerspective;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import net.tonicarter.cameramonitoring.blockentity.SecurityCameraBlockEntity;
import net.tonicarter.cameramonitoring.client.render.FeedEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.tonicarter.cameramonitoring.client.render.LiveFeedRenderer", remap = false)
abstract class MonitorCameraPassMixin {


    @ModifyExpressionValue(method = "create", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private static int friends$panelHeight(int configured) {
        return Math.min(configured, 144);
    }

    @Shadow private static CameraViewEntity anchor(Minecraft client) { throw new AssertionError(); }

    @WrapMethod(method = "request")
    private static void friends$request(BlockPos camera, int refreshHz, double distance, Operation<Void> original) {
        if (!CameraFeedPass.active()) {
            original.call(camera, Math.min(refreshHz, 6), distance);
        }
    }

    // Feed eligibility still respects shaderPackFeeds.
    @Redirect(method = "shaderPackBlocks", at = @At(value = "INVOKE",
            target = "Lnet/tonicarter/cameramonitoring/client/IrisFeedPass;usable()Z"))
    private static boolean friends$perspectiveAvailable() {
        return true;
    }

    @Inject(method = "renderPending", at = @At("HEAD"), cancellable = true)
    private static void friends$keepSecondaryPassIsolated(DeltaTracker timer, CallbackInfo ci) {
        if (CameraFeedPass.active() || VeilLevelPerspectiveRenderer.isRenderingPerspective()) ci.cancel();
    }

    @Redirect(method = "renderPending", at = @At(value = "INVOKE",
            target = "Lnet/tonicarter/cameramonitoring/client/render/LiveFeedRenderer;draw(Lnet/tonicarter/cameramonitoring/client/render/LiveFeedRenderer$Feed;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/DeltaTracker;JZ)V"))
    private static void friends$drawPanel(@Coerce Object feed, Minecraft client, DeltaTracker timer,
            long now, boolean shaders) {
        var panel = (PanelFeedAccess)feed;
        if (!(client.level.getBlockEntity(panel.friends$camera()) instanceof SecurityCameraBlockEntity camera)) {
            panel.friends$setVisible(false);
            return;
        }
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        try {
            CameraFeedPass.run(() -> {
                FeedEffects.enter(feed, timer);
                try {
                    Runnable drawView = () -> PanelPerspective.render(camera, anchor(client), panel.friends$target(), timer);
                    if (shaders) {
                        CompatHandler.decorateRenderer(drawView).run();
                    } else {
                        drawView.run();
                    }
                    FeedEffects.afterPass(panel.friends$target(), feed);
                } finally {
                    FeedEffects.leave(timer);
                }
            });
            panel.friends$setLastDrawn(now);
            panel.friends$setVisible(true);
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    @Inject(method = "releaseAll", at = @At("TAIL"))
    private static void friends$releasePerspective(CallbackInfo ci) {
        PanelPerspective.release();
    }
}
