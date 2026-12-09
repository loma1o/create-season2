package friends.maritime;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.tonicarter.cameramonitoring.blockentity.SecurityCameraBlockEntity;
import net.tonicarter.cameramonitoring.entity.CameraViewEntity;
import net.tonicarter.cameramonitoring.config.CMClientConfig;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

public final class PanelPerspective {
    private static AdvancedFbo scratch;

    private static volatile Thread panelThread;

    public static boolean drawingPanel() {
        return Thread.currentThread() == panelThread;
    }

    public static void release() {
        if (scratch != null) {
            scratch.free();
            scratch = null;
        }
    }

    public static void render(SecurityCameraBlockEntity camera, CameraViewEntity anchor, RenderTarget output, DeltaTracker timer) {
        var client = Minecraft.getInstance();
        if (scratch == null || scratch.getWidth() != output.width || scratch.getHeight() != output.height) {
            release();
            scratch = AdvancedFbo.withSize(output.width, output.height).addColorTextureBuffer().setDepthTextureBuffer().build(true);
        }
        var orientation = camera.orientation();
        float partial = timer.getGameTimeDeltaPartialTick(false);
        var rotation = new Quaternionf().rotationYXZ((float)Math.toRadians(180 - orientation.renderYaw(partial)),
            (float)Math.toRadians(-orientation.renderPitch(partial)), 0);
        if (SableCompanion.INSTANCE.getContaining(client.level, camera.getBlockPos()) instanceof ClientSubLevel ship) {
            rotation.premul(new Quaternionf(ship.renderPose().orientation()));
        }
        var lens = camera.lensPosition();
        int chunks = Math.min(16, client.options.getEffectiveRenderDistance());
        float fov = (float)Math.toRadians(client.options.fov().get() / Math.max(1f, orientation.zoom()));
        var projection = new Matrix4f().perspective(fov, (float)output.width / output.height, 0.05f, chunks * 16f * 4);
        // Veil post-multiplies the supplied model-view by camera.rotation().
        // Leave the conjugate (world to camera) as the final model-view.
        var inverse = rotation.conjugate(new Quaternionf());
        var modelView = new Matrix4f().rotation(inverse).rotate(inverse);
        scratch.clear();
        anchor.setPos(lens);
        anchor.xo = lens.x;
        anchor.yo = lens.y;
        anchor.zo = lens.z;
        var viewer = CMClientConfig.CONFIG.showOwnBodyOnFeed.get() ? anchor : client.getCameraEntity();
        panelThread = Thread.currentThread();
        try {
            var result = VeilLevelPerspectiveRenderer.render(scratch, viewer, modelView, projection,
                new Vector3d(lens.x, lens.y, lens.z), rotation, chunks, timer, false);
            result.resolveToRenderTarget(output, org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, org.lwjgl.opengl.GL11.GL_NEAREST);
        } finally {
            panelThread = null;
        }
    }
}
