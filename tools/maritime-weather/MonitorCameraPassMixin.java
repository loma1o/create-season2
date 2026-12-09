package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import friends.maritime.CameraFeedPass;
import friends.maritime.PanelFrameWatch;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.tonicarter.cameramonitoring.client.render.LiveFeedRenderer", remap = false)
abstract class MonitorCameraPassMixin {
    @Shadow private static boolean disabled;

    @ModifyExpressionValue(method = "create", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private static int friends$panelHeight(int configured) {
        return Math.min(configured, 144);
    }

    @ModifyReturnValue(method = "maxFeeds", at = @At("RETURN"))
    private static int friends$singleLiveSource(int configured) {
        return Math.min(configured, 1);
    }

    @WrapMethod(method = "request")
    private static void friends$request(BlockPos camera, int refreshHz, double distance, Operation<Void> original) {
        if (!CameraFeedPass.active()) original.call(camera, Math.min(refreshHz, 6), distance);
    }

    // The pinned renderer rebinds the main target after copying its texture. A modded
    // caller may have entered with different read/draw targets or a smaller viewport.
    @WrapOperation(method = "renderPending", at = @At(value = "INVOKE",
            target = "Lnet/tonicarter/cameramonitoring/client/render/LiveFeedRenderer;draw(Lnet/tonicarter/cameramonitoring/client/render/LiveFeedRenderer$Feed;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/DeltaTracker;JZ)V"))
    private static void friends$restoreTargets(@Coerce Object feed, Minecraft client, DeltaTracker timer,
            long now, boolean shaders, Operation<Void> original) {
        if (PanelFrameWatch.heapCritical()) {
            PanelFrameWatch.reportLowHeap();
            disabled = true;
            return;
        }
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        long started = PanelFrameWatch.begin();
        try {
            original.call(feed, client, timer, now, shaders);
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            PanelFrameWatch.end();
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            if (PanelFrameWatch.tooSlow(started)) disabled = true;
        }
    }

    @WrapMethod(method = "lambda$draw$2")
    private static void friends$cameraPass(RenderTarget target, Minecraft client, Matrix4f projection,
            Camera camera, Matrix4f view, DeltaTracker timer, Operation<Void> original) {
        var previousProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var previousSorting = RenderSystem.getVertexSorting();
        try {
            CameraFeedPass.run(() -> original.call(target, client, projection, camera, view, timer));
        } finally {
            RenderSystem.setProjectionMatrix(previousProjection, previousSorting);
        }
    }
}
